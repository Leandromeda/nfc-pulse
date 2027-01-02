package io.github.leandromeda.nfcpulse.data.chameleon

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.UUID

interface ChameleonTransport {
    val transportName: String
    val isConnected: Boolean
    suspend fun connect(onDataReceived: (ByteArray) -> Unit, onDisconnected: () -> Unit)
    suspend fun write(bytes: ByteArray)
    fun disconnect()
}

/**
 * Real Android BLE Nordic UART Service (NUS) transport for Chameleon Ultra & Chameleon Lite.
 */
@SuppressLint("MissingPermission")
class BleChameleonTransport(
    private val context: Context,
    private val deviceAddress: String
) : ChameleonTransport {

    companion object {
        val NUS_SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        val NUS_RX_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E") // Write to Chameleon
        val NUS_TX_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E") // Notify from Chameleon
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

        fun scanForChameleons(
            context: Context,
            onDeviceFound: (DiscoveredChameleonDevice) -> Unit
        ): (() -> Unit)? {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return null
            val adapter: BluetoothAdapter = bm.adapter ?: return null
            if (!adapter.isEnabled) return null
            val scanner = adapter.bluetoothLeScanner ?: return null

            val callback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val dev = result.device ?: return
                    val name = dev.name ?: result.scanRecord?.deviceName ?: ""
                    val hasNus = result.scanRecord?.serviceUuids?.any { it.uuid == NUS_SERVICE_UUID } == true
                    if (name.startsWith("Chameleon", ignoreCase = true) || hasNus) {
                        onDeviceFound(
                            DiscoveredChameleonDevice(
                                id = dev.address,
                                name = name.ifBlank { "Chameleon Ultra BLE" },
                                address = dev.address,
                                rssi = result.rssi,
                                isUsb = false
                            )
                        )
                    }
                }
            }

            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            runCatching { scanner.startScan(null, settings, callback) }
            return { runCatching { scanner.stopScan(callback) } }
        }
    }

    override val transportName: String = "Bluetooth LE"
    override var isConnected: Boolean = false
        private set

    private var gatt: BluetoothGatt? = null
    private var rxChar: BluetoothGattCharacteristic? = null
    private var mtuPayloadSize = 20
    private var writeLatch: CompletableDeferred<Unit>? = null

    override suspend fun connect(onDataReceived: (ByteArray) -> Unit, onDisconnected: () -> Unit) {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: throw IOException("Adaptador Bluetooth indisponível.")
        val adapter = bm.adapter ?: throw IOException("Bluetooth não disponível.")
        if (!adapter.isEnabled) throw IOException("Ative o Bluetooth para conectar ao Chameleon Ultra.")

        val device: BluetoothDevice = adapter.getRemoteDevice(deviceAddress)
        val ready = CompletableDeferred<Unit>()

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    g.requestMtu(247)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    isConnected = false
                    if (!ready.isCompleted) ready.completeExceptionally(IOException("Conexão BLE encerrada (status=$status)."))
                    writeLatch?.completeExceptionally(IOException("BLE desconectado durante escrita."))
                    onDisconnected()
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && mtu > 23) {
                    mtuPayloadSize = (mtu - 3).coerceIn(20, 244)
                }
                g.discoverServices()
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    ready.completeExceptionally(IOException("Falha ao descobrir serviços GATT."))
                    return
                }
                val service = g.getService(NUS_SERVICE_UUID)
                if (service == null) {
                    ready.completeExceptionally(IOException("Serviço Nordic UART do Chameleon não encontrado."))
                    return
                }
                rxChar = service.getCharacteristic(NUS_RX_UUID)
                val txChar = service.getCharacteristic(NUS_TX_UUID)
                if (rxChar == null || txChar == null) {
                    ready.completeExceptionally(IOException("Características RX/TX do Chameleon ausentes."))
                    return
                }
                g.setCharacteristicNotification(txChar, true)
                val cccd = txChar.getDescriptor(CCCD_UUID)
                if (cccd != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        g.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        g.writeDescriptor(cccd)
                    }
                } else {
                    isConnected = true
                    ready.complete(Unit)
                }
            }

            override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                if (descriptor.uuid == CCCD_UUID) {
                    if (status == BluetoothGatt.GATT_SUCCESS) {
                        isConnected = true
                        ready.complete(Unit)
                    } else {
                        ready.completeExceptionally(IOException("Falha ao ativar notificações BLE."))
                    }
                }
            }

            override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
                if (c.uuid == NUS_TX_UUID) onDataReceived(value)
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                if (c.uuid == NUS_TX_UUID) c.value?.let(onDataReceived)
            }

            override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    writeLatch?.complete(Unit)
                } else {
                    writeLatch?.completeExceptionally(IOException("Falha GATT na escrita BLE (status=$status)."))
                }
            }
        }

        gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        withTimeout(12_000L) { ready.await() }
    }

    override suspend fun write(bytes: ByteArray) {
        val g = gatt ?: throw IOException("BLE desconectado.")
        val rx = rxChar ?: throw IOException("Característica RX indisponível.")
        var offset = 0
        while (offset < bytes.size) {
            val end = (offset + mtuPayloadSize).coerceAtMost(bytes.size)
            val chunk = bytes.copyOfRange(offset, end)
            val latch = CompletableDeferred<Unit>()
            writeLatch = latch
            val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(rx, chunk, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                rx.value = chunk
                @Suppress("DEPRECATION")
                rx.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                g.writeCharacteristic(rx)
            }
            if (!started) {
                writeLatch = null
                throw IOException("Não foi possível iniciar envio BLE.")
            }
            withTimeout(4_000L) { latch.await() }
            offset = end
        }
    }

    override fun disconnect() {
        isConnected = false
        writeLatch?.completeExceptionally(IOException("BLE desconectado."))
        writeLatch = null
        runCatching { gatt?.disconnect() }
        runCatching { gatt?.close() }
        gatt = null
    }
}

/**
 * Native Android USB Host CDC-ACM Serial transport for Chameleon Ultra/Lite (VID 0x6868, PID 0x8686).
 */
class UsbChameleonTransport(
    private val context: Context,
    private val usbDevice: UsbDevice
) : ChameleonTransport {

    companion object {
        const val CHAMELEON_VID = 0x6868
        const val CHAMELEON_PID = 0x8686

        fun findConnectedUsbChameleons(context: Context): List<UsbDevice> {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
            return usbManager.deviceList.values.filter { dev ->
                dev.vendorId == CHAMELEON_VID || (dev.productName?.contains("Chameleon", true) == true)
            }
        }
    }

    override val transportName: String = "USB-C Serial"
    override var isConnected: Boolean = false
        private set

    private var connection: UsbDeviceConnection? = null
    private var dataInterface: UsbInterface? = null
    private var epIn: UsbEndpoint? = null
    private var epOut: UsbEndpoint? = null
    private var readScope: CoroutineScope? = null
    private var readJob: Job? = null

    override suspend fun connect(onDataReceived: (ByteArray) -> Unit, onDisconnected: () -> Unit) {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: throw IOException("USB Host indisponível neste aparelho.")
        if (!usbManager.hasPermission(usbDevice)) {
            throw IOException("Permissão USB não concedida para o Chameleon Ultra.")
        }
        val conn = usbManager.openDevice(usbDevice)
            ?: throw IOException("Não foi possível abrir a conexão USB com o Chameleon.")

        // Find CDC Data interface with bulk IN/OUT endpoints
        var foundIface: UsbInterface? = null
        var inEp: UsbEndpoint? = null
        var outEp: UsbEndpoint? = null
        for (i in 0 until usbDevice.interfaceCount) {
            val iface = usbDevice.getInterface(i)
            var tmpIn: UsbEndpoint? = null
            var tmpOut: UsbEndpoint? = null
            for (e in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(e)
                if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    if (ep.direction == UsbConstants.USB_DIR_IN) tmpIn = ep else tmpOut = ep
                }
            }
            if (tmpIn != null && tmpOut != null) {
                foundIface = iface
                inEp = tmpIn
                outEp = tmpOut
                break
            }
        }
        if (foundIface == null || inEp == null || outEp == null) {
            conn.close()
            throw IOException("Interface CDC Serial do Chameleon não encontrada.")
        }

        conn.claimInterface(foundIface, true)
        // CDC SET_LINE_CODING: 115200 baud, 1 stop bit, no parity, 8 data bits
        val lineCoding = byteArrayOf(0x00, 0xC2.toByte(), 0x01, 0x00, 0x00, 0x00, 0x08)
        conn.controlTransfer(0x21, 0x20, 0, 0, lineCoding, lineCoding.size, 1000)
        // CDC SET_CONTROL_LINE_STATE: DTR=1, RTS=1
        conn.controlTransfer(0x21, 0x22, 0x03, 0, null, 0, 1000)

        connection = conn
        dataInterface = foundIface
        epIn = inEp
        epOut = outEp
        isConnected = true

        val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
        readScope = scope
        readJob = scope.launch {
            val buffer = ByteArray(1024)
            while (isActive && isConnected) {
                val len = conn.bulkTransfer(inEp, buffer, buffer.size, 250)
                if (len > 0) {
                    onDataReceived(buffer.copyOf(len))
                }
            }
            onDisconnected()
        }
    }

    override suspend fun write(bytes: ByteArray) {
        val conn = connection ?: throw IOException("USB desconectado.")
        val out = epOut ?: throw IOException("Endpoint USB OUT ausente.")
        val sent = conn.bulkTransfer(out, bytes, bytes.size, 3000)
        if (sent < 0) throw IOException("Falha na escrita USB-C para o Chameleon.")
    }

    override fun disconnect() {
        isConnected = false
        readJob?.cancel()
        readJob = null
        readScope = null
        runCatching { dataInterface?.let { connection?.releaseInterface(it) } }
        runCatching { connection?.close() }
        connection = null
    }
}

/**
 * Full-featured Chameleon Ultra Virtual Simulator (speaks exact Chameleon binary frames!).
 * Lets users explore every single feature, slot, scan, sniffer, MFKey32, and setting immediately.
 */
class VirtualChameleonTransport : ChameleonTransport {
    override val transportName: String = "Simulador Virtual"
    override var isConnected: Boolean = false
        private set

    private var onReceive: ((ByteArray) -> Unit)? = null
    private val parser = ChameleonFrameParser { frame -> handleCommand(frame) }

    private var readerMode = false
    private var activeSlot = 0
    private var animMode = 0
    private var btnAShort = 1
    private var btnALong = 3
    private var btnBShort = 2
    private var btnBLong = 4
    private var blePair = true
    private var blePin = "123456"
    private var sleepTimeout = 30
    private var longPressMs = 1000
    private val demoBlocks = mutableMapOf<Int, ByteArray>()
    private var demoGen4Config = byteArrayOf(0x00, 0x00, 0x04, 0x00, 0x04, 0x00, 0x08)

    private val hfEnabled = BooleanArray(8) { it < 4 }
    private val lfEnabled = BooleanArray(8) { it < 3 }
    private val hfTypes = IntArray(8) { idx ->
        when (idx) {
            0 -> ChameleonTagType.MIFARE_1K.code
            1 -> ChameleonTagType.NTAG_215.code
            2 -> ChameleonTagType.MIFARE_4K.code
            3 -> ChameleonTagType.ULTRALIGHT.code
            else -> ChameleonTagType.UNKNOWN.code
        }
    }
    private val lfTypes = IntArray(8) { idx ->
        when (idx) {
            0 -> ChameleonTagType.EM410X.code
            1 -> ChameleonTagType.HID_PROX.code
            2 -> ChameleonTagType.VIKING.code
            else -> ChameleonTagType.UNKNOWN.code
        }
    }
    private val hfNicks = Array(8) { idx ->
        when (idx) {
            0 -> "Portaria Prédio (1K)"
            1 -> "Cartão Visita NTAG"
            2 -> "Garagem Condomínio"
            3 -> "Bilhete Metrô"
            else -> ""
        }
    }
    private val lfNicks = Array(8) { idx ->
        when (idx) {
            0 -> "Chaveiro EM410X"
            1 -> "Crachá HID Escritório"
            2 -> "Acesso Viking"
            else -> ""
        }
    }

    private var mf1Detect = true
    private var mf1Gen1a = false
    private var mf1Gen2 = true
    private var mf1Block0 = true
    private var mf1WriteMode = 0

    override suspend fun connect(onDataReceived: (ByteArray) -> Unit, onDisconnected: () -> Unit) {
        onReceive = onDataReceived
        isConnected = true
    }

    override suspend fun write(bytes: ByteArray) {
        parser.feed(bytes)
    }

    override fun disconnect() {
        isConnected = false
        onReceive = null
    }

    private fun reply(cmd: Int, status: Int = 0, data: ByteArray = ByteArray(0)) {
        onReceive?.invoke(ChameleonCodec.encodeFrame(cmd, status, data))
    }

    private fun handleCommand(frame: ChameleonFrame) {
        val d = frame.data
        when (frame.command) {
            ChameleonCommand.GET_APP_VERSION.code -> reply(frame.command, 0, byteArrayOf(0x02, 0x00))
            ChameleonCommand.GET_GIT_VERSION.code -> reply(frame.command, 0, "v2.0-ultra-sim".toByteArray(StandardCharsets.US_ASCII))
            ChameleonCommand.GET_DEVICE_TYPE.code -> reply(frame.command, 0, byteArrayOf(0)) // 0 = Ultra
            ChameleonCommand.GET_DEVICE_CHIP_ID.code -> reply(frame.command, 0, byteArrayOf(0xCA.toByte(), 0xFE.toByte(), 0x43, 0x48, 0x55, 0x4C, 0x54, 0x52))
            ChameleonCommand.GET_DEVICE_BLE_ADDRESS.code -> reply(frame.command, 0, byteArrayOf(0xDE.toByte(), 0xAD.toByte(), 0xC4.toByte(), 0xA3.toByte(), 0xE1.toByte(), 0x01))
            ChameleonCommand.GET_BATTERY_CHARGE.code,
            ChameleonCommand.GET_BATTERY_CHARGE_EX.code -> reply(frame.command, 0, byteArrayOf(0x10, 0x18, 92, 4)) // 4120mV, 92%, Excellent
            ChameleonCommand.GET_DEVICE_MODE.code -> reply(frame.command, 0, byteArrayOf(if (readerMode) 1 else 0))
            ChameleonCommand.CHANGE_DEVICE_MODE.code -> {
                readerMode = d.getOrNull(0)?.toInt() == 1
                reply(frame.command)
            }
            ChameleonCommand.GET_ACTIVE_SLOT.code -> reply(frame.command, 0, byteArrayOf(activeSlot.toByte()))
            ChameleonCommand.SET_ACTIVE_SLOT.code -> {
                activeSlot = (d.getOrNull(0)?.toInt() ?: 0).coerceIn(0, 7)
                reply(frame.command)
            }
            ChameleonCommand.GET_SLOT_INFO.code -> {
                val out = ByteArray(32)
                for (i in 0 until 8) {
                    val hf = ChameleonCodec.toU16BE(hfTypes[i])
                    val lf = ChameleonCodec.toU16BE(lfTypes[i])
                    out[i * 4] = hf[0]; out[i * 4 + 1] = hf[1]
                    out[i * 4 + 2] = lf[0]; out[i * 4 + 3] = lf[1]
                }
                reply(frame.command, 0, out)
            }
            ChameleonCommand.GET_ENABLED_SLOTS.code -> {
                val out = ByteArray(16)
                for (i in 0 until 8) {
                    out[i * 2] = if (hfEnabled[i]) 1 else 0
                    out[i * 2 + 1] = if (lfEnabled[i]) 1 else 0
                }
                reply(frame.command, 0, out)
            }
            ChameleonCommand.GET_ALL_SLOT_NICKS.code -> {
                val bytes = ArrayList<Byte>()
                for (i in 0 until 8) {
                    val h = hfNicks[i].toByteArray(StandardCharsets.UTF_8)
                    bytes.add(h.size.toByte()); h.forEach { bytes.add(it) }
                    val l = lfNicks[i].toByteArray(StandardCharsets.UTF_8)
                    bytes.add(l.size.toByte()); l.forEach { bytes.add(it) }
                }
                reply(frame.command, 0, bytes.toByteArray())
            }
            ChameleonCommand.SET_SLOT_ENABLE.code -> {
                if (d.size >= 3) {
                    val s = d[0].toInt().coerceIn(0, 7)
                    val freq = d[1].toInt()
                    val on = d[2].toInt() != 0
                    if (freq == 2) hfEnabled[s] = on else if (freq == 1) lfEnabled[s] = on
                }
                reply(frame.command)
            }
            ChameleonCommand.SET_SLOT_TAG_TYPE.code -> {
                if (d.size >= 3) {
                    val s = d[0].toInt().coerceIn(0, 7)
                    val type = ChameleonCodec.u16BE(d[1], d[2])
                    val tag = ChameleonTagType.fromCode(type)
                    if (tag.frequency == ChameleonFrequency.HF) { hfTypes[s] = type; hfEnabled[s] = true }
                    else if (tag.frequency == ChameleonFrequency.LF) { lfTypes[s] = type; lfEnabled[s] = true }
                }
                reply(frame.command)
            }
            ChameleonCommand.SET_SLOT_DATA_DEFAULT.code -> reply(frame.command)
            ChameleonCommand.SET_SLOT_TAG_NICK.code -> {
                if (d.size >= 2) {
                    val s = d[0].toInt().coerceIn(0, 7)
                    val freq = d[1].toInt()
                    val nick = String(d, 2, d.size - 2, StandardCharsets.UTF_8)
                    if (freq == 2) hfNicks[s] = nick else if (freq == 1) lfNicks[s] = nick
                }
                reply(frame.command)
            }
            ChameleonCommand.DELETE_SLOT_INFO.code -> {
                if (d.size >= 2) {
                    val s = d[0].toInt().coerceIn(0, 7)
                    val freq = d[1].toInt()
                    if (freq == 2) { hfTypes[s] = 0; hfEnabled[s] = false; hfNicks[s] = "" }
                    else if (freq == 1) { lfTypes[s] = 0; lfEnabled[s] = false; lfNicks[s] = "" }
                }
                reply(frame.command)
            }
            ChameleonCommand.SAVE_SLOT_NICKS.code,
            ChameleonCommand.SAVE_SETTINGS.code,
            ChameleonCommand.RESET_SETTINGS.code,
            ChameleonCommand.FACTORY_RESET.code,
            ChameleonCommand.ENTER_BOOTLOADER.code,
            ChameleonCommand.BLE_CLEAR_BONDED_DEVICES.code,
            ChameleonCommand.HF14A_SET_FIELD_ON.code,
            ChameleonCommand.HF14A_SET_FIELD_OFF.code -> reply(frame.command)

            // HF & LF Scans
            ChameleonCommand.SCAN_14A_TAG.code -> {
                // UID(4): DE AD BE EF | ATQA(2 reversed): 04 00 | SAK: 08 | ATS len: 0
                reply(frame.command, 0, byteArrayOf(0x04, 0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(), 0x04, 0x00, 0x08, 0x00))
            }
            ChameleonCommand.MF1_SUPPORT_DETECT.code -> reply(frame.command, 0)
            ChameleonCommand.MF1_NT_LEVEL_DETECT.code -> reply(frame.command, 0, byteArrayOf(0x01)) // Weak PRNG
            ChameleonCommand.MF1_CHECK_KEY.code -> reply(frame.command, 0)
            ChameleonCommand.MF1_READ_BLOCK.code -> {
                val blk = d.getOrNull(1)?.toInt()?.and(0xFF) ?: 0
                val blockBytes = when {
                    blk == 0 -> byteArrayOf(0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(), 0x22, 0x08, 0x04, 0x00, 0x62, 0x63, 0x64, 0x65, 0x66, 0x67, 0x68, 0x69)
                    demoBlocks.containsKey(blk) -> demoBlocks[blk]!!
                    blk < 128 && blk % 4 == 3 -> byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF.toByte(), 0x07, 0x80.toByte(), 0x69, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())
                    blk == 1 -> ChameleonToolsHelper.encodeMifareValueBlock(150, blk)
                    else -> ByteArray(16) { idx -> if (idx == 0) (blk and 0xFF).toByte() else 0x00 }
                }
                reply(frame.command, 0, blockBytes)
            }
            ChameleonCommand.MF1_WRITE_BLOCK.code -> {
                if (d.size >= 24) {
                    val blk = d[1].toInt() and 0xFF
                    demoBlocks[blk] = d.copyOfRange(8, 24)
                }
                reply(frame.command, 0)
            }
            ChameleonCommand.MF1_LOAD_BLOCK_DATA.code -> {
                if (d.size >= 17) {
                    val startBlk = d[0].toInt() and 0xFF
                    val count = (d.size - 1) / 16
                    for (i in 0 until count) {
                        demoBlocks[startBlk + i] = d.copyOfRange(1 + i * 16, 1 + (i + 1) * 16)
                    }
                }
                reply(frame.command, 0)
            }
            ChameleonCommand.MF1_GET_BLOCK_DATA.code -> {
                val startBlk = d.getOrNull(0)?.toInt()?.and(0xFF) ?: 0
                val count = (d.getOrNull(1)?.toInt()?.and(0xFF) ?: 1).coerceIn(1, 32)
                val out = ByteArray(count * 16)
                for (i in 0 until count) {
                    val blk = demoBlocks[startBlk + i] ?: ByteArray(16)
                    System.arraycopy(blk, 0, out, i * 16, 16)
                }
                reply(frame.command, 0, out)
            }
            ChameleonCommand.SCAN_EM410X_TAG.code -> reply(frame.command, 0, byteArrayOf(0x10, 0x00, 0x4A, 0x8F.toByte(), 0x2C))
            ChameleonCommand.SCAN_HID_PROX_TAG.code -> reply(frame.command, 0, byteArrayOf(0x01, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x1A, 0x2B, 0x00, 0x00, 0x3C, 0x4D))
            ChameleonCommand.SCAN_VIKING_TAG.code -> reply(frame.command, 0, byteArrayOf(0x12, 0x34, 0x56, 0x78))
            ChameleonCommand.SCAN_PAC_TAG.code -> reply(frame.command, 0, byteArrayOf(0x50, 0x41, 0x43, 0x31, 0x32, 0x33, 0x34, 0x35))
            ChameleonCommand.SCAN_IOPROX_TAG.code -> reply(frame.command, 0, byteArrayOf(0x01, 0x23, 0x45, 0x67))
            ChameleonCommand.SCAN_JABLOTRON_TAG.code -> reply(frame.command, 0, byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55))

            ChameleonCommand.WRITE_EM410X_TO_T5577.code,
            ChameleonCommand.WRITE_HID_PROX_TO_T5577.code,
            ChameleonCommand.WRITE_VIKING_TO_T5577.code,
            ChameleonCommand.WRITE_PAC_TO_T5577.code,
            ChameleonCommand.WRITE_IOPROX_TO_T5577.code,
            ChameleonCommand.WRITE_JABLOTRON_TO_T5577.code,
            ChameleonCommand.WRITE_IDTECK_TO_T5577.code,
            ChameleonCommand.WRITE_T55XX.code,
            ChameleonCommand.SET_EM410X_EMULATOR_ID.code,
            ChameleonCommand.SET_HID_PROX_EMULATOR_ID.code,
            ChameleonCommand.SET_VIKING_EMULATOR_ID.code,
            ChameleonCommand.SET_PAC_EMULATOR_ID.code,
            ChameleonCommand.SET_IOPROX_EMULATOR_ID.code,
            ChameleonCommand.SET_JABLOTRON_EMULATOR_ID.code,
            ChameleonCommand.MF1_SET_ANTI_COLLISION.code -> reply(frame.command, 0)

            ChameleonCommand.HF14A_SNIFF.code -> reply(frame.command, 0x00, byteArrayOf(0x26, 0x04, 0x00, 0x93.toByte(), 0x20, 0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(), 0x60, 0x00))
            ChameleonCommand.LF_SNIFF.code -> {
                // Realistic 96-sample ASK/Manchester 125 kHz waveform for Demo LF Signal Analysis
                val wave = ByteArray(96) { i ->
                    val bit = ((i / 6) % 2 == 0) xor ((i / 18) % 3 == 0)
                    val base = if (bit) 208 else 52
                    val ripple = ((i * 19) % 14) - 7
                    (base + ripple).coerceIn(10, 245).toByte()
                }
                reply(frame.command, 0x40, wave)
            }
            ChameleonCommand.HF14A_RAW_COMMAND.code -> {
                // Check if this is a Gen4 0xCF command (payload header is 6 bytes before raw bytes)
                val raw = if (d.size > 6) d.copyOfRange(6, d.size) else ByteArray(0)
                if (raw.size >= 6 && raw[0] == 0xCF.toByte()) {
                    when (raw[5]) {
                        0xC6.toByte() -> reply(frame.command, 0x00, demoGen4Config)
                        0xF0.toByte() -> {
                            if (raw.size > 6) demoGen4Config = raw.copyOfRange(6, raw.size)
                            reply(frame.command, 0x00, byteArrayOf(0x90.toByte(), 0x00))
                        }
                        0xCD.toByte() -> {
                            if (raw.size >= 23) {
                                val blk = raw[6].toInt() and 0xFF
                                demoBlocks[blk] = raw.copyOfRange(7, 23)
                            }
                            reply(frame.command, 0x00, byteArrayOf(0x90.toByte(), 0x00))
                        }
                        else -> reply(frame.command, 0x00, byteArrayOf(0x90.toByte(), 0x00))
                    }
                } else {
                    reply(frame.command, 0x00, byteArrayOf(0x90.toByte(), 0x00))
                }
            }

            // Emulator Config & MFKey32
            ChameleonCommand.MF1_GET_EMULATOR_CONFIG.code -> reply(
                frame.command, 0,
                byteArrayOf(
                    if (mf1Detect) 1 else 0,
                    if (mf1Gen1a) 1 else 0,
                    if (mf1Gen2) 1 else 0,
                    if (mf1Block0) 1 else 0,
                    mf1WriteMode.toByte()
                )
            )
            ChameleonCommand.MF1_SET_DETECTION_ENABLE.code -> { mf1Detect = d.getOrNull(0)?.toInt() == 1; reply(frame.command) }
            ChameleonCommand.MF1_SET_GEN1A_MODE.code -> { mf1Gen1a = d.getOrNull(0)?.toInt() == 1; reply(frame.command) }
            ChameleonCommand.MF1_SET_GEN2_MODE.code -> { mf1Gen2 = d.getOrNull(0)?.toInt() == 1; reply(frame.command) }
            ChameleonCommand.MF1_SET_FIRST_BLOCK_COLL.code -> { mf1Block0 = d.getOrNull(0)?.toInt() == 1; reply(frame.command) }
            ChameleonCommand.MF1_SET_WRITE_MODE.code -> { mf1WriteMode = d.getOrNull(0)?.toInt() ?: 0; reply(frame.command) }
            ChameleonCommand.MF1_GET_DETECTION_COUNT.code -> reply(frame.command, 0, byteArrayOf(0x00, 0x00, 0x00, 0x02))
            ChameleonCommand.MF1_GET_DETECTION_RESULT.code -> {
                // 2 simulated MFKey32 records (18 bytes each: block, flags, uid[4], nt[4], nr[4], ar[4])
                val r1 = byteArrayOf(0x03, 0x01, 0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(), 0x11, 0x22, 0x33, 0x44, 0x55, 0x66, 0x77, 0x88.toByte(), 0x99.toByte(), 0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte())
                val r2 = byteArrayOf(0x03, 0x01, 0xDE.toByte(), 0xAD.toByte(), 0xBE.toByte(), 0xEF.toByte(), 0x21, 0x32, 0x43, 0x54, 0x65, 0x76, 0x87.toByte(), 0x98.toByte(), 0xA9.toByte(), 0xBA.toByte(), 0xCB.toByte(), 0xDC.toByte())
                reply(frame.command, 0, r1 + r2)
            }

            // Hardware Settings
            ChameleonCommand.GET_ANIMATION_MODE.code -> reply(frame.command, 0, byteArrayOf(animMode.toByte()))
            ChameleonCommand.SET_ANIMATION_MODE.code -> { animMode = d.getOrNull(0)?.toInt() ?: 0; reply(frame.command) }
            ChameleonCommand.GET_BUTTON_PRESS_CONFIG.code -> reply(frame.command, 0, byteArrayOf((if (d.getOrNull(0)?.toInt() == 65) btnAShort else btnBShort).toByte()))
            ChameleonCommand.SET_BUTTON_PRESS_CONFIG.code -> {
                if (d.size >= 2) { if (d[0].toInt() == 65) btnAShort = d[1].toInt() else btnBShort = d[1].toInt() }
                reply(frame.command)
            }
            ChameleonCommand.GET_LONG_BUTTON_PRESS_CONFIG.code -> reply(frame.command, 0, byteArrayOf((if (d.getOrNull(0)?.toInt() == 65) btnALong else btnBLong).toByte()))
            ChameleonCommand.SET_LONG_BUTTON_PRESS_CONFIG.code -> {
                if (d.size >= 2) { if (d[0].toInt() == 65) btnALong = d[1].toInt() else btnBLong = d[1].toInt() }
                reply(frame.command)
            }
            ChameleonCommand.BLE_GET_PAIR_ENABLE.code -> reply(frame.command, 0, byteArrayOf(if (blePair) 1 else 0))
            ChameleonCommand.BLE_SET_PAIR_ENABLE.code -> { blePair = d.getOrNull(0)?.toInt() == 1; reply(frame.command) }
            ChameleonCommand.BLE_GET_CONNECT_KEY.code -> reply(frame.command, 0, blePin.toByteArray(StandardCharsets.UTF_8))
            ChameleonCommand.BLE_SET_CONNECT_KEY.code -> { blePin = String(d, StandardCharsets.UTF_8); reply(frame.command) }
            ChameleonCommand.GET_SLEEP_TIMEOUT.code -> reply(frame.command, 0, byteArrayOf(sleepTimeout.toByte()))
            ChameleonCommand.SET_SLEEP_TIMEOUT.code -> { sleepTimeout = d.getOrNull(0)?.toInt() ?: 30; reply(frame.command) }
            ChameleonCommand.GET_LONG_PRESS_THRESHOLD.code -> reply(frame.command, 0, ChameleonCodec.toU16BE(longPressMs))
            ChameleonCommand.SET_LONG_PRESS_THRESHOLD.code -> { if (d.size >= 2) longPressMs = ChameleonCodec.u16BE(d[0], d[1]); reply(frame.command) }
            else -> reply(frame.command, 0)
        }
    }
}

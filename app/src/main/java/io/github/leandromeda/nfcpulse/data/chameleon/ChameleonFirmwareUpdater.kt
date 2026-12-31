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
import android.hardware.usb.UsbManager
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.zip.CRC32
import java.util.zip.ZipInputStream

@Serializable
private data class ChameleonGhReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<ChameleonGhAssetDto> = emptyList()
)

@Serializable
private data class ChameleonGhAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

data class ChameleonFirmwareRelease(
    val tagName: String,
    val title: String,
    val isPrerelease: Boolean,
    val publishedAt: String,
    val assetName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val htmlUrl: String
)

sealed interface ChameleonFirmwareState {
    data object Idle : ChameleonFirmwareState
    data object Checking : ChameleonFirmwareState
    data class Checked(
        val installedVersion: String,
        val latestStable: ChameleonFirmwareRelease?,
        val latestDev: ChameleonFirmwareRelease?,
        val updateAvailable: Boolean
    ) : ChameleonFirmwareState
    data class Flashing(val stage: String, val progressPercent: Int) : ChameleonFirmwareState
    data class Success(val message: String) : ChameleonFirmwareState
    data class Error(val message: String) : ChameleonFirmwareState
}

/**
 * Checks official RfidResearchGroup/ChameleonUltra firmware releases and performs real
 * Nordic nRF52840 Secure DFU flashing over BLE (Service 0xFE59) or USB-C SLIP (VID 0x1915, PID 0x521F).
 */
class ChameleonFirmwareUpdater(private val context: Context) {

    companion object {
        const val FIRMWARE_REPO = "RfidResearchGroup/ChameleonUltra"
        val DFU_SERVICE_UUID: UUID = UUID.fromString("0000FE59-0000-1000-8000-00805F9B34FB")
        val DFU_CONTROL_UUID: UUID = UUID.fromString("8EC90001-F315-4F60-9FB8-838830DAEA50")
        val DFU_PACKET_UUID: UUID = UUID.fromString("8EC90002-F315-4F60-9FB8-838830DAEA50")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805F9B34FB")

        const val NRF_DFU_VID = 0x1915
        const val NRF_DFU_PID = 0x521F

        private const val OP_CREATE_OBJECT = 0x01
        private const val OP_SET_PRN = 0x02
        private const val OP_CALC_CHECKSUM = 0x03
        private const val OP_EXECUTE = 0x04
        private const val OP_SELECT_OBJECT = 0x06
        private const val OP_GET_SERIAL_MTU = 0x07
        private const val OP_WRITE_OBJECT = 0x08
        private const val OP_RESPONSE = 0x60

        fun slipEncode(data: ByteArray): ByteArray {
            val out = ArrayList<Byte>(data.size + 8)
            for (b in data) {
                when (b.toInt() and 0xFF) {
                    0xC0 -> { out.add(0xDB.toByte()); out.add(0xDC.toByte()) }
                    0xDB -> { out.add(0xDB.toByte()); out.add(0xDD.toByte()) }
                    else -> out.add(b)
                }
            }
            out.add(0xC0.toByte())
            return out.toByteArray()
        }

        fun slipDecode(data: ByteArray): ByteArray {
            val out = ArrayList<Byte>(data.size)
            var esc = false
            for (b in data) {
                val v = b.toInt() and 0xFF
                if (esc) {
                    when (v) {
                        0xDC -> out.add(0xC0.toByte())
                        0xDD -> out.add(0xDB.toByte())
                    }
                    esc = false
                } else {
                    when (v) {
                        0xC0 -> if (out.isNotEmpty()) break
                        0xDB -> esc = true
                        else -> out.add(b)
                    }
                }
            }
            return out.toByteArray()
        }

        fun crc32Update(initial: Long, bytes: ByteArray, offset: Int = 0, len: Int = bytes.size): Long {
            val crc = CRC32()
            // Java CRC32 cannot seed directly, so compute cumulatively on full slice in callers
            crc.update(bytes, offset, len)
            return crc.value and 0xFFFFFFFFL
        }
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .followRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun checkOfficialReleases(isLite: Boolean): Result<Pair<ChameleonFirmwareRelease?, ChameleonFirmwareRelease?>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val assetName = if (isLite) "lite-dfu-app.zip" else "ultra-dfu-app.zip"
                val req = Request.Builder()
                    .url("https://api.github.com/repos/$FIRMWARE_REPO/releases?per_page=8")
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "NFC-Pulse-Android")
                    .build()

                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("GitHub API retornou HTTP ${resp.code}")
                    val raw = resp.body?.string() ?: throw IOException("Resposta vazia do GitHub.")
                    val releases = json.decodeFromString<List<ChameleonGhReleaseDto>>(raw)

                    fun mapRelease(dto: ChameleonGhReleaseDto?): ChameleonFirmwareRelease? {
                        val r = dto ?: return null
                        val asset = r.assets.firstOrNull { it.name.equals(assetName, ignoreCase = true) } ?: return null
                        return ChameleonFirmwareRelease(
                            tagName = r.tagName,
                            title = r.name.ifBlank { r.tagName },
                            isPrerelease = r.prerelease,
                            publishedAt = r.publishedAt.take(10),
                            assetName = asset.name,
                            downloadUrl = asset.browserDownloadUrl,
                            sizeBytes = asset.size,
                            htmlUrl = r.htmlUrl
                        )
                    }

                    val stable = mapRelease(releases.firstOrNull { !it.prerelease && it.assets.any { a -> a.name.equals(assetName, true) } })
                    val dev = mapRelease(releases.firstOrNull { it.prerelease && it.assets.any { a -> a.name.equals(assetName, true) } })
                    stable to dev
                }
            }
        }

    suspend fun downloadAndUnpackDfuZip(downloadUrl: String): Result<Pair<ByteArray, ByteArray>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(downloadUrl)
                    .header("Accept-Encoding", "identity")
                    .header("User-Agent", "NFC-Pulse-Android")
                    .build()
                val zipBytes = http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("Falha ao baixar firmware (HTTP ${resp.code})")
                    resp.body?.bytes() ?: throw IOException("Pacote ZIP de firmware vazio.")
                }

                var initDat: ByteArray? = null
                var appBin: ByteArray? = null
                ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        when (entry.name.substringAfterLast('/')) {
                            "application.dat" -> initDat = zis.readBytes()
                            "application.bin" -> appBin = zis.readBytes()
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                val dat = initDat?.takeIf { it.isNotEmpty() }
                    ?: throw IOException("Arquivo application.dat não encontrado no pacote DFU.")
                val bin = appBin?.takeIf { it.isNotEmpty() }
                    ?: throw IOException("Arquivo application.bin não encontrado no pacote DFU.")
                dat to bin
            }
        }

    /**
     * Performs full Nordic Secure DFU update:
     * 1. Downloads & verifies official ultra-dfu-app.zip / lite-dfu-app.zip
     * 2. Sends ENTER_BOOTLOADER if currently connected
     * 3. Connects to the Chameleon in DFU mode (USB-C 0x1915:0x521F if plugged in, else BLE 0xFE59)
     * 4. Transfers Init Packet (0x01) + Application Firmware (0x02) with CRC32 validation
     */
    suspend fun flashFirmware(
        release: ChameleonFirmwareRelease,
        triggerEnterBootloader: (suspend () -> Unit)?,
        preferUsb: Boolean,
        onProgress: (stage: String, percent: Int) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            onProgress("Baixando ${release.assetName}...", 5)
            val (initDat, appBin) = downloadAndUnpackDfuZip(release.downloadUrl).getOrThrow()

            if (triggerEnterBootloader != null) {
                onProgress("Reiniciando Chameleon em modo DFU...", 12)
                runCatching { triggerEnterBootloader() }
                delay(2400L)
            }

            // Try USB-C DFU first if plugged in (faster & rock-solid), otherwise BLE Secure DFU
            val usbDfuDevice = findUsbDfuDevice()
            if (preferUsb && usbDfuDevice != null) {
                flashOverUsbSlip(usbDfuDevice, initDat, appBin, onProgress)
            } else {
                onProgress("Procurando Chameleon em modo DFU (BLE)...", 16)
                val bleAddr = scanForBleDfuDevice()
                    ?: findUsbDfuDevice()?.let {
                        flashOverUsbSlip(it, initDat, appBin, onProgress)
                        return@runCatching "Firmware ${release.tagName} instalado via USB-C DFU!"
                    }
                    ?: throw IOException("Chameleon em modo DFU não encontrado. Verifique se o LED de bootloader está ativo e tente novamente.")
                flashOverBleDfu(bleAddr, initDat, appBin, onProgress)
            }

            onProgress("Firmware ${release.tagName} concluído! Reiniciando...", 100)
            "Firmware ${release.tagName} instalado com sucesso! Aguarde 3s e reconecte ao Chameleon."
        }
    }

    private fun findUsbDfuDevice(): UsbDevice? {
        val um = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        return um.deviceList.values.firstOrNull {
            it.vendorId == NRF_DFU_VID && it.productId == NRF_DFU_PID && um.hasPermission(it)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun scanForBleDfuDevice(): String? {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return null
        val adapter: BluetoothAdapter = bm.adapter ?: return null
        if (!adapter.isEnabled) return null
        val scanner = adapter.bluetoothLeScanner ?: return null
        val found = CompletableDeferred<String?>()

        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val dev = result.device ?: return
                val name = dev.name ?: result.scanRecord?.deviceName ?: ""
                val hasDfuUuid = result.scanRecord?.serviceUuids?.any { it.uuid == DFU_SERVICE_UUID } == true
                if (hasDfuUuid || name.contains("DFU", ignoreCase = true) || name.contains("Chameleon", ignoreCase = true)) {
                    if (!found.isCompleted) found.complete(dev.address)
                }
            }
        }
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        runCatching { scanner.startScan(null, settings, cb) }
        return try {
            withTimeout(12_000L) { found.await() }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { scanner.stopScan(cb) }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun flashOverBleDfu(
        address: String,
        initDat: ByteArray,
        appBin: ByteArray,
        onProgress: (String, Int) -> Unit
    ) {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val device: BluetoothDevice = bm.adapter.getRemoteDevice(address)
        val ready = CompletableDeferred<Unit>()
        var ctrlChar: BluetoothGattCharacteristic? = null
        var pktChar: BluetoothGattCharacteristic? = null
        var mtuChunk = 20
        var respLatch: CompletableDeferred<ByteArray>? = null
        var writeLatch: CompletableDeferred<Unit>? = null

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    g.requestMtu(247)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    if (!ready.isCompleted) ready.completeExceptionally(IOException("Conexão BLE DFU encerrada."))
                    respLatch?.completeExceptionally(IOException("DFU desconectado durante a gravação."))
                    writeLatch?.completeExceptionally(IOException("DFU desconectado durante a gravação."))
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS && mtu > 23) mtuChunk = (mtu - 3).coerceIn(20, 240)
                g.discoverServices()
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                val svc = g.getService(DFU_SERVICE_UUID)
                ctrlChar = svc?.getCharacteristic(DFU_CONTROL_UUID)
                pktChar = svc?.getCharacteristic(DFU_PACKET_UUID)
                val cc = ctrlChar
                if (cc == null || pktChar == null) {
                    ready.completeExceptionally(IOException("Serviço Nordic DFU (0xFE59) não encontrado no dispositivo."))
                    return
                }
                g.setCharacteristicNotification(cc, true)
                val cccd = cc.getDescriptor(CCCD_UUID)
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
                    ready.complete(Unit)
                }
            }

            override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                if (descriptor.uuid == CCCD_UUID) {
                    if (status == BluetoothGatt.GATT_SUCCESS) ready.complete(Unit)
                    else ready.completeExceptionally(IOException("Falha ao habilitar notificações DFU."))
                }
            }

            override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
                writeLatch?.complete(Unit)
            }

            override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
                if (c.uuid == DFU_CONTROL_UUID) respLatch?.complete(value)
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                if (c.uuid == DFU_CONTROL_UUID) c.value?.let { respLatch?.complete(it) }
            }
        }

        val gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        try {
            onProgress("Conectando ao bootloader DFU (BLE)...", 20)
            withTimeout(12_000L) { ready.await() }

            val ctrl = ctrlChar!!
            val pkt = pktChar!!

            suspend fun writeChar(ch: BluetoothGattCharacteristic, bytes: ByteArray, noResp: Boolean) {
                val latch = CompletableDeferred<Unit>()
                writeLatch = latch
                val type = if (noResp) BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE else BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeCharacteristic(ch, bytes, type) == android.bluetooth.BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    ch.value = bytes
                    @Suppress("DEPRECATION")
                    ch.writeType = type
                    @Suppress("DEPRECATION")
                    gatt.writeCharacteristic(ch)
                }
                if (!ok) throw IOException("Falha ao enviar pacote BLE DFU.")
                withTimeout(5_000L) { latch.await() }
            }

            suspend fun dfuCmd(op: Int, data: ByteArray = ByteArray(0)): ByteArray {
                val latch = CompletableDeferred<ByteArray>()
                respLatch = latch
                writeChar(ctrl, byteArrayOf(op.toByte()) + data, noResp = false)
                val resp = withTimeout(8_000L) { latch.await() }
                if (resp.size < 3 || (resp[0].toInt() and 0xFF) != OP_RESPONSE || (resp[1].toInt() and 0xFF) != op) {
                    throw IOException("Resposta DFU inesperada.")
                }
                val code = resp[2].toInt() and 0xFF
                if (code != 0x01) {
                    val ext = resp.getOrNull(3)?.toInt()?.and(0xFF) ?: 0
                    throw IOException("Erro DFU código 0x%02X (ext=0x%02X)".format(code, ext))
                }
                return resp.copyOfRange(3, resp.size)
            }

            // Disable PRN (0)
            dfuCmd(OP_SET_PRN, byteArrayOf(0x00, 0x00))

            suspend fun transferObject(objType: Int, payload: ByteArray, basePct: Int, spanPct: Int, label: String) {
                val sel = dfuCmd(OP_SELECT_OBJECT, byteArrayOf(objType.toByte()))
                val bb = ByteBuffer.wrap(sel).order(ByteOrder.LITTLE_ENDIAN)
                val maxSize = bb.int.coerceAtLeast(256)

                var offset = 0
                val fullCrc = CRC32()
                while (offset < payload.size) {
                    val chunkLen = (payload.size - offset).coerceAtMost(maxSize)
                    val lenLe = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(chunkLen).array()
                    dfuCmd(OP_CREATE_OBJECT, byteArrayOf(objType.toByte()) + lenLe)

                    var pos = 0
                    while (pos < chunkLen) {
                        val sliceLen = (chunkLen - pos).coerceAtMost(mtuChunk)
                        val slice = payload.copyOfRange(offset + pos, offset + pos + sliceLen)
                        writeChar(pkt, slice, noResp = true)
                        fullCrc.update(slice)
                        pos += sliceLen
                        delay(4L)
                    }
                    offset += chunkLen

                    val chk = dfuCmd(OP_CALC_CHECKSUM)
                    val chkBb = ByteBuffer.wrap(chk).order(ByteOrder.LITTLE_ENDIAN)
                    val devOffset = chkBb.int
                    val devCrc = chkBb.int.toLong() and 0xFFFFFFFFL
                    if (devOffset != offset || devCrc != (fullCrc.value and 0xFFFFFFFFL)) {
                        throw IOException("Falha de validação CRC-32 durante gravação DFU ($devOffset != $offset).")
                    }
                    dfuCmd(OP_EXECUTE)
                    val pct = basePct + ((offset.toFloat() / payload.size.toFloat()) * spanPct).toInt()
                    onProgress("$label (${(offset * 100) / payload.size}%)", pct.coerceIn(basePct, 99))
                }
            }

            onProgress("Enviando assinatura (Init Packet)...", 24)
            transferObject(0x01, initDat, 24, 6, "Init Packet")
            onProgress("Gravando firmware no Chameleon...", 30)
            transferObject(0x02, appBin, 30, 68, "Gravando firmware")
        } finally {
            runCatching { gatt.disconnect() }
            runCatching { gatt.close() }
        }
    }

    private suspend fun flashOverUsbSlip(
        device: UsbDevice,
        initDat: ByteArray,
        appBin: ByteArray,
        onProgress: (String, Int) -> Unit
    ) {
        val um = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val conn = um.openDevice(device) ?: throw IOException("Não foi possível abrir USB DFU.")
        try {
            var iface = device.getInterface(0)
            var epIn: android.hardware.usb.UsbEndpoint? = null
            var epOut: android.hardware.usb.UsbEndpoint? = null
            for (i in 0 until device.interfaceCount) {
                val cand = device.getInterface(i)
                var inE: android.hardware.usb.UsbEndpoint? = null
                var outE: android.hardware.usb.UsbEndpoint? = null
                for (e in 0 until cand.endpointCount) {
                    val ep = cand.getEndpoint(e)
                    if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                        if (ep.direction == UsbConstants.USB_DIR_IN) inE = ep else outE = ep
                    }
                }
                if (inE != null && outE != null) { iface = cand; epIn = inE; epOut = outE; break }
            }
            if (epIn == null || epOut == null) throw IOException("Endpoints USB DFU não encontrados.")

            conn.claimInterface(iface, true)
            val lineCoding = byteArrayOf(0x00, 0xC2.toByte(), 0x01, 0x00, 0x00, 0x00, 0x08)
            conn.controlTransfer(0x21, 0x20, 0, 0, lineCoding, lineCoding.size, 1000)
            conn.controlTransfer(0x21, 0x22, 0x03, 0, null, 0, 1000)

            fun sendSlip(raw: ByteArray) {
                val enc = slipEncode(raw)
                val sent = conn.bulkTransfer(epOut, enc, enc.size, 3000)
                if (sent < 0) throw IOException("Erro de escrita USB DFU.")
            }

            fun recvSlip(): ByteArray {
                val acc = ArrayList<Byte>(64)
                val buf = ByteArray(512)
                val deadline = System.currentTimeMillis() + 6000L
                while (System.currentTimeMillis() < deadline) {
                    val n = conn.bulkTransfer(epIn, buf, buf.size, 400)
                    if (n > 0) {
                        for (i in 0 until n) {
                            acc.add(buf[i])
                            if ((buf[i].toInt() and 0xFF) == 0xC0 && acc.size > 1) {
                                return slipDecode(acc.toByteArray())
                            }
                        }
                    }
                }
                throw IOException("Timeout aguardando resposta USB DFU.")
            }

            fun dfuCmd(op: Int, data: ByteArray = ByteArray(0)): ByteArray {
                sendSlip(byteArrayOf(op.toByte()) + data)
                val resp = recvSlip()
                if (resp.size < 3 || (resp[0].toInt() and 0xFF) != OP_RESPONSE || (resp[1].toInt() and 0xFF) != op) {
                    throw IOException("Resposta USB DFU inválida.")
                }
                if ((resp[2].toInt() and 0xFF) != 0x01) {
                    throw IOException("Erro USB DFU código 0x%02X".format(resp[2].toInt() and 0xFF))
                }
                return resp.copyOfRange(3, resp.size)
            }

            dfuCmd(OP_SET_PRN, byteArrayOf(0x00, 0x00))
            val mtuResp = runCatching { dfuCmd(OP_GET_SERIAL_MTU) }.getOrNull()
            val serialMtu = if (mtuResp != null && mtuResp.size >= 2) {
                ByteBuffer.wrap(mtuResp).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
            } else 256
            val maxWriteChunk = ((serialMtu - 1) / 2 - 2).coerceIn(32, 256)

            fun transferObject(objType: Int, payload: ByteArray, basePct: Int, spanPct: Int, label: String) {
                val sel = dfuCmd(OP_SELECT_OBJECT, byteArrayOf(objType.toByte()))
                val maxSize = ByteBuffer.wrap(sel).order(ByteOrder.LITTLE_ENDIAN).int.coerceAtLeast(256)
                var offset = 0
                val fullCrc = CRC32()
                while (offset < payload.size) {
                    val chunkLen = (payload.size - offset).coerceAtMost(maxSize)
                    val lenLe = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(chunkLen).array()
                    dfuCmd(OP_CREATE_OBJECT, byteArrayOf(objType.toByte()) + lenLe)
                    var pos = 0
                    while (pos < chunkLen) {
                        val sLen = (chunkLen - pos).coerceAtMost(maxWriteChunk)
                        val slice = payload.copyOfRange(offset + pos, offset + pos + sLen)
                        sendSlip(byteArrayOf(OP_WRITE_OBJECT.toByte()) + slice)
                        fullCrc.update(slice)
                        pos += sLen
                    }
                    offset += chunkLen
                    val chk = dfuCmd(OP_CALC_CHECKSUM)
                    val chkBb = ByteBuffer.wrap(chk).order(ByteOrder.LITTLE_ENDIAN)
                    val devOff = chkBb.int
                    val devCrc = chkBb.int.toLong() and 0xFFFFFFFFL
                    if (devOff != offset || devCrc != (fullCrc.value and 0xFFFFFFFFL)) {
                        throw IOException("CRC USB DFU divergente ($devOff != $offset).")
                    }
                    dfuCmd(OP_EXECUTE)
                    val pct = basePct + ((offset.toFloat() / payload.size.toFloat()) * spanPct).toInt()
                    onProgress("$label (${(offset * 100) / payload.size}%)", pct.coerceIn(basePct, 99))
                }
            }

            onProgress("Enviando Init Packet via USB-C...", 22)
            transferObject(0x01, initDat, 22, 8, "Init Packet USB")
            onProgress("Gravando firmware via USB-C...", 30)
            transferObject(0x02, appBin, 30, 68, "Gravando firmware USB")
            conn.releaseInterface(iface)
        } finally {
            conn.close()
        }
    }
}

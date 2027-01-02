package io.github.leandromeda.nfcpulse.data.chameleon

import io.github.leandromeda.nfcpulse.data.nfc.HexUtils
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * High-level suspend client for Chameleon Ultra & Chameleon Lite covering all ChameleonUltraGUI operations.
 */
class ChameleonClient {

    private var transport: ChameleonTransport? = null
    private val sendMutex = Mutex()
    private val pending = ConcurrentHashMap<Int, CompletableDeferred<ChameleonFrame>>()
    private val parser = ChameleonFrameParser { frame ->
        pending.remove(frame.command)?.complete(frame)
    }

    val isConnected: Boolean get() = transport?.isConnected == true
    val transportName: String get() = transport?.transportName ?: "Desconectado"

    suspend fun connect(newTransport: ChameleonTransport, onDisconnected: () -> Unit) {
        disconnect()
        parser.reset()
        pending.clear()
        newTransport.connect(
            onDataReceived = { chunk -> parser.feed(chunk) },
            onDisconnected = {
                pending.values.forEach { it.completeExceptionally(IOException("Dispositivo desconectado")) }
                pending.clear()
                onDisconnected()
            }
        )
        transport = newTransport
    }

    fun disconnect() {
        runCatching { transport?.disconnect() }
        transport = null
        pending.clear()
        parser.reset()
    }

    suspend fun sendCmd(
        cmd: ChameleonCommand,
        data: ByteArray = ByteArray(0),
        timeoutMs: Long = 5_000L,
        skipReceive: Boolean = false
    ): ChameleonFrame = sendRawCmd(cmd.code, data, timeoutMs, skipReceive)

    suspend fun sendRawCmd(
        commandCode: Int,
        data: ByteArray = ByteArray(0),
        timeoutMs: Long = 5_000L,
        skipReceive: Boolean = false
    ): ChameleonFrame = sendMutex.withLock {
        val activeTransport = transport ?: throw IOException("Nenhum Chameleon conectado.")
        val frameBytes = ChameleonCodec.encodeFrame(commandCode, 0, data)
        if (skipReceive) {
            runCatching { activeTransport.write(frameBytes) }
            return ChameleonFrame(commandCode, 0, ByteArray(0))
        }
        val deferred = CompletableDeferred<ChameleonFrame>()
        pending[commandCode] = deferred
        try {
            activeTransport.write(frameBytes)
            withTimeout(timeoutMs) { deferred.await() }
        } finally {
            pending.remove(commandCode)
        }
    }

    // ==================== DEVICE INFO & MODE ====================

    suspend fun fetchDeviceInfo(): ChameleonDeviceInfo {
        val verResp = runCatching { sendCmd(ChameleonCommand.GET_APP_VERSION) }.getOrNull()
        val fwStr = if (verResp != null && verResp.data.size >= 2) {
            "${verResp.data[0].toInt() and 0xFF}.${verResp.data[1].toInt() and 0xFF}"
        } else "2.0"

        val gitResp = runCatching { sendCmd(ChameleonCommand.GET_GIT_VERSION) }.getOrNull()
        val gitStr = gitResp?.data?.let { String(it, StandardCharsets.US_ASCII) } ?: ""

        val typeResp = runCatching { sendCmd(ChameleonCommand.GET_DEVICE_TYPE) }.getOrNull()
        val isLite = typeResp?.data?.getOrNull(0)?.toInt() == 1

        val chipResp = runCatching { sendCmd(ChameleonCommand.GET_DEVICE_CHIP_ID) }.getOrNull()
        val chipId = chipResp?.data?.toHex() ?: ""

        val bleResp = runCatching { sendCmd(ChameleonCommand.GET_DEVICE_BLE_ADDRESS) }.getOrNull()
        val bleAddr = bleResp?.data?.toHex(":") ?: ""

        var batResp = runCatching { sendCmd(ChameleonCommand.GET_BATTERY_CHARGE_EX) }.getOrNull()
            ?.takeIf { it.status == 0 && it.data.size >= 3 }
            ?: runCatching { sendCmd(ChameleonCommand.GET_BATTERY_CHARGE) }.getOrNull()
        var voltage = if (batResp != null && batResp.data.size >= 2) ChameleonCodec.u16BE(batResp.data[0], batResp.data[1]) else 0
        var percent = batResp?.data?.getOrNull(2)?.toInt()?.and(0xFF)?.coerceIn(0, 100) ?: 0
        if (voltage == 0) {
            kotlinx.coroutines.delay(220L)
            batResp = runCatching { sendCmd(ChameleonCommand.GET_BATTERY_CHARGE_EX) }.getOrNull()
                ?.takeIf { it.status == 0 && it.data.size >= 3 }
                ?: runCatching { sendCmd(ChameleonCommand.GET_BATTERY_CHARGE) }.getOrNull()
            voltage = if (batResp != null && batResp.data.size >= 2) ChameleonCodec.u16BE(batResp.data[0], batResp.data[1]) else 0
            percent = batResp?.data?.getOrNull(2)?.toInt()?.and(0xFF)?.coerceIn(0, 100) ?: 0
        }

        val modeResp = runCatching { sendCmd(ChameleonCommand.GET_DEVICE_MODE) }.getOrNull()
        val isReader = modeResp?.data?.getOrNull(0)?.toInt() == 1

        val slotResp = runCatching { sendCmd(ChameleonCommand.GET_ACTIVE_SLOT) }.getOrNull()
        val activeSlot = slotResp?.data?.getOrNull(0)?.toInt()?.coerceIn(0, 7) ?: 0

        return ChameleonDeviceInfo(
            modelName = if (isLite) "Chameleon Lite" else "Chameleon Ultra",
            isLite = isLite,
            transportName = transportName,
            firmwareVersion = fwStr,
            gitVersion = gitStr,
            chipId = chipId,
            bleAddress = bleAddr,
            batteryPercent = percent,
            batteryVoltageMv = voltage,
            isReaderMode = isReader,
            activeSlot = activeSlot
        )
    }

    suspend fun setReaderMode(readerMode: Boolean) {
        sendCmd(ChameleonCommand.CHANGE_DEVICE_MODE, byteArrayOf(if (readerMode) 1 else 0))
    }

    // ==================== 8-SLOT MANAGER ====================

    suspend fun fetchAllSlots(): List<ChameleonSlotState> {
        val typesResp = sendCmd(ChameleonCommand.GET_SLOT_INFO).data
        val enabledResp = sendCmd(ChameleonCommand.GET_ENABLED_SLOTS).data
        val nicksResp = runCatching { sendCmd(ChameleonCommand.GET_ALL_SLOT_NICKS).data }.getOrNull()

        val hfNicks = Array(8) { "" }
        val lfNicks = Array(8) { "" }
        if (nicksResp != null && nicksResp.isNotEmpty()) {
            var pos = 0
            var idx = 0
            while (pos < nicksResp.size && idx < 8) {
                val hLen = nicksResp[pos++].toInt() and 0xFF
                if (hLen > 0 && pos + hLen <= nicksResp.size) {
                    hfNicks[idx] = String(nicksResp, pos, hLen, StandardCharsets.UTF_8)
                    pos += hLen
                }
                if (pos >= nicksResp.size) break
                val lLen = nicksResp[pos++].toInt() and 0xFF
                if (lLen > 0 && pos + lLen <= nicksResp.size) {
                    lfNicks[idx] = String(nicksResp, pos, lLen, StandardCharsets.UTF_8)
                    pos += lLen
                }
                idx++
            }
        }

        return List(8) { slot ->
            val hfCode = if (typesResp.size >= (slot + 1) * 4) ChameleonCodec.u16BE(typesResp[slot * 4], typesResp[slot * 4 + 1]) else 0
            val lfCode = if (typesResp.size >= (slot + 1) * 4) ChameleonCodec.u16BE(typesResp[slot * 4 + 2], typesResp[slot * 4 + 3]) else 0
            val hfOn = enabledResp.getOrNull(slot * 2)?.toInt()?.let { it != 0 } ?: false
            val lfOn = enabledResp.getOrNull(slot * 2 + 1)?.toInt()?.let { it != 0 } ?: false
            ChameleonSlotState(
                index = slot,
                hfEnabled = hfOn,
                lfEnabled = lfOn,
                hfType = ChameleonTagType.fromCode(hfCode),
                lfType = ChameleonTagType.fromCode(lfCode),
                hfNick = hfNicks[slot],
                lfNick = lfNicks[slot]
            )
        }
    }

    suspend fun activateSlot(slot: Int) {
        sendCmd(ChameleonCommand.SET_ACTIVE_SLOT, byteArrayOf(slot.coerceIn(0, 7).toByte()))
    }

    suspend fun setSlotEnabled(slot: Int, frequency: ChameleonFrequency, enabled: Boolean) {
        sendCmd(ChameleonCommand.SET_SLOT_ENABLE, byteArrayOf(slot.toByte(), frequency.value.toByte(), if (enabled) 1 else 0))
    }

    suspend fun configureSlotTagType(slot: Int, type: ChameleonTagType, loadDefaults: Boolean = true) {
        val typeBytes = ChameleonCodec.toU16BE(type.code)
        sendCmd(ChameleonCommand.SET_SLOT_TAG_TYPE, byteArrayOf(slot.toByte(), typeBytes[0], typeBytes[1]))
        if (loadDefaults) {
            sendCmd(ChameleonCommand.SET_SLOT_DATA_DEFAULT, byteArrayOf(slot.toByte(), typeBytes[0], typeBytes[1]))
        }
        if (type.frequency != ChameleonFrequency.UNKNOWN) {
            setSlotEnabled(slot, type.frequency, true)
        }
    }

    suspend fun setSlotNickname(slot: Int, frequency: ChameleonFrequency, name: String) {
        val trimmed = name.toByteArray(StandardCharsets.UTF_8).let {
            if (it.size > 32) it.copyOf(32) else it
        }
        sendCmd(ChameleonCommand.SET_SLOT_TAG_NICK, byteArrayOf(slot.toByte(), frequency.value.toByte()) + trimmed)
        sendCmd(ChameleonCommand.SAVE_SLOT_NICKS)
    }

    suspend fun deleteSlotData(slot: Int, frequency: ChameleonFrequency) {
        sendCmd(ChameleonCommand.DELETE_SLOT_INFO, byteArrayOf(slot.toByte(), frequency.value.toByte()))
    }

    suspend fun loadCardIntoActiveSlot(slot: Int, card: ChameleonSavedCard) {
        activateSlot(slot)
        configureSlotTagType(slot, card.tagType, loadDefaults = true)
        val uidBytes = HexUtils.hexToBytes(card.uidHex)
        if (card.tagType.frequency == ChameleonFrequency.HF) {
            val atqa = runCatching { HexUtils.hexToBytes(card.atqaHex) }.getOrNull()?.takeIf { it.size == 2 } ?: byteArrayOf(0x00, 0x04)
            val sak = runCatching { HexUtils.hexToBytes(card.sakHex) }.getOrNull()?.firstOrNull() ?: 0x08.toByte()
            val ats = runCatching { HexUtils.hexToBytes(card.atsHex) }.getOrNull() ?: ByteArray(0)
            val payload = byteArrayOf(uidBytes.size.toByte()) + uidBytes + atqa.reversedArray() + byteArrayOf(sak, ats.size.toByte()) + ats
            sendCmd(ChameleonCommand.MF1_SET_ANTI_COLLISION, payload)

            // Upload full MIFARE Classic block dump (if present) in contiguous chunks via MF1_LOAD_BLOCK_DATA (4000)
            if (card.mf1BlocksHex.isNotEmpty()) {
                loadMf1BlocksIntoActiveSlot(card.mf1BlocksHex)
                if (card.mf1BlocksHex.containsKey(0)) {
                    runCatching { setMf1Block0AntiColl(true) }
                }
            }
        } else {
            val cmd = when (card.tagType) {
                ChameleonTagType.HID_PROX -> ChameleonCommand.SET_HID_PROX_EMULATOR_ID
                ChameleonTagType.VIKING -> ChameleonCommand.SET_VIKING_EMULATOR_ID
                ChameleonTagType.PAC -> ChameleonCommand.SET_PAC_EMULATOR_ID
                ChameleonTagType.IO_PROX -> ChameleonCommand.SET_IOPROX_EMULATOR_ID
                ChameleonTagType.JABLOTRON -> ChameleonCommand.SET_JABLOTRON_EMULATOR_ID
                ChameleonTagType.IDTECK -> ChameleonCommand.SET_IDTECK_EMULATOR_ID
                else -> ChameleonCommand.SET_EM410X_EMULATOR_ID
            }
            sendCmd(cmd, uidBytes)
        }
        setSlotNickname(slot, card.tagType.frequency, card.name)
    }

    /**
     * Uploads MIFARE Classic 16-byte blocks into the active Chameleon Ultra/Lite emulator slot
     * using official command MF1_LOAD_BLOCK_DATA (4000): [startBlock: u8, block0(16), block1(16), ...].
     * Sends up to 16 contiguous blocks (256 bytes) per frame to stay well within BLE/USB MTU limits.
     */
    suspend fun loadMf1BlocksIntoActiveSlot(blocksHex: Map<Int, String>) {
        val sorted = blocksHex.entries
            .mapNotNull { (idx, hex) ->
                val raw = runCatching { HexUtils.hexToBytes(hex) }.getOrNull()?.takeIf { it.size == 16 }
                if (idx in 0..255 && raw != null) idx to raw else null
            }
            .sortedBy { it.first }
        if (sorted.isEmpty()) return

        var i = 0
        while (i < sorted.size) {
            val startBlock = sorted[i].first
            val chunk = ArrayList<ByteArray>(16)
            chunk.add(sorted[i].second)
            var nextExpected = startBlock + 1
            i++
            while (i < sorted.size && chunk.size < 16 && sorted[i].first == nextExpected) {
                chunk.add(sorted[i].second)
                nextExpected++
                i++
            }
            val payload = ByteArray(1 + chunk.size * 16)
            payload[0] = (startBlock and 0xFF).toByte()
            chunk.forEachIndexed { offset, blk ->
                System.arraycopy(blk, 0, payload, 1 + offset * 16, 16)
            }
            sendCmd(ChameleonCommand.MF1_LOAD_BLOCK_DATA, payload, timeoutMs = 5_000L)
        }
    }

    // ==================== EMULATOR CONFIG & MFKEY32 ====================

    suspend fun getEmulatorConfig(): ChameleonEmulatorConfig {
        val d = sendCmd(ChameleonCommand.MF1_GET_EMULATOR_CONFIG).data
        if (d.size < 5) return ChameleonEmulatorConfig()
        return ChameleonEmulatorConfig(
            detectionEnabled = d[0].toInt() == 1,
            gen1aMode = d[1].toInt() == 1,
            gen2Mode = d[2].toInt() == 1,
            useBlock0AntiColl = d[3].toInt() == 1,
            writeMode = ChameleonWriteMode.fromValue(d[4].toInt() and 0xFF)
        )
    }

    suspend fun setMf1Detection(enabled: Boolean) {
        sendCmd(ChameleonCommand.MF1_SET_DETECTION_ENABLE, byteArrayOf(if (enabled) 1 else 0))
    }

    suspend fun setMf1Gen1a(enabled: Boolean) {
        sendCmd(ChameleonCommand.MF1_SET_GEN1A_MODE, byteArrayOf(if (enabled) 1 else 0))
    }

    suspend fun setMf1Gen2(enabled: Boolean) {
        sendCmd(ChameleonCommand.MF1_SET_GEN2_MODE, byteArrayOf(if (enabled) 1 else 0))
    }

    suspend fun setMf1Block0AntiColl(enabled: Boolean) {
        sendCmd(ChameleonCommand.MF1_SET_FIRST_BLOCK_COLL, byteArrayOf(if (enabled) 1 else 0))
    }

    suspend fun setMf1WriteMode(mode: ChameleonWriteMode) {
        sendCmd(ChameleonCommand.MF1_SET_WRITE_MODE, byteArrayOf(mode.value.toByte()))
    }

    suspend fun fetchMfkey32Nonces(): List<Mfkey32Entry> {
        val cntData = sendCmd(ChameleonCommand.MF1_GET_DETECTION_COUNT).data
        val count = if (cntData.size >= 4) {
            ((cntData[0].toInt() and 0xFF) shl 24) or
                ((cntData[1].toInt() and 0xFF) shl 16) or
                ((cntData[2].toInt() and 0xFF) shl 8) or
                (cntData[3].toInt() and 0xFF)
        } else 0
        if (count <= 0) return emptyList()

        val resp = sendCmd(ChameleonCommand.MF1_GET_DETECTION_RESULT, byteArrayOf(0x00, 0x00, 0x00, 0x00)).data
        val out = mutableListOf<Mfkey32Entry>()
        var i = 0
        while (i + 18 <= resp.size) {
            val block = resp[i].toInt() and 0xFF
            val flags = resp[i + 1].toInt() and 0xFF
            val keyType = if ((flags and 0x01) != 0) "A" else "B"
            out += Mfkey32Entry(
                block = block,
                keyType = keyType,
                uidHex = resp.copyOfRange(i + 2, i + 6).toHex(),
                ntHex = resp.copyOfRange(i + 6, i + 10).toHex(),
                nrHex = resp.copyOfRange(i + 10, i + 14).toHex(),
                arHex = resp.copyOfRange(i + 14, i + 18).toHex()
            )
            i += 18
        }
        return out
    }

    // ==================== HF 13.56 MHz READER & SNIFFER ====================

    suspend fun scanHf14A(): ChameleonScanResult? {
        setReaderMode(true)
        val resp = sendCmd(ChameleonCommand.SCAN_14A_TAG, timeoutMs = 6_000L)
        val d = resp.data
        if (d.isEmpty()) return null
        val uidLen = (d[0].toInt() and 0xFF).coerceAtMost(d.size - 1)
        val uid = d.copyOfRange(1, 1 + uidLen)
        val atqa = if (d.size >= uidLen + 3) d.copyOfRange(1 + uidLen, 3 + uidLen).reversedArray() else ByteArray(0)
        val sak = d.getOrNull(3 + uidLen)?.toInt()?.and(0xFF) ?: 0
        val atsLen = d.getOrNull(4 + uidLen)?.toInt()?.and(0xFF) ?: 0
        val ats = if (atsLen > 0 && d.size >= 5 + uidLen + atsLen) d.copyOfRange(5 + uidLen, 5 + uidLen + atsLen) else ByteArray(0)

        val isMf1 = runCatching { sendCmd(ChameleonCommand.MF1_SUPPORT_DETECT).status == 0 }.getOrDefault(false)
        val prng = if (isMf1) {
            val lvl = runCatching { sendCmd(ChameleonCommand.MF1_NT_LEVEL_DETECT).data.getOrNull(0)?.toInt() }.getOrNull()
            when (lvl) {
                0 -> "Static PRNG"
                1 -> "Weak PRNG (Vulnerável Nested)"
                2 -> "Hard PRNG (Hardnested)"
                else -> "MIFARE Classic"
            }
        } else "ISO 14443-A / NTAG"

        val inferredType = when {
            sak == 0x08 -> ChameleonTagType.MIFARE_1K
            sak == 0x18 -> ChameleonTagType.MIFARE_4K
            sak == 0x09 -> ChameleonTagType.MIFARE_MINI
            sak == 0x00 -> ChameleonTagType.NTAG_215
            sak == 0x20 -> ChameleonTagType.HF_14A_4
            else -> ChameleonTagType.MIFARE_1K
        }

        return ChameleonScanResult(
            frequency = ChameleonFrequency.HF,
            tagType = inferredType,
            uidHex = uid.toHex(":"),
            atqaHex = atqa.toHex(),
            sakHex = "%02X".format(sak),
            atsHex = ats.toHex(),
            prngLevel = prng,
            extraSummary = "ATQA ${atqa.toHex()} • SAK ${"%02X".format(sak)} • $prng"
        )
    }

    suspend fun checkMifareKeysDictionary(
        sector: Int = 0,
        customKeys: List<String> = ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS
    ): Pair<String?, String?> {
        setReaderMode(true)
        val dict = customKeys.ifEmpty { ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS }
        val block = sector * 4
        var keyA: String? = null
        var keyB: String? = null
        for (k in dict) {
            val kb = runCatching { HexUtils.hexToBytes(k) }.getOrNull()?.takeIf { it.size == 6 } ?: continue
            if (keyA == null && runCatching { sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x60, block.toByte()) + kb).status == 0 }.getOrDefault(false)) {
                keyA = k
            }
            if (keyB == null && runCatching { sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x61, block.toByte()) + kb).status == 0 }.getOrDefault(false)) {
                keyB = k
            }
            if (keyA != null && keyB != null) break
        }
        return keyA to keyB
    }

    suspend fun readMifareBlock(block: Int, keyType: Int, keyHex: String): ByteArray {
        setReaderMode(true)
        val key = HexUtils.hexToBytes(keyHex)
        require(key.size == 6) { "Chave MIFARE deve ter 6 bytes (12 dígitos Hex)." }
        val payload = byteArrayOf(keyType.toByte(), block.toByte()) + key
        return sendCmd(ChameleonCommand.MF1_READ_BLOCK, payload, timeoutMs = 5_000L).data
    }

    suspend fun writeMifareBlock(block: Int, keyType: Int, keyHex: String, data16: ByteArray) {
        setReaderMode(true)
        val key = HexUtils.hexToBytes(keyHex)
        require(key.size == 6) { "Chave MIFARE deve ter 6 bytes (12 dígitos Hex)." }
        require(data16.size == 16) { "Um bloco MIFARE tem exatamente 16 bytes." }
        val payload = byteArrayOf(keyType.toByte(), block.toByte()) + key + data16
        sendCmd(ChameleonCommand.MF1_WRITE_BLOCK, payload, timeoutMs = 5_000L)
    }

    /**
     * Dumps all unlocked sectors of a MIFARE Classic (Mini / 1K / 2K / 4K) card using the active
     * key dictionary (prioritizing already-discovered keys for speed) and reconstructs sector
     * trailers with real Key A / Key B bytes for complete emulation and Magic cloning.
     */
    suspend fun dumpMifareClassicFull(
        customKeys: List<String> = ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS,
        onProgress: (sectorDone: Int, totalSectors: Int, unlockedCount: Int) -> Unit = { _, _, _ -> }
    ): MifareClassicDumpReport {
        setReaderMode(true)
        val scan = scanHf14A()
            ?: error("Nenhum cartão HF 13.56 MHz detectado na antena do Chameleon Ultra.")
        val tagType = when (scan.tagType) {
            ChameleonTagType.MIFARE_MINI,
            ChameleonTagType.MIFARE_1K,
            ChameleonTagType.MIFARE_2K,
            ChameleonTagType.MIFARE_4K -> scan.tagType
            else -> ChameleonTagType.MIFARE_1K
        }
        val totalSectors = ChameleonToolsHelper.sectorCountFor(tagType)
        val totalBlocks = ChameleonToolsHelper.totalBlocksFor(tagType)
        val baseDict = (customKeys.ifEmpty { ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS })
            .map { it.uppercase().replace(":", "").replace(" ", "") }
            .filter { it.length == 12 }
            .distinct()

        val blocksHex = linkedMapOf<Int, String>()
        val foundKeysA = linkedMapOf<Int, String>()
        val foundKeysB = linkedMapOf<Int, String>()
        val hotKeys = LinkedHashSet<String>()
        var unlockedSectors = 0

        for (sector in 0 until totalSectors) {
            val range = ChameleonToolsHelper.sectorBlockRange(sector)
            val firstBlock = range.first
            val trailerBlock = range.last

            // Try recently discovered keys first (most cards reuse keys across sectors)
            val orderedKeys = buildList {
                addAll(hotKeys)
                baseDict.forEach { if (it !in hotKeys) add(it) }
            }

            var keyA: String? = null
            var keyB: String? = null
            for (k in orderedKeys) {
                val kb = runCatching { HexUtils.hexToBytes(k) }.getOrNull()?.takeIf { it.size == 6 } ?: continue
                if (keyA == null && runCatching {
                        sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x60, firstBlock.toByte()) + kb, timeoutMs = 2_500L).status == 0
                    }.getOrDefault(false)
                ) {
                    keyA = k
                    hotKeys.add(k)
                }
                if (keyB == null && runCatching {
                        sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x61, firstBlock.toByte()) + kb, timeoutMs = 2_500L).status == 0
                    }.getOrDefault(false)
                ) {
                    keyB = k
                    hotKeys.add(k)
                }
                if (keyA != null && keyB != null) break
            }

            if (keyA != null) foundKeysA[sector] = keyA
            if (keyB != null) foundKeysB[sector] = keyB

            val authType = if (keyA != null) 0x60 else 0x61
            val authKey = keyA ?: keyB
            if (authKey != null) {
                val authKeyBytes = HexUtils.hexToBytes(authKey)
                var sectorReadOk = false
                for (blk in range) {
                    val data = runCatching {
                        sendCmd(
                            ChameleonCommand.MF1_READ_BLOCK,
                            byteArrayOf(authType.toByte(), blk.toByte()) + authKeyBytes,
                            timeoutMs = 3_000L
                        ).data
                    }.getOrNull()
                    if (data != null && data.size == 16) {
                        val finalBlock = if (blk == trailerBlock) {
                            ChameleonToolsHelper.reconstructTrailerBlock(data, keyA, keyB)
                        } else {
                            data
                        }
                        blocksHex[blk] = finalBlock.toHex().uppercase()
                        sectorReadOk = true
                    }
                }
                if (sectorReadOk) unlockedSectors++
            }
            onProgress(sector + 1, totalSectors, unlockedSectors)
        }

        return MifareClassicDumpReport(
            uidHex = scan.uidHex,
            atqaHex = scan.atqaHex,
            sakHex = scan.sakHex,
            atsHex = scan.atsHex,
            tagType = tagType,
            totalSectors = totalSectors,
            unlockedSectors = unlockedSectors,
            totalBlocks = totalBlocks,
            blocksHex = blocksHex,
            foundKeysA = foundKeysA,
            foundKeysB = foundKeysB
        )
    }

    /**
     * Writes a complete MIFARE Classic block dump onto a physical Magic tag (Gen2/CUID or Gen4 0xCF)
     * placed on the Chameleon Ultra HF reader antenna. Writes data blocks before each sector's trailer
     * so authentication keys don't change mid-sector.
     */
    suspend fun writeMifareDumpToMagicTag(
        blocksHex: Map<Int, String>,
        tagType: ChameleonTagType,
        mode: MagicWriteMode,
        targetKeyOrGen4PwdHex: String,
        onProgress: (written: Int, total: Int) -> Unit = { _, _ -> }
    ): Pair<Int, Int> {
        setReaderMode(true)
        val totalSectors = ChameleonToolsHelper.sectorCountFor(tagType)
        val validBlocks = blocksHex.entries
            .mapNotNull { (idx, hex) ->
                val raw = runCatching { HexUtils.hexToBytes(hex) }.getOrNull()?.takeIf { it.size == 16 }
                if (idx in 0..255 && raw != null) idx to raw else null
            }
            .toMap()
        if (validBlocks.isEmpty()) error("Nenhum bloco válido de 16 bytes encontrado para gravar.")

        var written = 0
        var attempted = 0
        val totalToWrite = validBlocks.size

        if (mode == MagicWriteMode.GEN4_MAGIC) {
            val pwd = targetKeyOrGen4PwdHex.trim().ifBlank { "00000000" }
            for (sector in 0 until totalSectors) {
                val range = ChameleonToolsHelper.sectorBlockRange(sector)
                for (blk in range) {
                    val data16 = validBlocks[blk] ?: continue
                    attempted++
                    val cmdBytes = ChameleonToolsHelper.buildGen4WriteBlockCommand(pwd, blk, data16)
                    val ok = runCatching {
                        sendRawHf14A(cmdBytes.toHex())
                    }.isSuccess
                    if (ok) written++
                    onProgress(attempted, totalToWrite)
                }
            }
        } else {
            // Gen2 / CUID direct write: authenticate each sector with target's current key (tries user key + common defaults)
            val candidateKeys = buildList {
                val clean = targetKeyOrGen4PwdHex.uppercase().replace(":", "").replace(" ", "")
                if (clean.length == 12) add(clean)
                listOf("FFFFFFFFFFFF", "A0A1A2A3A4A5", "D3F7D3F7D3F7", "000000000000").forEach {
                    if (it !in this) add(it)
                }
            }
            for (sector in 0 until totalSectors) {
                val range = ChameleonToolsHelper.sectorBlockRange(sector)
                val sectorBlocks = range.filter { validBlocks.containsKey(it) }
                if (sectorBlocks.isEmpty()) continue

                // Find a working key on the destination Magic Gen2/CUID tag for this sector
                var workingKey: String? = null
                var workingKeyType = 0x60
                for (k in candidateKeys) {
                    val kb = runCatching { HexUtils.hexToBytes(k) }.getOrNull()?.takeIf { it.size == 6 } ?: continue
                    if (runCatching {
                            sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x60, range.first.toByte()) + kb, timeoutMs = 2_500L).status == 0
                        }.getOrDefault(false)
                    ) {
                        workingKey = k
                        workingKeyType = 0x60
                        break
                    }
                    if (runCatching {
                            sendCmd(ChameleonCommand.MF1_CHECK_KEY, byteArrayOf(0x61, range.first.toByte()) + kb, timeoutMs = 2_500L).status == 0
                        }.getOrDefault(false)
                    ) {
                        workingKey = k
                        workingKeyType = 0x61
                        break
                    }
                }
                val keyHex = workingKey ?: candidateKeys.first()
                // Write non-trailer blocks first, trailer last so keys don't lock out remaining writes in this sector
                val orderedBlocks = sectorBlocks.filter { it != range.last } + sectorBlocks.filter { it == range.last }
                for (blk in orderedBlocks) {
                    val data16 = validBlocks[blk] ?: continue
                    attempted++
                    val ok = runCatching {
                        writeMifareBlock(blk, workingKeyType, keyHex, data16)
                    }.isSuccess
                    if (ok) written++
                    onProgress(attempted, totalToWrite)
                }
            }
        }
        return written to totalToWrite
    }

    suspend fun runActiveAuthTrace(block: Int, keyType: Int, keyHex: String): AuthTraceReport {
        setReaderMode(true)
        val key = HexUtils.hexToBytes(keyHex)
        require(key.size == 6) { "Chave MIFARE deve ter 6 bytes (12 dígitos Hex)." }
        val keyTypeLabel = if (keyType == 0x60) "Key A (0x60)" else "Key B (0x61)"
        val steps = mutableListOf<AuthTraceStep>()

        // Step 1: Anti-collision / Select 14443-A
        val t1 = android.os.SystemClock.elapsedRealtime()
        val scan = scanHf14A()
        val dt1 = (android.os.SystemClock.elapsedRealtime() - t1).coerceAtLeast(1L)
        if (scan == null) {
            steps += AuthTraceStep(1, "Seleção ISO 14443-A (REQA)", "26 / 93 20", "(sem resposta)", false, dt1, "Nenhum cartão HF detectado na antena.")
            return AuthTraceReport("—", "—", "—", block, keyTypeLabel, keyHex.uppercase(), false, steps)
        }
        steps += AuthTraceStep(
            1,
            "Seleção ISO 14443-A",
            "CMD 2000 (SCAN_14A)",
            "UID=${scan.uidHex} ATQA=${scan.atqaHex} SAK=${scan.sakHex}",
            true,
            dt1,
            scan.extraSummary
        )

        // Step 2: MIFARE Classic Auth with known key
        val t2 = android.os.SystemClock.elapsedRealtime()
        val authPayload = byteArrayOf(keyType.toByte(), block.toByte()) + key
        val authResp = runCatching { sendCmd(ChameleonCommand.MF1_CHECK_KEY, authPayload, timeoutMs = 5_000L) }
        val dt2 = (android.os.SystemClock.elapsedRealtime() - t2).coerceAtLeast(1L)
        val authOk = authResp.isSuccess && authResp.getOrNull()?.status == 0
        steps += AuthTraceStep(
            2,
            "Autenticação Crypto-1 ($keyTypeLabel)",
            "${"%02X %02X".format(keyType, block)} ${key.toHex(" ")}",
            if (authOk) "STATUS=0x00 (AUTH OK)" else "ERR (${authResp.exceptionOrNull()?.message ?: "Chave recusada"})",
            authOk,
            dt2,
            if (authOk) "Autenticação aceita no bloco #$block (Setor ${block / 4})." else "Cartão recusou a chave informada."
        )

        // Step 3: Read authenticated block bytes
        if (authOk) {
            val t3 = android.os.SystemClock.elapsedRealtime()
            val readRes = runCatching { sendCmd(ChameleonCommand.MF1_READ_BLOCK, authPayload, timeoutMs = 5_000L).data }
            val dt3 = (android.os.SystemClock.elapsedRealtime() - t3).coerceAtLeast(1L)
            val blockData = readRes.getOrNull()
            val vb = blockData?.let { ChameleonToolsHelper.decodeMifareValueBlock(block, it) }
            val detail = when {
                blockData == null -> "Falha ao ler bloco após autenticação."
                vb?.isValidValueBlock == true -> "Value Block válido • Valor=${vb.value} (Backup #${vb.backupAddress})"
                block % 4 == 3 -> "Sector Trailer (Chaves & Access Bits)"
                else -> "Bloco de dados padrão (${blockData.size} bytes)"
            }
            steps += AuthTraceStep(
                3,
                "Leitura do Bloco #$block",
                "30 ${"%02X".format(block)}",
                blockData?.toHex(" ") ?: "(erro)",
                blockData != null,
                dt3,
                detail
            )
        }

        return AuthTraceReport(
            uidHex = scan.uidHex,
            atqaHex = scan.atqaHex,
            sakHex = scan.sakHex,
            block = block,
            keyTypeLabel = keyTypeLabel,
            keyHex = keyHex.uppercase(),
            authenticated = authOk,
            steps = steps
        )
    }

    suspend fun setHfField(on: Boolean) {
        setReaderMode(true)
        sendCmd(if (on) ChameleonCommand.HF14A_SET_FIELD_ON else ChameleonCommand.HF14A_SET_FIELD_OFF)
    }

    suspend fun sniffHf(timeoutMs: Int = 4000): ByteArray {
        val clamped = timeoutMs.coerceIn(1000, 15000)
        val resp = sendCmd(ChameleonCommand.HF14A_SNIFF, ChameleonCodec.toU16BE(clamped), timeoutMs = clamped + 5000L)
        return resp.data
    }

    suspend fun sendRawHf14A(hexCommand: String): ByteArray {
        setReaderMode(true)
        val raw = HexUtils.hexToBytes(hexCommand)
        // Options(2 bytes: activate+autoSelect+appendCrc = 0x00, 0x07), timeoutMs(2 bytes), bitLen(2 bytes) + raw
        val payload = byteArrayOf(0x00, 0x07, 0x03, 0xE8.toByte()) + ChameleonCodec.toU16BE(raw.size * 8) + raw
        return sendCmd(ChameleonCommand.HF14A_RAW_COMMAND, payload, timeoutMs = 6000L).data
    }

    // ==================== LF 125 kHz READER, T5577 WRITER & SNIFFER ====================

    suspend fun scanLfTag(type: ChameleonTagType): ChameleonScanResult? {
        setReaderMode(true)
        val cmd = when (type) {
            ChameleonTagType.HID_PROX -> ChameleonCommand.SCAN_HID_PROX_TAG
            ChameleonTagType.VIKING -> ChameleonCommand.SCAN_VIKING_TAG
            ChameleonTagType.PAC -> ChameleonCommand.SCAN_PAC_TAG
            ChameleonTagType.IO_PROX -> ChameleonCommand.SCAN_IOPROX_TAG
            ChameleonTagType.JABLOTRON -> ChameleonCommand.SCAN_JABLOTRON_TAG
            else -> ChameleonCommand.SCAN_EM410X_TAG
        }
        val resp = sendCmd(cmd, timeoutMs = 6_000L)
        if (resp.data.isEmpty()) return null
        return ChameleonScanResult(
            frequency = ChameleonFrequency.LF,
            tagType = type,
            uidHex = resp.data.toHex(":"),
            extraSummary = "${type.label} (${resp.data.size} bytes capturados em 125 kHz)"
        )
    }

    suspend fun writeLfToT5577(type: ChameleonTagType, uidHex: String, newKeyHex: String = "20206666") {
        setReaderMode(true)
        val uid = HexUtils.hexToBytes(uidHex)
        val newKey = runCatching { HexUtils.hexToBytes(newKeyHex) }.getOrNull()?.takeIf { it.size == 4 }
            ?: byteArrayOf(0x20, 0x20, 0x66, 0x66)
        // Common factory / default T5577 passwords to unlock existing tags
        val oldKeys = listOf(
            byteArrayOf(0x20, 0x20, 0x66, 0x66),
            byteArrayOf(0x51, 0x24, 0x36, 0x48),
            byteArrayOf(0x19, 0x92.toByte(), 0x04, 0x27),
            byteArrayOf(0x00, 0x00, 0x00, 0x00)
        )
        val tail = newKey + oldKeys.reduce { acc, b -> acc + b }
        val cmd = when (type) {
            ChameleonTagType.HID_PROX -> ChameleonCommand.WRITE_HID_PROX_TO_T5577
            ChameleonTagType.VIKING -> ChameleonCommand.WRITE_VIKING_TO_T5577
            ChameleonTagType.PAC -> ChameleonCommand.WRITE_PAC_TO_T5577
            ChameleonTagType.IO_PROX -> ChameleonCommand.WRITE_IOPROX_TO_T5577
            ChameleonTagType.JABLOTRON -> ChameleonCommand.WRITE_JABLOTRON_TO_T5577
            ChameleonTagType.IDTECK -> ChameleonCommand.WRITE_IDTECK_TO_T5577
            else -> if (uid.size == 13) ChameleonCommand.WRITE_EM410X_ELECTRA_TO_T5577 else ChameleonCommand.WRITE_EM410X_TO_T5577
        }
        sendCmd(cmd, uid + tail, timeoutMs = 8_000L)
    }

    suspend fun writeT55xxBlock(block: Int, dataHex: String, passwordHex: String = "20206666") {
        setReaderMode(true)
        val data = HexUtils.hexToBytes(dataHex)
        require(data.size == 4) { "Um bloco T55xx tem exatamente 4 bytes (8 dígitos Hex)." }
        val pwd = runCatching { HexUtils.hexToBytes(passwordHex) }.getOrNull()?.takeIf { it.size == 4 }
            ?: byteArrayOf(0x20, 0x20, 0x66, 0x66)
        // [block, data(4), pwd(4)]
        sendCmd(ChameleonCommand.WRITE_T55XX, byteArrayOf(block.toByte()) + data + pwd, timeoutMs = 6_000L)
    }

    suspend fun sniffLf(timeoutMs: Int = 3000): ByteArray {
        val clamped = timeoutMs.coerceIn(1000, 10000)
        val resp = sendCmd(ChameleonCommand.LF_SNIFF, ChameleonCodec.toU16BE(clamped), timeoutMs = clamped + 4000L)
        return resp.data
    }

    // ==================== HARDWARE SETTINGS & MAINTENANCE ====================

    suspend fun fetchHardwareSettings(): ChameleonSettingsState {
        val anim = runCatching { ChameleonAnimationMode.fromValue(sendCmd(ChameleonCommand.GET_ANIMATION_MODE).data[0].toInt() and 0xFF) }.getOrDefault(ChameleonAnimationMode.FULL)
        val aShort = runCatching { ChameleonButtonAction.fromValue(sendCmd(ChameleonCommand.GET_BUTTON_PRESS_CONFIG, byteArrayOf(65)).data[0].toInt() and 0xFF) }.getOrDefault(ChameleonButtonAction.CYCLE_FORWARD)
        val aLong = runCatching { ChameleonButtonAction.fromValue(sendCmd(ChameleonCommand.GET_LONG_BUTTON_PRESS_CONFIG, byteArrayOf(65)).data[0].toInt() and 0xFF) }.getOrDefault(ChameleonButtonAction.CLONE_UID)
        val bShort = runCatching { ChameleonButtonAction.fromValue(sendCmd(ChameleonCommand.GET_BUTTON_PRESS_CONFIG, byteArrayOf(66)).data[0].toInt() and 0xFF) }.getOrDefault(ChameleonButtonAction.CYCLE_BACKWARD)
        val bLong = runCatching { ChameleonButtonAction.fromValue(sendCmd(ChameleonCommand.GET_LONG_BUTTON_PRESS_CONFIG, byteArrayOf(66)).data[0].toInt() and 0xFF) }.getOrDefault(ChameleonButtonAction.CHARGE_STATUS)
        val pair = runCatching { sendCmd(ChameleonCommand.BLE_GET_PAIR_ENABLE).data[0].toInt() == 1 }.getOrDefault(false)
        val pin = runCatching { String(sendCmd(ChameleonCommand.BLE_GET_CONNECT_KEY).data, StandardCharsets.UTF_8) }.getOrDefault("123456")
        val sleep = runCatching { sendCmd(ChameleonCommand.GET_SLEEP_TIMEOUT).data[0].toInt() and 0xFF }.getOrDefault(30)
        val lp = runCatching {
            val d = sendCmd(ChameleonCommand.GET_LONG_PRESS_THRESHOLD).data
            if (d.size >= 2) ChameleonCodec.u16BE(d[0], d[1]) else 1000
        }.getOrDefault(1000)
        return ChameleonSettingsState(anim, aShort, aLong, bShort, bLong, pair, pin, sleep, lp)
    }

    suspend fun setAnimationMode(mode: ChameleonAnimationMode) {
        sendCmd(ChameleonCommand.SET_ANIMATION_MODE, byteArrayOf(mode.value.toByte()))
        sendCmd(ChameleonCommand.SAVE_SETTINGS)
    }

    suspend fun setButtonConfig(button: ChameleonButtonType, longPress: Boolean, action: ChameleonButtonAction) {
        val cmd = if (longPress) ChameleonCommand.SET_LONG_BUTTON_PRESS_CONFIG else ChameleonCommand.SET_BUTTON_PRESS_CONFIG
        sendCmd(cmd, byteArrayOf(button.value.toByte(), action.value.toByte()))
        sendCmd(ChameleonCommand.SAVE_SETTINGS)
    }

    suspend fun setBlePairing(enabled: Boolean) {
        sendCmd(ChameleonCommand.BLE_SET_PAIR_ENABLE, byteArrayOf(if (enabled) 1 else 0))
        sendCmd(ChameleonCommand.SAVE_SETTINGS)
    }

    suspend fun setBlePin(pin6: String) {
        require(pin6.length == 6 && pin6.all { it.isDigit() }) { "O PIN BLE deve ter exatamente 6 dígitos numéricos." }
        sendCmd(ChameleonCommand.BLE_SET_CONNECT_KEY, pin6.toByteArray(StandardCharsets.UTF_8))
        sendCmd(ChameleonCommand.SAVE_SETTINGS)
    }

    suspend fun clearBleBonds() {
        sendCmd(ChameleonCommand.BLE_CLEAR_BONDED_DEVICES, skipReceive = true)
    }

    suspend fun setSleepTimeout(seconds: Int) {
        sendCmd(ChameleonCommand.SET_SLEEP_TIMEOUT, byteArrayOf(seconds.coerceIn(5, 255).toByte()))
        sendCmd(ChameleonCommand.SAVE_SETTINGS)
    }

    suspend fun enterBootloader() {
        sendCmd(ChameleonCommand.ENTER_BOOTLOADER, skipReceive = true)
    }

    suspend fun resetSettings() {
        sendCmd(ChameleonCommand.RESET_SETTINGS)
    }

    suspend fun factoryReset() {
        sendCmd(ChameleonCommand.FACTORY_RESET, skipReceive = true)
    }
}

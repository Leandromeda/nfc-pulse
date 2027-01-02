package io.github.leandromeda.nfcpulse.data.chameleon

import android.content.Context
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class MifareValueBlockInfo(
    val blockNumber: Int,
    val rawHex: String,
    val isValidValueBlock: Boolean,
    val value: Int?,
    val backupAddress: Int?
)

data class LfSignalAnalysis(
    val samples: List<Int>, // 0..255
    val minSample: Int,
    val maxSample: Int,
    val peakToPeak: Int,
    val transitions: Int,
    val estimatedModulation: String,
    val rawHexPreview: String
)

data class AuthTraceStep(
    val stepNumber: Int,
    val title: String,
    val txHex: String,
    val rxHex: String,
    val success: Boolean,
    val latencyMs: Long,
    val detail: String
)

data class AuthTraceReport(
    val uidHex: String,
    val atqaHex: String,
    val sakHex: String,
    val block: Int,
    val keyTypeLabel: String,
    val keyHex: String,
    val authenticated: Boolean,
    val steps: List<AuthTraceStep>
)

data class KeyDictionaryInfo(
    val id: String,
    val name: String,
    val keys: List<String>,
    val isBuiltIn: Boolean = false
)

enum class Gen4CardProfile(val labelPt: String, val tagTypeByte: Byte, val uidLenByte: Byte) {
    MF1_1K_4B("MIFARE 1K (4B)", 0x00, 0x04),
    MF1_1K_7B("MIFARE 1K (7B)", 0x00, 0x07),
    MF1_4K_4B("MIFARE 4K (4B)", 0x01, 0x04),
    ULTRALIGHT("Ultralight (7B)", 0x02, 0x07)
}

enum class Gen4ShadowMode(val labelPt: String, val modeByte: Byte) {
    PRE_WRITE("Normal", 0x00),
    SHADOW("Shadow", 0x01),
    SPLIT("Split", 0x02),
    HIGH_SPEED("Alta Veloc.", 0x03)
}

data class Gen4ConfigSummary(
    val rawHex: String,
    val profileLabel: String,
    val shadowModeLabel: String,
    val uidLengthBytes: Int,
    val rawLengthBytes: Int
)

object ChameleonToolsHelper {

    val BUILT_IN_DEFAULT_KEYS: List<String> = listOf(
        "FFFFFFFFFFFF",
        "A0A1A2A3A4A5",
        "D3F7D3F7D3F7",
        "000000000000",
        "B0B1B2B3B4B5",
        "4D3A99C351DD",
        "1A982C7E459A",
        "AABBCCDDEEFF",
        "714C5C886E97",
        "587EE5F9350F",
        "A0478CC39091",
        "533CB6C723F6",
        "8FD0A4F256E9"
    )

    val OFFICIAL_DICTIONARY_SOURCES: List<Pair<String, String>> = listOf(
        "Proxmark3 Default Keys" to "https://raw.githubusercontent.com/RfidResearchGroup/proxmark3/master/client/dictionaries/mfc_default_keys.dic",
        "ChameleonUltraGUI Keys" to "https://raw.githubusercontent.com/GameTec-live/ChameleonUltraGUI/main/chameleonultragui/assets/dictionaries/mfc_default_keys.dic"
    )

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // ==================== 1. MIFARE CLASSIC VALUE BLOCKS ====================

    /**
     * Encodes an Int32 value + 1-byte backup address into the official NXP MF1S50 16-byte Value Block format:
     * [val(4 LE)] [~val(4 LE)] [val(4 LE)] [addr] [~addr] [addr] [~addr]
     */
    fun encodeMifareValueBlock(value: Int, backupAddress: Int): ByteArray {
        val invVal = value.inv()
        val addr = (backupAddress and 0xFF).toByte()
        val invAddr = (backupAddress.inv() and 0xFF).toByte()
        val buf = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        buf.putInt(value)
        buf.putInt(invVal)
        buf.putInt(value)
        buf.put(addr)
        buf.put(invAddr)
        buf.put(addr)
        buf.put(invAddr)
        return buf.array()
    }

    fun decodeMifareValueBlock(blockNumber: Int, block16: ByteArray): MifareValueBlockInfo {
        if (block16.size != 16) {
            return MifareValueBlockInfo(
                blockNumber = blockNumber,
                rawHex = block16.toHex(" "),
                isValidValueBlock = false,
                value = null,
                backupAddress = null
            )
        }
        val buf = ByteBuffer.wrap(block16).order(ByteOrder.LITTLE_ENDIAN)
        val v1 = buf.int
        val vInv = buf.int
        val v2 = buf.int
        val a1 = block16[12].toInt() and 0xFF
        val aInv1 = block16[13].toInt() and 0xFF
        val a2 = block16[14].toInt() and 0xFF
        val aInv2 = block16[15].toInt() and 0xFF

        val valueValid = (v1 == v2) && (v1 == vInv.inv())
        val addrValid = (a1 == a2) && (aInv1 == aInv2) && ((a1 xor aInv1) == 0xFF)
        val valid = valueValid && addrValid

        return MifareValueBlockInfo(
            blockNumber = blockNumber,
            rawHex = block16.toHex(" "),
            isValidValueBlock = valid,
            value = if (valid) v1 else null,
            backupAddress = if (valid) a1 else null
        )
    }

    fun isSafeDataBlock(blockNumber: Int): Boolean {
        if (blockNumber <= 0) return false
        return if (blockNumber < 128) {
            // MIFARE 1K/2K/4K lower 32 sectors: 4 blocks per sector, trailer is block % 4 == 3
            blockNumber % 4 != 3
        } else {
            // MIFARE 4K upper 8 sectors: 16 blocks per sector, trailer is (block - 128) % 16 == 15
            (blockNumber - 128) % 16 != 15
        }
    }

    fun sectorCountFor(tagType: ChameleonTagType): Int = when (tagType) {
        ChameleonTagType.MIFARE_MINI -> 5
        ChameleonTagType.MIFARE_2K -> 32
        ChameleonTagType.MIFARE_4K -> 40
        else -> 16 // MIFARE_1K default
    }

    fun totalBlocksFor(tagType: ChameleonTagType): Int = when (tagType) {
        ChameleonTagType.MIFARE_MINI -> 20
        ChameleonTagType.MIFARE_2K -> 128
        ChameleonTagType.MIFARE_4K -> 256
        else -> 64 // MIFARE_1K default
    }

    fun sectorBlockRange(sector: Int): IntRange = if (sector < 32) {
        (sector * 4)..(sector * 4 + 3)
    } else {
        val base = 128 + (sector - 32) * 16
        base..(base + 15)
    }

    /**
     * Reconstructs a 16-byte MIFARE Classic sector trailer block by splicing the discovered
     * Key A (bytes 0..5) and Key B (bytes 10..15) back into the raw read bytes, because real
     * MIFARE cards always return 00..00 for Key A (and often Key B) on read.
     */
    fun reconstructTrailerBlock(
        rawTrailer16: ByteArray,
        keyAHex: String?,
        keyBHex: String?
    ): ByteArray {
        val out = if (rawTrailer16.size == 16) rawTrailer16.copyOf() else ByteArray(16) {
            if (it in 6..9) byteArrayOf(0xFF.toByte(), 0x07, 0x80.toByte(), 0x69)[it - 6] else 0xFF.toByte()
        }
        keyAHex?.let { k ->
            runCatching { HexUtils.hexToBytes(k) }.getOrNull()?.takeIf { it.size == 6 }?.let { kb ->
                System.arraycopy(kb, 0, out, 0, 6)
            }
        }
        val keyBBytes = keyBHex?.let { k ->
            runCatching { HexUtils.hexToBytes(k) }.getOrNull()?.takeIf { it.size == 6 }
        }
        if (keyBBytes != null) {
            System.arraycopy(keyBBytes, 0, out, 10, 6)
        }
        return out
    }

    /**
     * Builds a Gen4 Ultimate Magic direct block write command: CF <4B_PWD> CD <block> <16B_DATA>.
     */
    fun buildGen4WriteBlockCommand(passwordHex: String, block: Int, blockData16: ByteArray): ByteArray {
        require(blockData16.size == 16) { "Um bloco MIFARE deve ter exatamente 16 bytes." }
        val pwd = parse4BytePassword(passwordHex)
        return byteArrayOf(0xCF.toByte()) + pwd + byteArrayOf(0xCD.toByte(), (block and 0xFF).toByte()) + blockData16
    }

    // ==================== 2. KEY DICTIONARY PARSER & STORAGE ====================

    fun parseKeyDictionaryText(rawText: String): List<String> {
        val seen = LinkedHashSet<String>()
        rawText.lineSequence().forEach { line ->
            val cleaned = line.substringBefore('#').substringBefore("//").trim().uppercase()
                .replace(" ", "").replace(":", "").replace("-", "")
            if (cleaned.length == 12 && cleaned.all { it in '0'..'9' || it in 'A'..'F' }) {
                seen.add(cleaned)
            }
        }
        return seen.toList()
    }

    fun loadSavedDictionaries(context: Context): List<KeyDictionaryInfo> {
        val builtIn = KeyDictionaryInfo(
            id = "builtin_default",
            name = "Padrão de Fábrica (Embutido)",
            keys = BUILT_IN_DEFAULT_KEYS,
            isBuiltIn = true
        )
        val dir = File(context.filesDir, "chameleon_dictionaries")
        val custom = if (dir.exists()) {
            dir.listFiles { f -> f.isFile && f.name.endsWith(".dic") }
                .orEmpty()
                .sortedBy { it.name.lowercase() }
                .mapNotNull { file ->
                    val keys = runCatching { parseKeyDictionaryText(file.readText()) }.getOrDefault(emptyList())
                    if (keys.isEmpty()) null
                    else KeyDictionaryInfo(
                        id = file.name,
                        name = file.nameWithoutExtension.replace('_', ' '),
                        keys = keys,
                        isBuiltIn = false
                    )
                }
        } else emptyList()
        return listOf(builtIn) + custom
    }

    fun saveCustomDictionary(context: Context, name: String, rawText: String): Result<KeyDictionaryInfo> {
        val keys = parseKeyDictionaryText(rawText)
        if (keys.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nenhuma chave MIFARE válida (12 dígitos Hex) encontrada."))
        }
        return runCatching {
            val dir = File(context.filesDir, "chameleon_dictionaries").apply { mkdirs() }
            val safeName = name.trim().replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "dicionario_custom" }
            val file = File(dir, "$safeName.dic")
            file.writeText(keys.joinToString("\n"))
            KeyDictionaryInfo(id = file.name, name = safeName, keys = keys, isBuiltIn = false)
        }
    }

    fun deleteCustomDictionary(context: Context, id: String) {
        val dir = File(context.filesDir, "chameleon_dictionaries")
        File(dir, id).takeIf { it.exists() }?.delete()
    }

    suspend fun downloadDictionary(context: Context, title: String, url: String): Result<KeyDictionaryInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).header("User-Agent", "NFCitto-Android").build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Servidor retornou HTTP ${resp.code}.")
                    val body = resp.body?.string().orEmpty()
                    saveCustomDictionary(context, title, body).getOrThrow()
                }
            }
        }

    // ==================== 3. LF 125 kHz SIGNAL ANALYSIS ====================

    fun analyzeLfSignal(rawBytes: ByteArray): LfSignalAnalysis {
        if (rawBytes.isEmpty()) {
            return LfSignalAnalysis(
                samples = emptyList(),
                minSample = 0,
                maxSample = 0,
                peakToPeak = 0,
                transitions = 0,
                estimatedModulation = "Sem sinal capturado",
                rawHexPreview = ""
            )
        }
        val samples = rawBytes.map { it.toInt() and 0xFF }
        val minVal = samples.min()
        val maxVal = samples.max()
        val p2p = maxVal - minVal
        val mid = (minVal + maxVal) / 2

        var transitions = 0
        for (i in 1 until samples.size) {
            val prevAbove = samples[i - 1] >= mid
            val currAbove = samples[i] >= mid
            if (prevAbove != currAbove && abs(samples[i] - samples[i - 1]) >= 8) {
                transitions++
            }
        }
        val density = transitions.toFloat() / samples.size.coerceAtLeast(1).toFloat()
        val modulation = when {
            p2p < 18 -> "Ruído baixo / Sem portadora LF"
            density < 0.08f -> "Portadora contínua / Baixa taxa"
            density in 0.08f..0.38f -> "ASK / Manchester provável (EM410X)"
            else -> "FSK / PSK provável (HID / Indala)"
        }

        return LfSignalAnalysis(
            samples = samples,
            minSample = minVal,
            maxSample = maxVal,
            peakToPeak = p2p,
            transitions = transitions,
            estimatedModulation = modulation,
            rawHexPreview = rawBytes.take(24).toByteArray().toHex(" ")
        )
    }

    // ==================== 4. GEN4 GTU MAGIC CARD COMMANDS ====================

    /**
     * Builds the Gen4 GTU "Get Configuration" raw 14A command: CF <4B pwd> C6
     */
    fun buildGen4GetConfigCommand(passwordHex: String): ByteArray {
        val pwd = parse4BytePassword(passwordHex)
        return byteArrayOf(0xCF.toByte()) + pwd + byteArrayOf(0xC6.toByte())
    }

    /**
     * Builds the Gen4 GTU "Set Configuration" raw 14A command: CF <4B pwd> F0 <cfg...>
     */
    fun buildGen4SetConfigCommand(
        passwordHex: String,
        profile: Gen4CardProfile,
        shadowMode: Gen4ShadowMode
    ): ByteArray {
        val pwd = parse4BytePassword(passwordHex)
        val sak: Byte = when (profile) {
            Gen4CardProfile.MF1_1K_4B, Gen4CardProfile.MF1_1K_7B -> 0x08
            Gen4CardProfile.MF1_4K_4B -> 0x18
            Gen4CardProfile.ULTRALIGHT -> 0x00
        }
        val atqa0: Byte = if (profile.uidLenByte == 0x07.toByte()) 0x44 else 0x04
        val atqa1: Byte = 0x00
        // Compact Gen4 config payload matching GTU layout header
        val cfg = byteArrayOf(
            profile.tagTypeByte,
            0x00,
            profile.uidLenByte,
            shadowMode.modeByte,
            atqa0,
            atqa1,
            sak
        )
        return byteArrayOf(0xCF.toByte()) + pwd + byteArrayOf(0xF0.toByte()) + cfg
    }

    fun parseGen4ConfigResponse(resp: ByteArray): Gen4ConfigSummary {
        val typeByte = resp.getOrNull(0)
        val uidLen = resp.getOrNull(2)?.toInt()?.and(0xFF) ?: 4
        val shadowByte = resp.getOrNull(3)
        val profile = Gen4CardProfile.entries.firstOrNull {
            it.tagTypeByte == typeByte && it.uidLenByte == uidLen.toByte()
        } ?: Gen4CardProfile.entries.firstOrNull { it.tagTypeByte == typeByte }
        val shadow = Gen4ShadowMode.entries.firstOrNull { it.modeByte == shadowByte }

        return Gen4ConfigSummary(
            rawHex = resp.toHex(" "),
            profileLabel = profile?.labelPt ?: "Personalizado (0x%02X)".format((typeByte?.toInt() ?: 0) and 0xFF),
            shadowModeLabel = shadow?.labelPt ?: "Modo 0x%02X".format((shadowByte?.toInt() ?: 0) and 0xFF),
            uidLengthBytes = uidLen.coerceIn(4, 10),
            rawLengthBytes = resp.size
        )
    }

    private fun parse4BytePassword(passwordHex: String): ByteArray {
        val bytes = runCatching { HexUtils.hexToBytes(passwordHex) }.getOrNull()
        require(bytes != null && bytes.size == 4) {
            "A senha Gen4 deve ter exatamente 4 bytes (8 dígitos Hex, ex: 00000000)."
        }
        return bytes
    }
}

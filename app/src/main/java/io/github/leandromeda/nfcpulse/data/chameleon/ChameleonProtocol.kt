package io.github.leandromeda.nfcpulse.data.chameleon

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Exact wire-compatible Chameleon Ultra / Chameleon Lite binary frame protocol
 * (matching GameTec-live/ChameleonUltraGUI & RfidResearchGroup/ChameleonUltra firmware).
 */
enum class ChameleonCommand(val code: Int) {
    // Device & System
    GET_APP_VERSION(1000),
    CHANGE_DEVICE_MODE(1001),
    GET_DEVICE_MODE(1002),
    GET_GIT_VERSION(1017),
    GET_BATTERY_CHARGE(1025),
    GET_BATTERY_CHARGE_EX(1043),
    ENTER_BOOTLOADER(1010),
    GET_DEVICE_CHIP_ID(1011),
    GET_DEVICE_BLE_ADDRESS(1012),
    SAVE_SETTINGS(1013),
    RESET_SETTINGS(1014),
    SET_ANIMATION_MODE(1015),
    GET_ANIMATION_MODE(1016),
    FACTORY_RESET(1020),
    GET_DEVICE_TYPE(1033),
    GET_DEVICE_SETTINGS(1034),
    GET_DEVICE_CAPABILITIES(1035),
    GET_SLEEP_TIMEOUT(1039),
    SET_SLEEP_TIMEOUT(1040),
    GET_LONG_PRESS_THRESHOLD(1041),
    SET_LONG_PRESS_THRESHOLD(1042),

    // Slots (0..7)
    SET_ACTIVE_SLOT(1003),
    SET_SLOT_TAG_TYPE(1004),
    SET_SLOT_DATA_DEFAULT(1005),
    SET_SLOT_ENABLE(1006),
    SET_SLOT_TAG_NICK(1007),
    GET_SLOT_TAG_NICK(1008),
    SAVE_SLOT_NICKS(1009),
    GET_ACTIVE_SLOT(1018),
    GET_SLOT_INFO(1019),
    DELETE_SLOT_TAG_NICK(1021),
    GET_ENABLED_SLOTS(1023),
    DELETE_SLOT_INFO(1024),
    GET_ALL_SLOT_NICKS(1038),

    // Buttons & BLE
    GET_BUTTON_PRESS_CONFIG(1026),
    SET_BUTTON_PRESS_CONFIG(1027),
    GET_LONG_BUTTON_PRESS_CONFIG(1028),
    SET_LONG_BUTTON_PRESS_CONFIG(1029),
    BLE_SET_CONNECT_KEY(1030),
    BLE_GET_CONNECT_KEY(1031),
    BLE_CLEAR_BONDED_DEVICES(1032),
    BLE_GET_PAIR_ENABLE(1036),
    BLE_SET_PAIR_ENABLE(1037),

    // HF 13.56 MHz Reader & Attacks
    SCAN_14A_TAG(2000),
    MF1_SUPPORT_DETECT(2001),
    MF1_NT_LEVEL_DETECT(2002),
    MF1_CHECK_KEY(2007),
    MF1_READ_BLOCK(2008),
    MF1_WRITE_BLOCK(2009),
    HF14A_RAW_COMMAND(2010),
    MF1_CHECK_KEYS_ON_BLOCK(2015),
    HF14A_SNIFF(2020),
    HF14A_SET_FIELD_ON(2100),
    HF14A_SET_FIELD_OFF(2101),

    // LF 125 kHz Reader, Writer (T5577) & Sniffer
    SCAN_EM410X_TAG(3000),
    WRITE_EM410X_TO_T5577(3001),
    WRITE_EM410X_ELECTRA_TO_T5577(3006),
    SCAN_HID_PROX_TAG(3002),
    WRITE_HID_PROX_TO_T5577(3003),
    SCAN_VIKING_TAG(3004),
    WRITE_VIKING_TO_T5577(3005),
    SCAN_IOPROX_TAG(3010),
    WRITE_IOPROX_TO_T5577(3011),
    SCAN_PAC_TAG(3014),
    WRITE_PAC_TO_T5577(3015),
    WRITE_T55XX(3016),
    WRITE_IDTECK_TO_T5577(3018),
    SCAN_JABLOTRON_TAG(3019),
    WRITE_JABLOTRON_TO_T5577(3020),
    LF_SNIFF(3031),

    // HF Emulator & MFKey32 Detection
    MF1_LOAD_BLOCK_DATA(4000),
    MF1_SET_ANTI_COLLISION(4001),
    MF1_SET_DETECTION_ENABLE(4004),
    MF1_GET_DETECTION_COUNT(4005),
    MF1_GET_DETECTION_RESULT(4006),
    MF1_GET_DETECTION_STATUS(4007),
    MF1_GET_BLOCK_DATA(4008),
    MF1_GET_EMULATOR_CONFIG(4009),
    MF1_SET_GEN1A_MODE(4011),
    MF1_SET_GEN2_MODE(4013),
    MF1_SET_FIRST_BLOCK_COLL(4015),
    MF1_SET_WRITE_MODE(4017),
    MF1_GET_ANTI_COLL_DATA(4018),

    // LF Emulator IDs
    SET_EM410X_EMULATOR_ID(5000),
    GET_EM410X_EMULATOR_ID(5001),
    SET_HID_PROX_EMULATOR_ID(5002),
    GET_HID_PROX_EMULATOR_ID(5003),
    SET_VIKING_EMULATOR_ID(5004),
    GET_VIKING_EMULATOR_ID(5005),
    SET_PAC_EMULATOR_ID(5006),
    GET_PAC_EMULATOR_ID(5007),
    SET_IOPROX_EMULATOR_ID(5008),
    GET_IOPROX_EMULATOR_ID(5009),
    SET_JABLOTRON_EMULATOR_ID(5010),
    GET_JABLOTRON_EMULATOR_ID(5011),
    SET_IDTECK_EMULATOR_ID(5012),
    GET_IDTECK_EMULATOR_ID(5013);
}

enum class ChameleonFrequency(val value: Int, val labelPt: String) {
    UNKNOWN(0, "Desconhecida"),
    LF(1, "LF 125 kHz"),
    HF(2, "HF 13.56 MHz")
}

@Serializable
enum class ChameleonTagType(val code: Int, val label: String, val frequency: ChameleonFrequency) {
    UNKNOWN(0, "Vazio / Desativado", ChameleonFrequency.UNKNOWN),
    // LF 125 kHz
    EM410X(100, "EM410X (125 kHz)", ChameleonFrequency.LF),
    EM410X_16(101, "EM410X/16", ChameleonFrequency.LF),
    EM410X_32(102, "EM410X/32", ChameleonFrequency.LF),
    EM410X_64(103, "EM410X/64", ChameleonFrequency.LF),
    EM410X_ELECTRA(104, "EM410X Electra", ChameleonFrequency.LF),
    PAC(150, "PAC / Stanley", ChameleonFrequency.LF),
    VIKING(170, "Viking", ChameleonFrequency.LF),
    JABLOTRON(180, "Jablotron", ChameleonFrequency.LF),
    HID_PROX(200, "HID Prox", ChameleonFrequency.LF),
    IO_PROX(201, "ioProx", ChameleonFrequency.LF),
    IDTECK(310, "IDTECK", ChameleonFrequency.LF),
    // HF 13.56 MHz
    MIFARE_MINI(1000, "MIFARE Mini", ChameleonFrequency.HF),
    MIFARE_1K(1001, "MIFARE Classic 1K", ChameleonFrequency.HF),
    MIFARE_2K(1002, "MIFARE Classic 2K", ChameleonFrequency.HF),
    MIFARE_4K(1003, "MIFARE Classic 4K", ChameleonFrequency.HF),
    NTAG_213(1100, "NTAG213", ChameleonFrequency.HF),
    NTAG_215(1101, "NTAG215", ChameleonFrequency.HF),
    NTAG_216(1102, "NTAG216", ChameleonFrequency.HF),
    ULTRALIGHT(1103, "MIFARE Ultralight", ChameleonFrequency.HF),
    ULTRALIGHT_C(1104, "MIFARE Ultralight C", ChameleonFrequency.HF),
    ULTRALIGHT_11(1105, "Ultralight EV1 (11)", ChameleonFrequency.HF),
    ULTRALIGHT_21(1106, "Ultralight EV1 (21)", ChameleonFrequency.HF),
    NTAG_210(1107, "NTAG210", ChameleonFrequency.HF),
    NTAG_212(1108, "NTAG212", ChameleonFrequency.HF),
    HF_14A_4(3000, "ISO 14443-4 (T=CL)", ChameleonFrequency.HF);

    companion object {
        fun fromCode(code: Int): ChameleonTagType = entries.firstOrNull { it.code == code } ?: UNKNOWN
        val hfTypes: List<ChameleonTagType> get() = entries.filter { it.frequency == ChameleonFrequency.HF }
        val lfTypes: List<ChameleonTagType> get() = entries.filter { it.frequency == ChameleonFrequency.LF }
    }
}

enum class ChameleonAnimationMode(val value: Int, val labelPt: String) {
    FULL(0, "Completa"),
    MINIMAL(1, "Mínima"),
    NONE(2, "Desligada"),
    SYMMETRIC(3, "Simétrica");

    companion object {
        fun fromValue(v: Int): ChameleonAnimationMode = entries.firstOrNull { it.value == v } ?: FULL
    }
}

enum class ChameleonButtonType(val value: Int, val labelPt: String) {
    A(65, "Botão A"),
    B(66, "Botão B")
}

enum class ChameleonButtonAction(val value: Int, val labelPt: String) {
    DISABLE(0, "Desativado"),
    CYCLE_FORWARD(1, "Próximo Slot (+)"),
    CYCLE_BACKWARD(2, "Slot Anterior (-)"),
    CLONE_UID(3, "Clonar UID Rápido"),
    CHARGE_STATUS(4, "Exibir Bateria"),
    NFC_FIELD_GENERATOR(5, "Gerador Campo NFC");

    companion object {
        fun fromValue(v: Int): ChameleonButtonAction = entries.firstOrNull { it.value == v } ?: DISABLE
    }
}

enum class ChameleonWriteMode(val value: Int, val labelPt: String, val descPt: String) {
    NORMAL(0, "Normal", "Aceita gravações normalmente na memória"),
    DENIED(1, "Bloqueado", "Recusa qualquer tentativa de gravação"),
    DECEIVE(2, "Enganar (Deceive)", "Responde OK mas ignora alterações"),
    SHADOW(3, "Sombra (Shadow)", "Salva apenas na RAM temporária");

    companion object {
        fun fromValue(v: Int): ChameleonWriteMode = entries.firstOrNull { it.value == v } ?: NORMAL
    }
}

data class ChameleonFrame(
    val command: Int,
    val status: Int,
    val data: ByteArray
)

data class ChameleonSlotState(
    val index: Int, // 0..7
    val hfEnabled: Boolean = false,
    val lfEnabled: Boolean = false,
    val hfType: ChameleonTagType = ChameleonTagType.UNKNOWN,
    val lfType: ChameleonTagType = ChameleonTagType.UNKNOWN,
    val hfNick: String = "",
    val lfNick: String = ""
)

data class ChameleonEmulatorConfig(
    val detectionEnabled: Boolean = false,
    val gen1aMode: Boolean = false,
    val gen2Mode: Boolean = false,
    val useBlock0AntiColl: Boolean = false,
    val writeMode: ChameleonWriteMode = ChameleonWriteMode.NORMAL
)

data class ChameleonDeviceInfo(
    val modelName: String = "Chameleon Ultra",
    val isLite: Boolean = false,
    val transportName: String = "BLE",
    val firmwareVersion: String = "2.0",
    val gitVersion: String = "",
    val chipId: String = "",
    val bleAddress: String = "",
    val batteryPercent: Int = 100,
    val batteryVoltageMv: Int = 4120,
    val isReaderMode: Boolean = false,
    val activeSlot: Int = 0
)

data class ChameleonSettingsState(
    val animationMode: ChameleonAnimationMode = ChameleonAnimationMode.FULL,
    val buttonAShort: ChameleonButtonAction = ChameleonButtonAction.CYCLE_FORWARD,
    val buttonALong: ChameleonButtonAction = ChameleonButtonAction.CLONE_UID,
    val buttonBShort: ChameleonButtonAction = ChameleonButtonAction.CYCLE_BACKWARD,
    val buttonBLong: ChameleonButtonAction = ChameleonButtonAction.CHARGE_STATUS,
    val blePairingEnabled: Boolean = false,
    val blePin: String = "123456",
    val sleepTimeoutSec: Int = 30,
    val longPressMs: Int = 1000
)

@Serializable
data class ChameleonSavedCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val tagType: ChameleonTagType,
    val uidHex: String,
    val atqaHex: String = "",
    val sakHex: String = "",
    val atsHex: String = "",
    val extraNotes: String = "",
    val colorHex: Long = 0xFF00D4C4L,
    val createdAt: Long = System.currentTimeMillis(),
    val mf1BlocksHex: Map<Int, String> = emptyMap()
)

enum class MagicWriteMode(val labelPt: String, val descPt: String) {
    GEN2_CUID("Magic Gen2 / CUID", "Gravação direta em tags Gen2/CUID (bloco 0 + todos os setores usando chave atual)"),
    GEN4_MAGIC("Magic Gen4 (0xCF)", "Gravação direta via backdoor Gen4 (sem autenticação Crypto-1, usando senha 4B)")
}

data class MifareClassicDumpReport(
    val uidHex: String,
    val atqaHex: String,
    val sakHex: String,
    val atsHex: String,
    val tagType: ChameleonTagType,
    val totalSectors: Int,
    val unlockedSectors: Int,
    val totalBlocks: Int,
    val blocksHex: Map<Int, String>,
    val foundKeysA: Map<Int, String>,
    val foundKeysB: Map<Int, String>
)

data class ChameleonScanResult(
    val frequency: ChameleonFrequency,
    val tagType: ChameleonTagType,
    val uidHex: String,
    val atqaHex: String = "",
    val sakHex: String = "",
    val atsHex: String = "",
    val prngLevel: String = "",
    val extraSummary: String = ""
)

data class Mfkey32Entry(
    val block: Int,
    val keyType: String, // "A" or "B"
    val uidHex: String,
    val ntHex: String,
    val nrHex: String,
    val arHex: String
)

data class DiscoveredChameleonDevice(
    val id: String,
    val name: String,
    val address: String,
    val rssi: Int,
    val isUsb: Boolean = false,
    val isSimulator: Boolean = false
)

/**
 * Binary frame encoder and stateful streaming parser for Chameleon Ultra / Lite.
 */
object ChameleonCodec {
    const val SOF: Byte = 0x11
    const val MAX_DATA_LEN = 4096

    fun lrc(bytes: ByteArray, start: Int = 0, endExclusive: Int = bytes.size): Byte {
        var sum = 0
        for (i in start until endExclusive) {
            sum = (sum + (bytes[i].toInt() and 0xFF)) and 0xFF
        }
        return ((0x100 - sum) and 0xFF).toByte()
    }

    fun encodeFrame(command: Int, status: Int = 0, data: ByteArray = ByteArray(0)): ByteArray {
        require(data.size <= MAX_DATA_LEN) { "Payload excede $MAX_DATA_LEN bytes" }
        val total = 10 + data.size
        val out = ByteArray(total)
        out[0] = SOF
        out[1] = lrc(out, 0, 1) // 0xEF
        out[2] = ((command shr 8) and 0xFF).toByte()
        out[3] = (command and 0xFF).toByte()
        out[4] = ((status shr 8) and 0xFF).toByte()
        out[5] = (status and 0xFF).toByte()
        out[6] = ((data.size shr 8) and 0xFF).toByte()
        out[7] = (data.size and 0xFF).toByte()
        out[8] = lrc(out, 2, 8)
        if (data.isNotEmpty()) {
            System.arraycopy(data, 0, out, 9, data.size)
        }
        out[total - 1] = lrc(out, 0, total - 1)
        return out
    }

    fun u16BE(hi: Byte, lo: Byte): Int =
        ((hi.toInt() and 0xFF) shl 8) or (lo.toInt() and 0xFF)

    fun toU16BE(value: Int): ByteArray =
        byteArrayOf(((value shr 8) and 0xFF).toByte(), (value and 0xFF).toByte())
}

class ChameleonFrameParser(private val onFrame: (ChameleonFrame) -> Unit) {
    private val buf = ArrayList<Byte>(64)
    private var expectedDataLen = 0
    private var cmd = 0
    private var status = 0

    @Synchronized
    fun feed(chunk: ByteArray) {
        for (b in chunk) {
            val pos = buf.size
            if (pos == 0 && b != ChameleonCodec.SOF) {
                continue // Sync to SOF 0x11
            }
            buf.add(b)
            when (buf.size) {
                2 -> {
                    val arr = byteArrayOf(buf[0])
                    if (buf[1] != ChameleonCodec.lrc(arr)) {
                        buf.clear()
                    }
                }
                9 -> {
                    val arr = buf.toByteArray()
                    if (arr[8] != ChameleonCodec.lrc(arr, 0, 8)) {
                        buf.clear()
                    } else {
                        cmd = ChameleonCodec.u16BE(arr[2], arr[3])
                        status = ChameleonCodec.u16BE(arr[4], arr[5])
                        expectedDataLen = ChameleonCodec.u16BE(arr[6], arr[7])
                        if (expectedDataLen > ChameleonCodec.MAX_DATA_LEN) {
                            buf.clear()
                        }
                    }
                }
                else -> {
                    if (buf.size >= 10 && buf.size == 10 + expectedDataLen) {
                        val arr = buf.toByteArray()
                        val expectedFinalLrc = ChameleonCodec.lrc(arr, 0, arr.size - 1)
                        val payload = if (expectedDataLen > 0) arr.copyOfRange(9, 9 + expectedDataLen) else ByteArray(0)
                        val frameCmd = cmd
                        val frameStatus = status
                        buf.clear()
                        if (arr[arr.size - 1] == expectedFinalLrc) {
                            onFrame(ChameleonFrame(frameCmd, frameStatus, payload))
                        }
                    }
                }
            }
        }
    }

    @Synchronized
    fun reset() {
        buf.clear()
    }
}

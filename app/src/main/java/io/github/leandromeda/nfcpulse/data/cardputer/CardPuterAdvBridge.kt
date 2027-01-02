package io.github.leandromeda.nfcpulse.data.cardputer

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Integration bridge for M5Stack CardPuter Adv (ESP32-S3) equipped with:
 * - Cap CC1101 & NFC (M5-U219, ST25R3916)
 * - Unit NFC (M5-U216, ST25R3916)
 * - Unit RFID2 (WS1850S) or PN532
 *
 * Supports:
 * 1. USB-C OTG Serial (Espressif ESP32-S3 VID 0x303A / CH340 / CP210x) -> Bruce CLI & NFCitto JSON Bridge
 * 2. Local Wi-Fi / HTTP (Bruce WebUI or NFCitto Companion Sketch)
 * 3. Flipper Zero / Bruce `.nfc` file import & export (bidirectional with NFCitto & Chameleon Ultra!)
 */
object CardPuterAdvBridge {

    // Espressif ESP32-S3 native USB-Serial/JTAG, CH340, CP210x
    private val SUPPORTED_VIDS = setOf(0x303A, 0x1A86, 0x10C4)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun findConnectedUsbCardPuter(context: Context): UsbDevice? {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        return usbManager.deviceList.values.firstOrNull { dev ->
            dev.vendorId in SUPPORTED_VIDS ||
                dev.productName?.contains("Cardputer", true) == true ||
                dev.productName?.contains("ESP32", true) == true
        }
    }

    suspend fun sendUsbSerialCommand(context: Context, commandLine: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
                ?: throw IOException("USB Host indisponível neste celular.")
            val device = findConnectedUsbCardPuter(context)
                ?: throw IOException("Nenhum CardPuter Adv (ESP32-S3) encontrado via USB-C OTG.")

            if (!usbManager.hasPermission(device)) {
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val pi = PendingIntent.getBroadcast(context, 102, Intent("io.github.leandromeda.nfcpulse.CARDPUTER_USB"), flags)
                usbManager.requestPermission(device, pi)
                throw IOException("Permissão USB solicitada. Aceite o diálogo do Android e toque novamente.")
            }

            val conn = usbManager.openDevice(device) ?: throw IOException("Falha ao abrir dispositivo USB CardPuter.")
            try {
                var dataIface = device.getInterface(0)
                var epIn: android.hardware.usb.UsbEndpoint? = null
                var epOut: android.hardware.usb.UsbEndpoint? = null
                for (i in 0 until device.interfaceCount) {
                    val iface = device.getInterface(i)
                    var inCandidate: android.hardware.usb.UsbEndpoint? = null
                    var outCandidate: android.hardware.usb.UsbEndpoint? = null
                    for (e in 0 until iface.endpointCount) {
                        val ep = iface.getEndpoint(e)
                        if (ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                            if (ep.direction == UsbConstants.USB_DIR_IN) inCandidate = ep else outCandidate = ep
                        }
                    }
                    if (inCandidate != null && outCandidate != null) {
                        dataIface = iface
                        epIn = inCandidate
                        epOut = outCandidate
                        break
                    }
                }
                if (epIn == null || epOut == null) throw IOException("Endpoints seriais CDC do ESP32-S3 não encontrados.")

                conn.claimInterface(dataIface, true)
                val lineCoding = byteArrayOf(0x00, 0xC2.toByte(), 0x01, 0x00, 0x00, 0x00, 0x08) // 115200 8N1
                conn.controlTransfer(0x21, 0x20, 0, 0, lineCoding, lineCoding.size, 1000)
                conn.controlTransfer(0x21, 0x22, 0x03, 0, null, 0, 1000)

                val tx = (commandLine.trim() + "\r\n").toByteArray(StandardCharsets.UTF_8)
                conn.bulkTransfer(epOut, tx, tx.size, 2000)

                val sb = StringBuilder()
                val buf = ByteArray(1024)
                val deadline = System.currentTimeMillis() + 1800L
                while (System.currentTimeMillis() < deadline) {
                    val read = conn.bulkTransfer(epIn, buf, buf.size, 300)
                    if (read > 0) {
                        sb.append(String(buf, 0, read, StandardCharsets.UTF_8))
                    } else if (sb.isNotEmpty()) {
                        break
                    }
                }
                conn.releaseInterface(dataIface)
                sb.toString().trim().ifBlank { "Comando enviado ao CardPuter Adv (sem retorno textual imediato)." }
            } finally {
                conn.close()
            }
        }
    }

    suspend fun sendHttpBridgeCommand(baseUrl: String, endpoint: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = baseUrl.trim().trimEnd('/').let { if (it.startsWith("http")) it else "http://$it" }
            val cleanEp = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
            val req = Request.Builder().url("$cleanBase$cleanEp").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("CardPuter HTTP ${resp.code}: ${body.take(120)}")
                body.ifBlank { "OK (HTTP ${resp.code})" }
            }
        }
    }

    /**
     * Parses a Flipper Zero / Bruce Firmware / CardPuter `.nfc` dump text into a ChameleonSavedCard
     * so it can be imported directly into NFCitto & Chameleon Ultra slots!
     */
    fun parseBruceFlipperNfcFile(content: String, fallbackName: String = "CardPuter Tag"): Result<ChameleonSavedCard> = runCatching {
        val map = mutableMapOf<String, String>()
        val blocks = linkedMapOf<Int, String>()
        content.lines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx > 0 && !line.trimStart().startsWith("#")) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.startsWith("Block ", ignoreCase = true)) {
                    val blkIdx = key.substring(6).trim().toIntOrNull()
                    val cleanHex = value.replace(Regex("[^0-9A-Fa-f]"), "").uppercase()
                    if (blkIdx != null && blkIdx in 0..255 && cleanHex.length == 32 && !value.contains("?")) {
                        blocks[blkIdx] = cleanHex
                    }
                } else {
                    map[key] = value
                }
            }
        }
        val uidRaw = map["UID"] ?: throw IllegalArgumentException("Campo 'UID:' não encontrado no arquivo .nfc.")
        val uidColon = uidRaw.replace(Regex("[^0-9A-Fa-f]"), "")
            .chunked(2).joinToString(":").uppercase()
        val atqa = (map["ATQA"] ?: "00 04").replace(" ", "").uppercase()
        val sak = (map["SAK"] ?: "08").replace(" ", "").uppercase()
        val deviceType = map["Device type"] ?: map["Mifare Classic type"] ?: ""
        val mfType = map["Mifare Classic type"] ?: ""

        val tagType = when {
            deviceType.contains("4K", true) || mfType.contains("4K", true) -> ChameleonTagType.MIFARE_4K
            deviceType.contains("Mini", true) || mfType.contains("Mini", true) -> ChameleonTagType.MIFARE_MINI
            deviceType.contains("NTAG213", true) -> ChameleonTagType.NTAG_213
            deviceType.contains("NTAG215", true) -> ChameleonTagType.NTAG_215
            deviceType.contains("NTAG216", true) -> ChameleonTagType.NTAG_216
            deviceType.contains("Ultralight", true) -> ChameleonTagType.ULTRALIGHT
            sak == "00" -> ChameleonTagType.NTAG_215
            sak == "18" -> ChameleonTagType.MIFARE_4K
            else -> ChameleonTagType.MIFARE_1K
        }
        val blockNote = if (blocks.isNotEmpty()) " • ${blocks.size} blocos MIFARE" else ""
        ChameleonSavedCard(
            name = fallbackName,
            tagType = tagType,
            uidHex = uidColon,
            atqaHex = atqa,
            sakHex = sak,
            extraNotes = "Importado (.nfc) • ${deviceType.ifBlank { tagType.label }}$blockNote",
            mf1BlocksHex = blocks
        )
    }

    /**
     * Generates a standard Flipper Zero / Bruce Firmware `.nfc` file ready for CardPuter Adv's microSD `/BruceRFID/`.
     */
    fun exportToBruceFlipperNfc(card: ChameleonSavedCard): String {
        val uidSpaced = card.uidHex.replace(":", " ").uppercase()
        val atqaSpaced = card.atqaHex.replace(":", "").chunked(2).joinToString(" ").ifBlank { "00 04" }
        val sakHex = card.sakHex.ifBlank { if (card.tagType.label.contains("NTAG")) "00" else "08" }
        val devType = when (card.tagType) {
            ChameleonTagType.MIFARE_1K, ChameleonTagType.MIFARE_2K, ChameleonTagType.MIFARE_4K, ChameleonTagType.MIFARE_MINI -> "Mifare Classic"
            ChameleonTagType.NTAG_213 -> "NTAG213"
            ChameleonTagType.NTAG_215 -> "NTAG215"
            ChameleonTagType.NTAG_216 -> "NTAG216"
            else -> "ISO14443-3A"
        }
        return buildString {
            appendLine("Filetype: Flipper NFC device")
            appendLine("Version: 4")
            appendLine("# Exportado pelo NFCitto para CardPuter Adv / Flipper (.nfc)")
            appendLine("Device type: $devType")
            appendLine("UID: $uidSpaced")
            appendLine("ATQA: $atqaSpaced")
            appendLine("SAK: $sakHex")
            if (devType == "Mifare Classic") {
                val sizeLabel = when (card.tagType) {
                    ChameleonTagType.MIFARE_4K -> "4K"
                    ChameleonTagType.MIFARE_MINI -> "MINI"
                    else -> "1K"
                }
                appendLine("Mifare Classic type: $sizeLabel")
                appendLine("Data format version: 2")
                if (card.mf1BlocksHex.isNotEmpty()) {
                    val totalBlocks = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.totalBlocksFor(card.tagType)
                    for (b in 0 until totalBlocks) {
                        val hex32 = card.mf1BlocksHex[b]
                        val formatted = if (hex32 != null && hex32.length == 32) {
                            hex32.chunked(2).joinToString(" ").uppercase()
                        } else {
                            "?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ?? ??"
                        }
                        appendLine("Block $b: $formatted")
                    }
                }
            }
        }
    }

    /**
     * Extracts a ChameleonSavedCard from CardPuter Adv USB-C serial or Wi-Fi HTTP responses
     * (supports both JSON `{"uid":"DE:AD:BE:EF","type":"ISO14443-A"}` and Bruce CLI `UID: DE AD BE EF`).
     */
    fun extractCardFromBridgeOutput(raw: String): ChameleonSavedCard? {
        if (raw.isBlank()) return null

        // Try standard Flipper/Bruce `.nfc` format first
        parseBruceFlipperNfcFile(raw, "CardPuter Scan").getOrNull()?.let { return it }

        // Try JSON `"uid": "..."` or key-value `UID: ...` / `uid=...`
        val jsonUid = Regex("\"uid\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1)
        val kvUid = Regex("\\bUID\\s*[:=]\\s*([0-9A-Fa-f:\\s-]{8,30})", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1)
        val rawUid = (jsonUid ?: kvUid)?.trim() ?: return null

        val cleanHex = rawUid.replace(Regex("[^0-9A-Fa-f]"), "").uppercase()
        if (cleanHex.length < 8 || cleanHex.length % 2 != 0) return null
        val uidColon = cleanHex.chunked(2).joinToString(":")

        val jsonType = Regex("\"type\"\\s*:\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(raw)?.groupValues?.getOrNull(1).orEmpty()
        val combined = "$jsonType $raw"
        val tagType = when {
            combined.contains("EM410", true) || combined.contains("125", true) -> ChameleonTagType.EM410X
            combined.contains("HID", true) -> ChameleonTagType.HID_PROX
            combined.contains("VIKING", true) -> ChameleonTagType.VIKING
            combined.contains("NTAG213", true) -> ChameleonTagType.NTAG_213
            combined.contains("NTAG215", true) -> ChameleonTagType.NTAG_215
            combined.contains("NTAG216", true) -> ChameleonTagType.NTAG_216
            combined.contains("ULTRALIGHT", true) -> ChameleonTagType.ULTRALIGHT
            combined.contains("4K", true) -> ChameleonTagType.MIFARE_4K
            else -> ChameleonTagType.MIFARE_1K
        }

        return ChameleonSavedCard(
            name = "CardPuter (${uidColon.take(11)})",
            tagType = tagType,
            uidHex = uidColon,
            extraNotes = "Capturado via CardPuter Adv Bridge (${jsonType.ifBlank { tagType.label }})"
        )
    }
}

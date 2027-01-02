package io.github.leandromeda.nfcpulse.data.qr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import io.github.leandromeda.nfcpulse.domain.model.ParsedNdefRecord
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object QrCodeHelper {

    fun buildPayloadFromDraft(draft: RecordDraft): String = when (draft.kind) {
        RecordKind.WIFI -> {
            val auth = when (draft.extraFields["auth"]?.uppercase()) {
                "OPEN", "NONE" -> "nopass"
                "WEP" -> "WEP"
                else -> "WPA"
            }
            val ssid = escapeWifiQr(draft.primaryValue)
            val pass = escapeWifiQr(draft.secondaryValue)
            if (auth == "nopass") "WIFI:T:nopass;S:$ssid;;" else "WIFI:T:$auth;S:$ssid;P:$pass;;"
        }
        RecordKind.CONTACT -> buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${draft.primaryValue.trim()}")
            if (draft.secondaryValue.isNotBlank()) appendLine("TEL:${draft.secondaryValue.trim()}")
            if (draft.tertiaryValue.isNotBlank()) appendLine("EMAIL:${draft.tertiaryValue.trim()}")
            if (draft.quaternaryValue.isNotBlank()) appendLine("ORG:${draft.quaternaryValue.trim()}")
            append("END:VCARD")
        }
        RecordKind.URL -> {
            val scheme = draft.extraFields["scheme"] ?: "https://"
            val v = draft.primaryValue.trim()
            if (v.contains("://")) v else "$scheme$v"
        }
        RecordKind.PHONE -> "tel:${draft.primaryValue.trim()}"
        RecordKind.SMS -> "SMSTO:${draft.primaryValue.trim()}:${draft.secondaryValue.trim()}"
        RecordKind.EMAIL -> {
            val to = draft.primaryValue.trim()
            val sub = draft.secondaryValue.trim()
            val body = draft.tertiaryValue.trim()
            if (sub.isBlank() && body.isBlank()) "mailto:$to"
            else "mailto:$to?subject=${urlEnc(sub)}&body=${urlEnc(body)}"
        }
        RecordKind.LOCATION -> "https://www.google.com/maps/search/?api=1&query=${draft.primaryValue.trim()},${draft.secondaryValue.trim()}"
        RecordKind.CUSTOM_LOCATION -> "https://www.google.com/maps/@?api=1&map_action=map&center=${draft.primaryValue.trim()},${draft.secondaryValue.trim()}&zoom=${draft.extraFields["zoom"] ?: "16"}"
        RecordKind.ADDRESS -> "https://www.google.com/maps/search/?api=1&query=${urlEnc(draft.primaryValue.trim())}"
        RecordKind.DESTINATION -> {
            val dest = urlEnc(draft.primaryValue.trim())
            if (draft.extraFields["navApp"] == "Waze") "https://waze.com/ul?q=$dest&navigate=yes"
            else "https://www.google.com/maps/dir/?api=1&destination=$dest"
        }
        RecordKind.SOCIAL -> {
            val net = draft.extraFields["network"] ?: "GitHub"
            val handle = draft.primaryValue.trim().removePrefix("@")
            if (handle.contains("://")) handle else when (net) {
                "GitHub" -> "https://github.com/$handle"
                "Instagram" -> "https://instagram.com/$handle"
                "LinkedIn" -> "https://linkedin.com/in/$handle"
                "WhatsApp" -> "https://wa.me/${handle.filter(Char::isDigit)}"
                "Telegram" -> "https://t.me/$handle"
                "X / Twitter" -> "https://x.com/$handle"
                "YouTube" -> "https://youtube.com/@$handle"
                "TikTok" -> "https://tiktok.com/@$handle"
                "Facebook" -> "https://facebook.com/$handle"
                "Discord" -> "https://discord.gg/$handle"
                else -> "https://$handle"
            }
        }
        RecordKind.LINK_IN_BIO -> {
            val platform = draft.extraFields["platform"] ?: "Linktree"
            val handle = draft.primaryValue.trim().removePrefix("@")
            if (handle.contains("://")) handle else when (platform) {
                "Linktree" -> "https://linktr.ee/$handle"
                "Unit.link" -> "https://unit.link/$handle"
                "Beacons" -> "https://beacons.ai/$handle"
                "Bento" -> "https://bento.me/$handle"
                else -> "https://$handle"
            }
        }
        RecordKind.CRYPTO_PIX -> draft.primaryValue.trim()
        else -> draft.primaryValue.ifBlank { draft.summary() }
    }

    fun buildPayloadFromDrafts(drafts: List<RecordDraft>): String {
        if (drafts.isEmpty()) return ""
        if (drafts.size == 1) return buildPayloadFromDraft(drafts.first())
        return drafts.joinToString("\n") { buildPayloadFromDraft(it) }
    }

    fun buildPayloadFromRecord(record: ParsedNdefRecord): String = when (record.kind) {
        RecordKind.WIFI -> {
            val ssid = escapeWifiQr(record.details["SSID"].orEmpty())
            val pass = escapeWifiQr(record.details["Senha"].orEmpty())
            if (pass.isBlank()) "WIFI:T:nopass;S:$ssid;;" else "WIFI:T:WPA;S:$ssid;P:$pass;;"
        }
        else -> record.content.ifBlank { record.title }
    }

    fun buildPayloadFromScannedTag(tag: ScannedTagInfo): String {
        if (tag.records.isEmpty()) {
            return "NFC Tag • ${tag.chipModel} • UID ${tag.uidColonHex}"
        }
        if (tag.records.size == 1) {
            return buildPayloadFromRecord(tag.records.first())
        }
        return tag.records.joinToString("\n") { buildPayloadFromRecord(it) }
    }

    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        }.getOrNull()
    }

    fun shareQrBitmap(context: Context, bitmap: Bitmap, title: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "qr_shares").apply { mkdirs() }
            val file = File(dir, "nfcitto_qr_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, title))
            true
        }.getOrDefault(false)
    }

    private fun escapeWifiQr(value: String): String =
        value.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")

    private fun urlEnc(value: String): String = URLEncoder.encode(value, "UTF-8")
}

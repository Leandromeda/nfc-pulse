package io.github.leandromeda.nfcpulse.data.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.domain.model.ParsedNdefRecord
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets

object NdefCodec {

    const val MIME_WIFI_WSC = "application/vnd.wfa.wsc"
    const val MIME_BLUETOOTH_OOB = "application/vnd.bluetooth.ep.oob"
    const val MIME_VCARD = "text/vcard"
    const val MIME_VCARD_ALT = "text/x-vcard"
    const val MIME_AUTOMATION = "application/vnd.nfcpulse.auto"
    const val MIME_ENCRYPTED_NOTE = "application/vnd.nfcpulse.vault"
    const val MIME_FILAMENT_3D = "application/vnd.openprinttag+json"
    const val MIME_FILAMENT_3D_ALT = "application/x-filament-3d"

    private val URI_PREFIXES = arrayOf(
        "",
        "http://www.",
        "https://www.",
        "http://",
        "https://",
        "tel:",
        "mailto:",
        "ftp://anonymous:anonymous@",
        "ftp://ftp.",
        "ftps://",
        "sftp://",
        "smb://",
        "nfs://",
        "ftp://",
        "dav://",
        "news:",
        "telnet://",
        "imap:",
        "rtsp://",
        "urn:",
        "pop:",
        "sip:",
        "sips:",
        "tftp:",
        "btspp://",
        "btl2cap://",
        "btgoep://",
        "tcpobex://",
        "irdaobex://",
        "file://",
        "urn:epc:id:",
        "urn:epc:tag:",
        "urn:epc:pat:",
        "urn:epc:raw:",
        "urn:epc:",
        "urn:nfc:"
    )

    fun parseMessage(message: NdefMessage?): List<ParsedNdefRecord> {
        if (message == null) return emptyList()
        return message.records.mapIndexed { idx, record -> parseRecord(idx, record) }
    }

    fun parseRecord(index: Int, record: NdefRecord): ParsedNdefRecord {
        val tnfName = when (record.tnf) {
            NdefRecord.TNF_EMPTY -> "TNF_EMPTY"
            NdefRecord.TNF_WELL_KNOWN -> "TNF_WELL_KNOWN"
            NdefRecord.TNF_MIME_MEDIA -> "TNF_MIME_MEDIA"
            NdefRecord.TNF_ABSOLUTE_URI -> "TNF_ABSOLUTE_URI"
            NdefRecord.TNF_EXTERNAL_TYPE -> "TNF_EXTERNAL_TYPE"
            NdefRecord.TNF_UNKNOWN -> "TNF_UNKNOWN"
            NdefRecord.TNF_UNCHANGED -> "TNF_UNCHANGED"
            else -> "TNF_${record.tnf}"
        }
        val typeStr = String(record.type, StandardCharsets.US_ASCII)
        val idStr = String(record.id, StandardCharsets.UTF_8)
        val payload = record.payload ?: ByteArray(0)
        val hex = payload.toHex(" ")

        return when (record.tnf) {
            NdefRecord.TNF_WELL_KNOWN -> when {
                record.type.contentEquals(NdefRecord.RTD_TEXT) -> parseText(index, tnfName, typeStr, idStr, payload, hex)
                record.type.contentEquals(NdefRecord.RTD_URI) -> parseUri(index, tnfName, typeStr, idStr, payload, hex)
                record.type.contentEquals(NdefRecord.RTD_SMART_POSTER) -> parseSmartPoster(index, tnfName, typeStr, idStr, payload, hex)
                else -> ParsedNdefRecord(
                    index = index,
                    kind = RecordKind.UNKNOWN,
                    tnfName = tnfName,
                    typeString = typeStr,
                    idString = idStr,
                    title = "Well-Known ($typeStr)",
                    content = String(payload, StandardCharsets.UTF_8),
                    payloadSize = payload.size,
                    payloadHex = hex
                )
            }

            NdefRecord.TNF_MIME_MEDIA -> when (typeStr.lowercase()) {
                MIME_WIFI_WSC -> parseWifiWsc(index, tnfName, typeStr, idStr, payload, hex)
                MIME_BLUETOOTH_OOB -> parseBluetoothOob(index, tnfName, typeStr, idStr, payload, hex)
                MIME_VCARD, MIME_VCARD_ALT -> parseVCard(index, tnfName, typeStr, idStr, payload, hex)
                MIME_FILAMENT_3D, MIME_FILAMENT_3D_ALT -> parseFilament3d(index, tnfName, typeStr, idStr, payload, hex)
                MIME_ENCRYPTED_NOTE -> {
                    val raw = String(payload, StandardCharsets.UTF_8)
                    val label = idStr.ifBlank { "Nota Criptografada (AES-256)" }
                    ParsedNdefRecord(
                        index = index,
                        kind = RecordKind.ENCRYPTED_NOTE,
                        tnfName = tnfName,
                        typeString = typeStr,
                        idString = idStr,
                        title = "🔒 $label",
                        content = raw,
                        details = mapOf("Cifra" to "AES-256-GCM (PBKDF2)", "Rótulo" to label),
                        payloadSize = payload.size,
                        payloadHex = hex
                    )
                }
                MIME_AUTOMATION -> ParsedNdefRecord(
                    index = index,
                    kind = RecordKind.AUTOMATION,
                    tnfName = tnfName,
                    typeString = typeStr,
                    idString = idStr,
                    title = "Automação NFCitto",
                    content = String(payload, StandardCharsets.UTF_8),
                    payloadSize = payload.size,
                    payloadHex = hex
                )
                else -> ParsedNdefRecord(
                    index = index,
                    kind = RecordKind.CUSTOM_MIME,
                    tnfName = tnfName,
                    typeString = typeStr,
                    idString = idStr,
                    title = "MIME: $typeStr",
                    content = String(payload, StandardCharsets.UTF_8),
                    payloadSize = payload.size,
                    payloadHex = hex
                )
            }

            NdefRecord.TNF_EXTERNAL_TYPE -> {
                if (typeStr == "android.com:pkg") {
                    ParsedNdefRecord(
                        index = index,
                        kind = RecordKind.APP_AAR,
                        tnfName = tnfName,
                        typeString = typeStr,
                        idString = idStr,
                        title = "Android App (AAR)",
                        content = String(payload, StandardCharsets.UTF_8),
                        payloadSize = payload.size,
                        payloadHex = hex
                    )
                } else {
                    ParsedNdefRecord(
                        index = index,
                        kind = RecordKind.EXTERNAL_TYPE,
                        tnfName = tnfName,
                        typeString = typeStr,
                        idString = idStr,
                        title = "Externo: $typeStr",
                        content = String(payload, StandardCharsets.UTF_8),
                        payloadSize = payload.size,
                        payloadHex = hex
                    )
                }
            }

            NdefRecord.TNF_ABSOLUTE_URI -> ParsedNdefRecord(
                index = index,
                kind = RecordKind.URL,
                tnfName = tnfName,
                typeString = typeStr,
                idString = idStr,
                title = "URI Absoluta",
                content = typeStr,
                payloadSize = payload.size,
                payloadHex = hex
            )

            else -> ParsedNdefRecord(
                index = index,
                kind = RecordKind.UNKNOWN,
                tnfName = tnfName,
                typeString = typeStr.ifBlank { "(vazio)" },
                idString = idStr,
                title = "Registro Bruto ($tnfName)",
                content = String(payload, StandardCharsets.UTF_8).ifBlank { hex },
                payloadSize = payload.size,
                payloadHex = hex
            )
        }
    }

    private fun parseFilament3d(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        val raw = String(payload, StandardCharsets.UTF_8)
        fun extractField(key: String): String {
            val m = Regex("\"$key\"\\s*:\\s*\"?([^\",}]+)\"?").find(raw)
            return m?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }
        val brand = extractField("brand")
        val material = extractField("material")
        val color = extractField("color")
        val diameter = extractField("diameter_mm")
        val nozzle = extractField("nozzle_c")
        val bed = extractField("bed_c")
        val weight = extractField("weight_g")
        val details = linkedMapOf<String, String>()
        if (brand.isNotBlank()) details["Marca"] = brand
        if (material.isNotBlank()) details["Material"] = material
        if (color.isNotBlank()) details["Cor"] = color
        if (diameter.isNotBlank()) details["Diâmetro"] = "$diameter mm"
        if (nozzle.isNotBlank()) details["Temp. Bico"] = "$nozzle °C"
        if (bed.isNotBlank()) details["Temp. Mesa"] = "$bed °C"
        if (weight.isNotBlank()) details["Peso"] = "$weight g"
        return ParsedNdefRecord(
            index = index,
            kind = RecordKind.FILAMENT_3D,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = "Filamento 3D: ${material.ifBlank { "PLA" }} ${brand.ifBlank { "" }}".trim(),
            content = raw,
            details = details,
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    private fun parseText(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        if (payload.isEmpty()) {
            return ParsedNdefRecord(index, RecordKind.TEXT, tnfName, typeStr, idStr, "Texto", "", emptyMap(), 0, hex)
        }
        val status = payload[0].toInt() and 0xFF
        val isUtf16 = (status and 0x80) != 0
        val langLen = status and 0x3F
        val safeLangLen = langLen.coerceAtMost((payload.size - 1).coerceAtLeast(0))
        val lang = String(payload, 1, safeLangLen, StandardCharsets.US_ASCII)
        val charset = if (isUtf16) StandardCharsets.UTF_16 else StandardCharsets.UTF_8
        val text = if (payload.size > 1 + safeLangLen) {
            String(payload, 1 + safeLangLen, payload.size - 1 - safeLangLen, charset)
        } else ""

        val isIce = text.startsWith("ICE|", ignoreCase = true) || text.contains("EMERGÊNCIA (ICE)")
        val isPix = text.startsWith("000201") && text.contains("br.gov.bcb.pix", ignoreCase = true)
        val kind = when {
            isIce -> RecordKind.EMERGENCY_ICE
            isPix -> RecordKind.CRYPTO_PIX
            else -> RecordKind.TEXT
        }
        val title = when (kind) {
            RecordKind.EMERGENCY_ICE -> "Cartão de Emergência (ICE)"
            RecordKind.CRYPTO_PIX -> "PIX Copia e Cola"
            else -> "Texto ($lang)"
        }
        return ParsedNdefRecord(
            index = index,
            kind = kind,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = title,
            content = text,
            details = mapOf("Idioma" to lang, "Codificação" to if (isUtf16) "UTF-16" else "UTF-8"),
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    private fun parseUri(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        if (payload.isEmpty()) {
            return ParsedNdefRecord(index, RecordKind.URL, tnfName, typeStr, idStr, "URI", "", emptyMap(), 0, hex)
        }
        val prefixCode = payload[0].toInt() and 0xFF
        val prefix = URI_PREFIXES.getOrElse(prefixCode) { "" }
        val rest = String(payload, 1, payload.size - 1, StandardCharsets.UTF_8)
        val fullUri = prefix + rest

        val (kind, title) = classifyUriRecord(fullUri)
        val details = buildMap {
            put("Prefixo NFC", "0x%02X ($prefix)".format(prefixCode))
            extractReadableMapDetail(kind, fullUri)?.let { (k, v) -> put(k, v) }
        }
        return ParsedNdefRecord(
            index = index,
            kind = kind,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = title,
            content = fullUri,
            details = details,
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    internal fun classifyUriRecord(fullUri: String): Pair<RecordKind, String> = when {
        fullUri.startsWith("mailto:", ignoreCase = true) -> RecordKind.EMAIL to "E-mail"
        fullUri.startsWith("tel:", ignoreCase = true) -> RecordKind.PHONE to "Telefone"
        fullUri.startsWith("sms:", ignoreCase = true) || fullUri.startsWith("smsto:", ignoreCase = true) -> RecordKind.SMS to "SMS"
        fullUri.startsWith("google.navigation:", ignoreCase = true) ||
            fullUri.contains("waze.com/ul", true) ||
            fullUri.contains("google.com/maps/dir", true) ||
            fullUri.contains("maps.google.com/?daddr=", true) -> RecordKind.DESTINATION to "Navegação GPS"
        fullUri.startsWith("google.streetview:", ignoreCase = true) ||
            (fullUri.contains("google.com/maps", true) && fullUri.contains("map_action=pano", true)) -> RecordKind.STREET_VIEW to "Vista da Rua (Street View)"
        (fullUri.contains("google.com/maps", true) && fullUri.contains("map_action=map", true)) ||
            (fullUri.startsWith("geo:", ignoreCase = true) && fullUri.contains("z=", true)) -> RecordKind.CUSTOM_LOCATION to "Local Personalizado"
        fullUri.contains("google.com/maps/search", true) -> {
            val q = extractQueryParam(fullUri, "query").orEmpty()
            if (COORD_PAIR_REGEX.matches(q.trim())) {
                RecordKind.LOCATION to "Localização GPS"
            } else {
                RecordKind.ADDRESS to "Endereço / Mapa"
            }
        }
        fullUri.startsWith("geo:0,0?q=", ignoreCase = true) -> RecordKind.ADDRESS to "Endereço / Mapa"
        fullUri.startsWith("geo:", ignoreCase = true) -> RecordKind.LOCATION to "Localização GPS"
        fullUri.startsWith("file://", ignoreCase = true) ||
            fullUri.contains("drive.google.com/", true) ||
            fullUri.contains("dropbox.com/", true) ||
            fullUri.contains("1drv.ms/", true) -> RecordKind.FILE_LINK to "Arquivo / Nuvem"
        fullUri.startsWith("bitcoin:", ignoreCase = true) ||
            fullUri.startsWith("ethereum:", ignoreCase = true) ||
            fullUri.contains("paypal.me/", true) ||
            fullUri.contains("picpay.me/", true) ||
            fullUri.contains("mpago.la/", true) ||
            fullUri.contains("mercadopago", true) -> RecordKind.CRYPTO_PIX to "Link de Pagamento"
        fullUri.contains("linktr.ee/", true) ||
            fullUri.contains("unit.link/", true) ||
            fullUri.contains("beacons.ai/", true) ||
            fullUri.contains("bento.me/", true) -> RecordKind.LINK_IN_BIO to "Link Único (Bio)"
        fullUri.contains("youtube.com/watch", true) ||
            fullUri.contains("youtu.be/", true) ||
            fullUri.contains("vimeo.com/", true) ||
            fullUri.contains("twitch.tv/", true) -> RecordKind.VIDEO to "Vídeo"
        fullUri.contains("google.com/search", true) ||
            fullUri.contains("duckduckgo.com/?q=", true) ||
            fullUri.contains("bing.com/search", true) ||
            fullUri.contains("wikipedia.org/wiki/", true) -> RecordKind.SEARCH to "Pesquisa Web"
        fullUri.contains("github.com/", true) ||
            fullUri.contains("instagram.com/", true) ||
            fullUri.contains("linkedin.com/", true) ||
            fullUri.contains("wa.me/", true) ||
            fullUri.contains("t.me/", true) ||
            fullUri.contains("x.com/", true) ||
            fullUri.contains("tiktok.com/", true) ||
            fullUri.contains("facebook.com/", true) ||
            fullUri.contains("discord.gg/", true) ||
            fullUri.contains("youtube.com/@", true) -> RecordKind.SOCIAL to "Perfil Social"
        !fullUri.startsWith("http://", true) && !fullUri.startsWith("https://", true) && fullUri.contains(":") -> RecordKind.CUSTOM_URI to "URI Personalizada"
        else -> RecordKind.URL to "URL / Link"
    }

    private val COORD_PAIR_REGEX = Regex("""^-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?$""")

    private fun extractQueryParam(uri: String, key: String): String? {
        val query = uri.substringAfter('?', "")
        if (query.isEmpty()) return null
        val pair = query.split('&').firstOrNull { it.startsWith("$key=", ignoreCase = true) } ?: return null
        val raw = pair.substringAfter('=')
        return runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }

    private fun extractReadableMapDetail(kind: RecordKind, fullUri: String): Pair<String, String>? = when (kind) {
        RecordKind.ADDRESS -> {
            val addr = extractQueryParam(fullUri, "query") ?: extractQueryParam(fullUri, "q")
            addr?.takeIf { it.isNotBlank() }?.let { "Endereço" to it }
        }
        RecordKind.DESTINATION -> {
            val dest = extractQueryParam(fullUri, "destination")
                ?: extractQueryParam(fullUri, "daddr")
                ?: extractQueryParam(fullUri, "q")
                ?: fullUri.substringAfter("google.navigation:q=", "").takeIf { it.isNotBlank() }
                    ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrDefault(it) }
            dest?.takeIf { it.isNotBlank() }?.let { "Destino" to it }
        }
        RecordKind.LOCATION -> {
            val coords = extractQueryParam(fullUri, "query")
                ?: fullUri.removePrefix("geo:").substringBefore('?')
            coords.takeIf { it.isNotBlank() }?.let { "Coordenadas" to it }
        }
        RecordKind.CUSTOM_LOCATION -> {
            val center = extractQueryParam(fullUri, "center")
                ?: fullUri.removePrefix("geo:").substringBefore('?')
            center.takeIf { it.isNotBlank() }?.let { "Centro" to it }
        }
        RecordKind.STREET_VIEW -> {
            val vp = extractQueryParam(fullUri, "viewpoint")
                ?: fullUri.substringAfter("cbll=", "")
            vp.takeIf { it.isNotBlank() }?.let { "Ponto" to it }
        }
        else -> null
    }

    private fun parseSmartPoster(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        return try {
            val nested = NdefMessage(payload)
            val parsedChildren = parseMessage(nested)
            val uri = parsedChildren.firstOrNull { it.kind == RecordKind.URL || it.kind == RecordKind.SOCIAL }?.content ?: ""
            val titleText = parsedChildren.firstOrNull { it.kind == RecordKind.TEXT }?.content ?: "Smart Poster"
            ParsedNdefRecord(
                index = index,
                kind = RecordKind.SMART_POSTER,
                tnfName = tnfName,
                typeString = typeStr,
                idString = idStr,
                title = "Smart Poster: $titleText",
                content = uri.ifBlank { titleText },
                details = mapOf("Título" to titleText, "URI" to uri, "Sub-registros" to parsedChildren.size.toString()),
                payloadSize = payload.size,
                payloadHex = hex
            )
        } catch (_: Exception) {
            ParsedNdefRecord(index, RecordKind.SMART_POSTER, tnfName, typeStr, idStr, "Smart Poster", hex, emptyMap(), payload.size, hex)
        }
    }

    private fun parseWifiWsc(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        var ssid = ""
        var password = ""
        var authType = "Desconhecido"
        var encType = "Desconhecido"
        try {
            val buf = ByteBuffer.wrap(payload)
            parseWscTlv(buf) { type, value ->
                when (type) {
                    0x1045 -> ssid = String(value, StandardCharsets.UTF_8)
                    0x1027 -> password = String(value, StandardCharsets.UTF_8)
                    0x1003 -> if (value.size >= 2) {
                        val code = ((value[0].toInt() and 0xFF) shl 8) or (value[1].toInt() and 0xFF)
                        authType = when {
                            (code and 0x0020) != 0 -> "WPA2-Personal"
                            (code and 0x0002) != 0 -> "WPA-Personal"
                            (code and 0x0001) != 0 -> "Aberta (Open)"
                            (code and 0x0004) != 0 -> "Shared"
                            else -> "0x%04X".format(code)
                        }
                    }
                    0x100F -> if (value.size >= 2) {
                        val code = ((value[0].toInt() and 0xFF) shl 8) or (value[1].toInt() and 0xFF)
                        encType = when {
                            (code and 0x0008) != 0 -> "AES"
                            (code and 0x0004) != 0 -> "TKIP"
                            (code and 0x0002) != 0 -> "WEP"
                            (code and 0x0001) != 0 -> "Nenhuma"
                            else -> "0x%04X".format(code)
                        }
                    }
                    0x100E -> { // Credential container — recursively parse
                        parseWscTlv(ByteBuffer.wrap(value)) { innerType, innerVal ->
                            when (innerType) {
                                0x1045 -> ssid = String(innerVal, StandardCharsets.UTF_8)
                                0x1027 -> password = String(innerVal, StandardCharsets.UTF_8)
                                0x1003 -> if (innerVal.size >= 2) {
                                    val code = ((innerVal[0].toInt() and 0xFF) shl 8) or (innerVal[1].toInt() and 0xFF)
                                    authType = when {
                                        (code and 0x0020) != 0 -> "WPA2-Personal"
                                        (code and 0x0002) != 0 -> "WPA-Personal"
                                        (code and 0x0001) != 0 -> "Aberta (Open)"
                                        else -> "0x%04X".format(code)
                                    }
                                }
                                0x100F -> if (innerVal.size >= 2) {
                                    val code = ((innerVal[0].toInt() and 0xFF) shl 8) or (innerVal[1].toInt() and 0xFF)
                                    encType = when {
                                        (code and 0x0008) != 0 -> "AES"
                                        (code and 0x0004) != 0 -> "TKIP"
                                        (code and 0x0002) != 0 -> "WEP"
                                        (code and 0x0001) != 0 -> "Nenhuma"
                                        else -> "0x%04X".format(code)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Best-effort parse
        }
        return ParsedNdefRecord(
            index = index,
            kind = RecordKind.WIFI,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = "Wi-Fi: ${ssid.ifBlank { "(SSID oculto)" }}",
            content = "SSID: $ssid\nSegurança: $authType ($encType)" + if (password.isNotEmpty()) "\nSenha: $password" else "",
            details = mapOf("SSID" to ssid, "Autenticação" to authType, "Criptografia" to encType, "Senha" to password),
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    private fun parseWscTlv(buf: ByteBuffer, onField: (Int, ByteArray) -> Unit) {
        while (buf.remaining() >= 4) {
            val fieldType = buf.short.toInt() and 0xFFFF
            val fieldLen = buf.short.toInt() and 0xFFFF
            if (fieldLen > buf.remaining()) break
            val data = ByteArray(fieldLen)
            buf.get(data)
            onField(fieldType, data)
        }
    }

    private fun parseBluetoothOob(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        var mac = "Desconhecido"
        var name = ""
        if (payload.size >= 8) {
            // Bytes 0..1: total OOB length (little endian), Bytes 2..7: MAC address in reverse order
            mac = (7 downTo 2).joinToString(":") { "%02X".format(payload[it].toInt() and 0xFF) }
            var pos = 8
            while (pos < payload.size) {
                val len = payload[pos].toInt() and 0xFF
                if (len == 0 || pos + len >= payload.size) break
                val eirType = payload[pos + 1].toInt() and 0xFF
                if (eirType == 0x09 || eirType == 0x08) {
                    name = String(payload, pos + 2, len - 1, StandardCharsets.UTF_8)
                }
                pos += len + 1
            }
        }
        return ParsedNdefRecord(
            index = index,
            kind = RecordKind.BLUETOOTH,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = "Bluetooth: ${name.ifBlank { mac }}",
            content = "MAC: $mac" + if (name.isNotBlank()) "\nDispositivo: $name" else "",
            details = mapOf("MAC" to mac, "Nome" to name),
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    private fun parseVCard(
        index: Int,
        tnfName: String,
        typeStr: String,
        idStr: String,
        payload: ByteArray,
        hex: String
    ): ParsedNdefRecord {
        val raw = String(payload, StandardCharsets.UTF_8)
        val details = mutableMapOf<String, String>()
        raw.lines().forEach { line ->
            when {
                line.startsWith("FN:", true) -> details["Nome"] = line.substringAfter(":").trim()
                line.startsWith("TEL", true) -> details["Telefone"] = line.substringAfter(":").trim()
                line.startsWith("EMAIL", true) -> details["E-mail"] = line.substringAfter(":").trim()
                line.startsWith("ORG:", true) -> details["Empresa"] = line.substringAfter(":").trim()
                line.startsWith("URL:", true) -> details["Site"] = line.substringAfter(":").trim()
            }
        }
        val name = details["Nome"] ?: "Cartão de Contato"
        return ParsedNdefRecord(
            index = index,
            kind = RecordKind.CONTACT,
            tnfName = tnfName,
            typeString = typeStr,
            idString = idStr,
            title = "Contato: $name",
            content = raw,
            details = details,
            payloadSize = payload.size,
            payloadHex = hex
        )
    }

    // ==================== BUILDERS ====================

    fun buildMessage(drafts: List<RecordDraft>): NdefMessage {
        require(drafts.isNotEmpty()) { "Adicione pelo menos um registro antes de gravar." }
        val records = drafts.map { buildRecord(it) }.toTypedArray()
        return NdefMessage(records)
    }

    fun estimateByteSize(drafts: List<RecordDraft>): Int {
        if (drafts.isEmpty()) return 0
        return try {
            buildMessage(drafts).toByteArray().size
        } catch (_: Exception) {
            0
        }
    }

    fun buildRecord(draft: RecordDraft): NdefRecord = when (draft.kind) {
        RecordKind.TEXT -> {
            val lang = (draft.extraFields["lang"] ?: "pt").take(5)
            createTextRecord(draft.primaryValue, lang)
        }

        RecordKind.URL -> {
            val scheme = draft.extraFields["scheme"] ?: "https://"
            val value = draft.primaryValue.trim()
            val full = if (value.contains("://") || value.startsWith("mailto:") || value.startsWith("tel:")) value else "$scheme$value"
            createUriRecord(full)
        }

        RecordKind.CUSTOM_URI -> {
            createUriRecord(draft.primaryValue.trim())
        }

        RecordKind.LINK_IN_BIO -> {
            val platform = draft.extraFields["platform"] ?: "Linktree"
            val handle = draft.primaryValue.trim().removePrefix("@")
            val url = if (handle.contains("://")) handle else when (platform) {
                "Linktree" -> "https://linktr.ee/$handle"
                "Unit.link" -> "https://unit.link/$handle"
                "Beacons" -> "https://beacons.ai/$handle"
                "Bento" -> "https://bento.me/$handle"
                else -> "https://$handle"
            }
            createUriRecord(url)
        }

        RecordKind.SEARCH -> {
            val engine = draft.extraFields["engine"] ?: "Google"
            val q = encodeQueryParam(draft.primaryValue.trim())
            val url = when (engine) {
                "YouTube" -> "https://www.youtube.com/results?search_query=$q"
                "DuckDuckGo" -> "https://duckduckgo.com/?q=$q"
                "Wikipedia" -> "https://pt.wikipedia.org/wiki/Especial:Pesquisar?search=$q"
                "Amazon" -> "https://www.amazon.com.br/s?k=$q"
                "Bing" -> "https://www.bing.com/search?q=$q"
                else -> "https://www.google.com/search?q=$q"
            }
            createUriRecord(url)
        }

        RecordKind.SOCIAL -> {
            val network = draft.extraFields["network"] ?: "GitHub"
            val handle = draft.primaryValue.trim().removePrefix("@")
            val url = if (handle.contains("://")) handle else when (network) {
                "GitHub" -> "https://github.com/$handle"
                "Instagram" -> "https://instagram.com/$handle"
                "LinkedIn" -> "https://linkedin.com/in/$handle"
                "WhatsApp" -> "https://wa.me/${handle.filter { it.isDigit() }}"
                "Telegram" -> "https://t.me/$handle"
                "X / Twitter" -> "https://x.com/$handle"
                "YouTube" -> "https://youtube.com/@$handle"
                "TikTok" -> "https://tiktok.com/@$handle"
                "Facebook" -> "https://facebook.com/$handle"
                "Discord" -> "https://discord.gg/$handle"
                else -> "https://$handle"
            }
            createUriRecord(url)
        }

        RecordKind.VIDEO -> {
            val platform = draft.extraFields["platform"] ?: "YouTube"
            val value = draft.primaryValue.trim()
            val url = if (value.contains("://")) value else when (platform) {
                "YouTube" -> "https://youtu.be/$value"
                "Vimeo" -> "https://vimeo.com/$value"
                "Twitch" -> "https://twitch.tv/$value"
                "TikTok" -> "https://tiktok.com/$value"
                else -> "https://$value"
            }
            createUriRecord(url)
        }

        RecordKind.FILE_LINK -> {
            val value = draft.primaryValue.trim()
            val url = if (value.contains("://") || value.startsWith("file:")) value else "https://$value"
            createUriRecord(url)
        }

        RecordKind.WIFI -> {
            val ssid = draft.primaryValue
            val password = draft.secondaryValue
            val auth = draft.extraFields["auth"] ?: "WPA2"
            val enc = draft.extraFields["enc"] ?: "AES"
            createWifiWscRecord(ssid, password, auth, enc)
        }

        RecordKind.BLUETOOTH -> {
            createBluetoothOobRecord(draft.primaryValue, draft.secondaryValue)
        }

        RecordKind.CONTACT -> {
            val vcard = buildString {
                appendLine("BEGIN:VCARD")
                appendLine("VERSION:3.0")
                appendLine("FN:${draft.primaryValue.trim()}")
                if (draft.secondaryValue.isNotBlank()) appendLine("TEL;TYPE=CELL:${draft.secondaryValue.trim()}")
                if (draft.tertiaryValue.isNotBlank()) appendLine("EMAIL:${draft.tertiaryValue.trim()}")
                if (draft.quaternaryValue.isNotBlank()) appendLine("ORG:${draft.quaternaryValue.trim()}")
                val site = draft.extraFields["website"].orEmpty().trim()
                if (site.isNotBlank()) appendLine("URL:$site")
                append("END:VCARD")
            }
            NdefRecord.createMime(MIME_VCARD, vcard.toByteArray(StandardCharsets.UTF_8))
        }

        RecordKind.EMAIL -> {
            val to = draft.primaryValue.trim()
            val subject = draft.secondaryValue.trim()
            val body = draft.tertiaryValue.trim()
            val params = buildList {
                if (subject.isNotBlank()) add("subject=${encodeQueryParam(subject)}")
                if (body.isNotBlank()) add("body=${encodeQueryParam(body)}")
            }
            val uri = "mailto:$to" + if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
            createUriRecord(uri)
        }

        RecordKind.PHONE -> createUriRecord("tel:${draft.primaryValue.trim()}")

        RecordKind.SMS -> {
            val phone = draft.primaryValue.trim()
            val body = draft.secondaryValue.trim()
            val uri = if (body.isNotBlank()) "sms:$phone?body=${encodeQueryParam(body)}" else "sms:$phone"
            createUriRecord(uri)
        }

        RecordKind.LOCATION -> {
            val lat = draft.primaryValue.trim().ifBlank { "0.0" }
            val lng = draft.secondaryValue.trim().ifBlank { "0.0" }
            createUriRecord("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        }

        RecordKind.CUSTOM_LOCATION -> {
            val lat = draft.primaryValue.trim().ifBlank { "0.0" }
            val lng = draft.secondaryValue.trim().ifBlank { "0.0" }
            val zoom = draft.extraFields["zoom"]?.filter(Char::isDigit).orEmpty().ifBlank { "16" }
            createUriRecord("https://www.google.com/maps/@?api=1&map_action=map&center=$lat,$lng&zoom=$zoom")
        }

        RecordKind.ADDRESS -> {
            val addr = encodeQueryParam(draft.primaryValue.trim())
            createUriRecord("https://www.google.com/maps/search/?api=1&query=$addr")
        }

        RecordKind.DESTINATION -> {
            val navApp = draft.extraFields["navApp"] ?: "Google Maps"
            val dest = encodeQueryParam(draft.primaryValue.trim())
            val uri = if (navApp == "Waze") {
                "https://waze.com/ul?q=$dest&navigate=yes"
            } else {
                "https://www.google.com/maps/dir/?api=1&destination=$dest"
            }
            createUriRecord(uri)
        }

        RecordKind.NEARBY_SEARCH -> {
            val poi = encodeQueryParam(draft.primaryValue.trim())
            val lat = draft.secondaryValue.trim()
            val lng = draft.tertiaryValue.trim()
            val hasCoords = lat.isNotBlank() && lng.isNotBlank() && lat != "0" && lng != "0"
            val query = if (hasCoords) "$poi%20$lat,$lng" else poi
            createUriRecord("https://www.google.com/maps/search/?api=1&query=$query")
        }

        RecordKind.STREET_VIEW -> {
            val lat = draft.primaryValue.trim().ifBlank { "0.0" }
            val lng = draft.secondaryValue.trim().ifBlank { "0.0" }
            createUriRecord("https://www.google.com/maps/@?api=1&map_action=pano&viewpoint=$lat,$lng")
        }

        RecordKind.APP_AAR -> NdefRecord.createApplicationRecord(draft.primaryValue.trim())

        RecordKind.SMART_POSTER -> {
            val uriRec = createUriRecord(draft.primaryValue.trim().let {
                if (it.contains("://")) it else "https://$it"
            })
            val titleRec = createTextRecord(draft.secondaryValue.ifBlank { "NFCitto" }, "pt")
            val nestedBytes = NdefMessage(arrayOf(uriRec, titleRec)).toByteArray()
            NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_SMART_POSTER, ByteArray(0), nestedBytes)
        }

        RecordKind.EMERGENCY_ICE -> {
            val text = buildString {
                appendLine("EMERGÊNCIA (ICE)")
                appendLine("Nome: ${draft.primaryValue.trim()}")
                appendLine("Tipo Sanguíneo: ${draft.extraFields["bloodType"] ?: "Não informado"}")
                if (draft.secondaryValue.isNotBlank()) appendLine("Contato ICE: ${draft.secondaryValue.trim()}")
                if (draft.tertiaryValue.isNotBlank()) appendLine("Alergias/Obs: ${draft.tertiaryValue.trim()}")
            }.trim()
            createTextRecord(text, "pt")
        }

        RecordKind.CRYPTO_PIX -> {
            val coin = draft.extraFields["coin"] ?: "PIX"
            val value = draft.primaryValue.trim()
            when (coin) {
                "PayPal" -> createUriRecord(if (value.contains("://")) value else "https://paypal.me/${value.removePrefix("@")}")
                "PicPay" -> createUriRecord(if (value.contains("://")) value else "https://picpay.me/${value.removePrefix("@")}")
                "Link" -> createUriRecord(if (value.contains("://")) value else "https://$value")
                "Bitcoin" -> createUriRecord(if (value.startsWith("bitcoin:")) value else "bitcoin:$value")
                "Ethereum" -> createUriRecord(if (value.startsWith("ethereum:")) value else "ethereum:$value")
                else -> createTextRecord(value, "pt") // PIX BR Code / Chave PIX
            }
        }

        RecordKind.FILAMENT_3D -> {
            val brand = draft.primaryValue.trim().ifBlank { "Generic" }.replace("\"", "'")
            val color = draft.secondaryValue.trim().ifBlank { "#FFFFFF" }.replace("\"", "")
            val nozzle = draft.tertiaryValue.trim().filter(Char::isDigit).ifBlank { "210" }
            val bed = draft.quaternaryValue.trim().filter(Char::isDigit).ifBlank { "60" }
            val material = (draft.extraFields["material"] ?: "PLA").replace("\"", "")
            val diameter = (draft.extraFields["diameter"] ?: "1.75").replace("\"", "")
            val weight = (draft.extraFields["weightGrams"] ?: "1000").filter(Char::isDigit).ifBlank { "1000" }
            val jsonPayload = """{"brand":"$brand","material":"$material","color":"$color","diameter_mm":$diameter,"nozzle_c":$nozzle,"bed_c":$bed,"weight_g":$weight}"""
            NdefRecord.createMime(MIME_FILAMENT_3D, jsonPayload.toByteArray(StandardCharsets.UTF_8))
        }

        RecordKind.ENCRYPTED_NOTE -> {
            val labelId = draft.secondaryValue.trim().take(32).toByteArray(StandardCharsets.UTF_8)
            NdefRecord(
                NdefRecord.TNF_MIME_MEDIA,
                MIME_ENCRYPTED_NOTE.toByteArray(StandardCharsets.US_ASCII),
                labelId,
                draft.primaryValue.toByteArray(StandardCharsets.UTF_8)
            )
        }

        RecordKind.AUTOMATION -> {
            NdefRecord.createMime(MIME_AUTOMATION, draft.primaryValue.toByteArray(StandardCharsets.UTF_8))
        }

        RecordKind.CUSTOM_MIME -> {
            val mime = draft.primaryValue.trim().ifBlank { "text/plain" }
            NdefRecord.createMime(mime, draft.secondaryValue.toByteArray(StandardCharsets.UTF_8))
        }

        RecordKind.EXTERNAL_TYPE -> {
            val domain = draft.primaryValue.trim().ifBlank { "nfcitto.app" }
            val type = draft.secondaryValue.trim().ifBlank { "data" }
            NdefRecord.createExternal(domain, type, draft.tertiaryValue.toByteArray(StandardCharsets.UTF_8))
        }

        RecordKind.UNKNOWN -> createTextRecord(draft.primaryValue, "pt")
    }

    fun createTextRecord(text: String, lang: String = "pt"): NdefRecord {
        val langBytes = lang.toByteArray(StandardCharsets.US_ASCII)
        val textBytes = text.toByteArray(StandardCharsets.UTF_8)
        val payload = ByteArray(1 + langBytes.size + textBytes.size)
        payload[0] = (langBytes.size and 0x3F).toByte()
        System.arraycopy(langBytes, 0, payload, 1, langBytes.size)
        System.arraycopy(textBytes, 0, payload, 1 + langBytes.size, textBytes.size)
        return NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_TEXT, ByteArray(0), payload)
    }

    fun createUriRecord(uri: String): NdefRecord {
        var prefixIndex = 0
        var stripped = uri
        for (i in 1 until URI_PREFIXES.size) {
            val p = URI_PREFIXES[i]
            if (uri.startsWith(p)) {
                prefixIndex = i
                stripped = uri.substring(p.length)
                break
            }
        }
        val uriBytes = stripped.toByteArray(StandardCharsets.UTF_8)
        val payload = ByteArray(1 + uriBytes.size)
        payload[0] = prefixIndex.toByte()
        System.arraycopy(uriBytes, 0, payload, 1, uriBytes.size)
        return NdefRecord(NdefRecord.TNF_WELL_KNOWN, NdefRecord.RTD_URI, ByteArray(0), payload)
    }

    fun createWifiWscRecord(ssid: String, password: String, auth: String, enc: String): NdefRecord {
        val authCode: Short = when (auth.uppercase()) {
            "OPEN", "ABERTA" -> 0x0001
            "WPA" -> 0x0002
            "WPA2", "WPA2/WPA3" -> 0x0020
            else -> 0x0020
        }
        val encCode: Short = when (enc.uppercase()) {
            "NONE", "NENHUMA" -> 0x0001
            "WEP" -> 0x0002
            "TKIP" -> 0x0004
            else -> 0x0008 // AES
        }

        val credOut = ByteArrayOutputStream()
        writeTlv(credOut, 0x1026, byteArrayOf(0x01)) // Network index
        writeTlv(credOut, 0x1045, ssid.toByteArray(StandardCharsets.UTF_8))
        writeTlv(credOut, 0x1003, shortToBytes(authCode))
        writeTlv(credOut, 0x100F, shortToBytes(encCode))
        writeTlv(credOut, 0x1027, password.toByteArray(StandardCharsets.UTF_8))
        writeTlv(credOut, 0x1020, byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte())) // Broadcast MAC

        val credBytes = credOut.toByteArray()
        val finalOut = ByteArrayOutputStream()
        writeTlv(finalOut, 0x100E, credBytes)
        return NdefRecord.createMime(MIME_WIFI_WSC, finalOut.toByteArray())
    }

    fun createBluetoothOobRecord(macAddress: String, deviceName: String): NdefRecord {
        val cleanMac = macAddress.replace(Regex("[^0-9A-Fa-f]"), "")
        val macBytes = if (cleanMac.length == 12) {
            ByteArray(6) { i -> cleanMac.substring(i * 2, i * 2 + 2).toInt(16).toByte() }.reversedArray()
        } else {
            ByteArray(6)
        }
        val nameBytes = deviceName.trim().toByteArray(StandardCharsets.UTF_8)
        val extraLen = if (nameBytes.isNotEmpty()) 2 + nameBytes.size else 0
        val totalLen = 2 + 6 + extraLen
        val out = ByteArrayOutputStream()
        out.write(totalLen and 0xFF)
        out.write((totalLen shr 8) and 0xFF)
        out.write(macBytes)
        if (nameBytes.isNotEmpty()) {
            out.write((nameBytes.size + 1) and 0xFF)
            out.write(0x09) // Complete Local Name EIR type
            out.write(nameBytes)
        }
        return NdefRecord.createMime(MIME_BLUETOOTH_OOB, out.toByteArray())
    }

    private fun writeTlv(out: ByteArrayOutputStream, type: Int, value: ByteArray) {
        out.write((type shr 8) and 0xFF)
        out.write(type and 0xFF)
        out.write((value.size shr 8) and 0xFF)
        out.write(value.size and 0xFF)
        out.write(value)
    }

    private fun shortToBytes(v: Short): ByteArray =
        byteArrayOf(((v.toInt() shr 8) and 0xFF).toByte(), (v.toInt() and 0xFF).toByte())

    private fun encodeQueryParam(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}

package io.github.leandromeda.nfcpulse.data.nfc

import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind

/**
 * Parses CSV lines into NDEF [RecordDraft] items for batch import.
 *
 * Supported formats (comma or semicolon separated, optional header row):
 *   tipo,valor1,valor2,valor3,valor4
 * Examples:
 *   TEXT,Olá NFC Pulse,pt
 *   URL,https://github.com/Leandromeda
 *   WIFI,Casa5G,Senha123,WPA2
 *   CONTACT,Leandro,+5511999999999,leandro@exemplo.com,NFC Pulse
 *   PHONE,+5511999999999
 *   ADDRESS,Av. Paulista 1578 São Paulo
 *   DESTINATION,Aeroporto de Guarulhos
 *   FILAMENT_3D,Bambu Lab,#00D1B2,215,60,PLA
 */
object CsvRecordImporter {

    fun parseCsv(csvContent: String): List<RecordDraft> {
        val lines = csvContent.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.isEmpty()) return emptyList()

        val result = mutableListOf<RecordDraft>()
        lines.forEachIndexed { idx, line ->
            val delimiter = detectDelimiter(line)
            val cols = splitCsvLine(line, delimiter).map { it.trim() }
            if (cols.isEmpty()) return@forEachIndexed

            val rawType = cols[0].uppercase()
            // Skip common header rows
            if (idx == 0 && (rawType == "TYPE" || rawType == "TIPO" || rawType == "KIND" || rawType == "RECORD")) {
                return@forEachIndexed
            }

            val v1 = cols.getOrElse(1) { "" }
            val v2 = cols.getOrElse(2) { "" }
            val v3 = cols.getOrElse(3) { "" }
            val v4 = cols.getOrElse(4) { "" }
            val v5 = cols.getOrElse(5) { "" }

            // Allow single-column CSV (auto-detect URL vs TEXT)
            if (cols.size == 1) {
                val single = cols[0]
                if (single.startsWith("http://", true) || single.startsWith("https://", true)) {
                    result.add(RecordDraft(kind = RecordKind.URL, primaryValue = single, extraFields = mapOf("scheme" to "")))
                } else {
                    result.add(RecordDraft(kind = RecordKind.TEXT, primaryValue = single, extraFields = mapOf("lang" to "pt")))
                }
                return@forEachIndexed
            }

            val draft = when (rawType) {
                "TEXT", "TEXTO", "TXT" ->
                    RecordDraft(kind = RecordKind.TEXT, primaryValue = v1, extraFields = mapOf("lang" to v2.ifBlank { "pt" }))
                "URL", "LINK", "WEB" ->
                    RecordDraft(kind = RecordKind.URL, primaryValue = v1, extraFields = mapOf("scheme" to if (v1.contains("://")) "" else "https://"))
                "URI", "CUSTOM_URI" ->
                    RecordDraft(kind = RecordKind.CUSTOM_URI, primaryValue = v1)
                "UNIT_LINK", "LINK_IN_BIO", "BIO", "LINKTREE" ->
                    RecordDraft(kind = RecordKind.LINK_IN_BIO, primaryValue = v1, extraFields = mapOf("platform" to v2.ifBlank { "URL" }))
                "SEARCH", "PESQUISA", "PROCURAR" ->
                    RecordDraft(kind = RecordKind.SEARCH, primaryValue = v1, extraFields = mapOf("engine" to v2.ifBlank { "Google" }))
                "PIX", "CRYPTO", "CRYPTO_PIX", "PAYMENT", "PAGAMENTO" ->
                    RecordDraft(kind = RecordKind.CRYPTO_PIX, primaryValue = v1, extraFields = mapOf("coin" to v2.ifBlank { "PIX" }))
                "SOCIAL", "REDE_SOCIAL" ->
                    RecordDraft(kind = RecordKind.SOCIAL, primaryValue = v1, extraFields = mapOf("network" to v2.ifBlank { "GitHub" }))
                "VIDEO", "VÍDEO", "YOUTUBE" ->
                    RecordDraft(kind = RecordKind.VIDEO, primaryValue = v1, extraFields = mapOf("platform" to v2.ifBlank { "URL" }))
                "FILE", "ARQUIVO", "FILE_LINK" ->
                    RecordDraft(kind = RecordKind.FILE_LINK, primaryValue = v1)
                "APP", "APP_AAR", "AAR", "APLICATIVO" ->
                    RecordDraft(kind = RecordKind.APP_AAR, primaryValue = v1)
                "EMAIL", "E-MAIL", "MAIL" ->
                    RecordDraft(kind = RecordKind.EMAIL, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3)
                "CONTACT", "CONTATO", "VCARD" ->
                    RecordDraft(kind = RecordKind.CONTACT, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3, quaternaryValue = v4)
                "PHONE", "TELEFONE", "TEL" ->
                    RecordDraft(kind = RecordKind.PHONE, primaryValue = v1)
                "SMS" ->
                    RecordDraft(kind = RecordKind.SMS, primaryValue = v1, secondaryValue = v2)
                "LOCATION", "LOCALIZACAO", "LOCALIZAÇÃO", "GEO", "GPS" ->
                    RecordDraft(kind = RecordKind.LOCATION, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3)
                "CUSTOM_LOCATION", "LOCAL_PERSONALIZADO" ->
                    RecordDraft(kind = RecordKind.CUSTOM_LOCATION, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3, extraFields = mapOf("zoom" to v4.ifBlank { "16" }))
                "ADDRESS", "ENDERECO", "ENDEREÇO" ->
                    RecordDraft(kind = RecordKind.ADDRESS, primaryValue = v1)
                "DESTINATION", "DESTINO", "NAVEGACAO", "NAVEGAÇÃO" ->
                    RecordDraft(kind = RecordKind.DESTINATION, primaryValue = v1, extraFields = mapOf("navApp" to v2.ifBlank { "Google Maps" }))
                "NEARBY", "NEARBY_SEARCH", "PROXIMIDADES" ->
                    RecordDraft(kind = RecordKind.NEARBY_SEARCH, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3)
                "STREET_VIEW", "STREETVIEW", "VISTA_RUA" ->
                    RecordDraft(kind = RecordKind.STREET_VIEW, primaryValue = v1, secondaryValue = v2)
                "ICE", "EMERGENCY", "EMERGENCY_ICE", "EMERGENCIA", "EMERGÊNCIA" ->
                    RecordDraft(kind = RecordKind.EMERGENCY_ICE, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3, extraFields = mapOf("bloodType" to v4.ifBlank { "O+" }))
                "BLUETOOTH", "BT" ->
                    RecordDraft(kind = RecordKind.BLUETOOTH, primaryValue = v1, secondaryValue = v2)
                "WIFI", "WI-FI" ->
                    RecordDraft(
                        kind = RecordKind.WIFI,
                        primaryValue = v1,
                        secondaryValue = v2,
                        extraFields = mapOf(
                            "auth" to v3.ifBlank { if (v2.isBlank()) "OPEN" else "WPA2" },
                            "enc" to if (v2.isBlank()) "NONE" else "AES"
                        )
                    )
                "FILAMENT", "FILAMENT_3D", "3D", "IMPRESSAO_3D" ->
                    RecordDraft(
                        kind = RecordKind.FILAMENT_3D,
                        primaryValue = v1,
                        secondaryValue = v2.ifBlank { "#FFFFFF" },
                        tertiaryValue = v3.ifBlank { "210" },
                        quaternaryValue = v4.ifBlank { "60" },
                        extraFields = mapOf("material" to v5.ifBlank { "PLA" }, "diameter" to "1.75", "weightGrams" to "1000")
                    )
                "MIME", "CUSTOM_MIME", "DATA", "DADOS" ->
                    RecordDraft(kind = RecordKind.CUSTOM_MIME, primaryValue = v1.ifBlank { "text/plain" }, secondaryValue = v2)
                "EXTERNAL", "EXTERNAL_TYPE" ->
                    RecordDraft(kind = RecordKind.EXTERNAL_TYPE, primaryValue = v1, secondaryValue = v2, tertiaryValue = v3)
                else ->
                    RecordDraft(kind = RecordKind.TEXT, primaryValue = cols.joinToString(", "), extraFields = mapOf("lang" to "pt"))
            }
            result.add(draft)
        }
        return result
    }

    private fun detectDelimiter(line: String): Char {
        var inQuotes = false
        var commas = 0
        var semicolons = 0
        for (c in line) {
            if (c == '"') inQuotes = !inQuotes
            else if (!inQuotes) {
                if (c == ',') commas++
                else if (c == ';') semicolons++
            }
        }
        return if (semicolons > commas) ';' else ','
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == delimiter && !inQuotes -> {
                    out.add(cur.toString())
                    cur.clear()
                }
                else -> cur.append(c)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }
}

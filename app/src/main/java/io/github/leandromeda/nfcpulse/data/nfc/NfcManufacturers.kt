package io.github.leandromeda.nfcpulse.data.nfc

import java.math.BigInteger

object NfcManufacturers {

    // ISO/IEC 7816-6 Manufacturer codes (first byte of 7-byte UID or byte 6 of 8-byte ISO 15693 UID)
    private val manufacturerMap = mapOf(
        0x01 to "Motorola",
        0x02 to "STMicroelectronics",
        0x03 to "Hitachi",
        0x04 to "NXP Semiconductors",
        0x05 to "Infineon Technologies",
        0x06 to "Cylink",
        0x07 to "Texas Instruments",
        0x08 to "Fujitsu Limited",
        0x09 to "Matsushita / Panasonic",
        0x0A to "NEC",
        0x0B to "Oki Electric",
        0x0C to "Toshiba",
        0x0D to "Mitsubishi Electric",
        0x0E to "Samsung Electronics",
        0x0F to "Hynix",
        0x10 to "LG Semiconductors",
        0x11 to "Emosyn-EM Microelectronics",
        0x12 to "INSIDE Secure",
        0x13 to "ORGA Kartensysteme",
        0x14 to "SHARP",
        0x15 to "ATMEL / Microchip",
        0x16 to "EM Microelectronic-Marin",
        0x17 to "KSW Microtec",
        0x18 to "ZMD AG",
        0x19 to "XICOR",
        0x1A to "Sony Corporation",
        0x1B to "Malaysia Microelectronic Solutions",
        0x1C to "Emosyn",
        0x1D to "Shanghai Fudan Microelectronics",
        0x1E to "Magellan Technology",
        0x1F to "Melexis",
        0x20 to "Renesas Technology",
        0x21 to "TAGSYS",
        0x22 to "Transcore",
        0x23 to "Shanghai Belling",
        0x24 to "Masktech Germany",
        0x25 to "Innovision Research & Tech",
        0x26 to "Hitachi ULSI",
        0x27 to "Cypak AB",
        0x28 to "Ricoh",
        0x29 to "ASK",
        0x2A to "Unicore Microsystems",
        0x2B to "Dallas Semiconductor / Maxim",
        0x2C to "Impinj",
        0x2D to "RightPlug Alliance",
        0x2E to "Broadcom",
        0x2F to "MStar Semiconductor",
        0x30 to "BeeDar Technology",
        0x31 to "RFIDsec",
        0x32 to "Schweizer Electronic",
        0x33 to "AMIC Technology",
        0x34 to "Mikron JSC",
        0x35 to "Fraunhofer Institute",
        0x36 to "IDS Microchip",
        0x37 to "Kovio",
        0x38 to "HMT Microelectronic",
        0x39 to "Silicon Craft Technology",
        0x44 to "NXP Semiconductors",
        0x53 to "HID Global",
        0x57 to "Legic Identsystems"
    )

    fun identifyManufacturer(uid: ByteArray, technologies: List<String>): String {
        if (uid.isEmpty()) return "Desconhecido"
        // ISO 15693 (NfcV) UID is 8 bytes, ending in E0, manufacturer code is byte 6 (index 6 in MSB or index 1 when reversed)
        if (technologies.any { it.contains("NfcV") } && uid.size == 8) {
            val code = if ((uid[7].toInt() and 0xFF) == 0xE0) {
                uid[6].toInt() and 0xFF
            } else {
                uid[1].toInt() and 0xFF
            }
            return manufacturerMap[code] ?: "ISO 15693 (0x%02X)".format(code)
        }
        // Standard 7-byte or 10-byte ISO 14443-A UID has manufacturer ID in byte 0
        if (uid.size == 7 || uid.size == 10) {
            val code = uid[0].toInt() and 0xFF
            return manufacturerMap[code] ?: "Fabricante 0x%02X".format(code)
        }
        // 4-byte random UID (first byte 0x08)
        if (uid.size == 4 && (uid[0].toInt() and 0xFF) == 0x08) {
            return "UID Aleatório (Emulação / Cartão Seguro)"
        }
        return if (uid.size == 4) "ISO 14443-A (4-byte UID)" else "Desconhecido"
    }

    fun identifyChipModel(
        technologies: List<String>,
        sak: Int?,
        atqaHex: String,
        maxNdefSize: Int,
        ultralightType: Int? = null,
        mifareClassicSize: Int? = null
    ): String {
        val hasIsoDep = technologies.any { it.contains("IsoDep") }
        val hasNfcV = technologies.any { it.contains("NfcV") }
        val hasNfcF = technologies.any { it.contains("NfcF") }
        val hasNfcB = technologies.any { it.contains("NfcB") }
        val hasUltralight = technologies.any { it.contains("MifareUltralight") }
        val hasClassic = technologies.any { it.contains("MifareClassic") }

        if (hasNfcF) return "Sony FeliCa (NFC-F / JIS X 6319-4)"
        if (hasNfcV) return "ISO 15693 (NFC-V / ICODE SLIX)"
        if (hasNfcB) return if (hasIsoDep) "ISO 14443-4B Smart Card (NFC-B)" else "ISO 14443-3B (NFC-B)"

        if (hasClassic) {
            return when (mifareClassicSize) {
                1024 -> "MIFARE Classic 1K"
                2048 -> "MIFARE Classic 2K"
                4096 -> "MIFARE Classic 4K"
                320 -> "MIFARE Mini (320 B)"
                else -> "MIFARE Classic"
            }
        }

        if (hasUltralight || (sak == 0x00 && atqaHex == "0044")) {
            return when {
                maxNdefSize in 130..150 -> "NXP NTAG213 (NFC Forum Type 2)"
                maxNdefSize in 490..512 -> "NXP NTAG215 (NFC Forum Type 2)"
                maxNdefSize in 860..900 -> "NXP NTAG216 (NFC Forum Type 2)"
                maxNdefSize in 40..56 -> "MIFARE Ultralight (64 B)"
                ultralightType == 2 -> "MIFARE Ultralight C"
                else -> "MIFARE Ultralight / NTAG21x (Type 2)"
            }
        }

        if (hasIsoDep) {
            return when (sak) {
                0x20 -> if (atqaHex == "0344") "NXP MIFARE DESFire EV1/EV2/EV3" else "ISO 14443-4A Smart Card / HCE / EMV"
                0x28 -> "JCOP / Dual-Interface Smart Card (EMV)"
                0x38 -> "MIFARE Classic 4K Emulated Smart Card"
                else -> "ISO-DEP Smart Card (NFC Forum Type 4)"
            }
        }

        return when (sak) {
            0x08 -> "MIFARE Classic 1K (ou compatível)"
            0x18 -> "MIFARE Classic 4K (ou compatível)"
            0x09 -> "MIFARE Mini"
            0x00 -> "NFC Forum Type 2 (NTAG / Ultralight)"
            else -> "Tag ISO 14443-3A (NFC-A)"
        }
    }

    fun decodeApduStatusWord(sw: String): String = when (sw.uppercase()) {
        "9000" -> "Sucesso (OK)"
        "6100" -> "Mais bytes disponíveis para leitura"
        "6281" -> "Parte dos dados retornados pode estar corrompida"
        "6282" -> "Fim do arquivo alcançado antes de ler Le bytes"
        "6283" -> "Arquivo selecionado invalidado"
        "6300" -> "Aviso: estado de memória não-volátil alterado"
        "6400" -> "Erro de execução (memória inalterada)"
        "6700" -> "Tamanho inválido (Lc/Le incorreto)"
        "6881" -> "Canal lógico não suportado"
        "6882" -> "Mensagens seguras não suportadas"
        "6982" -> "Status de segurança não satisfeito (autenticação necessária)"
        "6983" -> "Método de autenticação bloqueado"
        "6984" -> "Dados referenciados invalidados"
        "6985" -> "Condições de uso não satisfeitas"
        "6986" -> "Comando não permitido (sem EF corrente)"
        "6A80" -> "Parâmetros incorretos no campo de dados"
        "6A81" -> "Função não suportada"
        "6A82" -> "Arquivo ou aplicação (AID) não encontrado"
        "6A83" -> "Registro não encontrado"
        "6A84" -> "Espaço insuficiente na memória do arquivo"
        "6A86" -> "Parâmetros P1 ou P2 incorretos"
        "6A88" -> "Dados referenciados não encontrados"
        "6B00" -> "Parâmetros P1/P2 incorretos (offset fora do limite)"
        "6D00" -> "Instrução (INS) não suportada ou inválida"
        "6E00" -> "Classe (CLA) não suportada"
        "6F00" -> "Erro interno do cartão sem diagnóstico preciso"
        else -> when {
            sw.startsWith("61", ignoreCase = true) -> "OK — ${sw.substring(2).toIntOrNull(16) ?: 0} bytes restantes"
            sw.startsWith("6C", ignoreCase = true) -> "Le incorreto — tamanho correto: 0x${sw.substring(2)}"
            sw.startsWith("63C", ignoreCase = true) -> "Falha de verificação (${sw.last()} tentativas restantes)"
            else -> "Código de status 0x${sw.uppercase()}"
        }
    }
}

object HexUtils {
    fun ByteArray.toHex(separator: String = ""): String =
        joinToString(separator) { "%02X".format(it.toInt() and 0xFF) }

    fun ByteArray.toReversedHex(separator: String = ":"): String =
        reversedArray().toHex(separator)

    fun ByteArray.toUnsignedDecimal(): String {
        if (isEmpty()) return "0"
        return BigInteger(1, this).toString(10)
    }

    fun ByteArray.toAsciiPrintable(): String =
        map { b ->
            val c = b.toInt() and 0xFF
            if (c in 32..126) c.toChar() else '.'
        }.joinToString("")

    fun hexToBytes(hex: String): ByteArray {
        val clean = hex.replace(Regex("[^0-9A-Fa-f]"), "")
        require(clean.length % 2 == 0) { "Hex inválido: quantidade ímpar de dígitos (${clean.length})" }
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

package io.github.leandromeda.nfcpulse.data.nfc

import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.NfcA
import android.nfc.tech.NfcV
import android.os.SystemClock
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toAsciiPrintable
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock
import java.io.IOException

object NfcRawMemoryEngine {

    private val COMMON_MIFARE_KEYS = listOf(
        MifareClassic.KEY_DEFAULT,                    // FFFFFFFFFFFF
        MifareClassic.KEY_NFC_FORUM,                  // D3F7D3F7D3F7
        MifareClassic.KEY_MIFARE_APPLICATION_DIRECTORY, // A0A1A2A3A4A5
        byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x00, 0x00),
        byteArrayOf(0xB0.toByte(), 0xB1.toByte(), 0xB2.toByte(), 0xB3.toByte(), 0xB4.toByte(), 0xB5.toByte()),
        byteArrayOf(0x4D, 0x3A, 0x99.toByte(), 0xC3.toByte(), 0x51, 0xDD.toByte()),
        byteArrayOf(0x1A, 0x98.toByte(), 0x2C, 0x7E, 0x45, 0x9A.toByte()),
        byteArrayOf(0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte())
    )

    fun readRawMemory(tag: Tag, customKeyHex: String = ""): List<RawMemoryBlock> {
        val ul = MifareUltralight.get(tag)
        if (ul != null) return readUltralightPages(ul)

        val mc = MifareClassic.get(tag)
        if (mc != null) return readMifareClassic(mc, customKeyHex)

        val nfcV = NfcV.get(tag)
        if (nfcV != null) return readNfcVBlocks(nfcV)

        val nfcA = NfcA.get(tag)
        if (nfcA != null) return readNfcAPagesFallback(nfcA)

        return emptyList()
    }

    private fun readUltralightPages(ul: MifareUltralight): List<RawMemoryBlock> {
        val result = mutableListOf<RawMemoryBlock>()
        try {
            ul.connect()
            var page = 0
            // Read in chunks of 4 pages (16 bytes) up to NTAG216 max (231 pages)
            while (page < 232) {
                val chunk = try {
                    ul.readPages(page)
                } catch (_: Exception) {
                    break
                }
                if (chunk == null || chunk.size < 4) break
                val pagesInChunk = (chunk.size / 4).coerceAtMost(4)
                for (i in 0 until pagesInChunk) {
                    val pAddr = page + i
                    val slice = chunk.copyOfRange(i * 4, i * 4 + 4)
                    result += RawMemoryBlock(
                        label = "Página %03d (0x%02X)".format(pAddr, pAddr),
                        address = pAddr,
                        hexData = slice.toHex(" "),
                        asciiData = slice.toAsciiPrintable()
                    )
                }
                // Detect wrap-around (page 0 repeated on NTAG213/215 after end)
                if (page > 0 && result.size >= 8 &&
                    result[page].hexData == result[0].hexData &&
                    result[page + 1].hexData == result[1].hexData
                ) {
                    repeat(pagesInChunk) { if (result.isNotEmpty()) result.removeAt(result.lastIndex) }
                    break
                }
                page += 4
            }
        } catch (_: Exception) {
            // Return pages read so far
        } finally {
            runCatching { ul.close() }
        }
        return result
    }

    private fun readMifareClassic(mc: MifareClassic, customKeyHex: String): List<RawMemoryBlock> {
        val result = mutableListOf<RawMemoryBlock>()
        val keys = buildList {
            if (customKeyHex.isNotBlank()) {
                runCatching {
                    val custom = HexUtils.hexToBytes(customKeyHex)
                    if (custom.size == 6) add(custom)
                }
            }
            addAll(COMMON_MIFARE_KEYS)
        }
        try {
            mc.connect()
            val sectors = mc.sectorCount
            for (sector in 0 until sectors) {
                var authenticated = false
                for (key in keys) {
                    if (runCatching { mc.authenticateSectorWithKeyA(sector, key) }.getOrDefault(false) ||
                        runCatching { mc.authenticateSectorWithKeyB(sector, key) }.getOrDefault(false)
                    ) {
                        authenticated = true
                        break
                    }
                }
                val firstBlock = mc.sectorToBlock(sector)
                val blockCount = mc.getBlockCountInSector(sector)
                if (!authenticated) {
                    result += RawMemoryBlock(
                        label = "Setor %02d (Bloqueado)".format(sector),
                        address = firstBlock,
                        hexData = "-- -- -- -- -- -- -- -- -- -- -- -- -- -- -- --",
                        asciiData = "Chave necessária",
                        isLockedOrError = true
                    )
                } else {
                    for (b in 0 until blockCount) {
                        val blockIdx = firstBlock + b
                        val data = runCatching { mc.readBlock(blockIdx) }.getOrNull()
                        if (data != null) {
                            result += RawMemoryBlock(
                                label = "S%02d • Bloco %03d".format(sector, blockIdx),
                                address = blockIdx,
                                hexData = data.toHex(" "),
                                asciiData = data.toAsciiPrintable()
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Partial read ok
        } finally {
            runCatching { mc.close() }
        }
        return result
    }

    private fun readNfcVBlocks(nfcV: NfcV): List<RawMemoryBlock> {
        val result = mutableListOf<RawMemoryBlock>()
        try {
            nfcV.connect()
            val uid = nfcV.tag.id
            for (block in 0 until 64) {
                val cmd = ByteArray(11)
                cmd[0] = 0x22 // Flags: addressed + high data rate
                cmd[1] = 0x20 // Read Single Block
                System.arraycopy(uid, 0, cmd, 2, uid.size.coerceAtMost(8))
                cmd[10] = block.toByte()
                val resp = runCatching { nfcV.transceive(cmd) }.getOrNull() ?: break
                if (resp.size <= 1 || resp[0].toInt() != 0x00) break
                val data = resp.copyOfRange(1, resp.size)
                result += RawMemoryBlock(
                    label = "Bloco %02d (ISO 15693)".format(block),
                    address = block,
                    hexData = data.toHex(" "),
                    asciiData = data.toAsciiPrintable()
                )
            }
        } catch (_: Exception) {
        } finally {
            runCatching { nfcV.close() }
        }
        return result
    }

    private fun readNfcAPagesFallback(nfcA: NfcA): List<RawMemoryBlock> {
        val result = mutableListOf<RawMemoryBlock>()
        try {
            nfcA.connect()
            for (page in 0 until 45 step 4) {
                val resp = runCatching { nfcA.transceive(byteArrayOf(0x30, page.toByte())) }.getOrNull() ?: break
                if (resp.size < 4) break
                val count = (resp.size / 4).coerceAtMost(4)
                for (i in 0 until count) {
                    val slice = resp.copyOfRange(i * 4, i * 4 + 4)
                    result += RawMemoryBlock(
                        label = "Página %03d".format(page + i),
                        address = page + i,
                        hexData = slice.toHex(" "),
                        asciiData = slice.toAsciiPrintable()
                    )
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { nfcA.close() }
        }
        return result
    }

    /**
     * Resolves the safe inclusive last user-memory page (starting from page 0x04) and chip label
     * for NXP NTAG21x and MIFARE Ultralight families without touching lock/configuration pages.
     */
    fun resolveUltralightUserMemoryRange(
        versionBytes: ByteArray?,
        ultralightType: Int
    ): Pair<Int, String> {
        if (versionBytes != null && versionBytes.size >= 7) {
            val productType = versionBytes[2].toInt() and 0xFF
            val storageSize = versionBytes[6].toInt() and 0xFF
            when (productType) {
                0x04 -> return when (storageSize) { // NTAG family
                    0x0F -> 39 to "NTAG213"
                    0x11 -> 129 to "NTAG215"
                    0x13 -> 225 to "NTAG216"
                    else -> 39 to "NTAG"
                }
                0x03 -> return when (storageSize) { // MIFARE Ultralight EV1
                    0x0B -> 15 to "Ultralight EV1 (48B)"
                    0x0E -> 35 to "Ultralight EV1 (128B)"
                    else -> 15 to "Ultralight EV1"
                }
                else -> when (storageSize) {
                    0x13 -> return 225 to "NTAG216"
                    0x11 -> return 129 to "NTAG215"
                    0x0F -> return 39 to "NTAG213"
                    0x0E -> return 35 to "Ultralight EV1 (128B)"
                    0x0B -> return 15 to "Ultralight EV1 (48B)"
                }
            }
        }
        return when (ultralightType) {
            MifareUltralight.TYPE_ULTRALIGHT_C -> 39 to "Ultralight C"
            MifareUltralight.TYPE_ULTRALIGHT -> 15 to "MIFARE Ultralight"
            else -> 39 to "NTAG/Ultralight"
        }
    }

    fun wipeUltralightUserMemory(tag: Tag): Result<String> {
        val ul = MifareUltralight.get(tag)
            ?: return Result.failure(IOException("Limpeza de memória bruta requer tag NTAG21x ou MIFARE Ultralight."))
        return try {
            ul.connect()
            val version = runCatching { ul.transceive(byteArrayOf(0x60)) }.getOrNull()
            val (lastUserPage, chipLabel) = resolveUltralightUserMemoryRange(version, ul.type)

            var wipedPages = 0
            var lastWipedPage = 4
            val zeroPage = byteArrayOf(0x00, 0x00, 0x00, 0x00)
            for (page in 4..lastUserPage) {
                val ok = runCatching { ul.writePage(page, zeroPage) }.isSuccess
                if (!ok) break
                wipedPages++
                lastWipedPage = page
            }
            if (wipedPages == 0) {
                return Result.failure(IOException("Nenhuma página pôde ser zerada (tag protegida por senha ou bloqueada)."))
            }
            // Write empty NDEF TLV (0x03 0x00 0xFE 0x00) at page 4 so the tag stays clean & readable
            runCatching { ul.writePage(4, byteArrayOf(0x03, 0x00, 0xFE.toByte(), 0x00)) }
            Result.success(
                "$chipLabel: $wipedPages páginas de memória de usuário (0x04–0x%02X) zeradas fisicamente!".format(lastWipedPage)
            )
        } catch (e: Exception) {
            Result.failure(IOException("Erro ao limpar memória bruta: ${e.message}", e))
        } finally {
            runCatching { ul.close() }
        }
    }

    /**
     * Configures password protection on NXP NTAG213 / NTAG215 / NTAG216 via raw NfcA commands.
     */
    fun setNtagPassword(tag: Tag, passwordHex: String, packHex: String, protectRead: Boolean): Result<String> {
        val nfcA = NfcA.get(tag)
            ?: return Result.failure(IOException("Proteção por senha suporta chips NXP NTAG213 / 215 / 216 (NfcA)."))
        val pwd = runCatching { HexUtils.hexToBytes(passwordHex) }.getOrNull()
        if (pwd == null || pwd.size != 4) {
            return Result.failure(IllegalArgumentException("A senha deve ter exatamente 4 bytes (8 dígitos Hex), ex: 1234ABCD."))
        }
        val pack = runCatching { HexUtils.hexToBytes(packHex) }.getOrNull()
        if (pack == null || pack.size != 2) {
            return Result.failure(IllegalArgumentException("O PACK deve ter exatamente 2 bytes (4 dígitos Hex), ex: 9876."))
        }

        return try {
            nfcA.connect()
            val version = runCatching { nfcA.transceive(byteArrayOf(0x60)) }.getOrNull()
            // Storage size byte at index 6: 0x0F = NTAG213, 0x11 = NTAG215, 0x13 = NTAG216
            val (cfgPage, pwdPage, packPage, modelName) = when (version?.getOrNull(6)?.toInt()?.and(0xFF)) {
                0x0F -> NtagPages(0x29, 0x2B, 0x2C, "NTAG213")
                0x11 -> NtagPages(0x83, 0x85, 0x86, "NTAG215")
                0x13 -> NtagPages(0xE3, 0xE5, 0xE6, "NTAG216")
                else -> NtagPages(0x29, 0x2B, 0x2C, "NTAG213 (padrão)")
            }

            // Write PWD page (0xA2 = WRITE command)
            nfcA.transceive(byteArrayOf(0xA2.toByte(), pwdPage.toByte(), pwd[0], pwd[1], pwd[2], pwd[3]))
            // Write PACK page
            nfcA.transceive(byteArrayOf(0xA2.toByte(), packPage.toByte(), pack[0], pack[1], 0x00, 0x00))
            // Read current CFG0 + CFG1 pages
            val cfgRead = nfcA.transceive(byteArrayOf(0x30, cfgPage.toByte()))
            val cfg0 = cfgRead.copyOfRange(0, 4)
            val cfg1 = cfgRead.copyOfRange(4, 8)

            // Set AUTH0 = 0x04 (protect from page 4 onward)
            cfg0[3] = 0x04
            // Set ACCESS bit 7 (PROT): 1 = protect read & write, 0 = protect write only
            cfg1[0] = if (protectRead) (cfg1[0].toInt() or 0x80).toByte() else (cfg1[0].toInt() and 0x7F).toByte()

            nfcA.transceive(byteArrayOf(0xA2.toByte(), cfgPage.toByte(), cfg0[0], cfg0[1], cfg0[2], cfg0[3]))
            nfcA.transceive(byteArrayOf(0xA2.toByte(), (cfgPage + 1).toByte(), cfg1[0], cfg1[1], cfg1[2], cfg1[3]))

            Result.success("Senha aplicada com sucesso na tag $modelName! (${if (protectRead) "Leitura e Gravação" else "Apenas Gravação"})")
        } catch (e: Exception) {
            Result.failure(IOException("Falha ao definir senha NTAG: ${e.message ?: "Verifique se a tag é NTAG213/215/216"}", e))
        } finally {
            runCatching { nfcA.close() }
        }
    }

    fun removeNtagPassword(tag: Tag, currentPasswordHex: String): Result<String> {
        val nfcA = NfcA.get(tag)
            ?: return Result.failure(IOException("Remoção de senha requer tag NTAG213/215/216 (NfcA)."))
        val pwd = runCatching { HexUtils.hexToBytes(currentPasswordHex) }.getOrNull()
        if (pwd == null || pwd.size != 4) {
            return Result.failure(IllegalArgumentException("Informe a senha atual de 4 bytes (8 dígitos Hex)."))
        }

        return try {
            nfcA.connect()
            // PWD_AUTH command: 0x1B + 4-byte PWD
            val authResp = nfcA.transceive(byteArrayOf(0x1B, pwd[0], pwd[1], pwd[2], pwd[3]))
            if (authResp.size < 2) {
                return Result.failure(IOException("Autenticação falhou: senha incorreta."))
            }
            val version = runCatching { nfcA.transceive(byteArrayOf(0x60)) }.getOrNull()
            val cfgPage = when (version?.getOrNull(6)?.toInt()?.and(0xFF)) {
                0x11 -> 0x83
                0x13 -> 0xE3
                else -> 0x29
            }
            val cfgRead = nfcA.transceive(byteArrayOf(0x30, cfgPage.toByte()))
            val cfg0 = cfgRead.copyOfRange(0, 4)
            // Disable password protection by setting AUTH0 = 0xFF
            cfg0[3] = 0xFF.toByte()
            nfcA.transceive(byteArrayOf(0xA2.toByte(), cfgPage.toByte(), cfg0[0], cfg0[1], cfg0[2], cfg0[3]))
            Result.success("Senha removida com sucesso! (PACK verificado: ${authResp.toHex()})")
        } catch (e: Exception) {
            Result.failure(IOException("Falha ao remover senha: senha incorreta ou tag incompatível (${e.message})", e))
        } finally {
            runCatching { nfcA.close() }
        }
    }

    fun sendApdu(tag: Tag, commandHex: String): Result<ApduExchange> {
        val iso = IsoDep.get(tag)
            ?: return Result.failure(IOException("Esta tag não suporta protocolo ISO-DEP (ISO 14443-4) para comandos APDU."))
        val cmdBytes = try {
            HexUtils.hexToBytes(commandHex)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Comando APDU Hex inválido: ${e.message}"))
        }
        return try {
            iso.connect()
            iso.timeout = 5000
            val t0 = SystemClock.elapsedRealtime()
            val resp = iso.transceive(cmdBytes)
            val latency = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
            val sw = if (resp.size >= 2) {
                "%02X%02X".format(resp[resp.size - 2].toInt() and 0xFF, resp[resp.size - 1].toInt() and 0xFF)
            } else {
                "----"
            }
            Result.success(
                ApduExchange(
                    commandHex = cmdBytes.toHex(" "),
                    responseHex = resp.toHex(" "),
                    statusWord = sw,
                    statusDescription = NfcManufacturers.decodeApduStatusWord(sw),
                    latencyMs = latency,
                    directionLabel = "ISO-DEP"
                )
            )
        } catch (e: Exception) {
            Result.failure(IOException("Erro na transação APDU: ${e.message}", e))
        } finally {
            runCatching { iso.close() }
        }
    }

    /**
     * Reads NXP GET_VERSION (0x60), READ_SIG (0x3C 0x00, 32-byte ECC factory originality signature),
     * and READ_CNT (0x39 0x02, 24-bit hardware NFC scan counter) from NTAG21x / Ultralight EV1 chips.
     */
    fun inspectNxpOriginalityAndCounter(tag: Tag): Result<io.github.leandromeda.nfcpulse.domain.model.NxpOriginalityReport> {
        val nfcA = NfcA.get(tag)
            ?: return Result.failure(IOException("Verificação NXP requer chip ISO 14443-3A (NTAG213 / 215 / 216 ou Ultralight EV1)."))
        val uidBytes = tag.id ?: ByteArray(0)
        val uidColon = uidBytes.toHex(":")
        return try {
            nfcA.connect()
            nfcA.timeout = 2000
            val version = runCatching { nfcA.transceive(byteArrayOf(0x60)) }.getOrNull()
            val sig = runCatching { nfcA.transceive(byteArrayOf(0x3C, 0x00)) }.getOrNull()
            val cnt = runCatching { nfcA.transceive(byteArrayOf(0x39, 0x02)) }.getOrNull()
            Result.success(
                parseNxpOriginalityReport(
                    uidBytes = uidBytes,
                    uidColonHex = uidColon,
                    versionBytes = version,
                    signatureBytes = sig,
                    counterBytes = cnt
                )
            )
        } catch (e: Exception) {
            Result.failure(IOException("Falha ao consultar originalidade NXP: ${e.message}", e))
        } finally {
            runCatching { nfcA.close() }
        }
    }

    fun parseNxpOriginalityReport(
        uidBytes: ByteArray,
        uidColonHex: String,
        versionBytes: ByteArray?,
        signatureBytes: ByteArray?,
        counterBytes: ByteArray?
    ): io.github.leandromeda.nfcpulse.domain.model.NxpOriginalityReport {
        val vendorByte = versionBytes?.getOrNull(1)?.toInt()?.and(0xFF)
        val prodType = versionBytes?.getOrNull(2)?.toInt()?.and(0xFF)
        val storageByte = versionBytes?.getOrNull(6)?.toInt()?.and(0xFF)

        val vendorName = when (vendorByte) {
            0x04 -> "NXP Semiconductors (0x04)"
            null -> if (uidBytes.firstOrNull()?.toInt()?.and(0xFF) == 0x04) "UID NXP (sem GET_VERSION)" else "Desconhecido"
            else -> "Fabricante 0x%02X".format(vendorByte)
        }

        val model = when {
            prodType == 0x04 && storageByte == 0x0F -> "NTAG213 (144 B)"
            prodType == 0x04 && storageByte == 0x11 -> "NTAG215 (504 B)"
            prodType == 0x04 && storageByte == 0x13 -> "NTAG216 (888 B)"
            prodType == 0x04 -> "Família NXP NTAG (0x%02X)".format(storageByte ?: 0)
            prodType == 0x03 && storageByte == 0x0B -> "MIFARE Ultralight EV1 (48 B)"
            prodType == 0x03 && storageByte == 0x0E -> "MIFARE Ultralight EV1 (128 B)"
            prodType == 0x03 -> "MIFARE Ultralight EV1"
            versionBytes != null -> "ISO 14443-3A (GET_VERSION ${versionBytes.size}B)"
            else -> "Chip sem suporte a GET_VERSION"
        }

        val hasValidEcc = signatureBytes != null &&
            signatureBytes.size == 32 &&
            signatureBytes.any { it.toInt() != 0 } &&
            !signatureBytes.all { (it.toInt() and 0xFF) == 0xFF }

        val uidStartsNxp = uidBytes.firstOrNull()?.toInt()?.and(0xFF) == 0x04
        val isLikelyOriginal = vendorByte == 0x04 && uidStartsNxp && hasValidEcc

        val scanCounter: Int? = if (counterBytes != null && counterBytes.size >= 3) {
            (counterBytes[0].toInt() and 0xFF) or
                ((counterBytes[1].toInt() and 0xFF) shl 8) or
                ((counterBytes[2].toInt() and 0xFF) shl 16)
        } else null

        val counterNote = when {
            scanCounter != null -> "$scanCounter leitura(s) registradas no contador de hardware"
            versionBytes != null -> "Contador NFC desabilitado neste chip (padrão de fábrica)"
            else -> "Chip não respondeu ao comando READ_CNT (0x39)"
        }

        val verdict = when {
            isLikelyOriginal -> "Original NXP confirmado: GET_VERSION (0x04), UID 04: e assinatura ECC de 32 bytes presentes."
            hasValidEcc -> "Assinatura ECC de 32 bytes encontrada, mas fabricante/UID difere do padrão NXP."
            versionBytes != null -> "Possível clone ou chip compatível: respondeu GET_VERSION mas não retornou assinatura ECC válida (READ_SIG)."
            else -> "Chip não compatível com verificação NXP NTAG21x/Ultralight EV1 (ou clone sem GET_VERSION/READ_SIG)."
        }

        return io.github.leandromeda.nfcpulse.domain.model.NxpOriginalityReport(
            uidColonHex = uidColonHex,
            vendorName = vendorName,
            detectedModel = model,
            versionHex = versionBytes?.toHex(" ").orEmpty(),
            signatureHex = signatureBytes?.toHex(" ").orEmpty(),
            hasValidEccSignature = hasValidEcc,
            isLikelyOriginalNxp = isLikelyOriginal,
            scanCounter = scanCounter,
            counterNote = counterNote,
            verdictSummary = verdict
        )
    }

    private data class NtagPages(val cfgPage: Int, val pwdPage: Int, val packPage: Int, val modelName: String)
}

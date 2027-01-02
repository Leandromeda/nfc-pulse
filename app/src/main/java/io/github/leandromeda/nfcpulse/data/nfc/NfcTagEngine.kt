package io.github.leandromeda.nfcpulse.data.nfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.nfc.tech.NfcA
import android.nfc.tech.NfcB
import android.nfc.tech.NfcF
import android.nfc.tech.NfcV
import android.os.SystemClock
import android.util.Base64
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toReversedHex
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toUnsignedDecimal
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo
import java.io.IOException

object NfcTagEngine {

    fun inspectTag(
        tag: Tag,
        includeRawMemory: Boolean = false,
        fallbackNdefMessages: List<NdefMessage> = emptyList()
    ): ScannedTagInfo {
        val startMs = SystemClock.elapsedRealtime()
        val uid = tag.id ?: ByteArray(0)
        val techs = tag.techList.map { it.substringAfterLast('.') }

        var atqa = ""
        var sakInt: Int? = null
        var historicalBytes = ""
        var dsfId = ""
        var ultralightType: Int? = null
        var classicSize: Int? = null

        runCatching {
            NfcA.get(tag)?.let { nfcA ->
                atqa = nfcA.atqa?.toHex() ?: ""
                sakInt = nfcA.sak.toInt() and 0xFF
            }
            NfcB.get(tag)?.let { nfcB ->
                historicalBytes = nfcB.applicationData?.toHex(" ") ?: ""
            }
            IsoDep.get(tag)?.let { iso ->
                val hb = iso.historicalBytes ?: iso.hiLayerResponse
                if (hb != null && hb.isNotEmpty()) {
                    historicalBytes = hb.toHex(" ")
                }
            }
            NfcV.get(tag)?.let { nfcV ->
                dsfId = "0x%02X".format(nfcV.dsfId.toInt() and 0xFF)
            }
            MifareUltralight.get(tag)?.let { ul ->
                ultralightType = ul.type
            }
            MifareClassic.get(tag)?.let { mc ->
                classicSize = mc.size
            }
        }

        var isNdefFormatted = false
        var isWritable = false
        var canMakeReadOnly = false
        var maxSize = 0
        var usedSize = 0
        var ndefType = ""
        var rawNdefBytes: ByteArray? = null
        var ndefMessage: NdefMessage? = null

        val ndef = runCatching { Ndef.get(tag) }.getOrNull()
        if (ndef != null) {
            isNdefFormatted = true
            isWritable = runCatching { ndef.isWritable }.getOrDefault(false)
            // canMakeReadOnly() performs an IPC call that throws TagLostException if the user
            // moved the phone away while selecting NFCitto in the Android chooser!
            canMakeReadOnly = runCatching { ndef.canMakeReadOnly() }.getOrDefault(false)
            maxSize = runCatching { ndef.maxSize }.getOrDefault(0)
            ndefType = runCatching { ndef.type ?: "" }.getOrDefault("")
            try {
                ndef.connect()
                ndefMessage = ndef.ndefMessage ?: ndef.cachedNdefMessage
            } catch (_: Exception) {
                ndefMessage = runCatching { ndef.cachedNdefMessage }.getOrNull()
            } finally {
                runCatching { ndef.close() }
            }
        }

        if (ndefMessage == null && fallbackNdefMessages.isNotEmpty()) {
            ndefMessage = fallbackNdefMessages.first()
            isNdefFormatted = true
        }
        if (ndefMessage != null) {
            rawNdefBytes = ndefMessage.toByteArray()
            usedSize = rawNdefBytes.size
        }

        val isFormatable = runCatching { NdefFormatable.get(tag) != null }.getOrDefault(false)
        val manufacturer = NfcManufacturers.identifyManufacturer(uid, techs)
        val chipModel = NfcManufacturers.identifyChipModel(
            technologies = techs,
            sak = sakInt,
            atqaHex = atqa,
            maxNdefSize = maxSize,
            ultralightType = ultralightType,
            mifareClassicSize = classicSize
        )

        val rawMemory = if (includeRawMemory) {
            runCatching { NfcRawMemoryEngine.readRawMemory(tag) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)

        return ScannedTagInfo(
            uidHex = uid.toHex(),
            uidColonHex = uid.toHex(":"),
            uidDecimal = uid.toUnsignedDecimal(),
            uidReversedHex = uid.toReversedHex(":"),
            manufacturer = manufacturer,
            chipModel = chipModel,
            technologies = techs,
            atqa = if (atqa.isNotEmpty()) "0x$atqa" else "",
            sak = sakInt?.let { "0x%02X".format(it) } ?: "",
            historicalBytes = historicalBytes,
            dsfId = dsfId,
            isNdefFormatted = isNdefFormatted,
            isNdefFormatable = isFormatable,
            isWritable = isWritable,
            canMakeReadOnly = canMakeReadOnly,
            maxNdefSizeBytes = maxSize,
            usedNdefSizeBytes = usedSize,
            ndefType = ndefType,
            records = NdefCodec.parseMessage(ndefMessage),
            rawMemory = rawMemory,
            rawNdefBase64 = rawNdefBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) },
            scanLatencyMs = latency,
            scannedAtMillis = System.currentTimeMillis()
        )
    }

    data class WriteTagResult(
        val bytesWritten: Int,
        val maxSizeBytes: Int,
        val verified: Boolean
    )

    fun writeDrafts(tag: Tag, drafts: List<RecordDraft>): Result<Int> =
        writeDraftsDetailed(tag, drafts).map { it.bytesWritten }

    fun writeDraftsDetailed(tag: Tag, drafts: List<RecordDraft>): Result<WriteTagResult> {
        val message = try {
            NdefCodec.buildMessage(drafts)
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return writeMessageDetailed(tag, message)
    }

    fun writeMessage(tag: Tag, message: NdefMessage): Result<Int> =
        writeMessageDetailed(tag, message).map { it.bytesWritten }

    fun writeMessageDetailed(tag: Tag, message: NdefMessage): Result<WriteTagResult> {
        val bytes = message.toByteArray()
        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) {
                    return Result.failure(IOException("Esta tag está protegida como somente leitura."))
                }
                val maxSize = ndef.maxSize
                if (bytes.size > maxSize) {
                    return Result.failure(
                        IOException("Mensagem (${bytes.size} B) excede a capacidade da tag ($maxSize B).")
                    )
                }
                ndef.writeNdefMessage(message)
                // Read-back verification while tag is still in RF field
                val verified = runCatching {
                    ndef.ndefMessage?.toByteArray()?.contentEquals(bytes) == true
                }.getOrDefault(false)
                Result.success(WriteTagResult(bytesWritten = bytes.size, maxSizeBytes = maxSize, verified = verified))
            } catch (e: Exception) {
                Result.failure(IOException("Falha ao gravar NDEF: ${e.message ?: "Tag removida cedo demais"}", e))
            } finally {
                runCatching { ndef.close() }
            }
        }

        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            return try {
                formatable.connect()
                formatable.format(message)
                Result.success(WriteTagResult(bytesWritten = bytes.size, maxSizeBytes = 0, verified = true))
            } catch (e: Exception) {
                Result.failure(IOException("Falha ao formatar e gravar tag: ${e.message}", e))
            } finally {
                runCatching { formatable.close() }
            }
        }

        return Result.failure(IOException("Esta tag não suporta gravação ou formatação NDEF."))
    }

    fun eraseTag(tag: Tag): Result<String> {
        val emptyMsg = NdefMessage(arrayOf(NdefRecord(NdefRecord.TNF_EMPTY, ByteArray(0), ByteArray(0), ByteArray(0))))
        val isAlreadyNdef = Ndef.get(tag) != null
        return writeMessage(tag, emptyMsg).map {
            if (isAlreadyNdef) {
                "Tag apagada com sucesso (registro NDEF vazio gravado)."
            } else {
                "Tag virgem formatada para o padrão NDEF com sucesso!"
            }
        }
    }

    fun formatTag(tag: Tag): Result<String> = eraseTag(tag)

    fun lockTagReadOnly(tag: Tag): Result<String> {
        val ndef = Ndef.get(tag)
            ?: return Result.failure(IOException("Apenas tags formatadas em NDEF podem ser bloqueadas em modo somente leitura."))
        return try {
            ndef.connect()
            if (!ndef.isWritable) {
                return Result.success("Esta tag já está bloqueada em modo somente leitura.")
            }
            if (!ndef.canMakeReadOnly()) {
                return Result.failure(IOException("Este tipo de tag não permite bloqueio permanente via NDEF."))
            }
            val locked = ndef.makeReadOnly()
            if (locked) {
                Result.success("Tag bloqueada permanentemente como somente leitura!")
            } else {
                Result.failure(IOException("A tag recusou o comando de bloqueio permanente."))
            }
        } catch (e: Exception) {
            Result.failure(IOException("Erro ao bloquear tag: ${e.message}", e))
        } finally {
            runCatching { ndef.close() }
        }
    }

    fun runSignalBenchmark(tag: Tag): Result<String> {
        val nfcA = NfcA.get(tag)
        val iso = IsoDep.get(tag)
        val nfcV = NfcV.get(tag)
        val samples = mutableListOf<Long>()
        try {
            when {
                iso != null -> {
                    iso.connect()
                    val cmd = HexUtils.hexToBytes("00A4040007D276000085010100")
                    repeat(8) {
                        val t0 = SystemClock.elapsedRealtimeNanos()
                        runCatching { iso.transceive(cmd) }
                        samples += (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000L
                    }
                    iso.close()
                }
                nfcA != null -> {
                    nfcA.connect()
                    // READ page 0 command (0x30 0x00) for Type 2 tags, or simple reconnect timing
                    val cmd = byteArrayOf(0x30, 0x00)
                    repeat(10) {
                        val t0 = SystemClock.elapsedRealtimeNanos()
                        val ok = runCatching { nfcA.transceive(cmd) }.isSuccess
                        val elapsed = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000L
                        if (ok) samples += elapsed.coerceAtLeast(1L)
                    }
                    nfcA.close()
                }
                nfcV != null -> {
                    nfcV.connect()
                    val cmd = byteArrayOf(0x02, 0x20, 0x00)
                    repeat(8) {
                        val t0 = SystemClock.elapsedRealtimeNanos()
                        runCatching { nfcV.transceive(cmd) }
                        samples += ((SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000L).coerceAtLeast(1L)
                    }
                    nfcV.close()
                }
            }
        } catch (e: Exception) {
            return Result.failure(IOException("Falha no benchmark: mantenha a tag firme sobre a antena. (${e.message})"))
        }

        if (samples.isEmpty()) {
            return Result.success("Tag detectada com sucesso (UID ${tag.id?.toHex(":") ?: "—"}), mas não respondeu a leitura de bloco bruto para telemetria.")
        }
        val avg = samples.average()
        val min = samples.min()
        val max = samples.max()
        val quality = when {
            avg <= 8.0 -> "Excelente (Acoplamento forte)"
            avg <= 20.0 -> "Muito Bom"
            avg <= 45.0 -> "Moderado"
            else -> "Instável (aproxime melhor da antena)"
        }
        return Result.success(
            "Qualidade do Sinal: $quality\n" +
                "Amostras: ${samples.size} transações RF\n" +
                "Latência Média: %.1f ms (Mín: %d ms | Máx: %d ms)".format(avg, min, max)
        )
    }
}

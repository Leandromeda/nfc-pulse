package io.github.leandromeda.nfcpulse.data.nfc

import android.nfc.cardemulation.HostApduService
import android.os.Bundle
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.HceProfile
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets

/**
 * Shared live controller between UI/ViewModel and Android's HostApduService.
 * Implements a spec-compliant NFC Forum Type 4 Tag (AID D2760000850101) AND a custom AID (F04E464350554C5345).
 */
object HceController {
    private val _isEnabled = MutableStateFlow(false)
    val isEnabled = _isEnabled.asStateFlow()

    private val _activeProfile = MutableStateFlow<HceProfile?>(null)
    val activeProfile = _activeProfile.asStateFlow()

    private val _apduEvents = MutableSharedFlow<ApduExchange>(extraBufferCapacity = 64)
    val apduEvents = _apduEvents.asSharedFlow()

    @Volatile
    var ndefFileBytes: ByteArray = buildNdefFile(
        NdefCodec.buildMessage(
            listOf(
                RecordDraft(
                    kind = io.github.leandromeda.nfcpulse.domain.model.RecordKind.URL,
                    primaryValue = "https://github.com/Leandromeda"
                )
            )
        ).toByteArray()
    )
        private set

    @Volatile
    var customAidPayload: ByteArray = "NFC PULSE HCE".toByteArray(StandardCharsets.UTF_8)
        private set

    fun setEnabled(enabled: Boolean) {
        _isEnabled.value = enabled
    }

    fun updateActiveProfile(profile: HceProfile?) {
        _activeProfile.value = profile
        if (profile == null) return
        if (profile.mode == "CUSTOM_AID") {
            customAidPayload = runCatching {
                if (profile.customHexPayload.isNotBlank()) HexUtils.hexToBytes(profile.customHexPayload)
                else profile.primaryValue.toByteArray(StandardCharsets.UTF_8)
            }.getOrElse { profile.primaryValue.toByteArray(StandardCharsets.UTF_8) }
        } else {
            val draft = RecordDraft(
                kind = profile.recordKind,
                primaryValue = profile.primaryValue,
                secondaryValue = profile.secondaryValue
            )
            val msgBytes = runCatching { NdefCodec.buildMessage(listOf(draft)).toByteArray() }
                .getOrElse { android.nfc.NdefMessage(arrayOf(NdefCodec.createTextRecord("NFC Pulse"))).toByteArray() }
            ndefFileBytes = buildNdefFile(msgBytes)
        }
    }

    fun updateActiveDrafts(label: String, drafts: List<RecordDraft>) {
        if (drafts.isEmpty()) return
        val msgBytes = runCatching { NdefCodec.buildMessage(drafts).toByteArray() }
            .getOrElse { android.nfc.NdefMessage(arrayOf(NdefCodec.createTextRecord("NFC Pulse"))).toByteArray() }
        ndefFileBytes = buildNdefFile(msgBytes)
        _activeProfile.value = HceProfile(
            id = "writer_live_emulation",
            name = label,
            mode = "TYPE4_NDEF",
            recordKind = drafts.first().kind,
            primaryValue = "${drafts.size} registro(s) • ${msgBytes.size} B",
            isActive = true
        )
        _isEnabled.value = true
    }

    fun emitLog(cmd: ByteArray, resp: ByteArray, label: String) {
        val sw = if (resp.size >= 2) {
            "%02X%02X".format(resp[resp.size - 2].toInt() and 0xFF, resp[resp.size - 1].toInt() and 0xFF)
        } else "----"
        _apduEvents.tryEmit(
            ApduExchange(
                commandHex = cmd.toHex(" "),
                responseHex = resp.toHex(" "),
                statusWord = sw,
                statusDescription = NfcManufacturers.decodeApduStatusWord(sw),
                directionLabel = label
            )
        )
    }

    private fun buildNdefFile(ndefMessageBytes: ByteArray): ByteArray {
        val len = ndefMessageBytes.size
        val out = ByteArray(2 + len)
        out[0] = ((len shr 8) and 0xFF).toByte()
        out[1] = (len and 0xFF).toByte()
        System.arraycopy(ndefMessageBytes, 0, out, 2, len)
        return out
    }
}

class NfcPulseHceService : HostApduService() {

    private var selectedFile: SelectedFile = SelectedFile.NONE

    private enum class SelectedFile {
        NONE, CC_FILE, NDEF_FILE, CUSTOM_APP
    }

    companion object {
        private val SW_OK = byteArrayOf(0x90.toByte(), 0x00)
        private val SW_FILE_NOT_FOUND = byteArrayOf(0x6A.toByte(), 0x82.toByte())
        private val SW_INS_NOT_SUPPORTED = byteArrayOf(0x6D.toByte(), 0x00)
        private val SW_CONDITIONS_NOT_SATISFIED = byteArrayOf(0x69.toByte(), 0x85.toByte())

        // NFC Forum Type 4 Tag Capability Container (15 bytes):
        // CCLEN=000F, Version=2.0 (20), MLe=00FF, MLc=00FF, NDEF TLV (04 06 E104 1000 00 FF)
        private val CC_FILE = byteArrayOf(
            0x00, 0x0F,
            0x20,
            0x00, 0xFF.toByte(),
            0x00, 0xFF.toByte(),
            0x04, 0x06,
            0xE1.toByte(), 0x04,
            0x10, 0x00, // Max NDEF size 4096 bytes
            0x00,       // Read access: granted without security
            0xFF.toByte() // Write access: read-only emulation
        )

        private val SELECT_NDEF_APP = HexUtils.hexToBytes("00A4040007D276000085010100")
        private val SELECT_NDEF_APP_NO_LE = HexUtils.hexToBytes("00A4040007D2760000850101")
        private val SELECT_CUSTOM_APP = HexUtils.hexToBytes("00A4040009F04E464350554C5345")
        private val SELECT_CC_FILE = HexUtils.hexToBytes("00A4000C02E103")
        private val SELECT_NDEF_FILE = HexUtils.hexToBytes("00A4000C02E104")
    }

    override fun processCommandApdu(commandApdu: ByteArray?, extras: Bundle?): ByteArray {
        if (commandApdu == null || commandApdu.isEmpty()) return SW_INS_NOT_SUPPORTED
        if (!HceController.isEnabled.value) {
            HceController.emitLog(commandApdu, SW_CONDITIONS_NOT_SATISFIED, "HCE Pausado")
            return SW_CONDITIONS_NOT_SATISFIED
        }

        // 1. SELECT NDEF Tag Application (NFC Forum Type 4)
        if (commandApdu.contentEquals(SELECT_NDEF_APP) || commandApdu.contentEquals(SELECT_NDEF_APP_NO_LE)) {
            selectedFile = SelectedFile.NONE
            HceController.emitLog(commandApdu, SW_OK, "HCE SELECT NDEF APP")
            return SW_OK
        }

        // 2. SELECT Custom NFC Pulse AID
        if (commandApdu.size >= SELECT_CUSTOM_APP.size &&
            commandApdu.copyOfRange(0, SELECT_CUSTOM_APP.size).contentEquals(SELECT_CUSTOM_APP)
        ) {
            selectedFile = SelectedFile.CUSTOM_APP
            val resp = HceController.customAidPayload + SW_OK
            HceController.emitLog(commandApdu, resp, "HCE SELECT CUSTOM AID")
            return resp
        }

        // 3. SELECT Capability Container (E103)
        if (commandApdu.contentEquals(SELECT_CC_FILE)) {
            selectedFile = SelectedFile.CC_FILE
            HceController.emitLog(commandApdu, SW_OK, "HCE SELECT CC (E103)")
            return SW_OK
        }

        // 4. SELECT NDEF File (E104)
        if (commandApdu.contentEquals(SELECT_NDEF_FILE)) {
            selectedFile = SelectedFile.NDEF_FILE
            HceController.emitLog(commandApdu, SW_OK, "HCE SELECT NDEF (E104)")
            return SW_OK
        }

        // 5. READ BINARY (CLA=00, INS=B0, P1=offsetHi, P2=offsetLo, Le=length)
        if (commandApdu.size >= 5 && commandApdu[0] == 0x00.toByte() && commandApdu[1] == 0xB0.toByte()) {
            val offset = ((commandApdu[2].toInt() and 0xFF) shl 8) or (commandApdu[3].toInt() and 0xFF)
            val length = commandApdu[4].toInt() and 0xFF
            val source = when (selectedFile) {
                SelectedFile.CC_FILE -> CC_FILE
                SelectedFile.NDEF_FILE -> HceController.ndefFileBytes
                SelectedFile.CUSTOM_APP -> HceController.customAidPayload
                SelectedFile.NONE -> {
                    HceController.emitLog(commandApdu, SW_FILE_NOT_FOUND, "HCE READ (sem arquivo)")
                    return SW_FILE_NOT_FOUND
                }
            }
            if (offset >= source.size) {
                HceController.emitLog(commandApdu, SW_FILE_NOT_FOUND, "HCE READ (offset inválido)")
                return SW_FILE_NOT_FOUND
            }
            val safeLen = length.coerceAtMost(source.size - offset).coerceAtLeast(0)
            val slice = source.copyOfRange(offset, offset + safeLen)
            val resp = slice + SW_OK
            HceController.emitLog(commandApdu, resp, "HCE READ BINARY ($safeLen B)")
            return resp
        }

        // Fallback: if custom app is selected, echo payload on any APDU
        if (selectedFile == SelectedFile.CUSTOM_APP) {
            val resp = HceController.customAidPayload + SW_OK
            HceController.emitLog(commandApdu, resp, "HCE CUSTOM RESP")
            return resp
        }

        HceController.emitLog(commandApdu, SW_FILE_NOT_FOUND, "HCE Desconhecido")
        return SW_FILE_NOT_FOUND
    }

    override fun onDeactivated(reason: Int) {
        selectedFile = SelectedFile.NONE
    }
}

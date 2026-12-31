package io.github.leandromeda.nfcpulse.data.nfc

import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Build
import java.io.File

enum class CapabilitySupport {
    SUPPORTED,
    PARTIAL_OR_CONDITIONAL,
    UNSUPPORTED_HARDWARE_LIMIT
}

data class NfcCapabilityItem(
    val title: String,
    val status: CapabilitySupport,
    val explanation: String,
    val workaround: String? = null
)

data class DeviceNfcHardwareReport(
    val deviceModel: String,
    val androidVersion: String,
    val hasNfcHardware: Boolean,
    val isNfcEnabled: Boolean,
    val controllerFamily: String,
    val hasNxpMifareClassic: Boolean,
    val hasHce: Boolean,
    val hasHceF: Boolean,
    val hasOffHostEse: Boolean,
    val hasOffHostUicc: Boolean,
    val supportsSecureNfc: Boolean,
    val isSecureNfcEnabled: Boolean,
    val supportsObserveMode: Boolean,
    val hasBle: Boolean,
    val hasUsbHost: Boolean,
    val capabilities: List<NfcCapabilityItem>
)

object NfcHardwareDiagnostics {

    fun inspectDevice(context: Context): DeviceNfcHardwareReport {
        val pm = context.packageManager
        val adapter = NfcAdapter.getDefaultAdapter(context)

        val hasNfc = pm.hasSystemFeature(PackageManager.FEATURE_NFC) || adapter != null
        val isEnabled = adapter?.isEnabled == true
        val hasHce = pm.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)
        val hasHceF = pm.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION_NFCF)
        val hasEse = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(PackageManager.FEATURE_NFC_OFF_HOST_CARD_EMULATION_ESE)
        } else false
        val hasUicc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(PackageManager.FEATURE_NFC_OFF_HOST_CARD_EMULATION_UICC)
        } else false
        val hasNxpMifare = pm.hasSystemFeature("com.nxp.mifare")
        val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val hasUsbHost = pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)

        val secureNfcSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && adapter != null) {
            runCatching { adapter.isSecureNfcSupported }.getOrDefault(false)
        } else false
        val secureNfcEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && adapter != null && secureNfcSupported) {
            runCatching { adapter.isSecureNfcEnabled }.getOrDefault(false)
        } else false

        val observeModeSupported = if (Build.VERSION.SDK_INT >= 35 && adapter != null) {
            runCatching { adapter.isObserveModeSupported }.getOrDefault(false)
        } else false

        val controller = detectControllerFamily(hasNfc, hasNxpMifare)
        val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        val caps = buildList {
            add(
                NfcCapabilityItem(
                    title = "Leitura & Gravação NDEF (NTAG213/215/216, Ultralight, ISO 15693)",
                    status = if (hasNfc) CapabilitySupport.SUPPORTED else CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = if (hasNfc)
                        "Seu aparelho possui antena HF 13,56 MHz completa para ler, gravar, clonar, apagar, formatar e proteger tags NTAG com senha."
                    else
                        "Este aparelho não possui chip NFC interno.",
                    workaround = if (!hasNfc) "Conecte um Chameleon Ultra ou CardPuter Adv via BLE/USB-C." else null
                )
            )
            add(
                NfcCapabilityItem(
                    title = "MIFARE Classic 1K / 4K Nativo no Celular",
                    status = when {
                        !hasNfc -> CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT
                        hasNxpMifare -> CapabilitySupport.SUPPORTED
                        else -> CapabilitySupport.PARTIAL_OR_CONDITIONAL
                    },
                    explanation = when {
                        hasNxpMifare -> "Controlador NXP compatível detectado (com.nxp.mifare) — suporta autenticação de setores e leitura/escrita de blocos MIFARE Classic diretamente no celular."
                        hasNfc -> "Recurso com.nxp.mifare ausente (controlador $controller). O celular lê UID/ATQA/SAK, mas o hardware bloqueia leitura de setores criptografados MIFARE Classic."
                        else -> "Requer hardware NFC."
                    },
                    workaround = if (!hasNxpMifare) "Use a aba Chameleon (Chameleon Ultra) ou CardPuter Adv + PN532/ST25R3916." else null
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Emulação HCE (Tag NFC Forum Type 4 & Custom AID)",
                    status = if (hasHce) CapabilitySupport.SUPPORTED else CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = if (hasHce)
                        "Host-based Card Emulation ativo! Seu celular pode emular cartões NDEF (URL, Wi-Fi, vCard) e responder APDUs personalizados."
                    else
                        "Este aparelho não declara suporte a Host Card Emulation (HCE).",
                    workaround = if (!hasHce) "Use o Chameleon Ultra ou CardPuter Adv (ST25R3916)." else null
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Console APDU (ISO-DEP / Smart Cards / EMV / DESFire)",
                    status = if (hasNfc) CapabilitySupport.SUPPORTED else CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = if (hasNfc)
                        "Suporte total a ISO 14443-4 (IsoDep) para enviar comandos C-APDU e decodificar respostas R-APDU e status SW1/SW2."
                    else
                        "Requer chip NFC interno ou leitor externo."
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Emulação FeliCa (HCE-F / NFC-F)",
                    status = if (hasHceF) CapabilitySupport.SUPPORTED else CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = if (hasHceF)
                        "Hardware suporta emulação NFC-F (FeliCa) via HCE-F."
                    else
                        "Emulação HCE-F (FeliCa) não habilitada neste modelo (leitura NFC-F continua disponível)."
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Clonar / Emular UID Fixo ou Cartão de Acesso MIFARE no Celular",
                    status = CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = "Por segurança do Android e do controlador NFC, o modo HCE do celular gera UID aleatório a cada toque e não emula MIFARE Classic nativamente (sem root/patch).",
                    workaround = "Use o Chameleon Ultra (8 slots HF/LF com UID fixo e Magic Gen1A/Gen2) ou CardPuter Adv + ST25R3916!"
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Tags LF 125 kHz (EM410X, HID Prox, Viking, T5577)",
                    status = CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = "Smartphones possuem apenas antena HF (13,56 MHz). É fisicamente impossível ler ou gravar chaveiros de 125 kHz com a antena interna do celular.",
                    workaround = "Totalmente suportado aqui no NFC Pulse ao conectar seu Chameleon Ultra (aba Chameleon)!"
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Sniffing RF Passivo, MFKey32 e Backdoor Magic Gen1A",
                    status = CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT,
                    explanation = "O firmware do chip NFC do celular não permite escuta promíscua (sniffing) nem quadros proprietários de 7 bits (WUPA 0x40/0x43 Magic Gen1A).",
                    workaround = "Totalmente suportado na aba Chameleon (Chameleon Ultra)!"
                )
            )
            add(
                NfcCapabilityItem(
                    title = "Conexão com Hardware Externo (Chameleon Ultra & CardPuter Adv)",
                    status = when {
                        hasBle && hasUsbHost -> CapabilitySupport.SUPPORTED
                        hasBle || hasUsbHost -> CapabilitySupport.PARTIAL_OR_CONDITIONAL
                        else -> CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT
                    },
                    explanation = buildString {
                        append("Bluetooth LE: ${if (hasBle) "Disponível" else "Indisponível"} • ")
                        append("USB-C Host (OTG): ${if (hasUsbHost) "Disponível" else "Indisponível"}.")
                    }
                )
            )
        }

        return DeviceNfcHardwareReport(
            deviceModel = model,
            androidVersion = androidVer,
            hasNfcHardware = hasNfc,
            isNfcEnabled = isEnabled,
            controllerFamily = controller,
            hasNxpMifareClassic = hasNxpMifare,
            hasHce = hasHce,
            hasHceF = hasHceF,
            hasOffHostEse = hasEse,
            hasOffHostUicc = hasUicc,
            supportsSecureNfc = secureNfcSupported,
            isSecureNfcEnabled = secureNfcEnabled,
            supportsObserveMode = observeModeSupported,
            hasBle = hasBle,
            hasUsbHost = hasUsbHost,
            capabilities = caps
        )
    }

    private fun detectControllerFamily(hasNfc: Boolean, hasNxpMifare: Boolean): String {
        if (!hasNfc) return "Nenhum controlador NFC"
        val deviceNodes = listOf(
            "/dev/nq-nci" to "Qualcomm / NXP QTI NCI (PN55x / SN1xx / SN2xx)",
            "/dev/nxpnfc" to "NXP Semiconductors NCI (SN110 / SN220)",
            "/dev/pn544" to "NXP Semiconductors (PN544 / PN548 / PN553)",
            "/dev/st21nfc" to "STMicroelectronics (ST21NFC / ST54)",
            "/dev/sec-nfc" to "Samsung S3NRN / SEC-NFC",
            "/dev/bcm2079x-i2c" to "Broadcom (BCM2079x)"
        )
        for ((path, label) in deviceNodes) {
            if (runCatching { File(path).exists() }.getOrDefault(false)) return label
        }
        return when {
            hasNxpMifare -> "NXP / Compatível com MIFARE Classic (com.nxp.mifare)"
            Build.MANUFACTURER.equals("samsung", ignoreCase = true) -> "NCI Padrão (Samsung / NXP — sem com.nxp.mifare exposto)"
            Build.MANUFACTURER.equals("google", ignoreCase = true) -> "STMicroelectronics / NCI (Pixel)"
            else -> "Controlador NFC NCI Padrão (ISO 14443 / 15693)"
        }
    }
}

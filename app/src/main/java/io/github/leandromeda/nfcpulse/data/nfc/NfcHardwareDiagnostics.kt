package io.github.leandromeda.nfcpulse.data.nfc

import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Build
import io.github.leandromeda.nfcpulse.data.cardputer.CardPuterAdvBridge
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonDeviceInfo
import io.github.leandromeda.nfcpulse.data.chameleon.UsbChameleonTransport
import java.io.File

enum class HardwareBadgeState {
    READY_NOW,        // Connected and ready to use right now
    AVAILABLE_EXT,    // Supported by this external hardware once connected
    UNSUPPORTED       // Cannot be done by this hardware
}

data class HardwareSupportBadge(
    val hardwareName: String,
    val state: HardwareBadgeState
)

data class DetectedHardwareUnit(
    val name: String,
    val statusLabel: String,
    val isReadyNow: Boolean,
    val details: String
)

data class NfcCapabilityItem(
    val title: String,
    val analogy: String,
    val explanation: String,
    val hardwareBadges: List<HardwareSupportBadge>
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
    val chameleonConnected: Boolean,
    val cardPuterUsbDetected: Boolean,
    val hardwareUnits: List<DetectedHardwareUnit>,
    val capabilities: List<NfcCapabilityItem>
)

object NfcHardwareDiagnostics {

    fun inspectSystem(
        context: Context,
        chameleonConnected: Boolean = false,
        chameleonInfo: ChameleonDeviceInfo? = null
    ): DeviceNfcHardwareReport {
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

        val chameleonUsbList = runCatching { UsbChameleonTransport.findConnectedUsbChameleons(context) }.getOrDefault(emptyList())
        val cardPuterUsb = runCatching { CardPuterAdvBridge.findConnectedUsbCardPuter(context) }.getOrNull()

        val controller = detectControllerFamily(hasNfc, hasNxpMifare)
        val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        val androidVer = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        val chameleonReady = chameleonConnected
        val cardPuterReady = cardPuterUsb != null

        val hardwareUnits = listOf(
            DetectedHardwareUnit(
                name = "Antena NFC Interna ($model)",
                statusLabel = when {
                    hasNfc && isEnabled -> "Pronta e Ativa (13,56 MHz)"
                    hasNfc -> "Detectada (NFC desativado)"
                    else -> "Ausente neste aparelho"
                },
                isReadyNow = hasNfc && isEnabled,
                details = "Controlador: $controller • MIFARE HW: ${if (hasNxpMifare) "Sim (NXP)" else "Não exposto"} • HCE: ${if (hasHce) "Sim" else "Não"}"
            ),
            DetectedHardwareUnit(
                name = chameleonInfo?.takeIf { chameleonConnected }?.modelName ?: "Chameleon Ultra / Lite",
                statusLabel = when {
                    chameleonConnected && chameleonInfo != null -> "Conectado (${chameleonInfo.transportName} • FW ${chameleonInfo.firmwareVersion})"
                    chameleonUsbList.isNotEmpty() -> "Detectado na porta USB-C (pronto p/ conectar)"
                    hasBle || hasUsbHost -> "Compatível via ${listOfNotNull(if (hasBle) "BLE" else null, if (hasUsbHost) "USB-C" else null).joinToString(" / ")}"
                    else -> "Sem BLE ou USB-C OTG"
                },
                isReadyNow = chameleonConnected,
                details = if (chameleonConnected && chameleonInfo != null) {
                    "8 slots HF + LF • Modo ${if (chameleonInfo.isReaderMode) "Leitor" else "Emulador (Slot ${chameleonInfo.activeSlot + 1})"} • Dual-Band 13,56 MHz + 125 kHz"
                } else {
                    "Conecte na aba Chameleon para liberar LF 125 kHz, UID fixo em 8 slots, MFKey32, Magic Gen1A/Gen2 e Sniffers."
                }
            ),
            DetectedHardwareUnit(
                name = "M5Stack CardPuter Adv (NFC)",
                statusLabel = when {
                    cardPuterUsb != null -> "Detectado via USB-C (${cardPuterUsb.productName ?: "ESP32-S3"})"
                    hasUsbHost -> "Compatível via USB-C OTG, Wi-Fi (Bruce) e .nfc"
                    else -> "Compatível via Wi-Fi (Bruce) e arquivos .nfc"
                },
                isReadyNow = cardPuterReady,
                details = "Com Cap CC1101 & NFC (ST25R3916), Unit NFC (U216), RFID2 ou PN532 — integre em Funções → CardPuter."
            )
        )

        fun internalState(supported: Boolean) = when {
            supported && hasNfc && isEnabled -> HardwareBadgeState.READY_NOW
            supported && hasNfc -> HardwareBadgeState.AVAILABLE_EXT
            else -> HardwareBadgeState.UNSUPPORTED
        }

        val chamState = if (chameleonReady) HardwareBadgeState.READY_NOW else HardwareBadgeState.AVAILABLE_EXT
        val cpState = if (cardPuterReady) HardwareBadgeState.READY_NOW else HardwareBadgeState.AVAILABLE_EXT

        val caps = listOf(
            NfcCapabilityItem(
                title = "Ler, Gravar e Clonar Tags NDEF (NTAG, Ultralight, ISO 15693)",
                analogy = "Como ler e escrever num post-it digital: qualquer aparelho encosta e já abre o link, Wi-Fi ou contato.",
                explanation = "Operação padrão HF 13,56 MHz para links, Wi-Fi, vCard, PIX, automações e senhas NTAG21x.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", internalState(hasNfc)),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv", cpState)
                )
            ),
            NfcCapabilityItem(
                title = "Ler e Gravar Setores MIFARE Classic 1K / 4K",
                analogy = "Como abrir gavetas trancadas com chaves individuais dentro de um arquivo de escritório.",
                explanation = if (hasNxpMifare)
                    "A antena interna deste aparelho tem suporte NXP nativo a MIFARE Classic — e o Chameleon Ultra também lê, testa chaves e recupera nonces."
                else
                    "A antena interna ($controller) não expõe autenticação MIFARE Classic; use o Chameleon Ultra ou CardPuter Adv (ST25R3916/PN532).",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", internalState(hasNxpMifare)),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv", cpState)
                )
            ),
            NfcCapabilityItem(
                title = "Emular Cartão NDEF Virtual (HCE Type 4 & Custom AID)",
                analogy = "Como transformar o próprio aparelho num cartão de visitas ou bilhete digital na hora.",
                explanation = "Permite que outro leitor leia URLs, vCard, Wi-Fi ou respostas APDU diretamente do seu dispositivo.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna (HCE)", internalState(hasHce)),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv (ST25R3916)", cpState)
                )
            ),
            NfcCapabilityItem(
                title = "Emular UID Fixo / Crachá Físico MIFARE (8 Slots)",
                analogy = "O UID é como o número do RG do crachá. O Android troca esse número por segurança; hardware dedicado mantém o RG exato.",
                explanation = "A antena interna sempre gera UID aleatório em HCE. Para emular crachás de portaria com UID fixo, use hardware externo.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", HardwareBadgeState.UNSUPPORTED),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv (ST25R3916)", cpState)
                )
            ),
            NfcCapabilityItem(
                title = "Tags LF 125 kHz (EM410X, HID Prox, Viking, T5577)",
                analogy = "Como rádio FM e AM: a antena interna só sintoniza FM (13,56 MHz); chaveiros antigos de portaria usam AM (125 kHz).",
                explanation = "Leitura, emulação em 8 slots e clonagem para chaveiros regraváveis T5577 exigem bobina LF 125 kHz.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", HardwareBadgeState.UNSUPPORTED),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv", HardwareBadgeState.UNSUPPORTED)
                )
            ),
            NfcCapabilityItem(
                title = "Console APDU (ISO-DEP / EMV / Smart Cards / DESFire)",
                analogy = "Como conversar direto no idioma técnico de um caixa eletrônico com o chip de um cartão inteligente.",
                explanation = "Envia comandos hexadecimais C-APDU e traduz automaticamente os códigos de resposta SW1/SW2.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", internalState(hasNfc)),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv", cpState)
                )
            ),
            NfcCapabilityItem(
                title = "Sniffing RF Passivo, MFKey32 e Backdoor Magic Gen1A",
                analogy = "Como escutar o aperto de mão secreto entre a fechadura e o crachá para descobrir a chave sem ter o cartão.",
                explanation = "Requer modo promíscuo de rádio e quadros de 7 bits não permitidos pela API NFC do Android.",
                hardwareBadges = listOf(
                    HardwareSupportBadge("Antena Interna", HardwareBadgeState.UNSUPPORTED),
                    HardwareSupportBadge("Chameleon Ultra", chamState),
                    HardwareSupportBadge("CardPuter Adv", HardwareBadgeState.UNSUPPORTED)
                )
            )
        )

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
            chameleonConnected = chameleonConnected,
            cardPuterUsbDetected = cardPuterReady,
            hardwareUnits = hardwareUnits,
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

package io.github.leandromeda.nfcpulse.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

enum class RecordKind(
    val titlePt: String,
    val subtitlePt: String,
    val category: String
) {
    TEXT("Texto", "Mensagem em texto simples com idioma", "Básico"),
    URL("URL / URI", "Site, app web ou link HTTP/HTTPS", "Básico"),
    CUSTOM_URI("URI Personalizada", "Esquema livre (myapp://, spotify:, ftp://...)", "Básico"),
    LINK_IN_BIO("Link Único (Bio)", "Linktree, Unit.link, Beacons ou página única", "Social"),
    SEARCH("Pesquisa Web", "Link de busca no Google, YouTube, Wikipedia...", "Básico"),
    CRYPTO_PIX("Link de Pagamento", "PIX, PayPal.me, PicPay, Mercado Pago ou Cripto", "Pagamentos"),
    SOCIAL("Redes Sociais", "GitHub, Instagram, WhatsApp, TikTok, LinkedIn...", "Social"),
    VIDEO("Vídeo", "YouTube, Vimeo, TikTok, Twitch ou URL de vídeo", "Mídia"),
    FILE_LINK("Arquivo / Nuvem", "Link de arquivo, Drive, Dropbox ou file://", "Mídia"),
    APP_AAR("Aplicativo (AAR)", "Abre app Android instalado pelo pacote", "Utilidades"),
    EMAIL("E-mail", "Destinatário, assunto e corpo", "Comunicação"),
    CONTACT("Contato (vCard)", "Cartão de visitas digital vCard 3.0", "Social"),
    PHONE("Telefone", "Discagem direta para um número", "Comunicação"),
    SMS("SMS", "Número e mensagem pré-preenchida", "Comunicação"),
    LOCATION("Localização", "Coordenadas de latitude e longitude", "Mapas"),
    CUSTOM_LOCATION("Local Personalizado", "Coordenadas com rótulo e zoom no mapa", "Mapas"),
    ADDRESS("Endereço", "Abre um endereço postal direto no mapa", "Mapas"),
    DESTINATION("Endereço de Destino", "Inicia navegação GPS no Google Maps ou Waze", "Mapas"),
    NEARBY_SEARCH("Pesquisa Proximidades", "Busca pontos de interesse perto de um local", "Mapas"),
    STREET_VIEW("Vista da Rua", "Abre Google Street View nas coordenadas", "Mapas"),
    EMERGENCY_ICE("Emergência (ICE)", "Tipo sanguíneo, alergias e contato ICE", "Utilidades"),
    BLUETOOTH("Bluetooth", "Emparelhamento OOB por endereço MAC", "Conectividade"),
    WIFI("Rede Wi-Fi", "Conexão automática via WSC binário", "Conectividade"),
    FILAMENT_3D("Impressão 3D", "Configura filamento (material, cor, temps.)", "Maker 3D"),
    ENCRYPTED_NOTE("Nota Criptografada", "Cofre de texto protegido por senha AES-256", "Segurança"),
    SMART_POSTER("Smart Poster", "Link + título combinados no padrão NFC Forum", "Avançado"),
    AUTOMATION("Gatilho de Automação", "Executa ações no aparelho ao encostar a tag", "Automação"),
    CUSTOM_MIME("Dados / MIME", "Tipo MIME arbitrário com payload livre", "Avançado"),
    EXTERNAL_TYPE("Tipo Externo (URN)", "Registro externo domínio:tipo personalizado", "Avançado"),
    UNKNOWN("Dados Brutos", "Registro NDEF genérico ou proprietário", "Avançado")
}

@Serializable
data class ParsedNdefRecord(
    val index: Int,
    val kind: RecordKind,
    val tnfName: String,
    val typeString: String,
    val idString: String = "",
    val title: String,
    val content: String,
    val details: Map<String, String> = emptyMap(),
    val payloadSize: Int,
    val payloadHex: String
)

@Serializable
data class RecordDraft(
    val id: String = UUID.randomUUID().toString(),
    val kind: RecordKind,
    val primaryValue: String = "",
    val secondaryValue: String = "",
    val tertiaryValue: String = "",
    val quaternaryValue: String = "",
    val extraFields: Map<String, String> = emptyMap()
) {
    fun summary(): String = when (kind) {
        RecordKind.TEXT -> primaryValue.ifBlank { "Texto vazio" }
        RecordKind.URL -> "${extraFields["scheme"] ?: "https://"}$primaryValue"
        RecordKind.CUSTOM_URI -> primaryValue.ifBlank { "URI personalizada" }
        RecordKind.LINK_IN_BIO -> "${extraFields["platform"] ?: "Link"}: $primaryValue"
        RecordKind.SEARCH -> "${extraFields["engine"] ?: "Google"}: $primaryValue"
        RecordKind.CRYPTO_PIX -> "${extraFields["coin"] ?: "PIX"}: ${primaryValue.take(28)}"
        RecordKind.SOCIAL -> "${extraFields["network"] ?: "GitHub"}: $primaryValue"
        RecordKind.VIDEO -> "${extraFields["platform"] ?: "Vídeo"}: ${primaryValue.take(32)}"
        RecordKind.FILE_LINK -> primaryValue.ifBlank { "Link de arquivo" }
        RecordKind.APP_AAR -> primaryValue.ifBlank { "Pacote Android" }
        RecordKind.EMAIL -> primaryValue.ifBlank { "E-mail" }
        RecordKind.CONTACT -> primaryValue.ifBlank { "Novo contato" }
        RecordKind.PHONE -> primaryValue.ifBlank { "Número" }
        RecordKind.SMS -> "$primaryValue: ${secondaryValue.take(28)}"
        RecordKind.LOCATION -> "$primaryValue, $secondaryValue"
        RecordKind.CUSTOM_LOCATION -> "${tertiaryValue.ifBlank { "Pin" }} ($primaryValue, $secondaryValue)"
        RecordKind.ADDRESS -> primaryValue.ifBlank { "Endereço" }
        RecordKind.DESTINATION -> "${extraFields["navApp"] ?: "Maps"} → ${primaryValue.take(28)}"
        RecordKind.NEARBY_SEARCH -> "Procurar: ${primaryValue.ifBlank { "POI" }}"
        RecordKind.STREET_VIEW -> "Street View: $primaryValue, $secondaryValue"
        RecordKind.EMERGENCY_ICE -> "ICE: ${primaryValue.ifBlank { "Paciente" }} (${extraFields["bloodType"] ?: "?"})"
        RecordKind.BLUETOOTH -> "${secondaryValue.ifBlank { "Dispositivo BT" }} • $primaryValue"
        RecordKind.WIFI -> "SSID: ${primaryValue.ifBlank { "(sem nome)" }} (${extraFields["auth"] ?: "WPA2"})"
        RecordKind.FILAMENT_3D -> "${extraFields["material"] ?: "PLA"} ${primaryValue.ifBlank { "Genérico" }} • ${secondaryValue.ifBlank { "#FFFFFF" }} (${tertiaryValue.ifBlank { "210" }}°C)"
        RecordKind.ENCRYPTED_NOTE -> "🔒 ${secondaryValue.ifBlank { "Nota protegida (AES-256)" }}"
        RecordKind.SMART_POSTER -> "${secondaryValue.ifBlank { "Poster" }} → $primaryValue"
        RecordKind.AUTOMATION -> "Automação: ${primaryValue.ifBlank { "Fluxo" }}"
        RecordKind.CUSTOM_MIME -> "$primaryValue (${secondaryValue.length} chars)"
        RecordKind.EXTERNAL_TYPE -> "$primaryValue:$secondaryValue"
        RecordKind.UNKNOWN -> primaryValue.take(32)
    }
}

@Serializable
data class RawMemoryBlock(
    val label: String,
    val address: Int,
    val hexData: String,
    val asciiData: String,
    val isLockedOrError: Boolean = false
)

@Serializable
data class ScannedTagInfo(
    val uidHex: String,
    val uidColonHex: String,
    val uidDecimal: String,
    val uidReversedHex: String,
    val manufacturer: String,
    val chipModel: String,
    val technologies: List<String>,
    val atqa: String = "",
    val sak: String = "",
    val historicalBytes: String = "",
    val dsfId: String = "",
    val isNdefFormatted: Boolean = false,
    val isNdefFormatable: Boolean = false,
    val isWritable: Boolean = false,
    val canMakeReadOnly: Boolean = false,
    val maxNdefSizeBytes: Int = 0,
    val usedNdefSizeBytes: Int = 0,
    val ndefType: String = "",
    val records: List<ParsedNdefRecord> = emptyList(),
    val rawMemory: List<RawMemoryBlock> = emptyList(),
    val rawNdefBase64: String? = null,
    val scanLatencyMs: Long = 0L,
    val scannedAtMillis: Long = System.currentTimeMillis()
)

@Serializable
data class NxpOriginalityReport(
    val uidColonHex: String,
    val vendorName: String,
    val detectedModel: String,
    val versionHex: String = "",
    val signatureHex: String = "",
    val hasValidEccSignature: Boolean = false,
    val isLikelyOriginalNxp: Boolean = false,
    val scanCounter: Int? = null,
    val counterNote: String = "",
    val verdictSummary: String = ""
)

@Serializable
data class ApduExchange(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val commandHex: String,
    val responseHex: String,
    val statusWord: String,
    val statusDescription: String,
    val latencyMs: Long = 0L,
    val directionLabel: String = "APDU"
)

@Serializable
enum class AutomationActionType(val labelPt: String, val descriptionPt: String) {
    OPEN_URL("Abrir Link", "Abre uma URL no navegador padrão"),
    LAUNCH_APP("Abrir Aplicativo", "Inicia um app instalado pelo pacote"),
    TOGGLE_TORCH("Alternar Lanterna", "Liga ou desliga o flash da câmera"),
    SET_RINGER_MODE("Modo de Som", "Define Normal, Vibrar ou Silencioso"),
    TOGGLE_DND("Não Perturbe", "Alterna o modo Não Perturbe do aparelho"),
    SET_MEDIA_VOLUME("Volume de Mídia", "Ajusta o volume de mídia (0–100%)"),
    MEDIA_PLAY_PAUSE("Play / Pause Mídia", "Pausa ou retoma música/podcast atual"),
    SET_ALARM("Definir Alarme", "Cria um alarme no relógio (HH:MM)"),
    START_TIMER("Iniciar Timer", "Inicia contagem regressiva em segundos"),
    OPEN_NAVIGATION("Navegação GPS", "Abre rota guiada no Google Maps"),
    SPEAK_TTS("Falar Texto (Voz)", "Lê uma frase em voz alta usando TTS"),
    COPY_CLIPBOARD("Copiar Texto", "Copia texto para a área de transferência"),
    SHOW_NOTIFICATION("Enviar Notificação", "Exibe um alerta local no aparelho"),
    HTTP_WEBHOOK("Webhook HTTP", "Dispara GET ou POST JSON (IoT / Home Assistant)"),
    OPEN_SETTINGS_PANEL("Painel do Sistema", "Abre painel de Wi-Fi, Bluetooth, NFC ou Volume"),
    VIBRATE("Vibrar Padrão", "Executa um pulso tátil de confirmação"),
    DELAY("Aguardar (segundos)", "Pausa o fluxo antes da próxima ação")
}

@Serializable
enum class AutomationConditionType(val labelPt: String, val placeholderPt: String) {
    TIME_WINDOW("Horário", "22:00-07:00"),
    WEEKDAYS("Dias da Semana", "SEG,TER,QUA,QUI,SEX"),
    BATTERY_BELOW("Bateria abaixo de %", "30"),
    CHARGING_ONLY("Apenas Carregando", ""),
    WIFI_SSID("Conectado ao Wi-Fi", "NomeDaRede")
}

@Serializable
data class AutomationCondition(
    val id: String = UUID.randomUUID().toString(),
    val type: AutomationConditionType,
    val value: String = ""
) {
    fun summaryPt(): String = when (type) {
        AutomationConditionType.TIME_WINDOW -> "Horário $value"
        AutomationConditionType.WEEKDAYS -> "Dias: $value"
        AutomationConditionType.BATTERY_BELOW -> "Bateria < $value%"
        AutomationConditionType.CHARGING_ONLY -> "Carregando"
        AutomationConditionType.WIFI_SSID -> "Wi-Fi: $value"
    }
}

@Serializable
data class AutomationAction(
    val id: String = UUID.randomUUID().toString(),
    val type: AutomationActionType,
    val param1: String = "",
    val param2: String = "",
    val param3: String = ""
)

@Serializable
data class AutomationRule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val triggerUid: String = "",
    val enabled: Boolean = true,
    val conditions: List<AutomationCondition> = emptyList(),
    val actions: List<AutomationAction> = emptyList(),
    val runCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class HceProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mode: String = "TYPE4_NDEF", // TYPE4_NDEF or CUSTOM_AID
    val recordKind: RecordKind = RecordKind.URL,
    val primaryValue: String = "https://github.com/Leandromeda",
    val secondaryValue: String = "",
    val customHexPayload: String = "",
    val isActive: Boolean = false
)

sealed interface NfcOperationMode {
    data object IdleRead : NfcOperationMode
    data class Write(
        val drafts: List<RecordDraft>,
        val multiWrite: Boolean,
        val writtenCount: Int = 0,
        val lastWrittenUid: String? = null
    ) : NfcOperationMode
    data object ImportDraftsFromTag : NfcOperationMode
    data class CloneCapture(val multiTarget: Boolean) : NfcOperationMode
    data class CloneWrite(val rawNdefBytes: ByteArray, val sourceUid: String, val multiTarget: Boolean, val clonedCount: Int = 0) : NfcOperationMode
    data object Erase : NfcOperationMode
    data object FormatNdef : NfcOperationMode
    data object WipeRawMemory : NfcOperationMode
    data object LockReadOnly : NfcOperationMode
    data class SetNtagPassword(val passwordHex: String, val packHex: String, val protectRead: Boolean) : NfcOperationMode
    data class RemoveNtagPassword(val currentPasswordHex: String) : NfcOperationMode
    data class RawMemoryRead(val customMifareKeyHex: String) : NfcOperationMode
    data class ApduTransceive(val commandHex: String) : NfcOperationMode
    data object SignalBenchmark : NfcOperationMode
    data object VerifyNxpOriginality : NfcOperationMode
    data object CompareCaptureA : NfcOperationMode
    data object CompareCaptureB : NfcOperationMode
    data class BindAutomationUid(val ruleId: String) : NfcOperationMode
}

@Serializable
data class ProfileExportItem(
    val name: String,
    val drafts: List<RecordDraft>
)

@Serializable
data class ProfileExportBundle(
    val app: String = "NFCitto",
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val profiles: List<ProfileExportItem> = emptyList()
)

data class OperationFeedback(
    val isSuccess: Boolean,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val changelog: String,
    val publishedAt: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256Expected: String? = null,
    val htmlUrl: String
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(
        val release: ReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long
    ) : UpdateState
    data class Verifying(val release: ReleaseInfo) : UpdateState
    data class ReadyToInstall(val release: ReleaseInfo, val apkPath: String, val sha256Actual: String) : UpdateState
    data class Error(val message: String) : UpdateState
}

enum class ThemeMode(val labelPt: String) {
    SYSTEM("Sistema"),
    DARK("Escuro"),
    LIGHT("Claro")
}

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val vibrateOnScan: Boolean = true,
    val autoSaveHistory: Boolean = true,
    val autoRunAutomations: Boolean = true,
    val deepMemoryScanOnRead: Boolean = false
)

package io.github.leandromeda.nfcpulse.ui.viewmodel

import android.app.Application
import android.content.Context
import android.nfc.NdefMessage
import android.nfc.Tag
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.leandromeda.nfcpulse.BuildConfig
import io.github.leandromeda.nfcpulse.NfcPulseApp
import io.github.leandromeda.nfcpulse.data.local.AutomationRuleEntity
import io.github.leandromeda.nfcpulse.data.local.HceProfileEntity
import io.github.leandromeda.nfcpulse.data.local.NdefTemplateEntity
import io.github.leandromeda.nfcpulse.data.local.TagComparisonEntity
import io.github.leandromeda.nfcpulse.data.local.TagHistoryEntity
import io.github.leandromeda.nfcpulse.data.nfc.AutomationEngine
import io.github.leandromeda.nfcpulse.data.nfc.CsvRecordImporter
import io.github.leandromeda.nfcpulse.data.nfc.HceController
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.data.nfc.NdefCodec
import io.github.leandromeda.nfcpulse.data.nfc.NfcRawMemoryEngine
import io.github.leandromeda.nfcpulse.data.nfc.NfcTagEngine
import io.github.leandromeda.nfcpulse.data.updater.VersionComparator
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.AppPreferences
import io.github.leandromeda.nfcpulse.domain.model.AutomationAction
import io.github.leandromeda.nfcpulse.domain.model.AutomationActionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule
import io.github.leandromeda.nfcpulse.domain.model.HceProfile
import io.github.leandromeda.nfcpulse.domain.model.NfcOperationMode
import io.github.leandromeda.nfcpulse.domain.model.OperationFeedback
import io.github.leandromeda.nfcpulse.domain.model.ProfileExportBundle
import io.github.leandromeda.nfcpulse.domain.model.ProfileExportItem
import io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.domain.model.ReleaseInfo
import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo
import io.github.leandromeda.nfcpulse.domain.model.ThemeMode
import io.github.leandromeda.nfcpulse.domain.model.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val Context.dataStore by preferencesDataStore(name = "nfc_pulse_prefs")

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NfcPulseApp
    private val db = app.database
    private val automationEngine = app.automationEngine
    private val updater = app.appUpdater
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val keyTheme = stringPreferencesKey("theme_mode")
    private val keyVibrate = booleanPreferencesKey("vibrate_on_scan")
    private val keyAutoHistory = booleanPreferencesKey("auto_save_history")
    private val keyAutoRun = booleanPreferencesKey("auto_run_automations")
    private val keyDeepRead = booleanPreferencesKey("deep_memory_read")
    private val keyDefaultAutomationsSeed = intPreferencesKey("default_automations_seed_v")

    val preferences: StateFlow<AppPreferences> = app.dataStore.data
        .map { p ->
            AppPreferences(
                themeMode = runCatching { ThemeMode.valueOf(p[keyTheme] ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK),
                vibrateOnScan = p[keyVibrate] ?: true,
                autoSaveHistory = p[keyAutoHistory] ?: true,
                autoRunAutomations = p[keyAutoRun] ?: true,
                deepMemoryScanOnRead = p[keyDeepRead] ?: false
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    private val _hasNfcHardware = MutableStateFlow(true)
    val hasNfcHardware = _hasNfcHardware.asStateFlow()

    private val _isNfcEnabled = MutableStateFlow(true)
    val isNfcEnabled = _isNfcEnabled.asStateFlow()

    private val _operationMode = MutableStateFlow<NfcOperationMode>(NfcOperationMode.IdleRead)
    val operationMode = _operationMode.asStateFlow()

    private val _lastScannedTag = MutableStateFlow<ScannedTagInfo?>(null)
    val lastScannedTag = _lastScannedTag.asStateFlow()

    private val _isViewingHistoryTag = MutableStateFlow(false)
    val isViewingHistoryTag = _isViewingHistoryTag.asStateFlow()

    private val _feedback = MutableStateFlow<OperationFeedback?>(null)
    val feedback = _feedback.asStateFlow()

    // Writer records builder state
    private val _writeDrafts = MutableStateFlow<List<RecordDraft>>(emptyList())
    val writeDrafts = _writeDrafts.asStateFlow()

    private val _multiWriteEnabled = MutableStateFlow(false)
    val multiWriteEnabled = _multiWriteEnabled.asStateFlow()

    // Tools: Raw memory dump, APDU Console, NXP Originality & Tag Diff
    private val _rawMemoryBlocks = MutableStateFlow<List<RawMemoryBlock>>(emptyList())
    val rawMemoryBlocks = _rawMemoryBlocks.asStateFlow()

    private val _apduHistory = MutableStateFlow<List<ApduExchange>>(emptyList())
    val apduHistory = _apduHistory.asStateFlow()

    private val _nxpOriginalityReport = MutableStateFlow<io.github.leandromeda.nfcpulse.domain.model.NxpOriginalityReport?>(null)
    val nxpOriginalityReport = _nxpOriginalityReport.asStateFlow()

    private val _compareTagA = MutableStateFlow<ScannedTagInfo?>(null)
    val compareTagA = _compareTagA.asStateFlow()

    private val _compareTagB = MutableStateFlow<ScannedTagInfo?>(null)
    val compareTagB = _compareTagB.asStateFlow()

    private val _compareDiffReport = MutableStateFlow<io.github.leandromeda.nfcpulse.data.nfc.TagDiffReport?>(null)
    val compareDiffReport = _compareDiffReport.asStateFlow()

    // HCE
    val hceEnabled = HceController.isEnabled
    val hceActiveProfile = HceController.activeProfile
    private val _hceLogs = MutableStateFlow<List<ApduExchange>>(emptyList())
    val hceLogs = _hceLogs.asStateFlow()
    private val _openHceScreenEvent = MutableStateFlow(0)
    val openHceScreenEvent = _openHceScreenEvent.asStateFlow()
    private val _openReadScreenEvent = MutableStateFlow(0)
    val openReadScreenEvent = _openReadScreenEvent.asStateFlow()
    private val _walletModeActive = MutableStateFlow(false)
    val walletModeActive = _walletModeActive.asStateFlow()

    // Automation live execution status
    private val _runningAutomationStep = MutableStateFlow<Pair<Int, String>?>(null)
    val runningAutomationStep = _runningAutomationStep.asStateFlow()

    // In-App Updater state
    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState = _updateState.asStateFlow()

    // Room flows
    val historyItems: StateFlow<List<TagHistoryEntity>> = db.tagHistoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val comparisonHistory: StateFlow<List<TagComparisonEntity>> = db.tagComparisonDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedTemplates: StateFlow<List<NdefTemplateEntity>> = db.ndefTemplateDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automationRules: StateFlow<List<AutomationRule>> = db.automationRuleDao().observeAll()
        .map { list -> list.mapNotNull { runCatching { json.decodeFromString<AutomationRule>(it.ruleJson) }.getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hceProfiles: StateFlow<List<HceProfile>> = db.hceProfileDao().observeAll()
        .map { list ->
            list.mapNotNull { entity ->
                runCatching { json.decodeFromString<HceProfile>(entity.profileJson).copy(isActive = entity.isActive) }.getOrNull()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            HceController.apduEvents.collect { event ->
                _hceLogs.value = (listOf(event) + _hceLogs.value).take(50)
            }
        }
        seedDefaultsIfEmpty()
        checkForUpdates(silent = true)
    }

    private fun seedDefaultsIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = db.hceProfileDao().observeAll().first()
            if (list.isEmpty()) {
                val defaultProfiles = listOf(
                    HceProfile(
                        id = "default_github",
                        name = "Perfil GitHub (@Leandromeda)",
                        mode = "TYPE4_NDEF",
                        recordKind = RecordKind.URL,
                        primaryValue = BuildConfig.GITHUB_PROFILE_URL,
                        isActive = true
                    ),
                    HceProfile(
                        id = "default_vcard",
                        name = "Cartão de Visita Digital",
                        mode = "TYPE4_NDEF",
                        recordKind = RecordKind.TEXT,
                        primaryValue = "NFCitto — Cartão Virtual Type 4 Tag",
                        isActive = false
                    ),
                    HceProfile(
                        id = "default_custom_aid",
                        name = "AID Personalizado (NFCitto)",
                        mode = "CUSTOM_AID",
                        recordKind = RecordKind.TEXT,
                        primaryValue = "NFCITTO-OK-2026",
                        customHexPayload = "4E464350554C5345",
                        isActive = false
                    )
                )
                defaultProfiles.forEach { p ->
                    db.hceProfileDao().upsert(HceProfileEntity(p.id, p.name, json.encodeToString(p), p.isActive))
                }
                HceController.updateActiveProfile(defaultProfiles.first())
            } else {
                val active = list.firstOrNull { it.isActive } ?: list.first()
                runCatching { json.decodeFromString<HceProfile>(active.profileJson) }
                    .getOrNull()?.let { HceController.updateActiveProfile(it) }
            }

            // Seed 3 useful default automations once (for fresh installs and upgrades from v1.8.1)
            val currentSeed = app.dataStore.data.first()[keyDefaultAutomationsSeed] ?: 0
            if (currentSeed < 2) {
                val existing = db.automationRuleDao().observeAll().first()
                val existingIds = existing.map { it.id }.toSet()
                val existingNames = existing.map { it.name.trim().lowercase() }.toSet()
                createDefaultAutomations().forEach { rule ->
                    if (rule.id !in existingIds && rule.name.trim().lowercase() !in existingNames) {
                        db.automationRuleDao().upsert(
                            AutomationRuleEntity(
                                id = rule.id,
                                name = rule.name,
                                triggerUid = rule.triggerUid,
                                enabled = rule.enabled,
                                ruleJson = json.encodeToString(rule),
                                runCount = rule.runCount,
                                createdAtMillis = rule.createdAt
                            )
                        )
                    }
                }
                app.dataStore.edit { it[keyDefaultAutomationsSeed] = 2 }
            }
        }
    }

    fun updateNfcHardwareState(hasHardware: Boolean, isEnabled: Boolean) {
        _hasNfcHardware.value = hasHardware
        _isNfcEnabled.value = isEnabled
    }

    fun setOperationMode(mode: NfcOperationMode) {
        _operationMode.value = mode
    }

    fun cancelOperation() {
        _operationMode.value = NfcOperationMode.IdleRead
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun postFeedback(success: Boolean, title: String, message: String) {
        _feedback.value = OperationFeedback(success, title, message)
    }

    /**
     * Central dispatcher invoked by MainActivity whenever Android detects an NFC Tag.
     */
    fun onTagDiscovered(tag: Tag, intentNdefMessages: List<NdefMessage> = emptyList()) {
        val prefs = preferences.value
        if (prefs.vibrateOnScan) {
            AutomationEngine.vibratePulse(app)
        }
        val mode = _operationMode.value
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                when (mode) {
                    NfcOperationMode.IdleRead -> handleReadTag(tag, prefs, intentNdefMessages)
                    is NfcOperationMode.Write -> handleWriteTag(tag, mode)
                    NfcOperationMode.ImportDraftsFromTag -> handleImportDraftsFromTag(tag)
                    is NfcOperationMode.CloneCapture -> handleCloneCapture(tag, mode)
                    is NfcOperationMode.CloneWrite -> handleCloneWrite(tag, mode)
                    NfcOperationMode.Erase -> handleSimpleOp(NfcTagEngine.eraseTag(tag), "Tag Apagada / Formatada")
                    NfcOperationMode.WipeRawMemory -> handleSimpleOp(NfcRawMemoryEngine.wipeUltralightUserMemory(tag), "Memória Zerada")
                    NfcOperationMode.LockReadOnly -> handleSimpleOp(NfcTagEngine.lockTagReadOnly(tag), "Bloqueio Permanente")
                    is NfcOperationMode.SetNtagPassword -> handleSimpleOp(
                        NfcRawMemoryEngine.setNtagPassword(tag, mode.passwordHex, mode.packHex, mode.protectRead),
                        "Senha Configurada"
                    )
                    is NfcOperationMode.RemoveNtagPassword -> handleSimpleOp(
                        NfcRawMemoryEngine.removeNtagPassword(tag, mode.currentPasswordHex),
                        "Senha Removida"
                    )
                    is NfcOperationMode.RawMemoryRead -> handleRawMemoryDump(tag, mode.customMifareKeyHex)
                    is NfcOperationMode.ApduTransceive -> handleApduCommand(tag, mode.commandHex)
                    NfcOperationMode.SignalBenchmark -> handleSimpleOp(NfcTagEngine.runSignalBenchmark(tag), "Benchmark de Sinal RF")
                    NfcOperationMode.VerifyNxpOriginality -> handleVerifyNxpOriginality(tag)
                    NfcOperationMode.CompareCaptureA -> handleCompareCapture(tag, isSlotA = true)
                    NfcOperationMode.CompareCaptureB -> handleCompareCapture(tag, isSlotA = false)
                    is NfcOperationMode.BindAutomationUid -> handleBindAutomationUid(tag, mode.ruleId)
                }
            }.onFailure { err ->
                postFeedback(
                    success = false,
                    title = "Falha na Leitura NFC",
                    message = err.message ?: "A tag foi afastada antes de concluir a leitura. Aproxime novamente."
                )
            }
        }
    }

    private suspend fun handleReadTag(
        tag: Tag,
        prefs: AppPreferences,
        fallbackNdefMessages: List<NdefMessage> = emptyList()
    ) {
        val info = NfcTagEngine.inspectTag(
            tag = tag,
            includeRawMemory = prefs.deepMemoryScanOnRead,
            fallbackNdefMessages = fallbackNdefMessages
        )
        _isViewingHistoryTag.value = false
        _lastScannedTag.value = info
        if (info.rawMemory.isNotEmpty()) {
            _rawMemoryBlocks.value = info.rawMemory
        }
        val summary = info.records.firstOrNull()?.let { "${it.title}: ${it.content.take(60)}" }
            ?: "${info.chipModel} (${info.technologies.joinToString(", ")})"

        if (prefs.autoSaveHistory) {
            val serialized = json.encodeToString(info)
            val existing = db.tagHistoryDao().findLatestByUidAndSummary(info.uidColonHex, summary)
            if (existing != null) {
                db.tagHistoryDao().refreshScan(
                    id = existing.id,
                    scannedAtMillis = info.scannedAtMillis,
                    tagInfoJson = serialized
                )
            } else {
                db.tagHistoryDao().insert(
                    TagHistoryEntity(
                        uidHex = info.uidColonHex,
                        chipModel = info.chipModel,
                        manufacturer = info.manufacturer,
                        summary = summary,
                        tagInfoJson = serialized,
                        scannedAtMillis = info.scannedAtMillis
                    )
                )
            }
        }

        // Trigger automations linked to this Tag UID or embedded Automation NDEF record
        if (prefs.autoRunAutomations) {
            val matching = db.automationRuleDao().findByUid(info.uidHex) +
                db.automationRuleDao().findByUid(info.uidColonHex)
            val distinctRules = matching.distinctBy { it.id }
                .mapNotNull { runCatching { json.decodeFromString<AutomationRule>(it.ruleJson) }.getOrNull() }
            if (distinctRules.isNotEmpty()) {
                distinctRules.forEach { runAutomationRuleInternal(it) }
                return
            }
            // Check embedded automation record
            val autoRec = info.records.firstOrNull { it.kind == RecordKind.AUTOMATION }
            if (autoRec != null) {
                runCatching { json.decodeFromString<AutomationRule>(autoRec.content) }
                    .getOrNull()?.let { embeddedRule ->
                        runAutomationRuleInternal(embeddedRule)
                        return
                    }
            }
        }

        _openReadScreenEvent.value = _openReadScreenEvent.value + 1
        postFeedback(
            success = true,
            title = "Tag Lida (${info.scanLatencyMs} ms)",
            message = "${info.chipModel} • UID ${info.uidColonHex} • ${info.records.size} registro(s) NDEF"
        )
    }

    private suspend fun handleWriteTag(tag: Tag, mode: NfcOperationMode.Write) {
        val tagUid = tag.id?.toHex(":") ?: ""
        if (mode.multiWrite && tagUid.isNotBlank() && tagUid == mode.lastWrittenUid) {
            postFeedback(
                false,
                "Tag já gravada neste lote",
                "A tag $tagUid acabou de ser gravada (#${mode.writtenCount}). Aproxime uma tag diferente para continuar."
            )
            return
        }

        val result = NfcTagEngine.writeDraftsDetailed(tag, mode.drafts)
        result.fold(
            onSuccess = { res ->
                val spaceInfo = if (res.maxSizeBytes > 0) {
                    val free = (res.maxSizeBytes - res.bytesWritten).coerceAtLeast(0)
                    "${res.bytesWritten} / ${res.maxSizeBytes} B ($free B livres)"
                } else {
                    "${res.bytesWritten} B"
                }
                val verifyBadge = if (res.verified) " • Verificada ✓" else ""

                if (mode.multiWrite) {
                    val nextCount = mode.writtenCount + 1
                    _operationMode.value = mode.copy(writtenCount = nextCount, lastWrittenUid = tagUid)
                    postFeedback(
                        true,
                        "Tag #$nextCount Gravada$verifyBadge",
                        "$spaceInfo • UID $tagUid. Aproxime a próxima tag ou toque em Concluir Lote."
                    )
                } else {
                    _operationMode.value = NfcOperationMode.IdleRead
                    // Refresh lastScannedTag automatically so user can immediately inspect the newly written tag
                    runCatching { NfcTagEngine.inspectTag(tag, includeRawMemory = false) }.onSuccess { updated ->
                        _isViewingHistoryTag.value = false
                        _lastScannedTag.value = updated
                    }
                    postFeedback(
                        true,
                        "Gravação Concluída$verifyBadge",
                        "$spaceInfo gravados com sucesso na tag $tagUid."
                    )
                }
            },
            onFailure = { err ->
                if (!mode.multiWrite) _operationMode.value = NfcOperationMode.IdleRead
                postFeedback(false, "Erro ao Gravar", err.message ?: "Não foi possível gravar na tag.")
            }
        )
    }

    private fun handleCloneCapture(tag: Tag, mode: NfcOperationMode.CloneCapture) {
        val info = NfcTagEngine.inspectTag(tag, includeRawMemory = false)
        val b64 = info.rawNdefBase64
        if (b64.isNullOrBlank()) {
            _operationMode.value = NfcOperationMode.IdleRead
            postFeedback(false, "Tag sem Dados NDEF", "A tag ${info.uidColonHex} não contém uma mensagem NDEF copiável.")
            return
        }
        val rawBytes = Base64.decode(b64, Base64.NO_WRAP)
        _operationMode.value = NfcOperationMode.CloneWrite(
            rawNdefBytes = rawBytes,
            sourceUid = info.uidColonHex,
            multiTarget = mode.multiTarget,
            clonedCount = 0
        )
        postFeedback(true, "Tag Origem Capturada (${rawBytes.size} B)", "Agora encoste a tag de destino para concluir a clonagem.")
    }

    private fun handleCloneWrite(tag: Tag, mode: NfcOperationMode.CloneWrite) {
        val msg = runCatching { NdefMessage(mode.rawNdefBytes) }.getOrElse {
            _operationMode.value = NfcOperationMode.IdleRead
            postFeedback(false, "Erro no Buffer", "Falha ao reconstruir mensagem NDEF.")
            return
        }
        NfcTagEngine.writeMessage(tag, msg).fold(
            onSuccess = { bytes ->
                if (mode.multiTarget) {
                    val count = mode.clonedCount + 1
                    _operationMode.value = mode.copy(clonedCount = count)
                    postFeedback(true, "Clone #$count Gravado ($bytes B)", "Aproxime a próxima tag para clonar novamente.")
                } else {
                    _operationMode.value = NfcOperationMode.IdleRead
                    postFeedback(true, "Tag Clonada com Sucesso!", "$bytes bytes copiados de ${mode.sourceUid} para ${tag.id?.toHex(":") ?: ""}.")
                }
            },
            onFailure = { err ->
                if (!mode.multiTarget) _operationMode.value = NfcOperationMode.IdleRead
                postFeedback(false, "Erro ao Clonar", err.message ?: "Falha na gravação da tag destino.")
            }
        )
    }

    private fun handleSimpleOp(result: Result<String>, successTitle: String) {
        _operationMode.value = NfcOperationMode.IdleRead
        result.fold(
            onSuccess = { msg -> postFeedback(true, successTitle, msg) },
            onFailure = { err -> postFeedback(false, "Operação Falhou", err.message ?: "Erro desconhecido.") }
        )
    }

    private fun handleRawMemoryDump(tag: Tag, customKeyHex: String) {
        val blocks = NfcRawMemoryEngine.readRawMemory(tag, customKeyHex)
        _rawMemoryBlocks.value = blocks
        val info = NfcTagEngine.inspectTag(tag, includeRawMemory = false).copy(rawMemory = blocks)
        _isViewingHistoryTag.value = false
        _lastScannedTag.value = info
        _operationMode.value = NfcOperationMode.IdleRead
        if (blocks.isEmpty()) {
            postFeedback(false, "Memória Indisponível", "Esta tag não permitiu leitura de páginas/setores brutos.")
        } else {
            postFeedback(true, "Dump Hex Concluído", "${blocks.size} blocos/páginas lidos de ${info.chipModel} (${info.uidColonHex}).")
        }
    }

    private fun handleApduCommand(tag: Tag, commandHex: String) {
        _operationMode.value = NfcOperationMode.IdleRead
        NfcRawMemoryEngine.sendApdu(tag, commandHex).fold(
            onSuccess = { exchange ->
                _apduHistory.value = (listOf(exchange) + _apduHistory.value).take(40)
                postFeedback(
                    success = exchange.statusWord == "9000",
                    title = "APDU SW=${exchange.statusWord} (${exchange.latencyMs} ms)",
                    message = exchange.statusDescription
                )
            },
            onFailure = { err ->
                postFeedback(false, "Erro APDU", err.message ?: "Falha ao enviar APDU.")
            }
        )
    }

    private suspend fun handleBindAutomationUid(tag: Tag, ruleId: String) {
        val uid = tag.id?.toHex(":") ?: ""
        _operationMode.value = NfcOperationMode.IdleRead
        val existing = automationRules.value.firstOrNull { it.id == ruleId }
        if (existing != null && uid.isNotBlank()) {
            val updated = existing.copy(triggerUid = uid)
            saveAutomationRule(updated)
            postFeedback(true, "Tag Vinculada!", "A automação \"${existing.name}\" será disparada sempre que encostar $uid.")
        } else {
            postFeedback(false, "Falha ao Vincular", "Não foi possível ler o UID da tag.")
        }
    }

    private fun handleVerifyNxpOriginality(tag: Tag) {
        _operationMode.value = NfcOperationMode.IdleRead
        NfcRawMemoryEngine.inspectNxpOriginalityAndCounter(tag).fold(
            onSuccess = { report ->
                _nxpOriginalityReport.value = report
                postFeedback(
                    success = report.isLikelyOriginalNxp,
                    title = if (report.isLikelyOriginalNxp) "Chip NXP Original!" else "Verificação Concluída",
                    message = "${report.detectedModel} • ${report.verdictSummary}"
                )
            },
            onFailure = { err ->
                postFeedback(false, "Erro na Verificação NXP", err.message ?: "Falha ao ler assinatura ECC.")
            }
        )
    }

    private fun handleCompareCapture(tag: Tag, isSlotA: Boolean) {
        _operationMode.value = NfcOperationMode.IdleRead
        val info = NfcTagEngine.inspectTag(tag, includeRawMemory = true)
        if (isSlotA) {
            _compareTagA.value = info
            val b = _compareTagB.value
            if (b != null) {
                val diff = io.github.leandromeda.nfcpulse.data.nfc.TagDiffHelper.computeDiff(info, b)
                _compareDiffReport.value = diff
                saveComparisonHistory(info, b, diff)
                postFeedback(
                    true,
                    "Comparativo Pronto",
                    if (diff.isNdefIdentical) "Conteúdo NDEF idêntico • ${diff.differenceCount} diferença(s) total."
                    else "${diff.differenceCount} diferença(s) encontrada(s) entre Tag A e Tag B."
                )
            } else {
                _compareDiffReport.value = null
                postFeedback(true, "Tag A Capturada", "${info.chipModel} (${info.uidColonHex}). Agora capture a Tag B para comparar.")
            }
        } else {
            _compareTagB.value = info
            val a = _compareTagA.value
            if (a != null) {
                val diff = io.github.leandromeda.nfcpulse.data.nfc.TagDiffHelper.computeDiff(a, info)
                _compareDiffReport.value = diff
                saveComparisonHistory(a, info, diff)
                postFeedback(
                    true,
                    "Comparativo Pronto",
                    if (diff.isNdefIdentical) "Conteúdo NDEF idêntico • ${diff.differenceCount} diferença(s) total."
                    else "${diff.differenceCount} diferença(s) encontrada(s) entre Tag A e Tag B."
                )
            } else {
                _compareDiffReport.value = null
                postFeedback(true, "Tag B Capturada", "${info.chipModel} (${info.uidColonHex}). Capture a Tag A para comparar.")
            }
        }
    }

    private fun saveComparisonHistory(
        tagA: ScannedTagInfo,
        tagB: ScannedTagInfo,
        diff: io.github.leandromeda.nfcpulse.data.nfc.TagDiffReport
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                db.tagComparisonDao().insert(
                    TagComparisonEntity(
                        tagAUid = tagA.uidColonHex,
                        tagAChipModel = tagA.chipModel.ifBlank { "Tag NFC" },
                        tagBUid = tagB.uidColonHex,
                        tagBChipModel = tagB.chipModel.ifBlank { "Tag NFC" },
                        isNdefIdentical = diff.isNdefIdentical,
                        differenceCount = diff.differenceCount,
                        tagAJson = json.encodeToString(tagA),
                        tagBJson = json.encodeToString(tagB),
                        comparedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun loadComparisonFromHistory(item: TagComparisonEntity) {
        runCatching {
            val tagA = json.decodeFromString<ScannedTagInfo>(item.tagAJson)
            val tagB = json.decodeFromString<ScannedTagInfo>(item.tagBJson)
            tagA to tagB
        }.onSuccess { (tagA, tagB) ->
            _compareTagA.value = tagA
            _compareTagB.value = tagB
            _compareDiffReport.value = io.github.leandromeda.nfcpulse.data.nfc.TagDiffHelper.computeDiff(tagA, tagB)
            postFeedback(true, "Comparação Carregada", "${item.tagAChipModel} × ${item.tagBChipModel}")
        }
    }

    fun deleteComparisonHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.tagComparisonDao().deleteById(id)
        }
    }

    fun clearComparisonHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            db.tagComparisonDao().clearAll()
        }
    }

    fun clearComparison() {
        _compareTagA.value = null
        _compareTagB.value = null
        _compareDiffReport.value = null
    }

    // ==================== WRITER & TEMPLATES ====================

    fun addDraft(draft: RecordDraft) {
        _writeDrafts.value = _writeDrafts.value + draft
    }

    fun updateDraft(updated: RecordDraft) {
        _writeDrafts.value = _writeDrafts.value.map { if (it.id == updated.id) updated else it }
    }

    fun duplicateDraft(draft: RecordDraft) {
        val list = _writeDrafts.value.toMutableList()
        val idx = list.indexOfFirst { it.id == draft.id }
        val copy = draft.copy(id = java.util.UUID.randomUUID().toString())
        if (idx >= 0) list.add(idx + 1, copy) else list.add(copy)
        _writeDrafts.value = list
    }

    fun removeDraft(id: String) {
        _writeDrafts.value = _writeDrafts.value.filterNot { it.id == id }
    }

    fun moveDraft(index: Int, delta: Int) {
        val list = _writeDrafts.value.toMutableList()
        val target = index + delta
        if (index in list.indices && target in list.indices) {
            val item = list.removeAt(index)
            list.add(target, item)
            _writeDrafts.value = list
        }
    }

    fun clearDrafts() {
        _writeDrafts.value = emptyList()
    }

    fun setMultiWrite(enabled: Boolean) {
        _multiWriteEnabled.value = enabled
    }

    private fun handleImportDraftsFromTag(tag: Tag) {
        _operationMode.value = NfcOperationMode.IdleRead
        val info = NfcTagEngine.inspectTag(tag, includeRawMemory = false)
        val imported = convertTagToDrafts(info)
        if (imported.isEmpty()) {
            postFeedback(false, "Tag sem Registros NDEF", "A tag ${info.uidColonHex} não possui registros NDEF importáveis.")
            return
        }
        _writeDrafts.value = _writeDrafts.value + imported
        postFeedback(
            true,
            "${imported.size} Registro(s) Importado(s)",
            "Registros da tag ${info.uidColonHex} adicionados à fila de gravação."
        )
    }

    private fun convertTagToDrafts(tag: ScannedTagInfo): List<RecordDraft> =
        tag.records.map { rec ->
            when (rec.kind) {
                RecordKind.TEXT, RecordKind.EMERGENCY_ICE ->
                    RecordDraft(kind = RecordKind.TEXT, primaryValue = rec.content)
                RecordKind.ENCRYPTED_NOTE ->
                    RecordDraft(
                        kind = RecordKind.ENCRYPTED_NOTE,
                        primaryValue = rec.content,
                        secondaryValue = rec.idString.ifBlank { rec.details["Rótulo"].orEmpty() }
                    )
                RecordKind.CRYPTO_PIX ->
                    if (rec.content.startsWith("http://", true) || rec.content.startsWith("https://", true))
                        RecordDraft(kind = RecordKind.CRYPTO_PIX, primaryValue = rec.content, extraFields = mapOf("coin" to "Link"))
                    else
                        RecordDraft(kind = RecordKind.CRYPTO_PIX, primaryValue = rec.content, extraFields = mapOf("coin" to "PIX"))
                RecordKind.URL,
                RecordKind.SOCIAL,
                RecordKind.LINK_IN_BIO,
                RecordKind.SEARCH,
                RecordKind.VIDEO,
                RecordKind.FILE_LINK ->
                    RecordDraft(kind = RecordKind.URL, primaryValue = rec.content, extraFields = mapOf("scheme" to ""))
                RecordKind.CUSTOM_URI,
                RecordKind.LOCATION,
                RecordKind.CUSTOM_LOCATION,
                RecordKind.ADDRESS,
                RecordKind.DESTINATION,
                RecordKind.NEARBY_SEARCH,
                RecordKind.STREET_VIEW ->
                    RecordDraft(kind = RecordKind.CUSTOM_URI, primaryValue = rec.content)
                RecordKind.SMS -> {
                    val raw = rec.content.removePrefix("sms:").removePrefix("SMSTO:")
                    val parts = raw.split("?body=", limit = 2)
                    RecordDraft(kind = RecordKind.SMS, primaryValue = parts[0], secondaryValue = parts.getOrNull(1).orEmpty())
                }
                RecordKind.WIFI ->
                    RecordDraft(
                        kind = RecordKind.WIFI,
                        primaryValue = rec.details["SSID"] ?: "",
                        secondaryValue = rec.details["Senha"] ?: "",
                        extraFields = mapOf("auth" to "WPA2", "enc" to "AES")
                    )
                RecordKind.PHONE ->
                    RecordDraft(kind = RecordKind.PHONE, primaryValue = rec.content.removePrefix("tel:"))
                RecordKind.EMAIL ->
                    RecordDraft(kind = RecordKind.EMAIL, primaryValue = rec.content.removePrefix("mailto:"))
                RecordKind.APP_AAR ->
                    RecordDraft(kind = RecordKind.APP_AAR, primaryValue = rec.content)
                RecordKind.FILAMENT_3D ->
                    RecordDraft(
                        kind = RecordKind.FILAMENT_3D,
                        primaryValue = rec.details["Marca"] ?: "",
                        secondaryValue = rec.details["Cor"] ?: "#FFFFFF",
                        tertiaryValue = rec.details["Temp. Bico"]?.filter(Char::isDigit) ?: "210",
                        quaternaryValue = rec.details["Temp. Mesa"]?.filter(Char::isDigit) ?: "60",
                        extraFields = mapOf(
                            "material" to (rec.details["Material"] ?: "PLA"),
                            "diameter" to (rec.details["Diâmetro"]?.replace(" mm", "")?.trim() ?: "1.75"),
                            "weightGrams" to (rec.details["Peso"]?.filter(Char::isDigit) ?: "1000")
                        )
                    )
                else ->
                    RecordDraft(kind = RecordKind.CUSTOM_MIME, primaryValue = rec.typeString.ifBlank { "text/plain" }, secondaryValue = rec.content)
            }
        }

    fun loadTagIntoWriter(tag: ScannedTagInfo) {
        val drafts = convertTagToDrafts(tag)
        _writeDrafts.value = drafts
        postFeedback(true, "Registros Carregados", "${drafts.size} registro(s) enviados para a aba Gravar.")
    }

    fun saveCurrentDraftsAsTemplate(name: String) {
        val drafts = _writeDrafts.value
        if (drafts.isEmpty() || name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.ndefTemplateDao().insert(
                NdefTemplateEntity(
                    name = name.trim(),
                    draftsJson = json.encodeToString(drafts),
                    recordCount = drafts.size,
                    estimatedBytes = NdefCodec.estimateByteSize(drafts)
                )
            )
            postFeedback(true, "Perfil Salvo", "O perfil \"${name.trim()}\" foi salvo localmente.")
        }
    }

    fun loadTemplate(entity: NdefTemplateEntity, append: Boolean = false) {
        runCatching { json.decodeFromString<List<RecordDraft>>(entity.draftsJson) }
            .onSuccess { loaded ->
                val freshIds = loaded.map { it.copy(id = java.util.UUID.randomUUID().toString()) }
                _writeDrafts.value = if (append) _writeDrafts.value + freshIds else freshIds
                postFeedback(
                    true,
                    if (append) "Perfil Adicionado" else "Perfil Carregado",
                    "\"${entity.name}\" (${loaded.size} registro(s)) pronto para gravação."
                )
            }
    }

    fun renameTemplate(id: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            db.ndefTemplateDao().rename(id, trimmed)
            postFeedback(true, "Perfil Renomeado", "Renomeado para \"$trimmed\".")
        }
    }

    fun duplicateTemplate(entity: NdefTemplateEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ndefTemplateDao().insert(
                entity.copy(
                    id = 0,
                    name = "${entity.name} (cópia)",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            postFeedback(true, "Perfil Duplicado", "\"${entity.name} (cópia)\" criado.")
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            db.ndefTemplateDao().deleteById(id)
            postFeedback(true, "Perfil Excluído", "O perfil foi removido da lista.")
        }
    }

    fun exportAllTemplatesJson(): String? {
        val list = savedTemplates.value
        if (list.isEmpty()) {
            postFeedback(false, "Nenhum Perfil Salvo", "Salve pelo menos um perfil antes de exportar.")
            return null
        }
        val items = list.mapNotNull { entity ->
            runCatching { json.decodeFromString<List<RecordDraft>>(entity.draftsJson) }
                .getOrNull()
                ?.let { ProfileExportItem(name = entity.name, drafts = it) }
        }
        val bundle = ProfileExportBundle(profiles = items)
        return json.encodeToString(bundle)
    }

    fun importTemplatesFromJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val importedProfiles: List<ProfileExportItem> = runCatching {
                json.decodeFromString<ProfileExportBundle>(rawJson).profiles
            }.recoverCatching {
                json.decodeFromString<List<ProfileExportItem>>(rawJson)
            }.recoverCatching {
                val singleDrafts = json.decodeFromString<List<RecordDraft>>(rawJson)
                listOf(ProfileExportItem(name = "Perfil Importado", drafts = singleDrafts))
            }.getOrElse { err ->
                postFeedback(false, "JSON Inválido", "Não foi possível ler os perfis: ${err.message ?: "formato inválido"}")
                return@launch
            }

            if (importedProfiles.isEmpty()) {
                postFeedback(false, "Arquivo Vazio", "Nenhum perfil encontrado no JSON informado.")
                return@launch
            }

            importedProfiles.forEach { item ->
                val safeDrafts = item.drafts.map { it.copy(id = java.util.UUID.randomUUID().toString()) }
                db.ndefTemplateDao().insert(
                    NdefTemplateEntity(
                        name = item.name.ifBlank { "Perfil Importado" },
                        draftsJson = json.encodeToString(safeDrafts),
                        recordCount = safeDrafts.size,
                        estimatedBytes = NdefCodec.estimateByteSize(safeDrafts)
                    )
                )
            }
            postFeedback(true, "Perfis Importados!", "${importedProfiles.size} perfil(is) importado(s) com sucesso.")
        }
    }

    fun importDraftsFromCsv(csvText: String) {
        val parsed = CsvRecordImporter.parseCsv(csvText)
        if (parsed.isEmpty()) {
            postFeedback(false, "CSV Vazio ou Inválido", "Use linhas como: TEXT,Olá mundo ou URL,https://github.com/Leandromeda")
            return
        }
        _writeDrafts.value = _writeDrafts.value + parsed
        postFeedback(true, "CSV Importado!", "${parsed.size} registro(s) adicionado(s) à lista de gravação.")
    }

    fun emulateCurrentDraftsViaHce() {
        val drafts = _writeDrafts.value
        if (drafts.isEmpty()) {
            postFeedback(false, "Lista Vazia", "Adicione pelo menos um registro antes de emular como tag NFC.")
            return
        }
        HceController.updateActiveDrafts("Emulação do Gravador (${drafts.size})", drafts)
        val size = NdefCodec.estimateByteSize(drafts)
        postFeedback(
            true,
            "Emulando Tag NFC (HCE Ativo)!",
            "${drafts.size} registro(s) ($size B) ativos como Tag Type 4. Encoste outro leitor NFC neste aparelho!"
        )
    }

    // ==================== HISTORY ====================

    fun toggleHistoryFavorite(item: TagHistoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.tagHistoryDao().setFavorite(item.id, !item.isFavorite)
        }
    }

    fun openHistoryItem(item: TagHistoryEntity) {
        runCatching { json.decodeFromString<ScannedTagInfo>(item.tagInfoJson) }
            .onSuccess {
                _isViewingHistoryTag.value = true
                _lastScannedTag.value = it
            }
    }

    fun clearScannedTag() {
        _lastScannedTag.value = null
        _isViewingHistoryTag.value = false
        _operationMode.value = NfcOperationMode.IdleRead
    }

    fun updateHistoryNote(id: Long, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.tagHistoryDao().updateNote(id, note.trim())
        }
    }

    fun saveOrUpdateScannedTagMeta(
        tag: ScannedTagInfo,
        note: String? = null,
        toggleFavorite: Boolean = false
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = tag.records.firstOrNull()?.let { "${it.title}: ${it.content.take(60)}" }
                ?: "${tag.chipModel} (${tag.technologies.joinToString(", ")})"
            val existing = historyItems.value.firstOrNull {
                it.uidHex.equals(tag.uidColonHex, ignoreCase = true)
            } ?: db.tagHistoryDao().findLatestByUidAndSummary(tag.uidColonHex, summary)

            if (existing != null) {
                if (note != null) {
                    db.tagHistoryDao().updateNote(existing.id, note.trim())
                }
                if (toggleFavorite) {
                    db.tagHistoryDao().setFavorite(existing.id, !existing.isFavorite)
                }
            } else {
                db.tagHistoryDao().insert(
                    TagHistoryEntity(
                        uidHex = tag.uidColonHex,
                        chipModel = tag.chipModel,
                        manufacturer = tag.manufacturer,
                        summary = summary,
                        tagInfoJson = json.encodeToString(tag),
                        isFavorite = toggleFavorite,
                        note = note?.trim().orEmpty(),
                        scannedAtMillis = tag.scannedAtMillis
                    )
                )
            }
        }
    }

    fun loadTagIntoCompareA(info: ScannedTagInfo) {
        _compareTagA.value = info
        val b = _compareTagB.value
        if (b != null) {
            val diff = io.github.leandromeda.nfcpulse.data.nfc.TagDiffHelper.computeDiff(info, b)
            _compareDiffReport.value = diff
            saveComparisonHistory(info, b, diff)
            postFeedback(
                true,
                "Comparativo Pronto",
                if (diff.isNdefIdentical) "Conteúdo NDEF idêntico • ${diff.differenceCount} diferença(s) total."
                else "${diff.differenceCount} diferença(s) encontrada(s) entre Tag A e Tag B."
            )
        } else {
            _compareDiffReport.value = null
            postFeedback(true, "Tag A Carregada", "${info.chipModel} (${info.uidColonHex}) pronta para comparar. Agora leia a Tag B.")
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) { db.tagHistoryDao().deleteById(id) }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) { db.tagHistoryDao().clearAll() }
    }

    fun exportLastTagJson(): String? = _lastScannedTag.value?.let { json.encodeToString(it) }

    // ==================== HCE ====================

    fun toggleHce(enabled: Boolean) {
        HceController.setEnabled(enabled)
        postFeedback(
            true,
            if (enabled) "Emulação HCE Ativada" else "Emulação HCE Pausada",
            if (enabled) "Encoste outro celular NFC neste aparelho para ler o cartão virtual." else "Serviço HCE em espera."
        )
    }

    fun selectHceProfile(profile: HceProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            db.hceProfileDao().deactivateAll()
            val updated = profile.copy(isActive = true)
            db.hceProfileDao().upsert(HceProfileEntity(updated.id, updated.name, json.encodeToString(updated), true))
            HceController.updateActiveProfile(updated)
        }
    }

    fun saveHceProfile(profile: HceProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            if (profile.isActive) db.hceProfileDao().deactivateAll()
            db.hceProfileDao().upsert(HceProfileEntity(profile.id, profile.name, json.encodeToString(profile), profile.isActive))
            if (profile.isActive) HceController.updateActiveProfile(profile)
        }
    }

    fun deleteHceProfile(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.hceProfileDao().deleteById(id) }
    }

    fun clearHceLogs() {
        _hceLogs.value = emptyList()
    }

    fun startHceEmulationById(profileId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entities = db.hceProfileDao().observeAll().first()
            val entity = entities.firstOrNull { it.id == profileId }
            val found = entity?.let { runCatching { json.decodeFromString<HceProfile>(it.profileJson) }.getOrNull() }
            if (found != null) {
                db.hceProfileDao().deactivateAll()
                val updated = found.copy(isActive = true)
                db.hceProfileDao().upsert(HceProfileEntity(updated.id, updated.name, json.encodeToString(updated), true))
                HceController.updateActiveProfile(updated)
                HceController.setEnabled(true)
                _openHceScreenEvent.value = _openHceScreenEvent.value + 1
                _walletModeActive.value = true
                postFeedback(
                    true,
                    "Emulando: ${updated.name}",
                    "Cartão virtual ativo! Encoste a traseira do aparelho no leitor NFC agora."
                )
            } else {
                postFeedback(false, "Cartão Não Encontrado", "O cartão virtual vinculado a este atalho foi removido.")
            }
        }
    }

    fun openWalletMode() {
        if (HceController.activeProfile.value != null) {
            if (!HceController.isEnabled.value) {
                HceController.setEnabled(true)
            }
            _walletModeActive.value = true
        }
    }

    fun closeWalletMode() {
        _walletModeActive.value = false
    }

    fun pinHceCardShortcut(profile: HceProfile, customLabel: String) {
        io.github.leandromeda.nfcpulse.data.nfc.AutomationShortcutHelper.pinHceCardShortcut(app, profile, customLabel).fold(
            onSuccess = { msg -> postFeedback(true, "Atalho Criado!", msg) },
            onFailure = { err -> postFeedback(false, "Atalho Indisponível", err.message ?: "Não foi possível fixar o cartão.") }
        )
    }

    // ==================== AUTOMATIONS ====================

    fun saveAutomationRule(rule: AutomationRule) {
        viewModelScope.launch(Dispatchers.IO) {
            db.automationRuleDao().upsert(
                AutomationRuleEntity(
                    id = rule.id,
                    name = rule.name,
                    triggerUid = rule.triggerUid,
                    enabled = rule.enabled,
                    ruleJson = json.encodeToString(rule),
                    runCount = rule.runCount,
                    createdAtMillis = rule.createdAt
                )
            )
        }
    }

    fun deleteAutomationRule(id: String) {
        viewModelScope.launch(Dispatchers.IO) { db.automationRuleDao().deleteById(id) }
    }

    fun writeAutomationRuleToTag(rule: AutomationRule) {
        val draft = RecordDraft(
            kind = RecordKind.AUTOMATION,
            primaryValue = json.encodeToString(rule)
        )
        _operationMode.value = NfcOperationMode.Write(listOf(draft), multiWrite = false)
    }

    fun testRunAutomation(rule: AutomationRule) {
        viewModelScope.launch { runAutomationRuleInternal(rule, ignoreConditions = true) }
    }

    fun runAutomationById(ruleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entities = db.automationRuleDao().observeAll().first()
            val found = entities.firstOrNull { it.id == ruleId }
                ?.let { runCatching { json.decodeFromString<AutomationRule>(it.ruleJson) }.getOrNull() }
            if (found != null) {
                runAutomationRuleInternal(found, ignoreConditions = false)
            } else {
                postFeedback(false, "Atalho Não Encontrado", "A automação vinculada a este atalho foi removida.")
            }
        }
    }

    fun pinAutomationShortcut(rule: AutomationRule, customLabel: String) {
        io.github.leandromeda.nfcpulse.data.nfc.AutomationShortcutHelper.pinAutomationShortcut(app, rule, customLabel).fold(
            onSuccess = { msg -> postFeedback(true, "Atalho Criado!", msg) },
            onFailure = { err -> postFeedback(false, "Atalho Indisponível", err.message ?: "Não foi possível fixar o atalho.") }
        )
    }

    private suspend fun runAutomationRuleInternal(rule: AutomationRule, ignoreConditions: Boolean = false) {
        val logs = automationEngine.executeRule(rule, ignoreConditions = ignoreConditions) { idx, label ->
            _runningAutomationStep.value = idx to label
        }
        _runningAutomationStep.value = null
        val skipped = logs.firstOrNull()?.startsWith("Ignorada") == true
        if (!skipped) {
            val updated = rule.copy(runCount = rule.runCount + 1)
            saveAutomationRule(updated)
        }
        postFeedback(
            !skipped,
            if (skipped) "Condição Não Atendida" else "Automação \"${rule.name}\" Executada",
            logs.joinToString("\n")
        )
    }

    fun createDefaultAutomations(): List<AutomationRule> {
        val now = System.currentTimeMillis()
        return listOf(
            AutomationRule(
                id = "default_auto_desk",
                name = "Modo Mesa / Escritório",
                createdAt = now - 2_000L,
                actions = listOf(
                    AutomationAction(type = AutomationActionType.VIBRATE),
                    AutomationAction(type = AutomationActionType.SET_RINGER_MODE, param1 = "Vibrar"),
                    AutomationAction(type = AutomationActionType.SET_MEDIA_VOLUME, param1 = "25"),
                    AutomationAction(type = AutomationActionType.SHOW_NOTIFICATION, param1 = "NFCitto", param2 = "Modo Escritório ativado!")
                )
            ),
            AutomationRule(
                id = "default_auto_night",
                name = "Modo Noite / Dormir",
                createdAt = now - 1_000L,
                actions = listOf(
                    AutomationAction(type = AutomationActionType.VIBRATE),
                    AutomationAction(type = AutomationActionType.TOGGLE_DND),
                    AutomationAction(type = AutomationActionType.SET_MEDIA_VOLUME, param1 = "0"),
                    AutomationAction(type = AutomationActionType.SET_ALARM, param1 = "07:00", param2 = "Acordar"),
                    AutomationAction(type = AutomationActionType.SHOW_NOTIFICATION, param1 = "NFCitto", param2 = "Modo Noite ativado — bons sonhos!")
                )
            ),
            AutomationRule(
                id = "default_auto_car",
                name = "Modo Carro / Rota",
                createdAt = now,
                actions = listOf(
                    AutomationAction(type = AutomationActionType.VIBRATE),
                    AutomationAction(type = AutomationActionType.SET_RINGER_MODE, param1 = "Normal"),
                    AutomationAction(type = AutomationActionType.SET_MEDIA_VOLUME, param1 = "85"),
                    AutomationAction(type = AutomationActionType.MEDIA_PLAY_PAUSE),
                    AutomationAction(type = AutomationActionType.SPEAK_TTS, param1 = "Modo carro ativado. Boa viagem!"),
                    AutomationAction(type = AutomationActionType.SHOW_NOTIFICATION, param1 = "NFCitto", param2 = "Modo Carro ativado!")
                )
            )
        )
    }

    fun restoreDefaultAutomations() {
        viewModelScope.launch(Dispatchers.IO) {
            createDefaultAutomations().forEach { rule ->
                db.automationRuleDao().upsert(
                    AutomationRuleEntity(
                        id = rule.id,
                        name = rule.name,
                        triggerUid = rule.triggerUid,
                        enabled = rule.enabled,
                        ruleJson = json.encodeToString(rule),
                        runCount = rule.runCount,
                        createdAtMillis = rule.createdAt
                    )
                )
            }
            postFeedback(true, "Automações Prontas", "3 automações úteis foram adicionadas (Escritório, Noite e Carro).")
        }
    }

    // ==================== IN-APP UPDATER ====================

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _updateState.value = UpdateState.Checking
            updater.checkLatestRelease().fold(
                onSuccess = { release ->
                    if (release == null) {
                        _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        return@fold
                    }
                    val cmp = VersionComparator.compare(release.versionName, BuildConfig.VERSION_NAME)
                    if (cmp > 0) {
                        _updateState.value = UpdateState.Available(release)
                    } else {
                        _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                },
                onFailure = { err ->
                    if (!silent) _updateState.value = UpdateState.Error(err.message ?: "Erro ao verificar atualizações.")
                }
            )
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(release, 0L, release.apkSizeBytes, 0L)
            val result = updater.downloadAndVerifyApk(
                release = release,
                onProgress = { dl, total, speed ->
                    _updateState.value = UpdateState.Downloading(release, dl, total, speed)
                },
                onVerifying = {
                    _updateState.value = UpdateState.Verifying(release)
                }
            )
            result.fold(
                onSuccess = { (file, sha) ->
                    _updateState.value = UpdateState.ReadyToInstall(release, file.absolutePath, sha)
                },
                onFailure = { err ->
                    _updateState.value = UpdateState.Error(err.message ?: "Falha ao baixar atualização.")
                }
            )
        }
    }

    fun installDownloadedApk(apkPath: String, onNeedPermission: () -> Unit, onLaunchInstaller: (android.content.Intent) -> Unit) {
        if (!updater.canRequestPackageInstalls()) {
            onNeedPermission()
            return
        }
        val file = File(apkPath)
        if (!file.exists()) {
            _updateState.value = UpdateState.Error("Arquivo APK não encontrado no cache. Baixe novamente.")
            return
        }
        onLaunchInstaller(updater.createInstallIntent(file))
    }

    fun getUnknownSourcesIntent() = updater.createUnknownSourcesPermissionIntent()

    // ==================== PREFERENCES ====================

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { app.dataStore.edit { it[keyTheme] = mode.name } }
    }

    fun setVibrateOnScan(enabled: Boolean) {
        viewModelScope.launch { app.dataStore.edit { it[keyVibrate] = enabled } }
    }

    fun setAutoSaveHistory(enabled: Boolean) {
        viewModelScope.launch { app.dataStore.edit { it[keyAutoHistory] = enabled } }
    }

    fun setAutoRunAutomations(enabled: Boolean) {
        viewModelScope.launch { app.dataStore.edit { it[keyAutoRun] = enabled } }
    }

    fun setDeepMemoryScanOnRead(enabled: Boolean) {
        viewModelScope.launch { app.dataStore.edit { it[keyDeepRead] = enabled } }
    }
}

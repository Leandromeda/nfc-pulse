package io.github.leandromeda.nfcpulse

import android.app.PendingIntent
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.leandromeda.nfcpulse.data.nfc.AutomationShortcutHelper
import io.github.leandromeda.nfcpulse.domain.model.NfcOperationMode
import io.github.leandromeda.nfcpulse.domain.model.UpdateState
import io.github.leandromeda.nfcpulse.ui.components.ActiveNfcOperationDialog
import io.github.leandromeda.nfcpulse.ui.components.FeedbackBanner
import io.github.leandromeda.nfcpulse.ui.components.NfcStatusBanner
import io.github.leandromeda.nfcpulse.ui.screens.AnimatedSplashScreen
import io.github.leandromeda.nfcpulse.ui.screens.CardPuterAdvScreen
import io.github.leandromeda.nfcpulse.ui.screens.ChameleonScreen
import io.github.leandromeda.nfcpulse.ui.screens.EmulateAutomateScreen
import io.github.leandromeda.nfcpulse.ui.screens.HardwareDiagnosticsFullScreen
import io.github.leandromeda.nfcpulse.ui.screens.HceWalletFullScreen
import io.github.leandromeda.nfcpulse.ui.screens.MascotGalleryFullScreen
import io.github.leandromeda.nfcpulse.ui.screens.MoreScreen
import io.github.leandromeda.nfcpulse.ui.screens.ReadScreen
import io.github.leandromeda.nfcpulse.ui.screens.ToolsScreen
import io.github.leandromeda.nfcpulse.ui.screens.WriteScreen
import io.github.leandromeda.nfcpulse.ui.theme.NfcPulseTheme
import io.github.leandromeda.nfcpulse.ui.viewmodel.ChameleonViewModel
import io.github.leandromeda.nfcpulse.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val chameleonViewModel: ChameleonViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null
    private var showIntroSplash by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        refreshNfcState()

        val isFreshLaunch = savedInstanceState == null
        val launchedFromHistory = intent != null &&
            (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        val skipSplash = !isFreshLaunch || launchedFromHistory || shouldSkipIntroSplash(intent)
        showIntroSplash = !skipSplash

        if (isFreshLaunch && !launchedFromHistory) {
            handleNfcIntent(intent)
        }

        setContent {
            val prefs by viewModel.preferences.collectAsState()

            NfcPulseTheme(themeMode = prefs.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!showIntroSplash) {
                        NfcPulseMainScaffold(
                            viewModel = viewModel,
                            chameleonViewModel = chameleonViewModel,
                            onOpenNfcSettings = { openNfcSettings() },
                            onShareText = { title, content -> shareText(title, content) },
                            onInstallApk = { apkPath ->
                                viewModel.installDownloadedApk(
                                    apkPath = apkPath,
                                    onNeedPermission = {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Permita instalar atualizações do NFCitto e toque novamente em Instalar.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        startActivity(viewModel.getUnknownSourcesIntent())
                                    },
                                    onLaunchInstaller = { installIntent ->
                                        startActivity(installIntent)
                                    }
                                )
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showIntroSplash,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        AnimatedSplashScreen(onFinished = { showIntroSplash = false })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshNfcState()
        enableNfcForegroundDispatch()
    }

    override fun onPause() {
        super.onPause()
        disableNfcForegroundDispatch()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (shouldSkipIntroSplash(intent)) {
            showIntroSplash = false
        }
        refreshNfcState()
        handleNfcIntent(intent)
    }

    private fun shouldSkipIntroSplash(intent: Intent?): Boolean {
        if (intent == null) return false
        return AutomationShortcutHelper.shouldSkipIntroSplash(
            action = intent.action,
            hasNfcTagExtra = intent.hasExtra(NfcAdapter.EXTRA_TAG),
            hasShortcutExtra = intent.hasExtra(AutomationShortcutHelper.EXTRA_RULE_ID) ||
                intent.hasExtra(AutomationShortcutHelper.EXTRA_HCE_PROFILE_ID)
        )
    }

    private fun refreshNfcState() {
        val adapter = nfcAdapter ?: NfcAdapter.getDefaultAdapter(this).also { nfcAdapter = it }
        viewModel.updateNfcHardwareState(
            hasHardware = adapter != null,
            isEnabled = adapter?.isEnabled == true
        )
    }

    private fun enableNfcForegroundDispatch() {
        val adapter = nfcAdapter ?: NfcAdapter.getDefaultAdapter(this).also { nfcAdapter = it } ?: return
        if (!adapter.isEnabled) return
        val dispatchIntent = Intent(this, javaClass).addFlags(
            Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, dispatchIntent, flags)
        runCatching { adapter.enableForegroundDispatch(this, pendingIntent, null, null) }
    }

    private fun disableNfcForegroundDispatch() {
        val adapter = nfcAdapter ?: return
        runCatching { adapter.disableForegroundDispatch(this) }
    }

    private fun handleNfcIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action == AutomationShortcutHelper.ACTION_RUN_AUTOMATION) {
            val ruleId = intent.getStringExtra(AutomationShortcutHelper.EXTRA_RULE_ID)
            if (!ruleId.isNullOrBlank()) {
                viewModel.runAutomationById(ruleId)
            }
            return
        }
        if (action == AutomationShortcutHelper.ACTION_EMULATE_HCE) {
            val profileId = intent.getStringExtra(AutomationShortcutHelper.EXTRA_HCE_PROFILE_ID)
            if (!profileId.isNullOrBlank()) {
                viewModel.startHceEmulationById(profileId)
            }
            return
        }
        if (action == NfcAdapter.ACTION_TAG_DISCOVERED ||
            action == NfcAdapter.ACTION_TECH_DISCOVERED ||
            action == NfcAdapter.ACTION_NDEF_DISCOVERED
        ) {
            val tag: Tag? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
            }
            val intentMessages: List<NdefMessage> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
                    ?.filterNotNull()
                    .orEmpty()
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                    ?.mapNotNull { it as? NdefMessage }
                    .orEmpty()
            }
            if (tag != null) {
                viewModel.onTagDiscovered(tag, intentMessages)
            }
        }
    }

    private fun openNfcSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
            .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun shareText(title: String, content: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        startActivity(Intent.createChooser(send, title))
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NfcPulseMainScaffold(
    viewModel: MainViewModel,
    chameleonViewModel: ChameleonViewModel,
    onOpenNfcSettings: () -> Unit,
    onShareText: (String, String) -> Unit,
    onInstallApk: (String) -> Unit
) {
    val tabs = listOf(
        NavTab("Ler", Icons.Rounded.Nfc),
        NavTab("Gravar", Icons.Rounded.Create),
        NavTab("Chameleon", Icons.Rounded.Memory),
        NavTab("Funções", Icons.Rounded.Build),
        NavTab("Mais", Icons.Rounded.Menu)
    )
    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    var toolsSubMode by rememberSaveable { mutableIntStateOf(0) }
    var showHardwareDiagnostics by rememberSaveable { mutableStateOf(false) }
    var showMascotGallery by rememberSaveable { mutableStateOf(false) }

    val hasHardware by viewModel.hasNfcHardware.collectAsState()
    val isNfcEnabled by viewModel.isNfcEnabled.collectAsState()
    val operationMode by viewModel.operationMode.collectAsState()
    val scannedTag by viewModel.lastScannedTag.collectAsState()
    val isViewingHistoryTag by viewModel.isViewingHistoryTag.collectAsState()
    val feedback by viewModel.feedback.collectAsState()
    val drafts by viewModel.writeDrafts.collectAsState()
    val multiWrite by viewModel.multiWriteEnabled.collectAsState()
    val templates by viewModel.savedTemplates.collectAsState()
    val rawMemory by viewModel.rawMemoryBlocks.collectAsState()
    val apduHistory by viewModel.apduHistory.collectAsState()
    val nxpOriginality by viewModel.nxpOriginalityReport.collectAsState()
    val compareTagA by viewModel.compareTagA.collectAsState()
    val compareTagB by viewModel.compareTagB.collectAsState()
    val compareDiff by viewModel.compareDiffReport.collectAsState()
    val comparisonHistory by viewModel.comparisonHistory.collectAsState()
    val hceEnabled by viewModel.hceEnabled.collectAsState()
    val hceProfiles by viewModel.hceProfiles.collectAsState()
    val hceActive by viewModel.hceActiveProfile.collectAsState()
    val hceLogs by viewModel.hceLogs.collectAsState()
    val openHceEvent by viewModel.openHceScreenEvent.collectAsState()
    val openReadEvent by viewModel.openReadScreenEvent.collectAsState()
    val walletModeActive by viewModel.walletModeActive.collectAsState()
    val rules by viewModel.automationRules.collectAsState()
    val runningStep by viewModel.runningAutomationStep.collectAsState()
    val history by viewModel.historyItems.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val updateState by viewModel.updateState.collectAsState()

    LaunchedEffect(openHceEvent) {
        if (openHceEvent > 0) {
            showHardwareDiagnostics = false
            showMascotGallery = false
            currentTab = 3
            toolsSubMode = 1
        }
    }
    LaunchedEffect(openReadEvent) {
        if (openReadEvent > 0) {
            showHardwareDiagnostics = false
            showMascotGallery = false
            viewModel.closeWalletMode()
            currentTab = 0
        }
    }
    val chameleonConnected by chameleonViewModel.isConnected.collectAsState()
    val chameleonInfo by chameleonViewModel.deviceInfo.collectAsState()
    val chameleonSavedCards by chameleonViewModel.savedCards.collectAsState()

    val hasUpdateBadge = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall

    val activeWalletCard = hceActive
    if (walletModeActive && activeWalletCard != null) {
        HceWalletFullScreen(
            profile = activeWalletCard,
            hceEnabled = hceEnabled,
            latestApdu = hceLogs.firstOrNull(),
            onToggleHce = { viewModel.toggleHce(it) },
            onClose = { viewModel.closeWalletMode() }
        )
        return
    }

    if (showHardwareDiagnostics) {
        HardwareDiagnosticsFullScreen(
            chameleonConnected = chameleonConnected,
            chameleonInfo = chameleonInfo,
            onClose = { showHardwareDiagnostics = false }
        )
        return
    }

    if (showMascotGallery) {
        MascotGalleryFullScreen(
            onClose = { showMascotGallery = false }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NFCitto", fontWeight = FontWeight.Bold)
                        Text(
                            text = when (currentTab) {
                                0 -> "Leitor, Inspetor & Histórico"
                                1 -> "Gravador NDEF Multi-Registro"
                                2 -> "Chameleon Ultra & Lite Hub"
                                3 -> "Ferramentas, HCE & CardPuter"
                                else -> "Atualizações, Preferências & Créditos"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showHardwareDiagnostics = true }) {
                        Icon(
                            Icons.Rounded.PhoneAndroid,
                            contentDescription = "Análise de Hardware NFC",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (hasUpdateBadge) {
                        IconButton(onClick = { currentTab = 4 }) {
                            BadgedBox(badge = { Badge() }) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = "Nova atualização disponível")
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = {
                            when {
                                idx == 2 && chameleonConnected -> BadgedBox(badge = { Badge() }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                                idx == 4 && hasUpdateBadge -> BadgedBox(badge = { Badge() }) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                                else -> Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (currentTab != 2) {
                NfcStatusBanner(
                    hasNfcHardware = hasHardware,
                    isNfcEnabled = isNfcEnabled,
                    onOpenSettings = onOpenNfcSettings,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                FeedbackBanner(
                    feedback = feedback,
                    onDismiss = { viewModel.clearFeedback() },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    0 -> ReadScreen(
                        scannedTag = scannedTag,
                        isNfcEnabled = isNfcEnabled,
                        isViewingHistoryTag = isViewingHistoryTag,
                        historyItems = history,
                        onClearScannedTag = { viewModel.clearScannedTag() },
                        onOpenHistoryTag = { entity -> viewModel.openHistoryItem(entity) },
                        onToggleFavorite = { viewModel.toggleHistoryFavorite(it) },
                        onUpdateHistoryNote = { id, note -> viewModel.updateHistoryNote(id, note) },
                        onDeleteHistory = { viewModel.deleteHistoryItem(it) },
                        onClearHistory = { viewModel.clearHistory() },
                        onCompareTag = { tag ->
                            viewModel.loadTagIntoCompareA(tag)
                            currentTab = 3
                            toolsSubMode = 0
                        },
                        onToggleScannedTagFavorite = { tag ->
                            viewModel.saveOrUpdateScannedTagMeta(tag, toggleFavorite = true)
                        },
                        onSaveScannedTagNote = { tag, note ->
                            viewModel.saveOrUpdateScannedTagMeta(tag, note = note)
                        },
                        onOpenWriter = { currentTab = 1 },
                        onOpenHardwareDiagnostics = { showHardwareDiagnostics = true },
                        onCloneFromCurrent = { bytes, uid ->
                            viewModel.setOperationMode(
                                NfcOperationMode.CloneWrite(
                                    rawNdefBytes = bytes,
                                    sourceUid = uid,
                                    multiTarget = false
                                )
                            )
                        },
                        onEditInWriter = { tag ->
                            viewModel.loadTagIntoWriter(tag)
                            currentTab = 1
                        },
                        onRequestDeepDump = {
                            viewModel.setOperationMode(NfcOperationMode.RawMemoryRead(""))
                        },
                        onShareJson = {
                            viewModel.exportLastTagJson()?.let { json ->
                                onShareText("NFCitto — Tag ${scannedTag?.uidColonHex ?: ""}", json)
                            }
                        }
                    )

                    1 -> WriteScreen(
                        drafts = drafts,
                        multiWriteEnabled = multiWrite,
                        savedTemplates = templates,
                        isEmulatingWriterDrafts = hceEnabled && hceActive?.id == "writer_live_emulation",
                        onAddDraft = { viewModel.addDraft(it) },
                        onUpdateDraft = { viewModel.updateDraft(it) },
                        onDuplicateDraft = { viewModel.duplicateDraft(it) },
                        onRemoveDraft = { viewModel.removeDraft(it) },
                        onMoveDraft = { i, d -> viewModel.moveDraft(i, d) },
                        onClearDrafts = { viewModel.clearDrafts() },
                        onToggleMultiWrite = { viewModel.setMultiWrite(it) },
                        onStartWrite = {
                            if (drafts.isNotEmpty()) {
                                viewModel.setOperationMode(NfcOperationMode.Write(drafts, multiWrite))
                            }
                        },
                        onSaveTemplate = { viewModel.saveCurrentDraftsAsTemplate(it) },
                        onLoadTemplate = { tpl, append -> viewModel.loadTemplate(tpl, append) },
                        onRenameTemplate = { id, newName -> viewModel.renameTemplate(id, newName) },
                        onDuplicateTemplate = { viewModel.duplicateTemplate(it) },
                        onDeleteTemplate = { viewModel.deleteTemplate(it) },
                        onExportAllTemplatesJson = { viewModel.exportAllTemplatesJson() },
                        onImportTemplatesJson = { viewModel.importTemplatesFromJson(it) },
                        onImportFromTag = { viewModel.setOperationMode(NfcOperationMode.ImportDraftsFromTag) },
                        onImportCsv = { viewModel.importDraftsFromCsv(it) },
                        onEmulateDrafts = { viewModel.emulateCurrentDraftsViaHce() },
                        onStopEmulate = { viewModel.toggleHce(false) },
                        onShareText = onShareText
                    )

                    2 -> ChameleonScreen(viewModel = chameleonViewModel)

                    3 -> Column(modifier = Modifier.fillMaxSize()) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            listOf("NFC", "HCE & Auto", "CardPuter").forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = toolsSubMode == idx,
                                    onClick = { toolsSubMode = idx },
                                    shape = SegmentedButtonDefaults.itemShape(idx, 3)
                                ) {
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            when (toolsSubMode) {
                                0 -> ToolsScreen(
                                    rawMemoryBlocks = rawMemory,
                                    apduHistory = apduHistory,
                                    nxpOriginalityReport = nxpOriginality,
                                    compareTagA = compareTagA,
                                    compareTagB = compareTagB,
                                    compareDiffReport = compareDiff,
                                    comparisonHistory = comparisonHistory,
                                    onLoadComparisonFromHistory = { viewModel.loadComparisonFromHistory(it) },
                                    onDeleteComparisonHistoryItem = { viewModel.deleteComparisonHistoryItem(it) },
                                    onClearComparisonHistory = { viewModel.clearComparisonHistory() },
                                    onClearComparison = { viewModel.clearComparison() },
                                    onStartOperation = { viewModel.setOperationMode(it) }
                                )
                                1 -> EmulateAutomateScreen(
                                    hceEnabled = hceEnabled,
                                    hceProfiles = hceProfiles,
                                    hceActiveProfile = hceActive,
                                    hceLogs = hceLogs,
                                    automationRules = rules,
                                    runningAutomationStep = runningStep,
                                    openHceTabEvent = openHceEvent,
                                    onToggleHce = { viewModel.toggleHce(it) },
                                    onSelectHceProfile = { viewModel.selectHceProfile(it) },
                                    onSaveHceProfile = { viewModel.saveHceProfile(it) },
                                    onDeleteHceProfile = { viewModel.deleteHceProfile(it) },
                                    onPinHceCardShortcut = { profile, label -> viewModel.pinHceCardShortcut(profile, label) },
                                    onOpenWalletMode = { viewModel.openWalletMode() },
                                    onClearHceLogs = { viewModel.clearHceLogs() },
                                    onSaveAutomationRule = { viewModel.saveAutomationRule(it) },
                                    onDeleteAutomationRule = { viewModel.deleteAutomationRule(it) },
                                    onBindAutomationUid = { ruleId ->
                                        viewModel.setOperationMode(NfcOperationMode.BindAutomationUid(ruleId))
                                    },
                                    onWriteAutomationToTag = { rule -> viewModel.writeAutomationRuleToTag(rule) },
                                    onTestRunAutomation = { rule -> viewModel.testRunAutomation(rule) },
                                    onPinAutomationShortcut = { rule, label -> viewModel.pinAutomationShortcut(rule, label) },
                                    onCreateSampleAutomation = {
                                        viewModel.restoreDefaultAutomations()
                                    }
                                )
                                else -> CardPuterAdvScreen(
                                    savedChameleonCards = chameleonSavedCards,
                                    onImportCardToVault = { card -> chameleonViewModel.saveCard(card) }
                                )
                            }
                        }
                    }

                    4 -> MoreScreen(
                        preferences = prefs,
                        updateState = updateState,
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetVibrate = { viewModel.setVibrateOnScan(it) },
                        onSetAutoHistory = { viewModel.setAutoSaveHistory(it) },
                        onSetAutoRun = { viewModel.setAutoRunAutomations(it) },
                        onSetDeepRead = { viewModel.setDeepMemoryScanOnRead(it) },
                        onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                        onDownloadUpdate = { viewModel.downloadUpdate(it) },
                        onInstallApk = onInstallApk,
                        onOpenMascotGallery = { showMascotGallery = true }
                    )
                }
            }
        }

        ActiveNfcOperationDialog(
            mode = operationMode,
            onCancel = { viewModel.cancelOperation() }
        )
    }
}

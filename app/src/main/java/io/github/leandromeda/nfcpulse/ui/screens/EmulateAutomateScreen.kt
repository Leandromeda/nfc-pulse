package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.AutomationAction
import io.github.leandromeda.nfcpulse.domain.model.AutomationActionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationCondition
import io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule
import io.github.leandromeda.nfcpulse.domain.model.HceProfile
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.InstalledAppPickerDialog
import io.github.leandromeda.nfcpulse.ui.components.NfcAutomationAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcHceBroadcastAnimation
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCobalt
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal

@Composable
fun EmulateAutomateScreen(
    hceEnabled: Boolean,
    hceProfiles: List<HceProfile>,
    hceActiveProfile: HceProfile?,
    hceLogs: List<ApduExchange>,
    automationRules: List<AutomationRule>,
    runningAutomationStep: Pair<Int, String>?,
    openHceTabEvent: Int = 0,
    onToggleHce: (Boolean) -> Unit,
    onSelectHceProfile: (HceProfile) -> Unit,
    onSaveHceProfile: (HceProfile) -> Unit,
    onDeleteHceProfile: (String) -> Unit,
    onPinHceCardShortcut: (HceProfile, String) -> Unit,
    onOpenWalletMode: () -> Unit = {},
    onClearHceLogs: () -> Unit,
    onSaveAutomationRule: (AutomationRule) -> Unit,
    onDeleteAutomationRule: (String) -> Unit,
    onBindAutomationUid: (String) -> Unit,
    onWriteAutomationToTag: (AutomationRule) -> Unit,
    onTestRunAutomation: (AutomationRule) -> Unit,
    onPinAutomationShortcut: (AutomationRule, String) -> Unit,
    onCreateSampleAutomation: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showNewHceDialog by remember { mutableStateOf(false) }
    var editingHceProfile by remember { mutableStateOf<HceProfile?>(null) }
    var showNewRuleDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<AutomationRule?>(null) }
    var confirmDeleteHce by remember { mutableStateOf<HceProfile?>(null) }
    var confirmDeleteRule by remember { mutableStateOf<AutomationRule?>(null) }
    var pinHceTarget by remember { mutableStateOf<HceProfile?>(null) }
    var pinRuleTarget by remember { mutableStateOf<AutomationRule?>(null) }

    LaunchedEffect(openHceTabEvent) {
        if (openHceTabEvent > 0) tab = 0
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            listOf("Emular (HCE)", "Automações (${automationRules.size})").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 2)
                ) {
                    SingleLineText(label)
                }
            }
        }

        if (tab == 0) {
            // HCE Card Emulation Tab
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(
                            1.dp,
                            if (hceEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NfcHceBroadcastAnimation(isActive = hceEnabled, size = 148.dp)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SingleLineText(
                                        text = if (hceEnabled) "Emulação HCE Ativa" else "Emulação HCE Pausada",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "Na prática: seu aparelho vira um cartão de visitas ou bilhete virtual (Tag Type 4 / AID) que outros leitores leem ao encostar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = hceEnabled, onCheckedChange = onToggleHce)
                            }
                            if (hceActiveProfile != null) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SingleLineText("Cartão Ativo: ${hceActiveProfile.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = if (hceActiveProfile.mode == "CUSTOM_AID") "AID F04E464350554C5345 • ${hceActiveProfile.customHexPayload.ifBlank { hceActiveProfile.primaryValue }}"
                                            else "${hceActiveProfile.recordKind.titlePt}: ${hceActiveProfile.primaryValue}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = onOpenWalletMode,
                                                contentPadding = CompactButtonPadding,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Contactless, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                SingleLineText("Tela Cheia")
                                            }
                                            OutlinedButton(
                                                onClick = { pinHceTarget = hceActiveProfile },
                                                contentPadding = CompactButtonPadding,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(5.dp))
                                                SingleLineText("Fixar Atalho")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SingleLineText("Cartões Virtuais", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Button(onClick = { showNewHceDialog = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineText("Novo Cartão")
                        }
                    }
                }

                items(hceProfiles, key = { it.id }) { profile ->
                    val selected = profile.id == hceActiveProfile?.id
                    Surface(
                        onClick = { onSelectHceProfile(profile) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Contactless,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText(
                                    profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (profile.mode == "CUSTOM_AID") "Custom AID • ${profile.customHexPayload.ifBlank { profile.primaryValue }}"
                                    else "${profile.recordKind.titlePt} • ${profile.primaryValue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { editingHceProfile = profile },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Editar",
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { pinHceTarget = profile },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                    contentDescription = "Fixar na Tela Inicial",
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { confirmDeleteHce = profile },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SingleLineText("Monitor APDU HCE (${hceLogs.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (hceLogs.isNotEmpty()) {
                            TextButton(onClick = onClearHceLogs) { SingleLineText("Limpar") }
                        }
                    }
                }

                if (hceLogs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                io.github.leandromeda.nfcpulse.ui.components.DittoApduRadarAnimation()
                                Text(
                                    text = "Aguardando leitor externo... Ative a emulação e aproxime outro smartphone NFC ou leitor PC/SC para ver os pacotes APDU ao vivo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(hceLogs.take(15), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                SingleLineText("${log.directionLabel} • SW=${log.statusWord}", style = MaterialTheme.typography.labelMedium, color = PulseEmerald)
                                Text("IN:  ${log.commandHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                Text("OUT: ${log.responseHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            // Automations / Tasks Tab
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            NfcAutomationAnimation(activeStep = runningAutomationStep?.first ?: -1)
                            Spacer(Modifier.height(8.dp))
                            SingleLineText(
                                text = runningAutomationStep?.let { "Executando: ${it.second}..." } ?: "Automações NFC",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                "Na prática: funciona como um interruptor mágico — encostou na tag da mesa ou do carro, ele liga a lanterna, ajusta som/volume, fala por voz ou aciona sua casa inteligente (Webhook).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showNewRuleDialog = true },
                                    contentPadding = CompactButtonPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    SingleLineText("Nova Regra")
                                }
                                if (automationRules.isEmpty()) {
                                    OutlinedButton(
                                        onClick = onCreateSampleAutomation,
                                        contentPadding = CompactButtonPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        SingleLineText("Criar Exemplos")
                                    }
                                }
                            }
                        }
                    }
                }

                if (automationRules.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                io.github.leandromeda.nfcpulse.ui.components.DittoAutomationGearsAnimation()
                                SingleLineText("Nenhuma regra criada ainda", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Crie sua primeira regra ou toque em Criar Exemplos para testar o motor de automações.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(automationRules, key = { it.id }) { rule ->
                    AutomationRuleCard(
                        rule = rule,
                        onToggleEnabled = { enabled -> onSaveAutomationRule(rule.copy(enabled = enabled)) },
                        onEdit = { editingRule = rule },
                        onDelete = { confirmDeleteRule = rule },
                        onTestRun = { onTestRunAutomation(rule) },
                        onBindUid = { onBindAutomationUid(rule.id) },
                        onWriteToTag = { onWriteAutomationToTag(rule) },
                        onPinShortcut = { pinRuleTarget = rule }
                    )
                }
            }
        }
    }

    if (showNewHceDialog) {
        NewHceProfileDialog(
            onDismiss = { showNewHceDialog = false },
            onSave = {
                onSaveHceProfile(it)
                showNewHceDialog = false
            }
        )
    }

    editingHceProfile?.let { existing ->
        NewHceProfileDialog(
            initialProfile = existing,
            onDismiss = { editingHceProfile = null },
            onSave = {
                onSaveHceProfile(it)
                editingHceProfile = null
            }
        )
    }

    if (showNewRuleDialog) {
        NewAutomationRuleDialog(
            onDismiss = { showNewRuleDialog = false },
            onSave = {
                onSaveAutomationRule(it)
                showNewRuleDialog = false
            }
        )
    }

    editingRule?.let { existing ->
        NewAutomationRuleDialog(
            initialRule = existing,
            onDismiss = { editingRule = null },
            onSave = {
                onSaveAutomationRule(it)
                editingRule = null
            }
        )
    }

    confirmDeleteHce?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteHce = null },
            title = { SingleLineText("Excluir Cartão Virtual?") },
            text = {
                Text(
                    "O cartão \"${target.name}\" será removido da sua lista de cartões HCE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        onDeleteHceProfile(target.id)
                        confirmDeleteHce = null
                    }
                ) { SingleLineText("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteHce = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    confirmDeleteRule?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteRule = null },
            title = { SingleLineText("Excluir Automação?") },
            text = {
                Text(
                    "A automação \"${target.name}\" (${target.actions.size} ação(ões)) será apagada permanentemente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        onDeleteAutomationRule(target.id)
                        confirmDeleteRule = null
                    }
                ) { SingleLineText("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRule = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    pinHceTarget?.let { target ->
        PinShortcutNameDialog(
            dialogTitle = "Fixar Cartão na Tela Inicial",
            description = "Escolha o nome do atalho. Ao tocar nele, a emulação deste cartão iniciará imediatamente.",
            defaultName = target.name,
            onDismiss = { pinHceTarget = null },
            onConfirm = { chosenName ->
                onPinHceCardShortcut(target, chosenName)
                pinHceTarget = null
            }
        )
    }

    pinRuleTarget?.let { target ->
        PinShortcutNameDialog(
            dialogTitle = "Fixar Automação na Tela Inicial",
            description = "Escolha o nome do atalho que aparecerá na tela inicial para executar esta automação em 1 toque.",
            defaultName = target.name,
            onDismiss = { pinRuleTarget = null },
            onConfirm = { chosenName ->
                onPinAutomationShortcut(target, chosenName)
                pinRuleTarget = null
            }
        )
    }
}

@Composable
private fun AutomationRuleCard(
    rule: AutomationRule,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTestRun: () -> Unit,
    onBindUid: () -> Unit,
    onWriteToTag: () -> Unit,
    onPinShortcut: () -> Unit
) {
    val (headerIcon, accentColor) = remember(rule.name, rule.actions) {
        automationVisualSpec(rule)
    }
    val activeAccent = if (rule.enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (rule.enabled) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (rule.enabled) {
                accentColor.copy(alpha = 0.34f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Contextual icon badge + Title/Status + Compact Switch & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (rule.enabled) {
                        accentColor.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = headerIcon,
                            contentDescription = null,
                            tint = activeAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SingleLineText(
                        text = rule.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (rule.enabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (rule.enabled) PulseEmerald
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                        )
                        val statusLabel = when {
                            !rule.enabled -> "Pausada"
                            rule.triggerUid.isNotBlank() -> buildString {
                                append("Ativa • UID ")
                                append(rule.triggerUid)
                                if (rule.runCount > 0) append(" • ${rule.runCount}x")
                            }
                            else -> "Ativa • Sem tag vinculada"
                        }
                        SingleLineText(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rule.enabled) PulseEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.scale(0.84f)
                    )
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Apagar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Optional IF conditions strip
            if (rule.conditions.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rule.conditions.forEach { cond ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PulseAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PulseAmber.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FilterAlt,
                                    contentDescription = null,
                                    tint = PulseAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                SingleLineText(
                                    text = "SE: ${cond.summaryPt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PulseAmber
                                )
                            }
                        }
                    }
                }
            }

            // Recessed Steps Pipeline Container
            if (rule.actions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.48f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rule.actions.forEach { act ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (rule.enabled) {
                                        accentColor.copy(alpha = 0.14f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = automationActionIcon(act.type),
                                            contentDescription = null,
                                            tint = activeAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                SingleLineText(
                                    text = act.type.labelPt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (rule.enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                if (act.param1.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        SingleLineText(
                                            text = act.param1,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .widthIn(max = 136.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Action Footer: 1-row 3-column utility bar + full-width primary Testar CTA
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutomationUtilityButton(
                        icon = Icons.Rounded.Link,
                        label = "Vincular",
                        onClick = onBindUid,
                        modifier = Modifier.weight(1f)
                    )
                    AutomationUtilityButton(
                        icon = Icons.Rounded.Nfc,
                        label = "Gravar",
                        onClick = onWriteToTag,
                        modifier = Modifier.weight(1f)
                    )
                    AutomationUtilityButton(
                        icon = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                        label = "Fixar",
                        onClick = onPinShortcut,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onTestRun,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineText("Testar Automação")
                }
            }
        }
    }
}

@Composable
private fun AutomationUtilityButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier.height(38.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            SingleLineText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun automationVisualSpec(rule: AutomationRule): Pair<ImageVector, Color> {
    val lower = rule.name.lowercase()
    val types = rule.actions.map { it.type }
    return when {
        "noite" in lower || "dormir" in lower || AutomationActionType.TOGGLE_DND in types || AutomationActionType.SET_ALARM in types ->
            Icons.Rounded.Bedtime to PulseSky
        "carro" in lower || "rota" in lower || AutomationActionType.OPEN_NAVIGATION in types ->
            Icons.Rounded.DirectionsCar to PulseTeal
        "mesa" in lower || "escritório" in lower || "trabalho" in lower || AutomationActionType.SET_RINGER_MODE in types ->
            Icons.Rounded.WorkOutline to PulseEmerald
        AutomationActionType.HTTP_WEBHOOK in types ->
            Icons.Rounded.Hub to PulseCobalt
        AutomationActionType.TOGGLE_TORCH in types ->
            Icons.Rounded.FlashlightOn to PulseAmber
        else ->
            Icons.Rounded.Bolt to PulseTeal
    }
}

private fun automationActionIcon(type: AutomationActionType): ImageVector = when (type) {
    AutomationActionType.OPEN_URL -> Icons.Rounded.Public
    AutomationActionType.LAUNCH_APP -> Icons.Rounded.Apps
    AutomationActionType.TOGGLE_TORCH -> Icons.Rounded.FlashlightOn
    AutomationActionType.SET_RINGER_MODE -> Icons.AutoMirrored.Rounded.VolumeUp
    AutomationActionType.TOGGLE_DND -> Icons.Rounded.DoNotDisturbOn
    AutomationActionType.SET_MEDIA_VOLUME -> Icons.AutoMirrored.Rounded.VolumeUp
    AutomationActionType.MEDIA_PLAY_PAUSE -> Icons.Rounded.PlayCircle
    AutomationActionType.SET_ALARM -> Icons.Rounded.Alarm
    AutomationActionType.START_TIMER -> Icons.Rounded.Timer
    AutomationActionType.OPEN_NAVIGATION -> Icons.Rounded.Navigation
    AutomationActionType.SPEAK_TTS -> Icons.Rounded.RecordVoiceOver
    AutomationActionType.COPY_CLIPBOARD -> Icons.Rounded.ContentCopy
    AutomationActionType.SHOW_NOTIFICATION -> Icons.Rounded.Notifications
    AutomationActionType.HTTP_WEBHOOK -> Icons.Rounded.Hub
    AutomationActionType.OPEN_SETTINGS_PANEL -> Icons.Rounded.Settings
    AutomationActionType.VIBRATE -> Icons.Rounded.Vibration
    AutomationActionType.DELAY -> Icons.Rounded.Schedule
}

@Composable
private fun PinShortcutNameDialog(
    dialogTitle: String,
    description: String,
    defaultName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var shortcutName by remember(defaultName) { mutableStateOf(defaultName.take(28)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SingleLineText(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = shortcutName,
                    onValueChange = { shortcutName = it.take(28) },
                    label = { SingleLineText("Nome do atalho") },
                    placeholder = { SingleLineText("Ex: Crachá Portaria") },
                    singleLine = true,
                    supportingText = { Text("${shortcutName.length}/28 caracteres") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = shortcutName.trim().isNotEmpty(),
                onClick = { onConfirm(shortcutName.trim()) }
            ) {
                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                SingleLineText("Fixar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { SingleLineText("Cancelar") }
        }
    )
}

@Composable
private fun NewHceProfileDialog(
    initialProfile: HceProfile? = null,
    onDismiss: () -> Unit,
    onSave: (HceProfile) -> Unit
) {
    var name by remember(initialProfile?.id) { mutableStateOf(initialProfile?.name ?: "") }
    var mode by remember(initialProfile?.id) { mutableStateOf(initialProfile?.mode ?: "TYPE4_NDEF") }
    var kind by remember(initialProfile?.id) { mutableStateOf(initialProfile?.recordKind ?: RecordKind.URL) }
    var primary by remember(initialProfile?.id) {
        mutableStateOf(
            if (initialProfile?.mode == "CUSTOM_AID") {
                initialProfile.customHexPayload.ifBlank { initialProfile.primaryValue }
            } else {
                initialProfile?.primaryValue ?: ""
            }
        )
    }
    var secondary by remember(initialProfile?.id) { mutableStateOf(initialProfile?.secondaryValue ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SingleLineText(if (initialProfile == null) "Novo Cartão HCE" else "Editar Cartão HCE") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { SingleLineText("Nome do cartão") },
                    placeholder = { SingleLineText("Ex: Meu Site") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = mode == "TYPE4_NDEF", onClick = { mode = "TYPE4_NDEF" }, label = { SingleLineText("Tag Type 4") })
                    FilterChip(selected = mode == "CUSTOM_AID", onClick = { mode = "CUSTOM_AID" }, label = { SingleLineText("Custom AID") })
                }
                if (mode == "TYPE4_NDEF") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(RecordKind.URL, RecordKind.TEXT, RecordKind.WIFI).forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { SingleLineText(k.titlePt) })
                        }
                    }
                    OutlinedTextField(
                        value = primary,
                        onValueChange = { primary = it },
                        label = { SingleLineText(if (kind == RecordKind.WIFI) "SSID do Wi-Fi" else if (kind == RecordKind.URL) "URL" else "Texto") },
                        placeholder = { SingleLineText(if (kind == RecordKind.URL) "https://..." else if (kind == RecordKind.WIFI) "Nome da rede" else "Conteúdo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (kind == RecordKind.WIFI) {
                        OutlinedTextField(secondary, { secondary = it }, label = { SingleLineText("Senha do Wi-Fi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    OutlinedTextField(
                        value = primary,
                        onValueChange = { primary = it.uppercase() },
                        label = { SingleLineText("Payload Hex / Texto") },
                        placeholder = { SingleLineText("AID F04E464350554C5345") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val updated = if (initialProfile != null) {
                    initialProfile.copy(
                        name = name.ifBlank { "Cartão HCE" },
                        mode = mode,
                        recordKind = kind,
                        primaryValue = primary,
                        secondaryValue = secondary,
                        customHexPayload = if (mode == "CUSTOM_AID") primary else ""
                    )
                } else {
                    HceProfile(
                        name = name.ifBlank { "Cartão HCE" },
                        mode = mode,
                        recordKind = kind,
                        primaryValue = primary,
                        secondaryValue = secondary,
                        customHexPayload = if (mode == "CUSTOM_AID") primary else "",
                        isActive = true
                    )
                }
                onSave(updated)
            }) { SingleLineText("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { SingleLineText("Cancelar") } }
    )
}

@Composable
private fun NewAutomationRuleDialog(
    initialRule: AutomationRule? = null,
    onDismiss: () -> Unit,
    onSave: (AutomationRule) -> Unit
) {
    var name by remember(initialRule?.id) { mutableStateOf(initialRule?.name ?: "") }
    var conditions by remember(initialRule?.id) { mutableStateOf(initialRule?.conditions ?: emptyList()) }
    var selectedCondType by remember { mutableStateOf(AutomationConditionType.TIME_WINDOW) }
    var condValue by remember { mutableStateOf("") }

    var actions by remember(initialRule?.id) { mutableStateOf(initialRule?.actions ?: emptyList()) }
    var selectedType by remember { mutableStateOf(AutomationActionType.TOGGLE_TORCH) }
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SingleLineText(if (initialRule == null) "Criar Automação NFC" else "Editar Automação") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { SingleLineText("Nome da automação") },
                    placeholder = { SingleLineText("Ex: Modo Dormir, Carro") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Optional IF Conditions section
                SingleLineText("Condições SE (opcional):", style = MaterialTheme.typography.labelMedium, color = PulseAmber)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AutomationConditionType.entries.forEach { ct ->
                        FilterChip(
                            selected = selectedCondType == ct,
                            onClick = { selectedCondType = ct; condValue = "" },
                            label = { SingleLineText(ct.labelPt) }
                        )
                    }
                }
                if (selectedCondType != AutomationConditionType.CHARGING_ONLY) {
                    OutlinedTextField(
                        value = condValue,
                        onValueChange = { condValue = it },
                        label = { SingleLineText(selectedCondType.labelPt) },
                        placeholder = { SingleLineText(selectedCondType.placeholderPt) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedButton(
                    onClick = {
                        val valToUse = if (selectedCondType == AutomationConditionType.CHARGING_ONLY) "" else condValue.ifBlank { selectedCondType.placeholderPt }
                        conditions = conditions + AutomationCondition(type = selectedCondType, value = valToUse)
                        condValue = ""
                    },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineText("Adicionar Condição (${conditions.size})")
                }
                conditions.forEachIndexed { idx, c ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "• SE ${c.summaryPt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PulseAmber,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { conditions = conditions.filterIndexed { i, _ -> i != idx } },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover condição", modifier = Modifier.size(15.dp))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SingleLineText("Ações ENTÃO:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.TOGGLE_TORCH,
                        AutomationActionType.TOGGLE_DND,
                        AutomationActionType.SET_ALARM,
                        AutomationActionType.START_TIMER,
                        AutomationActionType.MEDIA_PLAY_PAUSE,
                        AutomationActionType.OPEN_NAVIGATION
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { SingleLineText(t.labelPt) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.LAUNCH_APP,
                        AutomationActionType.OPEN_URL,
                        AutomationActionType.SPEAK_TTS,
                        AutomationActionType.SET_RINGER_MODE,
                        AutomationActionType.SET_MEDIA_VOLUME,
                        AutomationActionType.HTTP_WEBHOOK
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { SingleLineText(t.labelPt) })
                    }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.SHOW_NOTIFICATION,
                        AutomationActionType.COPY_CLIPBOARD,
                        AutomationActionType.OPEN_SETTINGS_PANEL,
                        AutomationActionType.DELAY,
                        AutomationActionType.VIBRATE
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { SingleLineText(t.labelPt) })
                    }
                }

                if (selectedType == AutomationActionType.LAUNCH_APP) {
                    OutlinedButton(
                        onClick = { showAppPicker = true },
                        contentPadding = CompactButtonPadding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Escolher App Instalado")
                    }
                }

                val noParamAction = selectedType == AutomationActionType.TOGGLE_TORCH ||
                    selectedType == AutomationActionType.VIBRATE ||
                    selectedType == AutomationActionType.TOGGLE_DND ||
                    selectedType == AutomationActionType.MEDIA_PLAY_PAUSE

                if (!noParamAction) {
                    val (label1, placeholder1) = when (selectedType) {
                        AutomationActionType.OPEN_URL -> "URL" to "https://github.com/Leandromeda"
                        AutomationActionType.LAUNCH_APP -> "Pacote do app" to "com.spotify.music"
                        AutomationActionType.SET_RINGER_MODE -> "Modo de som" to "Normal, Vibrar ou Silencioso"
                        AutomationActionType.SET_MEDIA_VOLUME -> "Volume (0 a 100)" to "Ex: 70"
                        AutomationActionType.SET_ALARM -> "Horário (HH:MM)" to "Ex: 07:00"
                        AutomationActionType.START_TIMER -> "Duração (segundos)" to "Ex: 300"
                        AutomationActionType.OPEN_NAVIGATION -> "Destino GPS" to "Ex: Casa, Av. Paulista 1578"
                        AutomationActionType.SPEAK_TTS -> "Frase para falar" to "Ex: Modo casa ativado"
                        AutomationActionType.COPY_CLIPBOARD -> "Texto para copiar" to "Ex: SenhaWiFi123"
                        AutomationActionType.HTTP_WEBHOOK -> "URL do Webhook" to "Home Assistant / IoT"
                        AutomationActionType.SHOW_NOTIFICATION -> "Título" to "Ex: Tag detectada"
                        AutomationActionType.OPEN_SETTINGS_PANEL -> "Painel" to "WIFI, BLUETOOTH, NFC"
                        AutomationActionType.DELAY -> "Segundos (1–30)" to "Ex: 3"
                        else -> "Parâmetro" to ""
                    }
                    OutlinedTextField(
                        value = p1,
                        onValueChange = { p1 = it },
                        label = { SingleLineText(label1) },
                        placeholder = if (placeholder1.isNotEmpty()) ({ SingleLineText(placeholder1) }) else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (selectedType == AutomationActionType.HTTP_WEBHOOK ||
                    selectedType == AutomationActionType.SHOW_NOTIFICATION ||
                    selectedType == AutomationActionType.SET_ALARM ||
                    selectedType == AutomationActionType.START_TIMER
                ) {
                    val lbl2 = when (selectedType) {
                        AutomationActionType.HTTP_WEBHOOK -> "Método (GET/POST)"
                        AutomationActionType.SET_ALARM, AutomationActionType.START_TIMER -> "Rótulo (opcional)"
                        else -> "Mensagem"
                    }
                    OutlinedTextField(
                        value = p2,
                        onValueChange = { p2 = it },
                        label = { SingleLineText(lbl2) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedButton(
                    onClick = {
                        actions = actions + AutomationAction(type = selectedType, param1 = p1, param2 = p2)
                        p1 = ""
                        p2 = ""
                    },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    SingleLineText("Adicionar Ação (${actions.size})")
                }

                actions.forEachIndexed { idx, a ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${idx + 1}. ${a.type.labelPt}" + if (a.param1.isNotBlank()) " • ${a.param1}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { actions = actions.filterIndexed { i, _ -> i != idx } },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remover ação", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = actions.isNotEmpty(),
                onClick = {
                    val saved = if (initialRule != null) {
                        initialRule.copy(
                            name = name.ifBlank { initialRule.name },
                            conditions = conditions,
                            actions = actions
                        )
                    } else {
                        AutomationRule(
                            name = name.ifBlank { "Automação #${System.currentTimeMillis() % 100}" },
                            conditions = conditions,
                            actions = actions
                        )
                    }
                    onSave(saved)
                }
            ) { SingleLineText("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { SingleLineText("Cancelar") } }
    )

    if (showAppPicker) {
        InstalledAppPickerDialog(
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                p1 = app.packageName
                showAppPicker = false
            }
        )
    }
}

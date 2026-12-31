package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.AutomationAction
import io.github.leandromeda.nfcpulse.domain.model.AutomationActionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule
import io.github.leandromeda.nfcpulse.domain.model.HceProfile
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.ui.components.NfcAutomationAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcHceBroadcastAnimation
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald

@Composable
fun EmulateAutomateScreen(
    hceEnabled: Boolean,
    hceProfiles: List<HceProfile>,
    hceActiveProfile: HceProfile?,
    hceLogs: List<ApduExchange>,
    automationRules: List<AutomationRule>,
    runningAutomationStep: Pair<Int, String>?,
    onToggleHce: (Boolean) -> Unit,
    onSelectHceProfile: (HceProfile) -> Unit,
    onSaveHceProfile: (HceProfile) -> Unit,
    onDeleteHceProfile: (String) -> Unit,
    onClearHceLogs: () -> Unit,
    onSaveAutomationRule: (AutomationRule) -> Unit,
    onDeleteAutomationRule: (String) -> Unit,
    onBindAutomationUid: (String) -> Unit,
    onWriteAutomationToTag: (AutomationRule) -> Unit,
    onTestRunAutomation: (AutomationRule) -> Unit,
    onCreateSampleAutomation: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showNewHceDialog by remember { mutableStateOf(false) }
    var showNewRuleDialog by remember { mutableStateOf(false) }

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
                    Text(label)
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
                                    Text(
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
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Cartão Ativo: ${hceActiveProfile.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(
                                            text = if (hceActiveProfile.mode == "CUSTOM_AID") "AID F04E464350554C5345 • ${hceActiveProfile.customHexPayload.ifBlank { hceActiveProfile.primaryValue }}"
                                            else "${hceActiveProfile.recordKind.titlePt}: ${hceActiveProfile.primaryValue}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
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
                        Text("Cartões Virtuais", style = MaterialTheme.typography.titleMedium)
                        Button(onClick = { showNewHceDialog = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Novo Cartão")
                        }
                    }
                }

                items(hceProfiles, key = { it.id }) { profile ->
                    val selected = profile.id == hceActiveProfile?.id || profile.isActive
                    Surface(
                        onClick = { onSelectHceProfile(profile) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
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
                                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (profile.mode == "CUSTOM_AID") "Custom AID • ${profile.customHexPayload.ifBlank { profile.primaryValue }}"
                                    else "${profile.recordKind.titlePt} • ${profile.primaryValue}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteHceProfile(profile.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover", modifier = Modifier.size(18.dp))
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
                        Text("Monitor APDU HCE em Tempo Real (${hceLogs.size})", style = MaterialTheme.typography.titleMedium)
                        if (hceLogs.isNotEmpty()) {
                            TextButton(onClick = onClearHceLogs) { Text("Limpar") }
                        }
                    }
                }

                if (hceLogs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = "Aguardando leitor externo... Ative a emulação e aproxime outro smartphone NFC ou leitor PC/SC para ver os pacotes APDU ao vivo.",
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(hceLogs.take(15), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${log.directionLabel} • SW=${log.statusWord}", style = MaterialTheme.typography.labelMedium, color = PulseEmerald)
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
                            Text(
                                text = runningAutomationStep?.let { "Executando: ${it.second}..." } ?: "Motor de Automações NFC",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                "Na prática: funciona como um interruptor mágico — encostou na tag da mesa ou do carro, ele liga a lanterna, ajusta som/volume, fala por voz ou aciona sua casa inteligente (Webhook).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showNewRuleDialog = true }) {
                                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Nova Automação")
                                }
                                if (automationRules.isEmpty()) {
                                    OutlinedButton(onClick = onCreateSampleAutomation) {
                                        Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Criar Exemplo")
                                    }
                                }
                            }
                        }
                    }
                }

                items(automationRules, key = { it.id }) { rule ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (rule.triggerUid.isNotBlank()) "Gatilho UID: ${rule.triggerUid} • ${rule.runCount}x executada"
                                        else "Sem UID vinculado (toque em Vincular Tag ou Grave na Tag)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { onSaveAutomationRule(rule.copy(enabled = it)) }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            rule.actions.forEachIndexed { idx, act ->
                                Text(
                                    text = "${idx + 1}. ${act.type.labelPt}" + if (act.param1.isNotBlank()) " → ${act.param1}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onBindAutomationUid(rule.id) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Vincular Tag")
                                }
                                OutlinedButton(
                                    onClick = { onWriteAutomationToTag(rule) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Nfc, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Gravar")
                                }
                                Button(
                                    onClick = { onTestRunAutomation(rule) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Testar")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { onDeleteAutomationRule(rule.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Apagar", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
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

    if (showNewRuleDialog) {
        NewAutomationRuleDialog(
            onDismiss = { showNewRuleDialog = false },
            onSave = {
                onSaveAutomationRule(it)
                showNewRuleDialog = false
            }
        )
    }
}

@Composable
private fun NewHceProfileDialog(
    onDismiss: () -> Unit,
    onSave: (HceProfile) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("TYPE4_NDEF") }
    var kind by remember { mutableStateOf(RecordKind.URL) }
    var primary by remember { mutableStateOf("") }
    var secondary by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Cartão Virtual HCE") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome do cartão (ex: Meu Site)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mode == "TYPE4_NDEF", onClick = { mode = "TYPE4_NDEF" }, label = { Text("Tag Type 4 NDEF") })
                    FilterChip(selected = mode == "CUSTOM_AID", onClick = { mode = "CUSTOM_AID" }, label = { Text("Custom AID") })
                }
                if (mode == "TYPE4_NDEF") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(RecordKind.URL, RecordKind.TEXT, RecordKind.WIFI).forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.titlePt) })
                        }
                    }
                    OutlinedTextField(
                        primary,
                        { primary = it },
                        label = { Text(if (kind == RecordKind.WIFI) "SSID do Wi-Fi" else if (kind == RecordKind.URL) "URL (https://...)" else "Texto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (kind == RecordKind.WIFI) {
                        OutlinedTextField(secondary, { secondary = it }, label = { Text("Senha do Wi-Fi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                } else {
                    OutlinedTextField(
                        primary,
                        { primary = it.uppercase() },
                        label = { Text("Payload Hex ou Texto para AID F04E464350554C5345") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    HceProfile(
                        name = name.ifBlank { "Cartão HCE" },
                        mode = mode,
                        recordKind = kind,
                        primaryValue = primary,
                        secondaryValue = secondary,
                        customHexPayload = if (mode == "CUSTOM_AID") primary else "",
                        isActive = true
                    )
                )
            }) { Text("Salvar e Ativar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun NewAutomationRuleDialog(
    onDismiss: () -> Unit,
    onSave: (AutomationRule) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var actions by remember { mutableStateOf(listOf<AutomationAction>()) }
    var selectedType by remember { mutableStateOf(AutomationActionType.TOGGLE_TORCH) }
    var p1 by remember { mutableStateOf("") }
    var p2 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Criar Automação NFC") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome da automação") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Adicionar ação:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.TOGGLE_TORCH,
                        AutomationActionType.SPEAK_TTS,
                        AutomationActionType.OPEN_URL
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.labelPt) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.HTTP_WEBHOOK,
                        AutomationActionType.SET_RINGER_MODE,
                        AutomationActionType.SET_MEDIA_VOLUME
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.labelPt) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        AutomationActionType.LAUNCH_APP,
                        AutomationActionType.SHOW_NOTIFICATION,
                        AutomationActionType.OPEN_SETTINGS_PANEL
                    ).forEach { t ->
                        FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.labelPt) })
                    }
                }

                if (selectedType != AutomationActionType.TOGGLE_TORCH && selectedType != AutomationActionType.VIBRATE) {
                    val hint1 = when (selectedType) {
                        AutomationActionType.OPEN_URL -> "URL (ex: https://github.com/Leandromeda)"
                        AutomationActionType.LAUNCH_APP -> "Pacote (ex: com.spotify.music)"
                        AutomationActionType.SET_RINGER_MODE -> "Normal, Vibrar ou Silencioso"
                        AutomationActionType.SET_MEDIA_VOLUME -> "Volume 0 a 100"
                        AutomationActionType.SPEAK_TTS -> "Frase para o celular falar"
                        AutomationActionType.HTTP_WEBHOOK -> "URL do Webhook (Home Assistant / IoT)"
                        AutomationActionType.SHOW_NOTIFICATION -> "Título da notificação"
                        AutomationActionType.OPEN_SETTINGS_PANEL -> "WIFI, BLUETOOTH, NFC ou VOLUME"
                        else -> "Parâmetro"
                    }
                    OutlinedTextField(p1, { p1 = it }, label = { Text(hint1) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (selectedType == AutomationActionType.HTTP_WEBHOOK || selectedType == AutomationActionType.SHOW_NOTIFICATION) {
                    OutlinedTextField(
                        p2,
                        { p2 = it },
                        label = { Text(if (selectedType == AutomationActionType.HTTP_WEBHOOK) "Método (GET ou POST)" else "Mensagem") },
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
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Adicionar Ação à Lista (${actions.size})")
                }

                actions.forEachIndexed { idx, a ->
                    Text("${idx + 1}. ${a.type.labelPt} ${a.param1}", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = actions.isNotEmpty(),
                onClick = {
                    onSave(
                        AutomationRule(
                            name = name.ifBlank { "Automação #${System.currentTimeMillis() % 100}" },
                            actions = actions
                        )
                    )
                }
            ) { Text("Salvar Regra") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

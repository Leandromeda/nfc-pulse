package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.local.NdefTemplateEntity
import io.github.leandromeda.nfcpulse.data.nfc.NdefCodec
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.NfcWriteAnimation
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteScreen(
    drafts: List<RecordDraft>,
    multiWriteEnabled: Boolean,
    savedTemplates: List<NdefTemplateEntity>,
    onAddDraft: (RecordDraft) -> Unit,
    onRemoveDraft: (String) -> Unit,
    onMoveDraft: (Int, Int) -> Unit,
    onClearDrafts: () -> Unit,
    onToggleMultiWrite: (Boolean) -> Unit,
    onStartWrite: () -> Unit,
    onSaveTemplate: (String) -> Unit,
    onLoadTemplate: (NdefTemplateEntity) -> Unit
) {
    var showPickerSheet by remember { mutableStateOf(false) }
    var editingKind by remember { mutableStateOf<RecordKind?>(null) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    val estimatedBytes = remember(drafts) { NdefCodec.estimateByteSize(drafts) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Write Card with Animation
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NfcWriteAnimation(size = 136.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("Construtor de Registros NDEF", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (drafts.isEmpty())
                            "Monte um ou mais registros (Wi-Fi, Link, Contato, PIX, Social, Automação...) e grave em segundos."
                        else
                            "${drafts.size} registro(s) • Tamanho estimado: $estimatedBytes bytes (NTAG213: 144 B | NTAG215: 504 B | NTAG216: 888 B)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showPickerSheet = true },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Novo Registro")
                        }
                        OutlinedButton(
                            onClick = { showTemplatesDialog = true },
                            contentPadding = CompactButtonPadding
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            SingleLineText("Perfis (${savedTemplates.size})")
                        }
                    }
                }
            }
        }

        // Batch / Multi-write option & Save Template
        if (drafts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gravação em Lote (Multi-Write)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Mantém o gravador ativo para gravar várias tags em sequência.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = multiWriteEnabled, onCheckedChange = onToggleMultiWrite)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onStartWrite,
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Gravar Tag ($estimatedBytes B)")
                            }
                            IconButton(onClick = { showSaveTemplateDialog = true }) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Salvar Perfil")
                            }
                            IconButton(onClick = onClearDrafts) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Limpar Tudo")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(drafts, key = { _, d -> d.id }) { idx, draft ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "#${idx + 1} • ${draft.kind.titlePt}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            draft.summary(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (idx > 0) {
                        IconButton(onClick = { onMoveDraft(idx, -1) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", modifier = Modifier.size(18.dp))
                        }
                    }
                    if (idx < drafts.lastIndex) {
                        IconButton(onClick = { onMoveDraft(idx, 1) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descer", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onRemoveDraft(draft.id) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remover", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // Bottom Sheet: Pick Record Type
    if (showPickerSheet) {
        ModalBottomSheet(onDismissRequest = { showPickerSheet = false }) {
            val creatableKinds = remember { RecordKind.entries.filter { it != RecordKind.UNKNOWN && it != RecordKind.AUTOMATION } }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Escolha o Tipo de Registro", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Suporte completo ao padrão NFC Forum NDEF, WSC Wi-Fi, Bluetooth OOB, vCard e muito mais.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                creatableKinds.forEach { kind ->
                    Surface(
                        onClick = {
                            showPickerSheet = false
                            editingKind = kind
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(kind.titlePt, style = MaterialTheme.typography.titleMedium)
                                Text(kind.subtitlePt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                SingleLineText(
                                    kind.category,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Record Form Dialog
    editingKind?.let { kind ->
        RecordFormDialog(
            kind = kind,
            onDismiss = { editingKind = null },
            onSave = { draft ->
                onAddDraft(draft)
                editingKind = null
            }
        )
    }

    // Save Template Dialog
    if (showSaveTemplateDialog) {
        var templateName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Salvar Perfil de Gravação") },
            text = {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    label = { SingleLineText("Nome do perfil") },
                    placeholder = { SingleLineText("Ex: Wi-Fi Visitas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (templateName.isNotBlank()) {
                            onSaveTemplate(templateName)
                            showSaveTemplateDialog = false
                        }
                    }
                ) { SingleLineText("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showSaveTemplateDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Load Templates Dialog
    if (showTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { Text("Perfis Salvos") },
            text = {
                if (savedTemplates.isEmpty()) {
                    Text("Você ainda não salvou nenhum perfil. Monte registros e toque no ícone de salvar.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedTemplates.forEach { tpl ->
                            Surface(
                                onClick = {
                                    onLoadTemplate(tpl)
                                    showTemplatesDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(tpl.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${tpl.recordCount} registro(s) • ${tpl.estimatedBytes} bytes", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTemplatesDialog = false }) { SingleLineText("Fechar") } }
        )
    }
}

@Composable
private fun RecordFormDialog(
    kind: RecordKind,
    onDismiss: () -> Unit,
    onSave: (RecordDraft) -> Unit
) {
    var f1 by remember { mutableStateOf("") }
    var f2 by remember { mutableStateOf("") }
    var f3 by remember { mutableStateOf("") }
    var f4 by remember { mutableStateOf("") }
    var option by remember {
        mutableStateOf(
            when (kind) {
                RecordKind.URL -> "https://"
                RecordKind.WIFI -> "WPA2"
                RecordKind.SOCIAL -> "GitHub"
                RecordKind.EMERGENCY_ICE -> "O+"
                RecordKind.CRYPTO_PIX -> "PIX"
                else -> "pt"
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kind.titlePt) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (kind) {
                    RecordKind.TEXT -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Mensagem de texto") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(option, { option = it }, label = { SingleLineText("Idioma ISO") }, placeholder = { SingleLineText("Ex: pt, en") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.URL -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("https://", "http://", "").forEach { sc ->
                                FilterChip(selected = option == sc, onClick = { option = sc }, label = { SingleLineText(sc.ifBlank { "Livre" }) })
                            }
                        }
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Endereço") }, placeholder = { SingleLineText("github.com/Leandromeda") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.WIFI -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Nome da Rede (SSID)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("WPA2", "WPA", "OPEN").forEach { auth ->
                                FilterChip(selected = option == auth, onClick = { option = auth }, label = { SingleLineText(auth) })
                            }
                        }
                        if (option != "OPEN") {
                            OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Senha do Wi-Fi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    RecordKind.BLUETOOTH -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Endereço MAC") }, placeholder = { SingleLineText("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Nome (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.SOCIAL -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("GitHub", "Instagram", "WhatsApp").forEach { net ->
                                FilterChip(selected = option == net, onClick = { option = net }, label = { SingleLineText(net) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("LinkedIn", "Telegram", "YouTube").forEach { net ->
                                FilterChip(selected = option == net, onClick = { option = net }, label = { SingleLineText(net) })
                            }
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText(if (option == "WhatsApp") "Número com DDI" else "Usuário / Handle") },
                            placeholder = { SingleLineText(if (option == "WhatsApp") "5511999999999" else "@usuario") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.CONTACT -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Nome Completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Telefone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("E-mail") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f4, { f4 = it }, label = { SingleLineText("Empresa / Cargo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.EMAIL -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Destinatário") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Assunto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Corpo da mensagem") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.PHONE -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Telefone") }, placeholder = { SingleLineText("+5511999999999") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.SMS -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Número") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Mensagem") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.LOCATION -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Latitude") }, placeholder = { SingleLineText("-23.550520") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Longitude") }, placeholder = { SingleLineText("-46.633308") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Rótulo (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.APP_AAR -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Package Name") }, placeholder = { SingleLineText("com.whatsapp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.SMART_POSTER -> {
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Título do Poster") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("URL de destino") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.EMERGENCY_ICE -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Nome do Portador") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(option, { option = it }, label = { SingleLineText("Tipo Sanguíneo") }, placeholder = { SingleLineText("O+, A-") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Telefone ICE") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Alergias / Condições") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.CRYPTO_PIX -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PIX", "Bitcoin", "Ethereum").forEach { c ->
                                FilterChip(selected = option == c, onClick = { option = c }, label = { SingleLineText(c) })
                            }
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText(if (option == "PIX") "Chave PIX / Copia e Cola" else "Endereço da carteira") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.CUSTOM_MIME -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Tipo MIME") }, placeholder = { SingleLineText("application/json") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Conteúdo / Payload") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.EXTERNAL_TYPE -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Domínio") }, placeholder = { SingleLineText("nfcpulse.app") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Tipo") }, placeholder = { SingleLineText("badge") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Payload") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Valor") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val extras = when (kind) {
                        RecordKind.TEXT -> mapOf("lang" to option)
                        RecordKind.URL -> mapOf("scheme" to option)
                        RecordKind.WIFI -> mapOf("auth" to option, "enc" to if (option == "OPEN") "NONE" else "AES")
                        RecordKind.SOCIAL -> mapOf("network" to option)
                        RecordKind.EMERGENCY_ICE -> mapOf("bloodType" to option)
                        RecordKind.CRYPTO_PIX -> mapOf("coin" to option)
                        else -> emptyMap()
                    }
                    onSave(
                        RecordDraft(
                            kind = kind,
                            primaryValue = f1,
                            secondaryValue = f2,
                            tertiaryValue = f3,
                            quaternaryValue = f4,
                            extraFields = extras
                        )
                    )
                }
            ) { SingleLineText("Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { SingleLineText("Cancelar") } }
    )
}

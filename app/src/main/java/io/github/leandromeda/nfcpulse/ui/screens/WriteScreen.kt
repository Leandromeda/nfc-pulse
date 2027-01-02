package io.github.leandromeda.nfcpulse.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.contacts.ContactPickerHelper
import io.github.leandromeda.nfcpulse.data.local.NdefTemplateEntity
import io.github.leandromeda.nfcpulse.data.location.DeviceLocationFix
import io.github.leandromeda.nfcpulse.data.location.DeviceLocationHelper
import io.github.leandromeda.nfcpulse.data.location.DeviceLocationResult
import io.github.leandromeda.nfcpulse.data.nfc.NdefCodec
import io.github.leandromeda.nfcpulse.data.pickers.DevicePickersHelper
import io.github.leandromeda.nfcpulse.data.pickers.PairedBluetoothItem
import io.github.leandromeda.nfcpulse.data.pickers.WifiSsidResult
import io.github.leandromeda.nfcpulse.data.qr.QrCodeHelper
import io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto
import io.github.leandromeda.nfcpulse.domain.model.RecordDraft
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.InstalledAppPickerDialog
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobPink
import io.github.leandromeda.nfcpulse.ui.components.NfcWriteAnimation
import io.github.leandromeda.nfcpulse.ui.components.PairedBluetoothPickerDialog
import io.github.leandromeda.nfcpulse.ui.components.QrCodeDialog
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WriteScreen(
    drafts: List<RecordDraft>,
    multiWriteEnabled: Boolean,
    savedTemplates: List<NdefTemplateEntity>,
    isEmulatingWriterDrafts: Boolean,
    onAddDraft: (RecordDraft) -> Unit,
    onUpdateDraft: (RecordDraft) -> Unit,
    onDuplicateDraft: (RecordDraft) -> Unit = {},
    onRemoveDraft: (String) -> Unit,
    onMoveDraft: (Int, Int) -> Unit,
    onClearDrafts: () -> Unit,
    onToggleMultiWrite: (Boolean) -> Unit,
    onStartWrite: () -> Unit,
    onSaveTemplate: (String) -> Unit,
    onLoadTemplate: (NdefTemplateEntity, Boolean) -> Unit,
    onRenameTemplate: (Long, String) -> Unit,
    onDuplicateTemplate: (NdefTemplateEntity) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onExportAllTemplatesJson: () -> String?,
    onImportTemplatesJson: (String) -> Unit,
    onImportFromTag: () -> Unit,
    onImportCsv: (String) -> Unit,
    onEmulateDrafts: () -> Unit,
    onStopEmulate: () -> Unit,
    onShareText: (String, String) -> Unit
) {
    val context = LocalContext.current
    var showPickerSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showClearDraftsConfirm by remember { mutableStateOf(false) }
    var editingKind by remember { mutableStateOf<RecordKind?>(null) }
    var editingDraft by remember { mutableStateOf<RecordDraft?>(null) }
    var qrPayloadDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showManageTemplatesDialog by remember { mutableStateOf(false) }
    var renamingTemplate by remember { mutableStateOf<NdefTemplateEntity?>(null) }
    var showImportProfilesDialog by remember { mutableStateOf(false) }
    var showImportCsvDialog by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    val estimatedBytes = remember(drafts) { NdefCodec.estimateByteSize(drafts) }

    // SAF File Pickers for Export JSON, Import JSON, and Import CSV
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingExportJson
        pendingExportJson = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }.onSuccess {
                Toast.makeText(context, "Perfis exportados com sucesso!", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Erro ao salvar arquivo: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val openJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { text ->
                if (text.isNotBlank()) onImportTemplatesJson(text)
            }.onFailure {
                Toast.makeText(context, "Erro ao ler arquivo JSON.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { text ->
                if (text.isNotBlank()) onImportCsv(text)
            }.onFailure {
                Toast.makeText(context, "Erro ao ler arquivo CSV.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Live Writer HCE Emulation Banner
        if (isEmulatingWriterDrafts) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PulseEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        io.github.leandromeda.nfcpulse.ui.components.NfcHceBroadcastAnimation(
                            isActive = true,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText("Emulando Tag NFC (HCE)", style = MaterialTheme.typography.titleSmall, color = PulseEmerald)
                            Text(
                                "Aproxime outro leitor NFC para ler seus ${drafts.size} registro(s) atuais.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onStopEmulate) { SingleLineText("Pausar") }
                    }
                }
            }
        }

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
                    if (drafts.isEmpty()) {
                        io.github.leandromeda.nfcpulse.ui.components.DittoWriterCreateAnimation()
                    } else {
                        NfcWriteAnimation(size = 128.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    SingleLineText("Construtor NDEF", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (drafts.isEmpty())
                            "Monte registros (Wi-Fi, Link, Contato, PIX, Mapas, Filamento 3D, Cofre AES-256...), importe CSV ou gere QR."
                        else
                            "${drafts.size} registro(s) • Estimado: $estimatedBytes B (NTAG213: 144 B | 215: 504 B | 216: 888 B)",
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
                            onClick = { showOptionsSheet = true },
                            contentPadding = CompactButtonPadding
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Opções")
                        }
                    }
                }
            }
        }

        // Rich Quick-Start Dashboard while no draft records have been added yet
        if (drafts.isEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SingleLineText(
                        "Acesso Rápido",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showPickerSheet = true }) {
                        SingleLineText("Ver todos (${RecordKind.entries.size - 2})")
                    }
                }
            }

            item {
                val quickRows = listOf(
                    listOf(
                        QuickRecordItem(RecordKind.WIFI, "Wi-Fi", "Rede e senha", Icons.Rounded.Wifi, PulseTeal),
                        QuickRecordItem(RecordKind.URL, "Link / URL", "Site ou perfil", Icons.Rounded.Link, PulseSky)
                    ),
                    listOf(
                        QuickRecordItem(RecordKind.CONTACT, "Contato", "Cartão vCard", Icons.Rounded.Contacts, PulseEmerald),
                        QuickRecordItem(RecordKind.CRYPTO_PIX, "PIX / Cripto", "Copia e cola", Icons.Rounded.Payments, PulseAmber)
                    ),
                    listOf(
                        QuickRecordItem(RecordKind.ADDRESS, "Endereço", "Usar GPS atual", Icons.Rounded.LocationOn, PulseCoral),
                        QuickRecordItem(RecordKind.SOCIAL, "Redes Sociais", "WhatsApp, IG...", Icons.Rounded.Public, MorphBlobPink)
                    ),
                    listOf(
                        QuickRecordItem(RecordKind.ENCRYPTED_NOTE, "Nota Secreta", "Cofre AES-256", Icons.Rounded.Lock, PulseAmber),
                        QuickRecordItem(RecordKind.APP_AAR, "Aplicativo", "Abrir um app", Icons.Rounded.Apps, PulseSky)
                    )
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { q ->
                                QuickRecordTile(
                                    item = q,
                                    onClick = {
                                        editingDraft = null
                                        editingKind = q.kind
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onImportFromTag,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, PulseTeal.copy(alpha = 0.25f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Nfc, null, tint = PulseTeal, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText("Ler de Tag", style = MaterialTheme.typography.labelLarge)
                                SingleLineText("Editar existente", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Surface(
                        onClick = { showImportCsvDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, PulseSky.copy(alpha = 0.25f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.TableChart, null, tint = PulseSky, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText("Importar CSV", style = MaterialTheme.typography.labelLarge)
                                SingleLineText("Carregar lote", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            if (savedTemplates.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SingleLineText("Perfis Salvos (${savedTemplates.size})", style = MaterialTheme.typography.titleSmall)
                                TextButton(
                                    onClick = { showTemplatesDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    SingleLineText("Gerenciar")
                                }
                            }
                            savedTemplates.take(3).forEach { tpl ->
                                Surface(
                                    onClick = { onLoadTemplate(tpl, false) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            SingleLineText(tpl.name, style = MaterialTheme.typography.labelLarge)
                                            SingleLineText(
                                                "${tpl.recordCount} registro(s) • ~${tpl.estimatedBytes} B",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        SingleLineText("Abrir", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SingleLineText("Capacidade das Tags NTAG", style = MaterialTheme.typography.titleSmall)
                            ChipCapacityRow("NTAG213", "144 B", "Links, PIX, Wi-Fi simples", 0.24f, PulseTeal)
                            ChipCapacityRow("NTAG215", "504 B", "vCard, Cofre AES-256, Amiibo", 0.58f, PulseSky)
                            ChipCapacityRow("NTAG216", "888 B", "Vários registros + automações", 1.0f, MorphBlobPink)
                        }
                    }
                }
            }
        }

        // Batch / Multi-write option, Save Template, QR Code & Emulate HCE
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
                                SingleLineText("Gravação em Lote", style = MaterialTheme.typography.titleMedium)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onEmulateDrafts,
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Contactless, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Emular (HCE)")
                            }
                            IconButton(
                                onClick = {
                                    qrPayloadDialog = "QR Code dos Registros" to QrCodeHelper.buildPayloadFromDrafts(drafts)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = "Gerar QR Code")
                            }
                            IconButton(
                                onClick = { showSaveTemplateDialog = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Salvar Perfil")
                            }
                            IconButton(
                                onClick = { showClearDraftsConfirm = true },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Limpar Tudo")
                            }
                        }
                    }
                }
            }
        }

        itemsIndexed(drafts, key = { _, d -> d.id }) { idx, draft ->
            val recordBytes = remember(draft) { NdefCodec.estimateByteSize(listOf(draft)) }
            Card(
                onClick = { editingDraft = draft },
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SingleLineText(
                                "#${idx + 1} • ${draft.kind.titlePt}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                SingleLineText(
                                    text = "~$recordBytes B",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Text(
                            draft.summary(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { editingDraft = draft }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { onDuplicateDraft(draft) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar", modifier = Modifier.size(16.dp))
                    }
                    if (idx > 0) {
                        IconButton(onClick = { onMoveDraft(idx, -1) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Subir", modifier = Modifier.size(17.dp))
                        }
                    }
                    if (idx < drafts.lastIndex) {
                        IconButton(onClick = { onMoveDraft(idx, 1) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Descer", modifier = Modifier.size(17.dp))
                        }
                    }
                    IconButton(onClick = { onRemoveDraft(draft.id) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remover", modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
        }

        if (drafts.isNotEmpty()) {
            val (fitLabel, fitColor, tierMax) = when {
                estimatedBytes <= 144 -> Triple("Cabe em NTAG213+ (144 B)", PulseEmerald, 144f)
                estimatedBytes <= 504 -> Triple("Requer NTAG215+ (504 B)", PulseSky, 504f)
                estimatedBytes <= 888 -> Triple("Requer NTAG216 (888 B)", PulseAmber, 888f)
                else -> Triple("Acima de 888 B (DESFire / Type 4)", PulseCoral, estimatedBytes.toFloat())
            }
            val capacityFrac = (estimatedBytes.toFloat() / tierMax).coerceIn(0.03f, 1f)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { capacityFrac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.5.dp),
                        color = fitColor,
                        trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText(
                                text = "${drafts.size} registro(s) • $estimatedBytes B",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SingleLineText(
                                text = fitLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = fitColor
                            )
                        }
                        Button(
                            onClick = onStartWrite,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Nfc, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText(if (multiWriteEnabled) "Gravar Lote" else "Gravar na Tag")
                        }
                    }
                }
            }
        }
    }

    // ==================== BOTTOM SHEET: WRITER & PROFILE OPTIONS ====================
    if (showOptionsSheet) {
        ModalBottomSheet(onDismissRequest = { showOptionsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleLineText("Opções da Lista", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Gerencie sua lista atual, importe de tags físicas ou CSV, gere QR Code, exporte perfis e emule via HCE.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))

                WriterOptionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Limpar lista de registros",
                    subtitle = "Remove todos os registros atuais da fila (${drafts.size})"
                ) {
                    showOptionsSheet = false
                    if (drafts.isNotEmpty()) showClearDraftsConfirm = true
                }
                WriterOptionRow(
                    icon = Icons.Rounded.BookmarkAdd,
                    title = "Salvar tag no perfil",
                    subtitle = "Salve seus registros atuais como um perfil reutilizável"
                ) {
                    showOptionsSheet = false
                    if (drafts.isEmpty()) {
                        Toast.makeText(context, "Adicione pelo menos 1 registro antes de salvar.", Toast.LENGTH_SHORT).show()
                    } else {
                        showSaveTemplateDialog = true
                    }
                }
                WriterOptionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Carregar de um perfil",
                    subtitle = "Carregue perfis salvos (${savedTemplates.size} disponível(is))"
                ) {
                    showOptionsSheet = false
                    showTemplatesDialog = true
                }
                WriterOptionRow(
                    icon = Icons.Rounded.Edit,
                    title = "Gerenciar perfis",
                    subtitle = "Renomeie, duplique ou exclua perfis salvos"
                ) {
                    showOptionsSheet = false
                    showManageTemplatesDialog = true
                }
                WriterOptionRow(
                    icon = Icons.Rounded.QrCode2,
                    title = "Gerar QR Code de backup",
                    subtitle = "Cria e compartilha QR Code dos registros atuais (plano B sem NFC)"
                ) {
                    showOptionsSheet = false
                    if (drafts.isEmpty()) {
                        Toast.makeText(context, "Adicione pelo menos 1 registro para gerar o QR Code.", Toast.LENGTH_SHORT).show()
                    } else {
                        qrPayloadDialog = "QR Code dos Registros" to QrCodeHelper.buildPayloadFromDrafts(drafts)
                    }
                }
                WriterOptionRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "Exportar todos os perfis",
                    subtitle = "Salve backup em JSON no aparelho ou compartilhe"
                ) {
                    showOptionsSheet = false
                    val exported = onExportAllTemplatesJson()
                    if (exported != null) {
                        pendingExportJson = exported
                        runCatching { createJsonLauncher.launch("nfcitto-perfis.json") }
                            .onFailure { onShareText("NFCitto — Perfis Exportados", exported) }
                    }
                }
                WriterOptionRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "Importar perfis (JSON)",
                    subtitle = "Restaure perfis a partir de arquivo JSON ou texto"
                ) {
                    showOptionsSheet = false
                    showImportProfilesDialog = true
                }
                WriterOptionRow(
                    icon = Icons.Rounded.Nfc,
                    title = "Importar registros da tag",
                    subtitle = "Encoste uma tag existente para adicionar os registros dela"
                ) {
                    showOptionsSheet = false
                    onImportFromTag()
                }
                WriterOptionRow(
                    icon = Icons.Rounded.TableChart,
                    title = "Importar de CSV",
                    subtitle = "Importe vários registros de um arquivo .csv ou texto"
                ) {
                    showOptionsSheet = false
                    showImportCsvDialog = true
                }
                WriterOptionRow(
                    icon = Icons.Rounded.Contactless,
                    title = "Emular tag NFC (HCE)",
                    subtitle = "Emule seus registros atuais como etiqueta NFC Type 4"
                ) {
                    showOptionsSheet = false
                    onEmulateDrafts()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // ==================== BOTTOM SHEET: PICK RECORD TYPE (ALL 28 TYPES) ====================
    if (showPickerSheet) {
        var selectedCategory by remember { mutableStateOf("Todos") }
        var pickerQuery by remember { mutableStateOf("") }
        val creatableKinds = remember {
            RecordKind.entries.filter { it != RecordKind.UNKNOWN && it != RecordKind.AUTOMATION }
        }
        val categories = remember(creatableKinds) {
            listOf("Todos") + creatableKinds.map { it.category }.distinct()
        }
        val filteredKinds = remember(selectedCategory, pickerQuery, creatableKinds) {
            val q = pickerQuery.trim()
            creatableKinds.filter { kind ->
                (selectedCategory == "Todos" || kind.category == selectedCategory) &&
                    (q.isEmpty() ||
                        kind.titlePt.contains(q, ignoreCase = true) ||
                        kind.subtitlePt.contains(q, ignoreCase = true) ||
                        kind.category.contains(q, ignoreCase = true))
            }
        }

        ModalBottomSheet(onDismissRequest = { showPickerSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleLineText("Adicionar Registro (${filteredKinds.size})", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    label = { SingleLineText("Buscar tipo") },
                    placeholder = { SingleLineText("Wi-Fi, PIX, vCard, GPS, AES...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(19.dp)) },
                    trailingIcon = {
                        if (pickerQuery.isNotEmpty()) {
                            IconButton(onClick = { pickerQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Limpar busca", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { SingleLineText(cat) }
                        )
                    }
                }
                if (filteredKinds.isEmpty()) {
                    Text(
                        "Nenhum tipo de registro encontrado para \"$pickerQuery\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                filteredKinds.forEach { kind ->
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
                                SingleLineText(kind.titlePt, style = MaterialTheme.typography.titleMedium)
                                Text(kind.subtitlePt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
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

    if (showClearDraftsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearDraftsConfirm = false },
            title = { SingleLineText("Limpar Lista?") },
            text = {
                Text(
                    "Remover todos os ${drafts.size} registro(s) da fila atual de gravação? Perfis já salvos não serão afetados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearDrafts()
                        showClearDraftsConfirm = false
                    }
                ) { SingleLineText("Limpar") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDraftsConfirm = false }) { SingleLineText("Cancelar") }
            }
        )
    }

    // Record Form Dialog (Create new)
    editingKind?.let { kind ->
        RecordFormDialog(
            kind = kind,
            initialDraft = null,
            onDismiss = { editingKind = null },
            onSave = { draft ->
                onAddDraft(draft)
                editingKind = null
            }
        )
    }

    // Record Form Dialog (Edit existing draft in place)
    editingDraft?.let { existing ->
        RecordFormDialog(
            kind = existing.kind,
            initialDraft = existing,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                onUpdateDraft(updated)
                editingDraft = null
            }
        )
    }

    qrPayloadDialog?.let { (title, payload) ->
        QrCodeDialog(
            title = title,
            payload = payload,
            onDismiss = { qrPayloadDialog = null }
        )
    }

    // Save Template Dialog
    if (showSaveTemplateDialog) {
        var templateName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { SingleLineText("Salvar Perfil") },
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

    // Load Templates Dialog (Replace or Append)
    if (showTemplatesDialog) {
        var appendMode by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { SingleLineText("Carregar Perfil") },
            text = {
                if (savedTemplates.isEmpty()) {
                    Text("Você ainda não salvou nenhum perfil. Monte registros e use Opções → Salvar tag no perfil.")
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Adicionar à lista atual", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = appendMode, onCheckedChange = { appendMode = it })
                        }
                        savedTemplates.forEach { tpl ->
                            Surface(
                                onClick = {
                                    onLoadTemplate(tpl, appendMode)
                                    showTemplatesDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    SingleLineText(tpl.name, style = MaterialTheme.typography.titleMedium)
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

    // Manage Templates Dialog (Rename, Duplicate, Share, Delete)
    if (showManageTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showManageTemplatesDialog = false },
            title = { SingleLineText("Gerenciar Perfis (${savedTemplates.size})") },
            text = {
                if (savedTemplates.isEmpty()) {
                    Text("Nenhum perfil salvo ainda.")
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        savedTemplates.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        SingleLineText(tpl.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${tpl.recordCount} reg. • ${tpl.estimatedBytes} B", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { renamingTemplate = tpl }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Renomear", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDuplicateTemplate(tpl) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicar", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteTemplate(tpl.id) }, modifier = Modifier.size(34.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val exported = onExportAllTemplatesJson()
                                if (exported != null) onShareText("NFCitto — Backup de Perfis", exported)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Compartilhar Backup JSON")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showManageTemplatesDialog = false }) { SingleLineText("Fechar") } }
        )
    }

    renamingTemplate?.let { tpl ->
        var draftName by remember(tpl.id) { mutableStateOf(tpl.name) }
        AlertDialog(
            onDismissRequest = { renamingTemplate = null },
            title = { SingleLineText("Renomear Perfil") },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { SingleLineText("Novo nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameTemplate(tpl.id, draftName)
                    renamingTemplate = null
                }) { SingleLineText("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renamingTemplate = null }) { SingleLineText("Cancelar") } }
        )
    }

    // Import Profiles JSON Dialog
    if (showImportProfilesDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportProfilesDialog = false },
            title = { SingleLineText("Importar Perfis (JSON)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showImportProfilesDialog = false
                            openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Escolher Arquivo .json")
                    }
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { SingleLineText("Ou cole o JSON aqui") },
                        minLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = jsonInput.isNotBlank(),
                    onClick = {
                        onImportTemplatesJson(jsonInput)
                        showImportProfilesDialog = false
                    }
                ) { SingleLineText("Importar") }
            },
            dismissButton = { TextButton(onClick = { showImportProfilesDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Import CSV Dialog
    if (showImportCsvDialog) {
        var csvInput by remember {
            mutableStateOf("TEXT,Olá NFCitto,pt\nURL,https://github.com/Leandromeda\nWIFI,Casa5G,Senha123,WPA2")
        }
        AlertDialog(
            onDismissRequest = { showImportCsvDialog = false },
            title = { SingleLineText("Importar CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Formato por linha: TIPO,valor1,valor2... (ex: TEXT, URL, WIFI, CONTACT, PHONE, EMAIL, ADDRESS, FILAMENT_3D).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            showImportCsvDialog = false
                            openCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Escolher Arquivo .csv")
                    }
                    OutlinedTextField(
                        value = csvInput,
                        onValueChange = { csvInput = it },
                        label = { SingleLineText("Conteúdo CSV") },
                        minLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = csvInput.isNotBlank(),
                    onClick = {
                        onImportCsv(csvInput)
                        showImportCsvDialog = false
                    }
                ) { SingleLineText("Importar") }
            },
            dismissButton = { TextButton(onClick = { showImportCsvDialog = false }) { SingleLineText("Cancelar") } }
        )
    }
}

@Composable
private fun WriterOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SingleLineText(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RecordFormDialog(
    kind: RecordKind,
    initialDraft: RecordDraft? = null,
    onDismiss: () -> Unit,
    onSave: (RecordDraft) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var f1 by remember(initialDraft?.id) {
        mutableStateOf(
            if (kind == RecordKind.ENCRYPTED_NOTE && initialDraft != null && TagVaultCrypto.isEncryptedPayload(initialDraft.primaryValue)) ""
            else initialDraft?.primaryValue.orEmpty()
        )
    }
    var f2 by remember(initialDraft?.id) {
        mutableStateOf(
            initialDraft?.secondaryValue
                ?: if (kind == RecordKind.FILAMENT_3D) "#00D1B2" else ""
        )
    }
    var f3 by remember(initialDraft?.id) {
        mutableStateOf(
            initialDraft?.tertiaryValue
                ?: if (kind == RecordKind.FILAMENT_3D) "210" else ""
        )
    }
    var f4 by remember(initialDraft?.id) {
        mutableStateOf(
            initialDraft?.quaternaryValue
                ?: if (kind == RecordKind.FILAMENT_3D) "60" else ""
        )
    }
    var option by remember(initialDraft?.id) {
        mutableStateOf(
            when (kind) {
                RecordKind.TEXT -> initialDraft?.extraFields?.get("lang") ?: "pt"
                RecordKind.URL -> initialDraft?.extraFields?.get("scheme") ?: "https://"
                RecordKind.LINK_IN_BIO -> initialDraft?.extraFields?.get("platform") ?: "Linktree"
                RecordKind.SEARCH -> initialDraft?.extraFields?.get("engine") ?: "Google"
                RecordKind.WIFI -> initialDraft?.extraFields?.get("auth") ?: "WPA2"
                RecordKind.SOCIAL -> initialDraft?.extraFields?.get("network") ?: "GitHub"
                RecordKind.VIDEO -> initialDraft?.extraFields?.get("platform") ?: "YouTube"
                RecordKind.DESTINATION -> initialDraft?.extraFields?.get("navApp") ?: "Google Maps"
                RecordKind.CUSTOM_LOCATION -> initialDraft?.extraFields?.get("zoom") ?: "16"
                RecordKind.EMERGENCY_ICE -> initialDraft?.extraFields?.get("bloodType") ?: "O+"
                RecordKind.CRYPTO_PIX -> initialDraft?.extraFields?.get("coin") ?: "PIX"
                RecordKind.FILAMENT_3D -> initialDraft?.extraFields?.get("material") ?: "PLA"
                else -> "pt"
            }
        )
    }
    var option2 by remember(initialDraft?.id) {
        mutableStateOf(
            initialDraft?.extraFields?.get("diameter")
                ?: if (kind == RecordKind.FILAMENT_3D) "1.75" else "1000"
        )
    }

    // Encrypted note password & error state
    var vaultPassword by remember { mutableStateOf("") }
    var vaultError by remember { mutableStateOf<String?>(null) }

    // Installed Apps, Paired Bluetooth, Current Wi-Fi pickers
    var showAppPicker by remember { mutableStateOf(false) }
    var showBtPicker by remember { mutableStateOf(false) }
    var pairedBtDevices by remember { mutableStateOf<List<PairedBluetoothItem>>(emptyList()) }
    var pickerHintMsg by remember { mutableStateOf<String?>(null) }
    var pickerErrorMsg by remember { mutableStateOf<String?>(null) }

    val btConnectPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pairedBtDevices = DevicePickersHelper.loadPairedBluetoothDevices(context)
            showBtPicker = true
        } else {
            pickerErrorMsg = "Permissão Bluetooth necessária para listar dispositivos pareados."
        }
    }

    fun openBluetoothPicker() {
        pickerErrorMsg = null
        if (DevicePickersHelper.hasBluetoothConnectPermission(context)) {
            pairedBtDevices = DevicePickersHelper.loadPairedBluetoothDevices(context)
            showBtPicker = true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btConnectPermLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    fun fetchCurrentWifiSsid() {
        pickerErrorMsg = null
        pickerHintMsg = null
        when (val res = DevicePickersHelper.getCurrentWifiSsid(context)) {
            is WifiSsidResult.Found -> {
                f1 = res.ssid
                pickerHintMsg = "Wi-Fi atual detectado: ${res.ssid}"
            }
            WifiSsidResult.PermissionRequired -> {
                pickerErrorMsg = "Conceda permissão de localização para detectar o nome do Wi-Fi."
            }
            is WifiSsidResult.Unavailable -> {
                pickerErrorMsg = res.reason
            }
        }
    }

    val wifiLocationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            fetchCurrentWifiSsid()
        } else {
            pickerErrorMsg = "Permissão de localização negada — digite o SSID manualmente."
        }
    }

    fun requestCurrentWifi() {
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            fetchCurrentWifiSsid()
        } else {
            wifiLocationPermLauncher.launch(DeviceLocationHelper.requiredPermissions)
        }
    }

    val supportsGps = remember(kind) {
        kind == RecordKind.LOCATION ||
            kind == RecordKind.CUSTOM_LOCATION ||
            kind == RecordKind.ADDRESS ||
            kind == RecordKind.DESTINATION ||
            kind == RecordKind.NEARBY_SEARCH ||
            kind == RecordKind.STREET_VIEW
    }
    var isFetchingGps by remember { mutableStateOf(false) }
    var lastGpsFix by remember { mutableStateOf<DeviceLocationFix?>(null) }
    var gpsError by remember { mutableStateOf<String?>(null) }
    var gpsDisabled by remember { mutableStateOf(false) }

    fun applyLocationFix(fix: DeviceLocationFix, preferCoords: Boolean = false) {
        when (kind) {
            RecordKind.ADDRESS, RecordKind.DESTINATION -> {
                f1 = if (preferCoords) fix.coordsText else (fix.formattedAddress ?: fix.coordsText)
            }
            RecordKind.LOCATION, RecordKind.CUSTOM_LOCATION -> {
                f1 = fix.latText
                f2 = fix.lonText
                if (f3.isBlank() && !fix.shortLabel.isNullOrBlank()) {
                    f3 = fix.shortLabel
                }
            }
            RecordKind.NEARBY_SEARCH -> {
                f2 = fix.latText
                f3 = fix.lonText
            }
            RecordKind.STREET_VIEW -> {
                f1 = fix.latText
                f2 = fix.lonText
            }
            else -> Unit
        }
    }

    fun startGpsFetch() {
        if (isFetchingGps) return
        scope.launch {
            isFetchingGps = true
            gpsError = null
            gpsDisabled = false
            val needsAddress = kind == RecordKind.ADDRESS ||
                kind == RecordKind.DESTINATION ||
                kind == RecordKind.LOCATION ||
                kind == RecordKind.CUSTOM_LOCATION
            when (val res = DeviceLocationHelper.fetchCurrentLocation(context, resolveAddress = needsAddress)) {
                is DeviceLocationResult.Success -> {
                    lastGpsFix = res.fix
                    applyLocationFix(res.fix, preferCoords = false)
                }
                DeviceLocationResult.LocationDisabled -> {
                    gpsDisabled = true
                    gpsError = "O GPS / Localização do aparelho está desativado."
                }
                DeviceLocationResult.PermissionRequired -> {
                    gpsError = "Permissão de localização necessária para ler o GPS."
                }
                is DeviceLocationResult.Error -> {
                    gpsError = res.message
                }
            }
            isFetchingGps = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            startGpsFetch()
        } else {
            gpsError = "Permissão de localização negada. Ative nas configurações do app."
        }
    }

    fun onRequestCurrentGps() {
        if (DeviceLocationHelper.hasLocationPermission(context)) {
            startGpsFetch()
        } else {
            locationPermissionLauncher.launch(DeviceLocationHelper.requiredPermissions)
        }
    }

    var pickedContactLabel by remember { mutableStateOf<String?>(null) }
    var contactPickError by remember { mutableStateOf<String?>(null) }

    val phonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val uri = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            val picked = ContactPickerHelper.readPhoneFromPickerUri(context, uri)
            if (picked != null && picked.phoneNumber.isNotBlank()) {
                val forWhatsApp = kind == RecordKind.SOCIAL && option == "WhatsApp"
                val normalized = ContactPickerHelper.normalizePhoneNumber(
                    raw = picked.phoneNumber,
                    forWhatsApp = forWhatsApp
                )
                when (kind) {
                    RecordKind.SMS, RecordKind.PHONE, RecordKind.SOCIAL -> f1 = normalized
                    RecordKind.EMERGENCY_ICE -> f2 = normalized
                    RecordKind.CONTACT -> {
                        if (picked.displayName.isNotBlank()) f1 = picked.displayName
                        f2 = normalized
                    }
                    else -> Unit
                }
                pickedContactLabel = if (picked.displayName.isNotBlank()) {
                    "${picked.displayName} • $normalized"
                } else {
                    normalized
                }
                contactPickError = null
            } else {
                contactPickError = "Este contato não possui número de telefone válido."
            }
        }
    }

    val emailPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val uri = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            val picked = ContactPickerHelper.readEmailFromPickerUri(context, uri)
            if (picked != null && picked.email.isNotBlank()) {
                f1 = picked.email
                pickedContactLabel = if (picked.displayName.isNotBlank()) {
                    "${picked.displayName} • ${picked.email}"
                } else {
                    picked.email
                }
                contactPickError = null
            } else {
                contactPickError = "Este contato não possui e-mail cadastrado."
            }
        }
    }

    val fullContactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val uri = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            val picked = ContactPickerHelper.readFullContactFromUri(context, uri)
            if (picked != null) {
                if (picked.displayName.isNotBlank()) f1 = picked.displayName
                if (picked.phoneNumber.isNotBlank()) {
                    f2 = ContactPickerHelper.normalizePhoneNumber(picked.phoneNumber)
                }
                if (picked.email.isNotBlank()) f3 = picked.email
                if (picked.organization.isNotBlank()) f4 = picked.organization
                pickedContactLabel = picked.displayName.ifBlank { picked.phoneNumber }
                contactPickError = null
            } else {
                contactPickError = "Não foi possível ler os dados do contato."
            }
        }
    }

    val readContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching { fullContactPickerLauncher.launch(ContactPickerHelper.buildFullContactPickIntent()) }
                .onFailure { contactPickError = "Nenhum app de Contatos encontrado no aparelho." }
        } else {
            runCatching { phonePickerLauncher.launch(ContactPickerHelper.buildPhonePickIntent()) }
                .onFailure { contactPickError = "Nenhum app de Contatos encontrado no aparelho." }
        }
    }

    fun launchContactPicker() {
        contactPickError = null
        when (kind) {
            RecordKind.EMAIL -> {
                runCatching { emailPickerLauncher.launch(ContactPickerHelper.buildEmailPickIntent()) }
                    .onFailure { contactPickError = "Nenhum app de Contatos encontrado no aparelho." }
            }
            RecordKind.CONTACT -> {
                if (ContactPickerHelper.hasReadContactsPermission(context)) {
                    runCatching { fullContactPickerLauncher.launch(ContactPickerHelper.buildFullContactPickIntent()) }
                        .onFailure { contactPickError = "Nenhum app de Contatos encontrado no aparelho." }
                } else {
                    readContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                }
            }
            else -> {
                runCatching { phonePickerLauncher.launch(ContactPickerHelper.buildPhonePickIntent()) }
                    .onFailure { contactPickError = "Nenhum app de Contatos encontrado no aparelho." }
            }
        }
    }

    val topContactPickerLabel: String? = when (kind) {
        RecordKind.SMS, RecordKind.PHONE, RecordKind.EMAIL -> "Escolher Contato"
        RecordKind.EMERGENCY_ICE -> "Escolher Contato ICE"
        RecordKind.CONTACT -> "Importar da Agenda"
        else -> null
    }

    val supportsQuickPaste = remember(kind) {
        kind == RecordKind.CRYPTO_PIX ||
            kind == RecordKind.URL ||
            kind == RecordKind.CUSTOM_URI ||
            kind == RecordKind.LINK_IN_BIO ||
            kind == RecordKind.VIDEO ||
            kind == RecordKind.FILE_LINK ||
            kind == RecordKind.TEXT ||
            kind == RecordKind.SMART_POSTER
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { SingleLineText(if (initialDraft != null) "Editar • ${kind.titlePt}" else kind.titlePt) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (supportsGps) {
                    GpsLocationActionSection(
                        isFetching = isFetchingGps,
                        lastFix = lastGpsFix,
                        errorMessage = gpsError,
                        locationDisabled = gpsDisabled,
                        showAddressModeToggle = (kind == RecordKind.ADDRESS || kind == RecordKind.DESTINATION) &&
                            !lastGpsFix?.formattedAddress.isNullOrBlank(),
                        isUsingCoordinates = lastGpsFix != null && f1.trim() == lastGpsFix?.coordsText,
                        onFetchGps = { onRequestCurrentGps() },
                        onOpenLocationSettings = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        },
                        onSelectAddressMode = { useCoords ->
                            lastGpsFix?.let { applyLocationFix(it, preferCoords = useCoords) }
                        }
                    )
                }

                if (topContactPickerLabel != null) {
                    ContactPickerActionSection(
                        buttonLabel = topContactPickerLabel,
                        selectedLabel = pickedContactLabel,
                        errorMessage = contactPickError,
                        onPickContact = { launchContactPicker() }
                    )
                }

                if (supportsQuickPaste) {
                    OutlinedButton(
                        onClick = {
                            val clip = DevicePickersHelper.readClipboardText(context)
                            if (clip != null) {
                                f1 = clip
                                pickerHintMsg = "Conteúdo colado da área de transferência."
                                pickerErrorMsg = null
                            } else {
                                pickerErrorMsg = "Área de transferência vazia."
                            }
                        },
                        contentPadding = CompactButtonPadding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Colar da Área de Transferência")
                    }
                }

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
                    RecordKind.CUSTOM_URI -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("spotify:", "tg://", "ftp://", "rtsp://", "myapp://").forEach { preset ->
                                FilterChip(selected = f1.startsWith(preset), onClick = { f1 = preset }, label = { SingleLineText(preset) })
                            }
                        }
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("URI completa") }, placeholder = { SingleLineText("Ex: spotify:track:...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.LINK_IN_BIO -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Linktree", "Unit.link", "Beacons", "Bento", "URL").forEach { p ->
                                FilterChip(selected = option == p, onClick = { option = p }, label = { SingleLineText(p) })
                            }
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText(if (option == "URL") "Link completo" else "Usuário / Slug") },
                            placeholder = { SingleLineText(if (option == "URL") "https://meuslinks.com" else "Leandromeda") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.SEARCH -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Google", "YouTube", "Wikipedia", "DuckDuckGo", "Amazon", "Bing").forEach { eng ->
                                FilterChip(selected = option == eng, onClick = { option = eng }, label = { SingleLineText(eng) })
                            }
                        }
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Termo de pesquisa") }, placeholder = { SingleLineText("Ex: NFCitto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.CRYPTO_PIX -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PIX", "PayPal", "PicPay", "Link", "Bitcoin", "Ethereum").forEach { c ->
                                FilterChip(selected = option == c, onClick = { option = c }, label = { SingleLineText(c) })
                            }
                        }
                        val (lbl, ph) = when (option) {
                            "PIX" -> "Chave PIX / Copia e Cola" to "Chave ou código BR Code"
                            "PayPal" -> "Usuário PayPal.me" to "Ex: leandromeda"
                            "PicPay" -> "Usuário PicPay" to "Ex: @leandromeda"
                            "Link" -> "Link de Pagamento" to "https://mpago.la/..."
                            else -> "Endereço da carteira" to "Endereço cripto"
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText(lbl) },
                            placeholder = { SingleLineText(ph) },
                            minLines = if (option == "PIX") 2 else 1,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.SOCIAL -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("GitHub", "Instagram", "WhatsApp", "LinkedIn", "Telegram").forEach { net ->
                                FilterChip(selected = option == net, onClick = { option = net }, label = { SingleLineText(net) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("YouTube", "TikTok", "X / Twitter", "Facebook", "Discord").forEach { net ->
                                FilterChip(selected = option == net, onClick = { option = net }, label = { SingleLineText(net) })
                            }
                        }
                        if (option == "WhatsApp") {
                            ContactPickerActionSection(
                                buttonLabel = "Escolher Contato",
                                selectedLabel = pickedContactLabel,
                                errorMessage = contactPickError,
                                onPickContact = { launchContactPicker() }
                            )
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
                    RecordKind.VIDEO -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("YouTube", "Vimeo", "Twitch", "TikTok", "URL").forEach { p ->
                                FilterChip(selected = option == p, onClick = { option = p }, label = { SingleLineText(p) })
                            }
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText("Link ou ID do vídeo") },
                            placeholder = { SingleLineText("https://youtu.be/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.FILE_LINK -> {
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText("Link do arquivo") },
                            placeholder = { SingleLineText("https://drive.google.com/... ou file://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.WIFI -> {
                        OutlinedButton(
                            onClick = { requestCurrentWifi() },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Wifi, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("Usar Wi-Fi Atual")
                        }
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
                        OutlinedButton(
                            onClick = { openBluetoothPicker() },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Bluetooth, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("Escolher Pareado")
                        }
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Endereço MAC") }, placeholder = { SingleLineText("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Nome (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                    RecordKind.CUSTOM_LOCATION -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Latitude") }, placeholder = { SingleLineText("-23.550520") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Longitude") }, placeholder = { SingleLineText("-46.633308") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Nome do marcador") }, placeholder = { SingleLineText("Ex: Escritório") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(option, { option = it.filter(Char::isDigit).take(2) }, label = { SingleLineText("Zoom (1–21)") }, placeholder = { SingleLineText("16") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.ADDRESS -> {
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText("Endereço completo") },
                            placeholder = { SingleLineText("Av. Paulista, 1578 - São Paulo") },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.DESTINATION -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Google Maps", "Waze").forEach { app ->
                                FilterChip(selected = option == app, onClick = { option = app }, label = { SingleLineText(app) })
                            }
                        }
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it },
                            label = { SingleLineText("Destino da rota") },
                            placeholder = { SingleLineText("Endereço ou lat,lon") },
                            minLines = 1,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    RecordKind.NEARBY_SEARCH -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Ponto de interesse") }, placeholder = { SingleLineText("Ex: Farmácia, Café, Posto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Latitude (opcional)") }, placeholder = { SingleLineText("0 = local atual") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Longitude (opcional)") }, placeholder = { SingleLineText("0 = local atual") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.STREET_VIEW -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Latitude") }, placeholder = { SingleLineText("-23.561414") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Longitude") }, placeholder = { SingleLineText("-46.655881") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.APP_AAR -> {
                        OutlinedButton(
                            onClick = { showAppPicker = true },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("Escolher App Instalado")
                        }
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
                    RecordKind.FILAMENT_3D -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PLA", "PETG", "ABS", "TPU", "ASA", "PA-CF").forEach { mat ->
                                FilterChip(
                                    selected = option == mat,
                                    onClick = {
                                        option = mat
                                        when (mat) {
                                            "PLA" -> { f3 = "210"; f4 = "60" }
                                            "PETG" -> { f3 = "240"; f4 = "80" }
                                            "ABS", "ASA" -> { f3 = "255"; f4 = "100" }
                                            "TPU" -> { f3 = "225"; f4 = "50" }
                                            "PA-CF" -> { f3 = "280"; f4 = "90" }
                                        }
                                    },
                                    label = { SingleLineText(mat) }
                                )
                            }
                        }
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Marca do filamento") }, placeholder = { SingleLineText("Ex: Bambu Lab, 3D Lab, eSUN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it.uppercase().take(7) }, label = { SingleLineText("Cor (Hex)") }, placeholder = { SingleLineText("#00D1B2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(f3, { f3 = it.filter(Char::isDigit).take(3) }, label = { SingleLineText("Bico °C") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(f4, { f4 = it.filter(Char::isDigit).take(3) }, label = { SingleLineText("Mesa °C") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("1.75", "2.85").forEach { d ->
                                FilterChip(selected = option2 == d, onClick = { option2 = d }, label = { SingleLineText("$d mm") })
                            }
                        }
                    }
                    RecordKind.ENCRYPTED_NOTE -> {
                        Text(
                            "Criptografia AES-256-GCM com PBKDF2: funciona em qualquer tag NFC comum. Só quem tiver a senha consegue ler.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = f2,
                            onValueChange = { f2 = it },
                            label = { SingleLineText("Rótulo público (opcional)") },
                            placeholder = { SingleLineText("Ex: Senha Cofre, Seed Backup") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = f1,
                            onValueChange = { f1 = it; vaultError = null },
                            label = { SingleLineText("Texto secreto") },
                            placeholder = { SingleLineText("Digite o conteúdo confidencial...") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = vaultPassword,
                            onValueChange = { vaultPassword = it; vaultError = null },
                            label = { SingleLineText("Senha (mín. 4 caracteres)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (vaultError != null) {
                            Text(vaultError!!, style = MaterialTheme.typography.bodySmall, color = PulseCoral)
                        }
                    }
                    RecordKind.CUSTOM_MIME -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Tipo MIME") }, placeholder = { SingleLineText("application/json") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Conteúdo / Payload") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                    RecordKind.EXTERNAL_TYPE -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Domínio") }, placeholder = { SingleLineText("nfcitto.app") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f2, { f2 = it }, label = { SingleLineText("Tipo") }, placeholder = { SingleLineText("badge") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(f3, { f3 = it }, label = { SingleLineText("Payload") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        OutlinedTextField(f1, { f1 = it }, label = { SingleLineText("Valor") }, modifier = Modifier.fillMaxWidth())
                    }
                }

                if (pickerHintMsg != null) {
                    SingleLineText(pickerHintMsg!!, style = MaterialTheme.typography.labelSmall, color = PulseEmerald)
                }
                if (pickerErrorMsg != null) {
                    Text(pickerErrorMsg!!, style = MaterialTheme.typography.bodySmall, color = PulseCoral)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalPrimary = if (kind == RecordKind.ENCRYPTED_NOTE) {
                        if (f1.isBlank() && initialDraft != null && TagVaultCrypto.isEncryptedPayload(initialDraft.primaryValue)) {
                            initialDraft.primaryValue
                        } else if (f1.isBlank() || vaultPassword.length < 4) {
                            vaultError = "Informe o texto secreto e uma senha de pelo menos 4 caracteres."
                            return@Button
                        } else {
                            runCatching { TagVaultCrypto.encrypt(f1, vaultPassword) }.getOrElse { err ->
                                vaultError = err.message ?: "Erro ao criptografar."
                                return@Button
                            }
                        }
                    } else {
                        f1
                    }

                    val extras = when (kind) {
                        RecordKind.TEXT -> mapOf("lang" to option)
                        RecordKind.URL -> mapOf("scheme" to option)
                        RecordKind.LINK_IN_BIO -> mapOf("platform" to option)
                        RecordKind.SEARCH -> mapOf("engine" to option)
                        RecordKind.WIFI -> mapOf("auth" to option, "enc" to if (option == "OPEN") "NONE" else "AES")
                        RecordKind.SOCIAL -> mapOf("network" to option)
                        RecordKind.VIDEO -> mapOf("platform" to option)
                        RecordKind.DESTINATION -> mapOf("navApp" to option)
                        RecordKind.CUSTOM_LOCATION -> mapOf("zoom" to option.ifBlank { "16" })
                        RecordKind.EMERGENCY_ICE -> mapOf("bloodType" to option)
                        RecordKind.CRYPTO_PIX -> mapOf("coin" to option)
                        RecordKind.FILAMENT_3D -> mapOf("material" to option, "diameter" to option2, "weightGrams" to "1000")
                        else -> emptyMap()
                    }
                    val draft = RecordDraft(
                        id = initialDraft?.id ?: java.util.UUID.randomUUID().toString(),
                        kind = kind,
                        primaryValue = finalPrimary,
                        secondaryValue = f2,
                        tertiaryValue = f3,
                        quaternaryValue = f4,
                        extraFields = extras
                    )
                    onSave(draft)
                }
            ) { SingleLineText(if (initialDraft != null) "Salvar" else "Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { SingleLineText("Cancelar") } }
    )

    if (showAppPicker) {
        InstalledAppPickerDialog(
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                f1 = app.packageName
                pickerHintMsg = "App selecionado: ${app.label}"
                showAppPicker = false
            }
        )
    }

    if (showBtPicker) {
        PairedBluetoothPickerDialog(
            devices = pairedBtDevices,
            onDismiss = { showBtPicker = false },
            onSelect = { dev ->
                f1 = dev.macAddress
                f2 = dev.name
                pickerHintMsg = "Bluetooth: ${dev.name}"
                showBtPicker = false
            }
        )
    }
}

@Composable
private fun GpsLocationActionSection(
    isFetching: Boolean,
    lastFix: DeviceLocationFix?,
    errorMessage: String?,
    locationDisabled: Boolean,
    showAddressModeToggle: Boolean,
    isUsingCoordinates: Boolean,
    onFetchGps: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSelectAddressMode: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
            onClick = onFetchGps,
            enabled = !isFetching,
            contentPadding = CompactButtonPadding,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isFetching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                SingleLineText("Obtendo GPS...")
            } else {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("Usar Localização Atual")
            }
        }

        if (lastFix != null) {
            val acc = if (lastFix.accuracyMeters > 0f) " (±${lastFix.accuracyMeters.toInt()}m)" else ""
            val prefix = if (lastFix.isLastKnownFallback) "Último GPS" else "GPS atual"
            Text(
                text = "$prefix$acc: ${lastFix.coordsText}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = PulseEmerald
            )
            if (showAddressModeToggle) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = !isUsingCoordinates,
                        onClick = { onSelectAddressMode(false) },
                        label = { SingleLineText("Endereço") }
                    )
                    FilterChip(
                        selected = isUsingCoordinates,
                        onClick = { onSelectAddressMode(true) },
                        label = { SingleLineText("Coordenadas") }
                    )
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = PulseCoral
            )
        }

        if (locationDisabled) {
            TextButton(
                onClick = onOpenLocationSettings,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                SingleLineText("Ativar GPS do Aparelho")
            }
        }
    }
}

@Composable
private fun ContactPickerActionSection(
    buttonLabel: String,
    selectedLabel: String?,
    errorMessage: String?,
    onPickContact: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
            onClick = onPickContact,
            contentPadding = CompactButtonPadding,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Contacts, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            SingleLineText(buttonLabel)
        }
        if (selectedLabel != null) {
            SingleLineText(
                text = "Selecionado: $selectedLabel",
                style = MaterialTheme.typography.labelSmall,
                color = PulseEmerald
            )
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = PulseCoral
            )
        }
    }
}

private data class QuickRecordItem(
    val kind: RecordKind,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun QuickRecordTile(
    item: QuickRecordItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = item.accent.copy(alpha = 0.14f),
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    item.icon,
                    contentDescription = null,
                    tint = item.accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                SingleLineText(item.title, style = MaterialTheme.typography.labelLarge)
                SingleLineText(
                    item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChipCapacityRow(
    name: String,
    capacity: String,
    hint: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleLineText("$name • $hint", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            SingleLineText(capacity, style = MaterialTheme.typography.labelSmall, color = color)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.08f, 1f))
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

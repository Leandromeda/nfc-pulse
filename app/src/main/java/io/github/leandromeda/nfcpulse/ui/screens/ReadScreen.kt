package io.github.leandromeda.nfcpulse.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.local.TagHistoryEntity
import io.github.leandromeda.nfcpulse.data.qr.QrCodeHelper
import io.github.leandromeda.nfcpulse.data.security.TagVaultCrypto
import io.github.leandromeda.nfcpulse.domain.model.ParsedNdefRecord
import io.github.leandromeda.nfcpulse.domain.model.RecordKind
import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo
import io.github.leandromeda.nfcpulse.ui.components.DittoEmptySearchAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoVaultGuardianAnimation
import io.github.leandromeda.nfcpulse.ui.components.InfoKeyValueRow
import io.github.leandromeda.nfcpulse.ui.components.NfcScanAnimation
import io.github.leandromeda.nfcpulse.ui.components.QrCodeDialog
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadScreen(
    scannedTag: ScannedTagInfo?,
    isNfcEnabled: Boolean = true,
    isViewingHistoryTag: Boolean = false,
    historyItems: List<TagHistoryEntity> = emptyList(),
    onClearScannedTag: () -> Unit = {},
    onOpenHistoryTag: (TagHistoryEntity) -> Unit = {},
    onToggleFavorite: (TagHistoryEntity) -> Unit = {},
    onUpdateHistoryNote: (Long, String) -> Unit = { _, _ -> },
    onDeleteHistory: (Long) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onCompareTag: (ScannedTagInfo) -> Unit = {},
    onToggleScannedTagFavorite: (ScannedTagInfo) -> Unit = {},
    onSaveScannedTagNote: (ScannedTagInfo, String) -> Unit = { _, _ -> },
    onOpenWriter: () -> Unit = {},
    onOpenHardwareDiagnostics: () -> Unit,
    onCloneFromCurrent: (ByteArray, String) -> Unit,
    onEditInWriter: (ScannedTagInfo) -> Unit,
    onRequestDeepDump: () -> Unit,
    onShareJson: () -> Unit
) {
    val context = LocalContext.current
    var readSubTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var qrDialogData by remember { mutableStateOf<Pair<String, String>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var editingNoteItem by remember { mutableStateOf<TagHistoryEntity?>(null) }
    var editingScannedTagNote by remember { mutableStateOf(false) }

    // Automatically jump back to "Leitura" whenever a fresh physical tag is scanned
    LaunchedEffect(scannedTag?.scannedAtMillis, isViewingHistoryTag) {
        if (scannedTag != null && !isViewingHistoryTag) {
            readSubTab = 0
        }
    }

    val filteredHistory = remember(historyItems, searchQuery, onlyFavorites) {
        historyItems.filter { item ->
            (!onlyFavorites || item.isFavorite) &&
                (searchQuery.isBlank() ||
                    item.note.contains(searchQuery, true) ||
                    item.uidHex.contains(searchQuery, true) ||
                    item.chipModel.contains(searchQuery, true) ||
                    item.summary.contains(searchQuery, true))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        val subLabels = listOf(
            "Leitura",
            if (historyItems.isEmpty()) "Histórico" else "Histórico (${historyItems.size})"
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            subLabels.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = readSubTab == idx,
                    onClick = { readSubTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, subLabels.size)
                ) {
                    SingleLineText(label)
                }
            }
        }

        if (readSubTab == 1) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SectionHeader(
                        title = "Histórico (${historyItems.size})",
                        subtitle = "Toque em qualquer tag salva para abrir na aba Leitura",
                        icon = Icons.Rounded.History,
                        action = {
                            if (historyItems.isNotEmpty()) {
                                TextButton(onClick = { showClearHistoryConfirm = true }) {
                                    SingleLineText("Limpar", color = PulseCoral)
                                }
                            }
                        }
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { SingleLineText("Buscar tag") },
                            placeholder = { SingleLineText("Apelido, UID ou chip") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { SingleLineText("Favoritos") },
                            leadingIcon = { Icon(Icons.Rounded.Star, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                if (filteredHistory.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DittoEmptySearchAnimation(isVirginTag = false)
                                Text(
                                    text = if (historyItems.isEmpty()) "Nenhuma tag lida ainda. Aproxime uma tag NFC na aba Leitura!"
                                    else "Nenhum resultado encontrado para o filtro atual.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                    items(filteredHistory, key = { it.id }) { item ->
                        Surface(
                            onClick = {
                                onOpenHistoryTag(item)
                                readSubTab = 0
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SingleLineText(
                                        text = item.note.ifBlank { item.chipModel },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (item.note.isNotBlank()) {
                                        SingleLineText(
                                            text = item.chipModel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        "${item.uidHex} • ${fmt.format(Date(item.scannedAtMillis))}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        item.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                IconButton(
                                    onClick = { editingNoteItem = item },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Apelidar",
                                        tint = if (item.note.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(item) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Favoritar",
                                        tint = if (item.isFavorite) PulseAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteHistory(item.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (scannedTag == null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                NfcScanAnimation(size = 180.dp, isSuccess = false)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Pronto para Ler",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Aproxime qualquer tag NFC, cartão contactless ou chaveiro 13,56 MHz na traseira do aparelho.\nNa prática: como ler um post-it digital só de encostar!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = onOpenHardwareDiagnostics,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    SingleLineText("Analisar Hardware NFC")
                                }
                                Spacer(Modifier.height(14.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("NTAG213/215/216", "MIFARE Classic", "DESFire", "ISO-DEP / EMV", "FeliCa", "ISO 15693", "NDEF").forEach { tech ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        ) {
                                            SingleLineText(
                                                text = tech,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Always-clear Live Reader Ready Banner + "Nova Leitura" button
                    item {
                        LiveReaderReadyBanner(
                            isNfcEnabled = isNfcEnabled,
                            isViewingHistoryTag = isViewingHistoryTag,
                            onNewScan = onClearScannedTag
                        )
                    }

                    // Tag Hero Summary Card
                    item {
                        val matchedHistory = remember(historyItems, scannedTag.uidColonHex) {
                            historyItems.firstOrNull { it.uidHex.equals(scannedTag.uidColonHex, ignoreCase = true) }
                        }
                        val savedNote = matchedHistory?.note.orEmpty()
                        val isFav = matchedHistory?.isFavorite == true

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NfcScanAnimation(size = 76.dp, isSuccess = true)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText(
                                    text = savedNote.ifBlank { scannedTag.chipModel },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (savedNote.isNotBlank()) "${scannedTag.chipModel} • ${scannedTag.manufacturer}" else scannedTag.manufacturer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = scannedTag.uidColonHex,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = { copyToClipboard(context, "UID NFC", scannedTag.uidColonHex) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { onToggleScannedTagFavorite(scannedTag) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = if (isFav) "Remover favorito" else "Favoritar tag",
                                        tint = if (isFav) PulseAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { editingScannedTagNote = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Apelidar tag",
                                        tint = if (savedNote.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Memory usage meter
                        if (scannedTag.maxNdefSizeBytes > 0) {
                            val pct = (scannedTag.usedNdefSizeBytes.toFloat() / scannedTag.maxNdefSizeBytes.toFloat()).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Memória NDEF: ${scannedTag.usedNdefSizeBytes} / ${scannedTag.maxNdefSizeBytes} bytes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SingleLineText(
                                    text = if (scannedTag.isWritable) "Regravável" else "Somente Leitura",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (scannedTag.isWritable) PulseEmerald else PulseAmber
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        // Quick Action Chips Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!scannedTag.rawNdefBase64.isNullOrBlank()) {
                                FilledTonalButton(
                                    onClick = {
                                        val bytes = Base64.decode(scannedTag.rawNdefBase64, Base64.NO_WRAP)
                                        onCloneFromCurrent(bytes, scannedTag.uidColonHex)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.FileCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("Clonar")
                                }
                            }
                            if (scannedTag.records.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { onEditInWriter(scannedTag) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("Editar")
                                }
                            }
                            OutlinedButton(
                                onClick = { onCompareTag(scannedTag) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Comparar")
                            }
                            OutlinedButton(
                                onClick = {
                                    qrDialogData = "QR Code da Tag" to QrCodeHelper.buildPayloadFromScannedTag(scannedTag)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("QR Code")
                            }
                            OutlinedButton(
                                onClick = onRequestDeepDump,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Ler Hex")
                            }
                            OutlinedButton(
                                onClick = onShareJson,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Exportar")
                            }
                        }
                    }
                }
            }

            // Segmented Tabs: NDEF | Técnico | Memória Hex
            item {
                val labels = listOf(
                    "NDEF (${scannedTag.records.size})",
                    "Técnico",
                    "Hex (${scannedTag.rawMemory.size})"
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    labels.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, labels.size)
                        ) {
                            SingleLineText(label)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (scannedTag.records.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    DittoEmptySearchAnimation(isVirginTag = true)
                                    Spacer(Modifier.height(6.dp))
                                    SingleLineText("Sem registros NDEF", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (scannedTag.isWritable || scannedTag.isNdefFormatable)
                                            "Esta tag está vazia e pronta para receber registros na aba Gravar."
                                        else
                                            "Use a aba Hex ou o Console APDU em Funções para inspecionar dados proprietários.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (scannedTag.isWritable || scannedTag.isNdefFormatable) {
                                        Spacer(Modifier.height(12.dp))
                                        Button(onClick = onOpenWriter) {
                                            Icon(Icons.Rounded.Create, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            SingleLineText("Gravar nesta tag")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(scannedTag.records, key = { it.index }) { rec ->
                            NdefRecordCard(
                                record = rec,
                                onShowQr = { title, payload -> qrDialogData = title to payload }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                SingleLineText("Especificações RF", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                InfoKeyValueRow("Fabricante", scannedTag.manufacturer)
                                InfoKeyValueRow("Modelo / Família", scannedTag.chipModel)
                                InfoKeyValueRow(
                                    label = "UID (Hex)",
                                    value = scannedTag.uidColonHex,
                                    monospace = true,
                                    trailing = {
                                        IconButton(
                                            onClick = { copyToClipboard(context, "UID Hex", scannedTag.uidColonHex) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID Hex", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                )
                                InfoKeyValueRow(
                                    label = "UID (Invertido)",
                                    value = scannedTag.uidReversedHex,
                                    monospace = true,
                                    trailing = {
                                        IconButton(
                                            onClick = { copyToClipboard(context, "UID Invertido", scannedTag.uidReversedHex) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID Invertido", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                )
                                InfoKeyValueRow(
                                    label = "UID (Decimal)",
                                    value = scannedTag.uidDecimal,
                                    monospace = true,
                                    trailing = {
                                        IconButton(
                                            onClick = { copyToClipboard(context, "UID Decimal", scannedTag.uidDecimal) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID Decimal", modifier = Modifier.size(15.dp))
                                        }
                                    }
                                )
                                InfoKeyValueRow("ATQA / SAK", "${scannedTag.atqa.ifBlank { "—" }} / ${scannedTag.sak.ifBlank { "—" }}", monospace = true)
                                if (scannedTag.historicalBytes.isNotBlank()) {
                                    InfoKeyValueRow("Historical / App", scannedTag.historicalBytes, monospace = true)
                                }
                                if (scannedTag.dsfId.isNotBlank()) {
                                    InfoKeyValueRow("DSF ID (ISO 15693)", scannedTag.dsfId, monospace = true)
                                }
                                InfoKeyValueRow("Tecnologias", scannedTag.technologies.joinToString(", "))
                                InfoKeyValueRow("Tipo NDEF", scannedTag.ndefType.ifBlank { "Não formatada" })
                                InfoKeyValueRow("Pode bloquear?", if (scannedTag.canMakeReadOnly) "Sim" else "Não")
                                InfoKeyValueRow("Latência de leitura", "${scannedTag.scanLatencyMs} ms")
                            }
                        }
                    }
                }

                2 -> {
                    if (scannedTag.rawMemory.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    io.github.leandromeda.nfcpulse.ui.components.DittoHexMatrixAnimation()
                                    Spacer(Modifier.height(6.dp))
                                    SingleLineText("Memória Hex não lida", style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Toque abaixo e encoste a tag para ler todas as páginas NTAG/Ultralight, blocos ISO 15693 ou setores MIFARE Classic.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(onClick = onRequestDeepDump) {
                                        Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        SingleLineText("Ler Memória Bruta (Hex)")
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SingleLineText(
                                    text = "${scannedTag.rawMemory.size} páginas/blocos lidos",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        val dumpText = buildString {
                                            appendLine("NFCitto Dump Hex — ${scannedTag.chipModel} (${scannedTag.uidColonHex})")
                                            scannedTag.rawMemory.forEach { b ->
                                                appendLine("${b.label}: ${b.hexData} | ${b.asciiData}")
                                            }
                                        }.trim()
                                        copyToClipboard(context, "Dump Hex", dumpText)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("Copiar Dump Hex")
                                }
                            }
                        }
                        items(scannedTag.rawMemory) { block ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (block.isLockedOrError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(block.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(block.asciiData, style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = block.hexData,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { SingleLineText("Limpar Histórico?") },
            text = {
                Text(
                    "Todas as tags salvas no histórico de leituras serão removidas permanentemente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearHistory()
                        showClearHistoryConfirm = false
                    }
                ) { SingleLineText("Limpar") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { SingleLineText("Cancelar") }
            }
        )
    }

    editingNoteItem?.let { target ->
        var noteDraft by remember(target.id) { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { editingNoteItem = null },
            title = { SingleLineText("Apelido / Nota da Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${target.chipModel} • ${target.uidHex}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(40) },
                        label = { SingleLineText("Apelido (ex: Portão, Escritório)") },
                        placeholder = { SingleLineText("Deixe vazio para usar o modelo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateHistoryNote(target.id, noteDraft)
                        editingNoteItem = null
                    }
                ) { SingleLineText("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteItem = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    if (editingScannedTagNote && scannedTag != null) {
        val currentNote = historyItems
            .firstOrNull { it.uidHex.equals(scannedTag.uidColonHex, ignoreCase = true) }
            ?.note.orEmpty()
        var noteDraft by remember(scannedTag.uidColonHex, currentNote) { mutableStateOf(currentNote) }
        AlertDialog(
            onDismissRequest = { editingScannedTagNote = false },
            title = { SingleLineText("Apelido da Tag") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${scannedTag.chipModel} • ${scannedTag.uidColonHex}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(40) },
                        label = { SingleLineText("Apelido (ex: Portão, Crachá)") },
                        placeholder = { SingleLineText("Deixe vazio para usar o modelo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveScannedTagNote(scannedTag, noteDraft)
                        editingScannedTagNote = false
                    }
                ) { SingleLineText("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { editingScannedTagNote = false }) { SingleLineText("Cancelar") }
            }
        )
    }

    qrDialogData?.let { (title, payload) ->
        QrCodeDialog(
            title = title,
            payload = payload,
            onDismiss = { qrDialogData = null }
        )
    }
}

@Composable
private fun LiveReaderReadyBanner(
    isNfcEnabled: Boolean,
    isViewingHistoryTag: Boolean,
    onNewScan: () -> Unit
) {
    val accent = if (isNfcEnabled) PulseEmerald else PulseAmber
    val pulseTransition = rememberInfiniteTransition(label = "nfc_ready_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nfc_pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nfc_pulse_alpha"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isNfcEnabled) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = pulseAlpha))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Nfc,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                SingleLineText(
                    text = when {
                        !isNfcEnabled -> "NFC desativado"
                        isViewingHistoryTag -> "Do histórico • NFC ativo"
                        else -> "Leitor NFC ativo"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent
                )
                SingleLineText(
                    text = if (isNfcEnabled) "Aproxime outra tag para ler" else "Ative o NFC para nova leitura",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilledTonalButton(
                onClick = onNewScan,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                SingleLineText("Nova Leitura", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun NdefRecordCard(
    record: ParsedNdefRecord,
    onShowQr: (String, String) -> Unit
) {
    val context = LocalContext.current
    val isVault = record.kind == RecordKind.ENCRYPTED_NOTE || TagVaultCrypto.isEncryptedPayload(record.content)
    var decryptedText by remember(record.index, record.content) { mutableStateOf<String?>(null) }
    var showDecryptDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        if (isVault) (if (decryptedText != null) Icons.Rounded.LockOpen else Icons.Rounded.Lock) else Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = if (isVault && decryptedText == null) PulseAmber else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    SingleLineText(
                        text = "#${record.index + 1} • ${record.title}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    SingleLineText(
                        text = "${record.payloadSize} B",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            if (isVault && decryptedText == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseAmber.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DittoVaultGuardianAnimation(isUnlocked = false, size = 48.dp)
                        Text(
                            text = "Cofre AES-256-GCM bloqueado. Toque em Descriptografar e informe a senha para revelar o conteúdo secreto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (isVault && decryptedText != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PulseEmerald.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DittoVaultGuardianAnimation(isUnlocked = true, size = 48.dp)
                        Text(
                            text = decryptedText!!.ifBlank { "(conteúdo vazio)" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = PulseEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text(
                    text = record.content.ifBlank { "(conteúdo vazio)" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (record.details.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(6.dp))
                record.details.forEach { (k, v) ->
                    if (v.isNotBlank()) InfoKeyValueRow(k, v)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isVault) {
                    AssistChip(
                        onClick = {
                            if (decryptedText != null) decryptedText = null else showDecryptDialog = true
                        },
                        label = { SingleLineText(if (decryptedText != null) "Bloquear" else "Descriptografar") },
                        leadingIcon = {
                            Icon(
                                if (decryptedText != null) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                // Contextual 1-tap actions by record type
                when (record.kind) {
                    RecordKind.WIFI -> {
                        val ssid = record.details["SSID"].orEmpty()
                        val pass = record.details["Senha"].orEmpty()
                        if (pass.isNotBlank()) {
                            AssistChip(
                                onClick = { copyToClipboard(context, "Senha Wi-Fi", pass) },
                                label = { SingleLineText("Copiar Senha") },
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                        AssistChip(
                            onClick = {
                                if (pass.isNotBlank()) {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Senha Wi-Fi", pass))
                                    Toast.makeText(
                                        context,
                                        if (ssid.isNotBlank()) "Senha copiada! Conecte em \"$ssid\"." else "Senha Wi-Fi copiada!",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                val wifiIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    Intent(Settings.Panel.ACTION_WIFI)
                                } else {
                                    Intent(Settings.ACTION_WIFI_SETTINGS)
                                }
                                runCatching { context.startActivity(wifiIntent) }.onFailure {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                }
                            },
                            label = { SingleLineText("Conectar Wi-Fi") },
                            leadingIcon = { Icon(Icons.Rounded.Wifi, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    RecordKind.CONTACT -> {
                        AssistChip(
                            onClick = {
                                val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                    type = ContactsContract.RawContacts.CONTENT_TYPE
                                    record.details["Nome"]?.takeIf { it.isNotBlank() }?.let {
                                        putExtra(ContactsContract.Intents.Insert.NAME, it)
                                    }
                                    record.details["Telefone"]?.takeIf { it.isNotBlank() }?.let {
                                        putExtra(ContactsContract.Intents.Insert.PHONE, it)
                                    }
                                    record.details["E-mail"]?.takeIf { it.isNotBlank() }?.let {
                                        putExtra(ContactsContract.Intents.Insert.EMAIL, it)
                                    }
                                    record.details["Empresa"]?.takeIf { it.isNotBlank() }?.let {
                                        putExtra(ContactsContract.Intents.Insert.COMPANY, it)
                                    }
                                }
                                runCatching { context.startActivity(intent) }.onFailure {
                                    Toast.makeText(context, "Não foi possível abrir o app de Contatos.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { SingleLineText("Salvar na Agenda") },
                            leadingIcon = { Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    RecordKind.APP_AAR -> {
                        val pkg = record.content.trim()
                        if (pkg.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                                    if (launch != null) {
                                        runCatching { context.startActivity(launch) }.onFailure {
                                            Toast.makeText(context, "Erro ao abrir $pkg.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "App \"$pkg\" não instalado neste aparelho.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { SingleLineText("Abrir App") },
                                leadingIcon = { Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }

                    else -> Unit
                }

                val isPixCopyPaste = record.kind == RecordKind.CRYPTO_PIX &&
                    !record.content.startsWith("http://", true) &&
                    !record.content.startsWith("https://", true) &&
                    !record.content.startsWith("bitcoin:", true) &&
                    !record.content.startsWith("ethereum:", true)

                AssistChip(
                    onClick = {
                        copyToClipboard(
                            context,
                            if (isPixCopyPaste) "Código PIX" else record.title,
                            decryptedText ?: record.content
                        )
                    },
                    label = { SingleLineText(if (isPixCopyPaste) "Copiar PIX" else "Copiar") },
                    leadingIcon = {
                        Icon(
                            if (isPixCopyPaste) Icons.Rounded.Payments else Icons.Rounded.ContentCopy,
                            null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                if (!isVault) {
                    AssistChip(
                        onClick = { onShowQr(record.title, QrCodeHelper.buildPayloadFromRecord(record)) },
                        label = { SingleLineText("QR Code") },
                        leadingIcon = { Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(16.dp)) }
                    )
                }
                val openableUri = when (record.kind) {
                    RecordKind.URL,
                    RecordKind.CUSTOM_URI,
                    RecordKind.LINK_IN_BIO,
                    RecordKind.SEARCH,
                    RecordKind.SOCIAL,
                    RecordKind.VIDEO,
                    RecordKind.FILE_LINK,
                    RecordKind.EMAIL,
                    RecordKind.PHONE,
                    RecordKind.SMS,
                    RecordKind.LOCATION,
                    RecordKind.CUSTOM_LOCATION,
                    RecordKind.ADDRESS,
                    RecordKind.DESTINATION,
                    RecordKind.NEARBY_SEARCH,
                    RecordKind.STREET_VIEW -> record.content
                    RecordKind.CRYPTO_PIX -> record.content.takeIf {
                        it.startsWith("http://", true) ||
                            it.startsWith("https://", true) ||
                            it.startsWith("bitcoin:", true) ||
                            it.startsWith("ethereum:", true)
                    }
                    RecordKind.SMART_POSTER -> record.details["URI"]
                    else -> null
                }
                if (!openableUri.isNullOrBlank()) {
                    val openLabel = when (record.kind) {
                        RecordKind.DESTINATION -> "Iniciar Rota"
                        RecordKind.ADDRESS,
                        RecordKind.LOCATION,
                        RecordKind.CUSTOM_LOCATION,
                        RecordKind.NEARBY_SEARCH,
                        RecordKind.STREET_VIEW -> "Abrir no Mapa"
                        else -> "Abrir"
                    }
                    AssistChip(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openableUri)))
                            }.onFailure {
                                Toast.makeText(context, "Nenhum app encontrado para abrir este link.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        label = { SingleLineText(openLabel) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }

    if (showDecryptDialog) {
        var password by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showDecryptDialog = false },
            title = { SingleLineText("Descriptografar Nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Digite a senha usada ao gravar esta nota AES-256 na tag.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; error = null },
                        label = { SingleLineText("Senha") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = PulseCoral)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = password.isNotEmpty(),
                    onClick = {
                        TagVaultCrypto.decrypt(record.content, password).fold(
                            onSuccess = { plain ->
                                decryptedText = plain
                                showDecryptDialog = false
                            },
                            onFailure = { err ->
                                error = err.message ?: "Senha incorreta."
                            }
                        )
                    }
                ) { SingleLineText("Desbloquear") }
            },
            dismissButton = { TextButton(onClick = { showDecryptDialog = false }) { SingleLineText("Cancelar") } }
        )
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copiado!", Toast.LENGTH_SHORT).show()
}

package io.github.leandromeda.nfcpulse.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.chameleon.AuthTraceReport
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper
import io.github.leandromeda.nfcpulse.data.chameleon.Gen4CardProfile
import io.github.leandromeda.nfcpulse.data.chameleon.Gen4ConfigSummary
import io.github.leandromeda.nfcpulse.data.chameleon.Gen4ShadowMode
import io.github.leandromeda.nfcpulse.data.chameleon.KeyDictionaryInfo
import io.github.leandromeda.nfcpulse.data.chameleon.LfSignalAnalysis
import io.github.leandromeda.nfcpulse.data.chameleon.MifareValueBlockInfo
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal

/**
 * 1. LIVE VALUE BLOCKS (MIFARE Classic)
 */
@Composable
fun LiveValueBlocksCard(
    valueBlockInfo: MifareValueBlockInfo?,
    onReadBlock: (block: Int, useKeyB: Boolean, keyHex: String) -> Unit,
    onWriteValue: (block: Int, useKeyB: Boolean, keyHex: String, newValue: Int, backupAddr: Int) -> Unit
) {
    var blockText by remember { mutableStateOf("1") }
    var keyHex by remember { mutableStateOf("FFFFFFFFFFFF") }
    var useKeyB by remember { mutableStateOf(false) }
    var valueText by remember(valueBlockInfo?.value) {
        mutableStateOf((valueBlockInfo?.value ?: 100).toString())
    }
    var deltaText by remember { mutableStateOf("10") }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Exposure, null, tint = PulseTeal, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("Live Value Blocks (MIFARE)", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Leia, altere, some ou subtraia blocos de valor (saldo/contador) diretamente em um cartão MIFARE Classic.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = blockText,
                    onValueChange = { blockText = it.filter(Char::isDigit).take(3) },
                    label = { SingleLineText("Bloco") },
                    placeholder = { SingleLineText("Ex: 1") },
                    singleLine = true,
                    modifier = Modifier.weight(0.32f)
                )
                OutlinedTextField(
                    value = keyHex,
                    onValueChange = { keyHex = it.uppercase().take(12) },
                    label = { SingleLineText("Chave (12 Hex)") },
                    placeholder = { SingleLineText("FFFFFFFFFFFF") },
                    singleLine = true,
                    modifier = Modifier.weight(0.68f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = !useKeyB, onClick = { useKeyB = false }, label = { SingleLineText("Key A") })
                FilterChip(selected = useKeyB, onClick = { useKeyB = true }, label = { SingleLineText("Key B") })
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onReadBlock(blockText.toIntOrNull() ?: 1, useKeyB, keyHex) },
                    contentPadding = CompactButtonPadding
                ) {
                    Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    SingleLineText("Ler Bloco")
                }
            }

            if (valueBlockInfo != null) {
                val accent = if (valueBlockInfo.isValidValueBlock) PulseEmerald else PulseAmber
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SingleLineText(
                            if (valueBlockInfo.isValidValueBlock) "Bloco #${valueBlockInfo.blockNumber} • Valor: ${valueBlockInfo.value}"
                            else "Bloco #${valueBlockInfo.blockNumber} • Não é Value Block",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent
                        )
                        Text(
                            valueBlockInfo.rawHex,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter { c -> c.isDigit() || c == '-' }.take(11) },
                    label = { SingleLineText("Novo Valor") },
                    placeholder = { SingleLineText("100") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
                OutlinedTextField(
                    value = deltaText,
                    onValueChange = { deltaText = it.filter(Char::isDigit).take(6) },
                    label = { SingleLineText("Delta +/-") },
                    placeholder = { SingleLineText("10") },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val blk = blockText.toIntOrNull() ?: 1
                val cur = valueText.toIntOrNull() ?: 0
                val delta = deltaText.toIntOrNull() ?: 10
                OutlinedButton(
                    onClick = {
                        val next = cur - delta
                        valueText = next.toString()
                        onWriteValue(blk, useKeyB, keyHex, next, blk)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.85f)
                ) {
                    Icon(Icons.Rounded.Remove, null, modifier = Modifier.size(15.dp))
                    SingleLineText("$delta")
                }
                OutlinedButton(
                    onClick = {
                        val next = cur + delta
                        valueText = next.toString()
                        onWriteValue(blk, useKeyB, keyHex, next, blk)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.85f)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(15.dp))
                    SingleLineText("$delta")
                }
                Button(
                    onClick = { onWriteValue(blk, useKeyB, keyHex, cur, blk) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    SingleLineText("Gravar Valor")
                }
            }
        }
    }
}

/**
 * 2. DICTIONARY DOWNLOAD & KEY LIST MANAGER
 */
@Composable
fun KeyDictionariesCard(
    dictionaries: List<KeyDictionaryInfo>,
    selectedDictionaryId: String,
    onSelectDictionary: (String) -> Unit,
    onDownloadDictionary: (title: String, url: String) -> Unit,
    onImportDictionary: (name: String, rawText: String) -> Unit,
    onDeleteDictionary: (String) -> Unit
) {
    val context = LocalContext.current
    var showPasteDialog by remember { mutableStateOf(false) }

    val openDicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Importado"
                onImportDictionary(name, text)
            }.onFailure {
                Toast.makeText(context, "Não foi possível ler o arquivo .dic.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Key, null, tint = PulseAmber, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("Dicionários de Chaves (.dic)", style = MaterialTheme.typography.titleMedium)
            }
            io.github.leandromeda.nfcpulse.ui.components.DittoKeyDictionaryAnimation(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                "Baixe listas oficiais ou importe arquivos .dic para usar na verificação de chaves MIFARE Classic.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            dictionaries.forEach { dict ->
                val selected = dict.id == selectedDictionaryId
                Surface(
                    onClick = { onSelectDictionary(dict.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText(dict.name, style = MaterialTheme.typography.labelLarge)
                            SingleLineText(
                                "${dict.keys.size} chaves • ${if (selected) "Ativo" else "Toque para usar"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) PulseEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!dict.isBuiltIn) {
                            IconButton(onClick = { onDeleteDictionary(dict.id) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remover", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val (title, url) = ChameleonToolsHelper.OFFICIAL_DICTIONARY_SOURCES.first()
                        onDownloadDictionary(title, url)
                    },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudDownload, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    SingleLineText("Baixar Padrão")
                }
                OutlinedButton(
                    onClick = { openDicLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*")) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    SingleLineText("Importar .dic")
                }
            }

            OutlinedButton(
                onClick = { showPasteDialog = true },
                contentPadding = CompactButtonPadding,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                SingleLineText("Colar Chaves Manualmente")
            }
        }
    }

    if (showPasteDialog) {
        var name by remember { mutableStateOf("Minhas Chaves") }
        var body by remember { mutableStateOf("FFFFFFFFFFFF\nA0A1A2A3A4A5\nD3F7D3F7D3F7") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { SingleLineText("Novo Dicionário") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { SingleLineText("Nome do dicionário") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it.uppercase() },
                        label = { SingleLineText("Chaves (1 por linha, 12 Hex)") },
                        minLines = 4,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onImportDictionary(name, body)
                    showPasteDialog = false
                }) { SingleLineText("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { SingleLineText("Cancelar") }
            }
        )
    }
}

/**
 * 3. LF SIGNAL ANALYSIS (125 kHz Oscilloscope Waveform Viewer)
 */
@Composable
fun LfSignalAnalysisCard(
    analysis: LfSignalAnalysis?,
    onCaptureLfSignal: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, null, tint = PulseSky, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("Análise de Sinal LF (125 kHz)", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Captura amostras do campo LF 125 kHz e plota a forma de onda no osciloscópio para identificar modulação ASK/FSK.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onCaptureLfSignal,
                contentPadding = CompactButtonPadding,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                SingleLineText("Capturar Forma de Onda LF")
            }

            if (analysis != null && analysis.samples.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF06131C),
                    border = BorderStroke(1.dp, PulseTeal.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Oscilloscope Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            // Subtle oscilloscope grid
                            val gridCol = PulseTeal.copy(alpha = 0.14f)
                            for (r in 1..3) {
                                val y = h * r / 4f
                                drawLine(gridCol, Offset(0f, y), Offset(w, y), 1f)
                            }
                            for (c in 1..7) {
                                val x = w * c / 8f
                                drawLine(gridCol, Offset(x, 0f), Offset(x, h), 1f)
                            }
                            // Midline
                            drawLine(PulseSky.copy(alpha = 0.25f), Offset(0f, h / 2f), Offset(w, h / 2f), 1.2f)

                            // Waveform trace
                            val pts = analysis.samples
                            if (pts.size >= 2) {
                                val path = Path()
                                val stepX = w / (pts.size - 1).toFloat()
                                pts.forEachIndexed { idx, s ->
                                    val px = idx * stepX
                                    val norm = 1f - (s.coerceIn(0, 255) / 255f)
                                    val py = (h * 0.08f) + norm * (h * 0.84f)
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(
                                    path = path,
                                    color = PulseEmerald,
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }

                        SingleLineText(
                            analysis.estimatedModulation,
                            style = MaterialTheme.typography.labelLarge,
                            color = PulseEmerald
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SingleLineText("Amostras: ${analysis.samples.size}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            SingleLineText("Vpp: ${analysis.peakToPeak}", style = MaterialTheme.typography.labelSmall, color = PulseSky)
                            SingleLineText("Transições: ${analysis.transitions}", style = MaterialTheme.typography.labelSmall, color = PulseAmber)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. ACTIVE AUTHENTICATION TRACE (MIFARE Classic Protocol Inspector)
 */
@Composable
fun ActiveAuthTraceCard(
    report: AuthTraceReport?,
    onRunTrace: (block: Int, useKeyB: Boolean, keyHex: String) -> Unit
) {
    val context = LocalContext.current
    var blockText by remember { mutableStateOf("0") }
    var keyHex by remember { mutableStateOf("FFFFFFFFFFFF") }
    var useKeyB by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = PulseEmerald, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("Active Authentication Trace", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Autentique com uma chave MIFARE Classic conhecida e inspecione etapa por etapa (Seleção 14A → Auth → Leitura).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = blockText,
                    onValueChange = { blockText = it.filter(Char::isDigit).take(3) },
                    label = { SingleLineText("Bloco") },
                    placeholder = { SingleLineText("0") },
                    singleLine = true,
                    modifier = Modifier.weight(0.32f)
                )
                OutlinedTextField(
                    value = keyHex,
                    onValueChange = { keyHex = it.uppercase().take(12) },
                    label = { SingleLineText("Chave Conhecida") },
                    placeholder = { SingleLineText("FFFFFFFFFFFF") },
                    singleLine = true,
                    modifier = Modifier.weight(0.68f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = !useKeyB, onClick = { useKeyB = false }, label = { SingleLineText("Key A") })
                FilterChip(selected = useKeyB, onClick = { useKeyB = true }, label = { SingleLineText("Key B") })
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onRunTrace(blockText.toIntOrNull() ?: 0, useKeyB, keyHex) },
                    contentPadding = CompactButtonPadding
                ) {
                    SingleLineText("Inspecionar")
                }
            }

            if (report != null) {
                val badgeCol = if (report.authenticated) PulseEmerald else PulseCoral
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, badgeCol.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (report.authenticated) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    null,
                                    tint = badgeCol,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                SingleLineText(
                                    "UID ${report.uidHex} • Bloco #${report.block}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeCol
                                )
                            }
                            IconButton(
                                onClick = {
                                    val txt = buildString {
                                        appendLine("NFCitto Auth Trace — UID ${report.uidHex} (ATQA ${report.atqaHex}, SAK ${report.sakHex})")
                                        report.steps.forEach { s ->
                                            appendLine("${s.stepNumber}. ${s.title} (${s.latencyMs}ms) [${if (s.success) "OK" else "ERR"}]")
                                            appendLine("   TX: ${s.txHex}")
                                            appendLine("   RX: ${s.rxHex}")
                                            appendLine("   ${s.detail}")
                                        }
                                    }
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Auth Trace", txt))
                                    Toast.makeText(context, "Trace copiado!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar Trace", modifier = Modifier.size(16.dp))
                            }
                        }

                        HorizontalDivider()
                        report.steps.forEach { s ->
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SingleLineText(
                                        "${s.stepNumber}. ${s.title}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (s.success) PulseEmerald else PulseCoral,
                                        modifier = Modifier.weight(1f)
                                    )
                                    SingleLineText("${s.latencyMs}ms", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("TX: ${s.txHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                Text("RX: ${s.rxHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.primary)
                                Text(s.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. MIFARE CLASSIC GEN4 (GTU / Ultimate Magic Card Configurator)
 */
@Composable
fun MifareGen4ConfigCard(
    configSummary: Gen4ConfigSummary?,
    onReadConfig: (passwordHex: String) -> Unit,
    onApplyConfig: (passwordHex: String, profile: Gen4CardProfile, shadowMode: Gen4ShadowMode) -> Unit
) {
    var pwdHex by remember { mutableStateOf("00000000") }
    var selectedProfile by remember { mutableStateOf(Gen4CardProfile.MF1_1K_4B) }
    var selectedShadow by remember { mutableStateOf(Gen4ShadowMode.PRE_WRITE) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, null, tint = PulseCoral, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                SingleLineText("MIFARE Classic Gen4 (Magic)", style = MaterialTheme.typography.titleMedium)
            }
            io.github.leandromeda.nfcpulse.ui.components.DittoMagicGen4Animation(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                "Configure cartões mágicos Gen4 GTU / Ultimate Magic Card (perfil, tamanho de UID e modo Shadow via comando 0xCF).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = pwdHex,
                onValueChange = { pwdHex = it.uppercase().take(8) },
                label = { SingleLineText("Senha Gen4 (8 Hex)") },
                placeholder = { SingleLineText("Padrão: 00000000") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SingleLineText("Perfil do Cartão", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Gen4CardProfile.entries.forEach { p ->
                    FilterChip(
                        selected = selectedProfile == p,
                        onClick = { selectedProfile = p },
                        label = { SingleLineText(p.labelPt) }
                    )
                }
            }

            SingleLineText("Modo Shadow", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Gen4ShadowMode.entries.forEach { m ->
                    FilterChip(
                        selected = selectedShadow == m,
                        onClick = { selectedShadow = m },
                        label = { SingleLineText(m.labelPt) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onReadConfig(pwdHex) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    SingleLineText("Ler Config")
                }
                Button(
                    onClick = { onApplyConfig(pwdHex, selectedProfile, selectedShadow) },
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f)
                ) {
                    SingleLineText("Aplicar Gen4")
                }
            }

            if (configSummary != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SingleLineText(
                            "${configSummary.profileLabel} • ${configSummary.shadowModeLabel} • UID ${configSummary.uidLengthBytes}B",
                            style = MaterialTheme.typography.labelMedium,
                            color = PulseEmerald
                        )
                        Text(
                            "CFG (${configSummary.rawLengthBytes}B): ${configSummary.rawHex}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

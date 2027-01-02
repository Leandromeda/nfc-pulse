package io.github.leandromeda.nfcpulse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.local.TagComparisonEntity
import io.github.leandromeda.nfcpulse.data.nfc.TagDiffReport
import io.github.leandromeda.nfcpulse.data.nfc.TagFieldDiff
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.NfcOperationMode
import io.github.leandromeda.nfcpulse.domain.model.NxpOriginalityReport
import io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock
import io.github.leandromeda.nfcpulse.domain.model.ScannedTagInfo
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.DittoNxpDetectiveAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoTagDiffAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcApduStreamAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcBenchmarkAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcCloneAnimation
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    rawMemoryBlocks: List<RawMemoryBlock>,
    apduHistory: List<ApduExchange>,
    nxpOriginalityReport: NxpOriginalityReport? = null,
    compareTagA: ScannedTagInfo? = null,
    compareTagB: ScannedTagInfo? = null,
    compareDiffReport: TagDiffReport? = null,
    comparisonHistory: List<TagComparisonEntity> = emptyList(),
    onLoadComparisonFromHistory: (TagComparisonEntity) -> Unit = {},
    onDeleteComparisonHistoryItem: (Long) -> Unit = {},
    onClearComparisonHistory: () -> Unit = {},
    onClearComparison: () -> Unit = {},
    onStartOperation: (NfcOperationMode) -> Unit
) {
    var showLockWarning by remember { mutableStateOf(false) }
    var lockConfirmedCheck by remember { mutableStateOf(false) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var showRemovePasswordDialog by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var showApduDialog by remember { mutableStateOf(false) }
    var showHistoryPickerForDiff by remember { mutableStateOf(false) }
    var showFullEccSig by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Clonagem & Manutenção",
                subtitle = "Copie, apague, formate ou higienize chips NFC com visual passo a passo",
                icon = Icons.Rounded.Tune
            )
        }

        // Featured Clone Card with explanatory visual animation
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NfcCloneAnimation(isWritingTargetPhase = false, size = 140.dp)
                    Spacer(Modifier.height(8.dp))
                    SingleLineText("Clonar Tag NFC", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Na prática: como tirar uma xerox de uma tag para criar 1 cópia ou várias idênticas em sequência.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartOperation(NfcOperationMode.CloneCapture(multiTarget = false)) },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FileCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Clonar 1:1")
                        }
                        OutlinedButton(
                            onClick = { onStartOperation(NfcOperationMode.CloneCapture(multiTarget = true)) },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Clonar 1:N")
                        }
                    }
                }
            }
        }

        item {
            ToolActionCard(
                icon = Icons.Rounded.DeleteSweep,
                title = "Apagar Tag (NDEF)",
                description = "Como passar a borracha num quadro branco: apaga os registros atuais para reutilizar a tag.",
                accent = MaterialTheme.colorScheme.primary,
                onClick = { onStartOperation(NfcOperationMode.Erase) }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.CleaningServices,
                title = "Formatar Tag NDEF",
                description = "Como preparar um caderno em branco novo: inicializa chips virgens para aceitar links, Wi-Fi e contatos.",
                accent = MaterialTheme.colorScheme.secondary,
                onClick = { onStartOperation(NfcOperationMode.FormatNdef) }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.Memory,
                title = "Limpar Memória Bruta",
                description = "NTAG/Ultralight — como esvaziar todas as gavetas da tag: zera página por página (0x04+) sem deixar sobras.",
                accent = PulseAmber,
                onClick = { onStartOperation(NfcOperationMode.WipeRawMemory) }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Segurança & Proteção",
                subtitle = "Senha reversível (cadeado de segredo) ou bloqueio físico definitivo",
                icon = Icons.Rounded.Lock
            )
        }

        item {
            ToolActionCard(
                icon = Icons.Rounded.Key,
                title = "Definir Senha (NTAG21x)",
                description = "NTAG213 / 215 / 216 — como um cadeado de segredo num diário: só quem sabe a senha altera a tag.",
                accent = PulseAmber,
                onClick = { showSetPasswordDialog = true }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.LockOpen,
                title = "Remover Senha (NTAG21x)",
                description = "NTAG213 / 215 / 216 — destranca o cadeado usando a senha atual e libera a tag novamente.",
                accent = PulseEmerald,
                onClick = { showRemovePasswordDialog = true }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.Lock,
                title = "Bloqueio Permanente",
                description = "Somente Leitura (IRREVERSÍVEL) — como escrever de caneta permanente e plastificar: protege para sempre, mas nunca mais pode apagar.",
                accent = PulseCoral,
                onClick = {
                    lockConfirmedCheck = false
                    showLockWarning = true
                }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(
                title = "Diagnóstico & RF",
                subtitle = "Veja o interior técnico do chip, converse via APDU e meça o sinal",
                icon = Icons.Rounded.Terminal
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NfcApduStreamAnimation()
                    Spacer(Modifier.height(8.dp))
                    SingleLineText("Leitor Hex & Console APDU", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Na prática: Ler Hex é como abrir o capô para ver cada byte guardado; Console APDU é conversar no idioma direto de cartões inteligentes (EMV / DESFire).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showHexDialog = true },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Memory, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Ler Hex (${rawMemoryBlocks.size})")
                        }
                        OutlinedButton(
                            onClick = { showApduDialog = true },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Console APDU")
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    NfcBenchmarkAnimation()
                    Spacer(Modifier.height(6.dp))
                    SingleLineText("Benchmark de Sinal RF", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Na prática: como um teste de velocidade do Wi-Fi para ver quão forte e rápido o chip responde sobre a antena.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onStartOperation(NfcOperationMode.SignalBenchmark) },
                        contentPadding = CompactButtonPadding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Speed, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Iniciar Benchmark RF")
                    }
                }
            }
        }

        // NXP Originality Signature (ECC 32B) & Hardware Scan Counter
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DittoNxpDetectiveAnimation(isVerifiedOriginal = nxpOriginalityReport?.isLikelyOriginalNxp)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PulseEmerald.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = PulseEmerald, modifier = Modifier.padding(8.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText("Originalidade NXP & Contador", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Verifica assinatura ECC de fábrica (READ_SIG), GET_VERSION e contador de leituras (NTAG21x / Ultralight EV1).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { onStartOperation(NfcOperationMode.VerifyNxpOriginality) },
                        contentPadding = CompactButtonPadding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Verificar Chip NXP")
                    }

                    if (nxpOriginalityReport != null) {
                        val accent = if (nxpOriginalityReport.isLikelyOriginalNxp) PulseEmerald else PulseAmber
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (nxpOriginalityReport.isLikelyOriginalNxp) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText(
                                        if (nxpOriginalityReport.isLikelyOriginalNxp) "Chip NXP Original Detectado" else "Atenção / Não Verificado",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent
                                    )
                                }
                                if (nxpOriginalityReport.verdictSummary.isNotBlank()) {
                                    Text(
                                        nxpOriginalityReport.verdictSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = accent.copy(alpha = 0.2f))
                                NxpDetailLine("UID", nxpOriginalityReport.uidColonHex)
                                NxpDetailLine("Fabricante", nxpOriginalityReport.vendorName)
                                NxpDetailLine("Modelo", nxpOriginalityReport.detectedModel)
                                NxpDetailLine("Contador NFC", nxpOriginalityReport.counterNote)
                                if (nxpOriginalityReport.versionHex.isNotBlank()) {
                                    NxpDetailLine("GET_VERSION", nxpOriginalityReport.versionHex, mono = true)
                                }
                                if (nxpOriginalityReport.signatureHex.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SingleLineText("Assinatura ECC (32B)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        TextButton(
                                            onClick = { showFullEccSig = !showFullEccSig },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            SingleLineText(if (showFullEccSig) "Ocultar" else "Ver Hex")
                                        }
                                    }
                                    if (showFullEccSig) {
                                        Text(
                                            nxpOriginalityReport.signatureHex,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Visual Tag Comparator (Diff)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DittoTagDiffAnimation(isIdentical = compareDiffReport?.isNdefIdentical)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.CompareArrows, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(8.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText("Comparar Tags (Diff)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Compare duas tags lado a lado (metadados, registros NDEF e páginas de memória) para validar clones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DiffSlotPill(
                            label = "Tag A",
                            tag = compareTagA,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        DiffSlotPill(
                            label = "Tag B",
                            tag = compareTagB,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartOperation(NfcOperationMode.CompareCaptureA) },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineText("Ler Tag A")
                        }
                        Button(
                            onClick = { onStartOperation(NfcOperationMode.CompareCaptureB) },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineText("Ler Tag B")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showHistoryPickerForDiff = true },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Histórico")
                        }
                        if (compareTagA != null || compareTagB != null) {
                            OutlinedButton(
                                onClick = onClearComparison,
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Limpar")
                            }
                        }
                    }

                    if (compareDiffReport != null) {
                        val badgeColor = if (compareDiffReport.isNdefIdentical) PulseEmerald else PulseAmber
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SingleLineText(
                                        if (compareDiffReport.isNdefIdentical) "NDEF Idêntico" else "NDEF Diferente",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = badgeColor
                                    )
                                    SingleLineText(
                                        "${compareDiffReport.differenceCount} diferença(s)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider()
                                SingleLineText("Metadados do Chip", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                compareDiffReport.metadataDiffs.forEach { diff ->
                                    DiffFieldRow(diff)
                                }

                                if (compareDiffReport.recordDiffs.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                    SingleLineText("Registros NDEF", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    compareDiffReport.recordDiffs.forEach { diff ->
                                        DiffFieldRow(diff)
                                    }
                                }

                                if (compareDiffReport.totalComparedMemoryPages > 0) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                                    val memColor = if (compareDiffReport.changedMemoryPages == 0) PulseEmerald else PulseCoral
                                    SingleLineText(
                                        "Memória bruta: ${compareDiffReport.changedMemoryPages}/${compareDiffReport.totalComparedMemoryPages} páginas diferem",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = memColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (apduHistory.isNotEmpty()) {
            item {
                SingleLineText("Últimas Transações APDU", style = MaterialTheme.typography.titleMedium)
            }
            items(apduHistory.take(6), key = { it.id }) { ex ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SW=${ex.statusWord} • ${ex.latencyMs}ms", style = MaterialTheme.typography.labelMedium, color = if (ex.statusWord == "9000") PulseEmerald else PulseAmber)
                            Text(ex.statusDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("TX: ${ex.commandHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        Text("RX: ${ex.responseHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    // Double-confirmation Lock Read-Only Warning
    if (showLockWarning) {
        AlertDialog(
            onDismissRequest = { showLockWarning = false },
            title = { SingleLineText("Bloqueio Permanente!", color = PulseCoral) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    io.github.leandromeda.nfcpulse.ui.components.NfcLockAnimation(
                        isDangerPermanent = true,
                        size = 110.dp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text("Bloquear uma tag em modo Somente Leitura altera bits físicos no chip e NÃO PODE SER DESFEITO. A tag nunca mais poderá ser apagada ou regravada.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = lockConfirmedCheck, onCheckedChange = { lockConfirmedCheck = it })
                        Text("Entendo que esta ação é permanente e irreversível.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = lockConfirmedCheck,
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        showLockWarning = false
                        onStartOperation(NfcOperationMode.LockReadOnly)
                    }
                ) { SingleLineText("Bloquear Tag") }
            },
            dismissButton = { TextButton(onClick = { showLockWarning = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Set NTAG Password Dialog
    if (showSetPasswordDialog) {
        var pwd by remember { mutableStateOf("1234ABCD") }
        var pack by remember { mutableStateOf("9876") }
        var protectRead by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSetPasswordDialog = false },
            title = { SingleLineText("Definir Senha NTAG21x") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Anote a senha! Sem ela você não conseguirá alterar a tag.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it.uppercase().take(8) },
                        label = { SingleLineText("Senha (8 Hex)") },
                        placeholder = { SingleLineText("1234ABCD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pack,
                        onValueChange = { pack = it.uppercase().take(4) },
                        label = { SingleLineText("PACK (4 Hex)") },
                        placeholder = { SingleLineText("9876") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = protectRead, onCheckedChange = { protectRead = it })
                        Text("Bloquear também leitura (padrão: apenas gravação)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    showSetPasswordDialog = false
                    onStartOperation(NfcOperationMode.SetNtagPassword(pwd, pack, protectRead))
                }) { SingleLineText("Aplicar") }
            },
            dismissButton = { TextButton(onClick = { showSetPasswordDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Remove NTAG Password Dialog
    if (showRemovePasswordDialog) {
        var pwd by remember { mutableStateOf("1234ABCD") }
        AlertDialog(
            onDismissRequest = { showRemovePasswordDialog = false },
            title = { SingleLineText("Remover Senha NTAG21x") },
            text = {
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it.uppercase().take(8) },
                    label = { SingleLineText("Senha atual (8 Hex)") },
                    placeholder = { SingleLineText("1234ABCD") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showRemovePasswordDialog = false
                    onStartOperation(NfcOperationMode.RemoveNtagPassword(pwd))
                }) { SingleLineText("Remover") }
            },
            dismissButton = { TextButton(onClick = { showRemovePasswordDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Hex Reader / MIFARE Key Dialog
    if (showHexDialog) {
        var customKey by remember { mutableStateOf("FFFFFFFFFFFF") }
        AlertDialog(
            onDismissRequest = { showHexDialog = false },
            title = { SingleLineText("Leitura Hex Bruta") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Para NTAG/Ultralight e ISO 15693, a leitura é automática. Para MIFARE Classic, testamos 8 chaves conhecidas mais a chave personalizada abaixo:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = customKey,
                        onValueChange = { customKey = it.uppercase().take(12) },
                        label = { SingleLineText("Chave MIFARE (12 Hex)") },
                        placeholder = { SingleLineText("FFFFFFFFFFFF") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showHexDialog = false
                    onStartOperation(NfcOperationMode.RawMemoryRead(customKey))
                }) { SingleLineText("Escanear") }
            },
            dismissButton = { TextButton(onClick = { showHexDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // APDU Console Dialog
    if (showApduDialog) {
        var apduHex by remember { mutableStateOf("00 A4 04 00 0E 32 50 41 59 2E 53 59 53 2E 44 44 46 30 31 00") }
        val presets = listOf(
            "PPSE (EMV)" to "00A404000E325041592E5359532E444446303100",
            "NDEF Type 4" to "00A4040007D276000085010100",
            "DESFire Ver" to "9060000000",
            "NFCitto AID" to "00A4040009F04E464350554C5345"
        )
        AlertDialog(
            onDismissRequest = { showApduDialog = false },
            title = { SingleLineText("Console APDU") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Presets rápidos:", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.take(2).forEach { (label, hex) ->
                            AssistChip(onClick = { apduHex = hex }, label = { SingleLineText(label) })
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.drop(2).forEach { (label, hex) ->
                            AssistChip(onClick = { apduHex = hex }, label = { SingleLineText(label) })
                        }
                    }
                    OutlinedTextField(
                        value = apduHex,
                        onValueChange = { apduHex = it.uppercase() },
                        label = { SingleLineText("Comando C-APDU (Hex)") },
                        placeholder = { SingleLineText("00 A4 04 00 ...") },
                        minLines = 2,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showApduDialog = false
                    onStartOperation(NfcOperationMode.ApduTransceive(apduHex))
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    SingleLineText("Enviar")
                }
            },
            dismissButton = { TextButton(onClick = { showApduDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    // Comparison History Dialog (only completed Tag A vs Tag B comparisons)
    if (showHistoryPickerForDiff) {
        val dateFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showHistoryPickerForDiff = false },
            title = { SingleLineText("Histórico de Comparações") },
            text = {
                if (comparisonHistory.isEmpty()) {
                    Text(
                        "Nenhuma comparação registrada ainda. Leia a Tag A e a Tag B para comparar — tags lidas isoladamente são ignoradas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comparisonHistory, key = { it.id }) { item ->
                            val accent = if (item.isNdefIdentical) PulseEmerald else PulseAmber
                            Surface(
                                onClick = {
                                    onLoadComparisonFromHistory(item)
                                    showHistoryPickerForDiff = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            SingleLineText(
                                                if (item.isNdefIdentical) "NDEF Idêntico" else "NDEF Diferente",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent
                                            )
                                            SingleLineText(
                                                dateFormatter.format(Date(item.comparedAtMillis)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            "A: ${item.tagAChipModel} • ${item.tagAUid}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "B: ${item.tagBChipModel} • ${item.tagBUid}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        SingleLineText(
                                            "${item.differenceCount} diferença(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteComparisonHistoryItem(item.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remover",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            dismissButton = if (comparisonHistory.isNotEmpty()) {
                {
                    TextButton(onClick = onClearComparisonHistory) {
                        SingleLineText("Limpar tudo", color = PulseCoral)
                    }
                }
            } else null,
            confirmButton = {
                TextButton(onClick = { showHistoryPickerForDiff = false }) { SingleLineText("Fechar") }
            }
        )
    }
}

@Composable
private fun NxpDetailLine(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            } else {
                MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
            },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun DiffSlotPill(
    label: String,
    tag: ScannedTagInfo?,
    modifier: Modifier = Modifier
) {
    val active = tag != null
    val borderColor = if (active) PulseEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SingleLineText(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) PulseEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
            SingleLineText(
                tag?.uidColonHex ?: "Aguardando...",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (active) FontFamily.Monospace else FontFamily.Default
                ),
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (tag != null) {
                SingleLineText(
                    tag.chipModel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DiffFieldRow(diff: TagFieldDiff) {
    val color = if (diff.isEqual) PulseEmerald else PulseCoral
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleLineText(diff.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                SingleLineText(
                    if (diff.isEqual) "Igual" else "Diferente",
                    style = MaterialTheme.typography.labelSmall,
                    color = color
                )
            }
            if (diff.isEqual) {
                Text(
                    diff.valueA,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    "A: ${diff.valueA}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "B: ${diff.valueB}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PulseCoral,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ToolActionCard(
    icon: ImageVector,
    title: String,
    description: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SingleLineText(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

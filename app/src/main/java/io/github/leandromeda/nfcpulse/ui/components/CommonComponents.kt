package io.github.leandromeda.nfcpulse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.leandromeda.nfcpulse.domain.model.NfcOperationMode
import io.github.leandromeda.nfcpulse.domain.model.OperationFeedback
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import kotlinx.coroutines.delay

val CompactButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)

@Composable
fun SingleLineText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun NfcStatusBanner(
    hasNfcHardware: Boolean,
    isNfcEnabled: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (hasNfcHardware && isNfcEnabled) return
    val bg = if (!hasNfcHardware) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val fg = if (!hasNfcHardware) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DittoSleepyNfcAnimation(size = 48.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                SingleLineText(
                    text = if (!hasNfcHardware) "NFC indisponível" else "NFC desativado",
                    style = MaterialTheme.typography.titleMedium,
                    color = fg
                )
                Text(
                    text = if (!hasNfcHardware)
                        "Você ainda pode montar perfis, consultar histórico e testar automações."
                    else
                        "Ative o NFC nas configurações para ler, gravar ou emular tags.",
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = 0.85f)
                )
            }
            if (hasNfcHardware) {
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Abrir configurações NFC", tint = fg)
                }
            }
        }
    }
}

@Composable
fun FeedbackBanner(
    feedback: OperationFeedback?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (feedback == null) return
    LaunchedEffect(feedback) {
        if (feedback.isSuccess) {
            delay(4000L)
            onDismiss()
        }
    }
    val accent = if (feedback.isSuccess) PulseEmerald else PulseCoral
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (feedback.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                SingleLineText(feedback.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(feedback.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun InfoKeyValueRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value.ifBlank { "—" },
            style = if (monospace) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace) else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.62f)
        )
        if (trailing != null) {
            Spacer(Modifier.width(4.dp))
            trailing()
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            SingleLineText(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (action != null) action()
    }
}

/**
 * Interactive animated waiting modal shown whenever the app is waiting for the user to tap a tag
 * for Write, Clone, Erase, Format, Lock, Password, Raw Memory, APDU, Benchmark, or Automation Bind.
 */
@Composable
fun ActiveNfcOperationDialog(
    mode: NfcOperationMode,
    onCancel: () -> Unit
) {
    if (mode is NfcOperationMode.IdleRead) return

    val (title, hint) = when (mode) {
        is NfcOperationMode.Write -> {
            val countText = if (mode.multiWrite) " (${mode.writtenCount})" else ""
            "Gravar Tag NFC$countText" to "Mantenha a tag NFC encostada na antena até concluir a transferência."
        }
        NfcOperationMode.ImportDraftsFromTag -> "Importar da Tag" to "Encoste uma tag NFC existente para adicionar os registros dela à sua lista atual."
        is NfcOperationMode.CloneCapture -> "Passo 1/2: Ler Origem" to "Encoste a tag que deseja copiar para capturar todos os registros NDEF."
        is NfcOperationMode.CloneWrite -> {
            val extra = if (mode.multiTarget) " (${mode.clonedCount})" else ""
            "Passo 2/2: Gravar Destino$extra" to "Tag ${mode.sourceUid} capturada! Encoste a nova tag virgem ou regravável."
        }
        NfcOperationMode.Erase -> "Apagar Tag NFC" to "Os registros NDEF atuais serão substituídos por um bloco vazio."
        NfcOperationMode.FormatNdef -> "Formatar Tag NDEF" to "A tag será inicializada para o padrão NFC Forum NDEF."
        NfcOperationMode.WipeRawMemory -> "Limpar Memória Bruta" to "Todas as páginas de usuário da tag NTAG/Ultralight serão zeradas."
        NfcOperationMode.LockReadOnly -> "Bloqueio Permanente" to "ATENÇÃO: Esta ação é irreversível! Encoste a tag apenas se tiver certeza."
        is NfcOperationMode.SetNtagPassword -> "Definir Senha NTAG" to "Encoste uma tag NXP NTAG213/215/216 para gravar PWD e PACK."
        is NfcOperationMode.RemoveNtagPassword -> "Remover Senha NTAG" to "Encoste a tag protegida para autenticar e desativar a proteção."
        is NfcOperationMode.RawMemoryRead -> "Ler Memória Bruta" to "Mantenha a tag firme para ler todas as páginas/setores em Hex e ASCII."
        is NfcOperationMode.ApduTransceive -> "Enviar Comando APDU" to "Encoste um cartão inteligente (ISO 14443-4 / EMV / DESFire) para transação."
        NfcOperationMode.SignalBenchmark -> "Benchmark de Sinal RF" to "Mantenha a tag parada sobre a antena para medir a latência média em ms."
        NfcOperationMode.VerifyNxpOriginality -> "Originalidade NXP" to "Encoste uma tag NXP NTAG21x / Ultralight EV1 para ler GET_VERSION, READ_SIG (32B ECC) e Contador."
        NfcOperationMode.CompareCaptureA -> "Comparar: Tag A" to "Encoste a primeira tag NFC (Tag A) para capturar registros e memória para comparação."
        NfcOperationMode.CompareCaptureB -> "Comparar: Tag B" to "Encoste a segunda tag NFC (Tag B) para gerar o comparativo visual (Diff)."
        is NfcOperationMode.BindAutomationUid -> "Vincular Tag NFC" to "Encoste qualquer tag NFC (mesmo protegida) para capturar o UID como gatilho."
        NfcOperationMode.IdleRead -> "" to ""
    }

    Dialog(onDismissRequest = onCancel) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (mode) {
                    is NfcOperationMode.Write -> NfcWriteAnimation(size = 155.dp)
                    NfcOperationMode.ImportDraftsFromTag -> NfcScanAnimation(size = 150.dp, isSuccess = false)
                    is NfcOperationMode.CloneCapture -> NfcCloneAnimation(isWritingTargetPhase = false, size = 145.dp)
                    is NfcOperationMode.CloneWrite -> NfcCloneAnimation(isWritingTargetPhase = true, size = 145.dp)
                    NfcOperationMode.Erase, NfcOperationMode.FormatNdef, NfcOperationMode.WipeRawMemory -> NfcEraseAnimation(size = 145.dp)
                    NfcOperationMode.LockReadOnly -> NfcLockAnimation(isDangerPermanent = true, size = 145.dp)
                    is NfcOperationMode.SetNtagPassword, is NfcOperationMode.RemoveNtagPassword -> NfcLockAnimation(isDangerPermanent = false, size = 145.dp)
                    is NfcOperationMode.ApduTransceive, is NfcOperationMode.RawMemoryRead -> NfcApduStreamAnimation()
                    NfcOperationMode.SignalBenchmark -> NfcBenchmarkAnimation()
                    NfcOperationMode.VerifyNxpOriginality -> DittoNxpDetectiveAnimation(isVerifiedOriginal = null)
                    NfcOperationMode.CompareCaptureA, NfcOperationMode.CompareCaptureB -> DittoTagDiffAnimation(isIdentical = null)
                    is NfcOperationMode.BindAutomationUid -> NfcAutomationAnimation()
                    NfcOperationMode.IdleRead -> {}
                }

                Spacer(Modifier.height(14.dp))
                SingleLineText(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (mode is NfcOperationMode.LockReadOnly) PulseCoral else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (mode is NfcOperationMode.Write) {
                    val totalBytes = androidx.compose.runtime.remember(mode.drafts) {
                        io.github.leandromeda.nfcpulse.data.nfc.NdefCodec.estimateByteSize(mode.drafts)
                    }
                    val typesPreview = androidx.compose.runtime.remember(mode.drafts) {
                        val names = mode.drafts.map { it.kind.titlePt }.distinct()
                        val joined = names.take(3).joinToString(", ")
                        if (names.size > 3) "$joined +${names.size - 3}" else joined
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SingleLineText(
                                text = "${mode.drafts.size} registro(s) • ~$totalBytes B",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            SingleLineText(
                                text = typesPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (mode.multiWrite && mode.writtenCount > 0 && !mode.lastWrittenUid.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PulseEmerald.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SingleLineText(
                                text = "Última gravada (#${mode.writtenCount}): ${mode.lastWrittenUid}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = PulseEmerald
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (mode is NfcOperationMode.Write && mode.multiWrite && mode.writtenCount > 0) {
                        Button(onClick = onCancel) {
                            SingleLineText("Concluir Lote (${mode.writtenCount})")
                        }
                    } else if (mode is NfcOperationMode.CloneWrite && mode.multiTarget && mode.clonedCount > 0) {
                        Button(onClick = onCancel) {
                            SingleLineText("Concluir Lote (${mode.clonedCount})")
                        }
                    } else {
                        OutlinedButton(onClick = onCancel) {
                            SingleLineText("Cancelar")
                        }
                    }
                }
            }
        }
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> "%.2f MB".format(bytes / 1_048_576.0)
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

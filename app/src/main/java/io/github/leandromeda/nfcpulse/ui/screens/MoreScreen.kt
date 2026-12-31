package io.github.leandromeda.nfcpulse.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.BuildConfig
import io.github.leandromeda.nfcpulse.data.local.TagHistoryEntity
import io.github.leandromeda.nfcpulse.domain.model.AppPreferences
import io.github.leandromeda.nfcpulse.domain.model.ReleaseInfo
import io.github.leandromeda.nfcpulse.domain.model.ThemeMode
import io.github.leandromeda.nfcpulse.domain.model.UpdateState
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.DittoUpdateStatusAnimation
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.components.formatBytes
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreScreen(
    historyItems: List<TagHistoryEntity>,
    preferences: AppPreferences,
    updateState: UpdateState,
    onOpenHistoryTag: (TagHistoryEntity) -> Unit,
    onToggleFavorite: (TagHistoryEntity) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetVibrate: (Boolean) -> Unit,
    onSetAutoHistory: (Boolean) -> Unit,
    onSetAutoRun: (Boolean) -> Unit,
    onSetDeepRead: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallApk: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }

    val filteredHistory = remember(historyItems, searchQuery, onlyFavorites) {
        historyItems.filter { item ->
            (!onlyFavorites || item.isFavorite) &&
                (searchQuery.isBlank() ||
                    item.uidHex.contains(searchQuery, true) ||
                    item.chipModel.contains(searchQuery, true) ||
                    item.summary.contains(searchQuery, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. IN-APP UPDATER SECTION
        item {
            SectionHeader(
                title = "Atualizações",
                subtitle = "Versão instalada: v${BuildConfig.VERSION_NAME}",
                icon = Icons.Rounded.SystemUpdate
            )
        }
        item {
            UpdaterCard(
                updateState = updateState,
                onCheck = onCheckUpdates,
                onDownload = onDownloadUpdate,
                onInstall = onInstallApk
            )
        }

        // 2. PREFERENCES SECTION (above Developer)
        item {
            SectionHeader(
                title = "Preferências",
                subtitle = "Aparência, resposta tátil e comportamento de leitura",
                icon = Icons.Rounded.Settings
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tema Visual", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { tm ->
                            FilterChip(
                                selected = preferences.themeMode == tm,
                                onClick = { onSetThemeMode(tm) },
                                label = { SingleLineText(tm.labelPt) }
                            )
                        }
                    }
                    PrefToggleRow("Vibrar ao detectar tag", "Feedback tátil imediato em cada leitura/gravação", preferences.vibrateOnScan, onSetVibrate)
                    PrefToggleRow("Salvar histórico automaticamente", "Registra cada tag escaneada no banco local", preferences.autoSaveHistory, onSetAutoHistory)
                    PrefToggleRow("Executar automações ao ler", "Dispara regras vinculadas ao UID ou tag de automação", preferences.autoRunAutomations, onSetAutoRun)
                    PrefToggleRow("Dump Hex automático ao ler", "Lê páginas brutas de memória junto com NDEF (mais lento)", preferences.deepMemoryScanOnRead, onSetDeepRead)
                }
            }
        }

        // 3. DEVELOPER CREDITS SECTION (GitHub @Leandromeda)
        item {
            SectionHeader(
                title = "Desenvolvedor",
                subtitle = "Projeto open-source feito por um entusiasta. ❤️",
                icon = Icons.Rounded.Code
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText("Leandro G. Rosa", style = MaterialTheme.typography.titleLarge)
                            SingleLineText(
                                "@Leandromeda",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "Idealizador & Autor • NFC Pulse v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.GITHUB_PROFILE_URL)))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("GitHub de @Leandromeda")
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.WEBSITE_URL)))
                            },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Language, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Site Oficial")
                        }
                        OutlinedButton(
                            onClick = {
                                val repoUrl = "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repoUrl)))
                            },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Code, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Repositório")
                        }
                    }
                }
            }
        }

        // 4. HISTORY SECTION
        item {
            SectionHeader(
                title = "Histórico (${historyItems.size})",
                subtitle = "Toque em qualquer tag salva para reabrir na aba Ler",
                icon = Icons.Rounded.History,
                action = {
                    if (historyItems.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) { SingleLineText("Limpar") }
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
                    placeholder = { SingleLineText("UID, chip ou conteúdo") },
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
                    Text(
                        text = if (historyItems.isEmpty()) "Nenhuma tag lida ainda. Aproxime uma tag NFC na aba Ler!"
                        else "Nenhum resultado encontrado para o filtro atual.",
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
            items(filteredHistory, key = { it.id }) { item ->
                Surface(
                    onClick = { onOpenHistoryTag(item) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText(item.chipModel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.uidHex} • ${fmt.format(Date(item.scannedAtMillis))}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                        IconButton(onClick = { onToggleFavorite(item) }) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Favoritar",
                                tint = if (item.isFavorite) PulseAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteHistory(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdaterCard(
    updateState: UpdateState,
    onCheck: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (updateState) {
                UpdateState.Idle -> {
                    Text(
                        "Mantenha o NFC Pulse sempre atualizado.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = onCheck) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Verificar Atualizações")
                    }
                }

                UpdateState.Checking -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Verificando atualizações...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is UpdateState.UpToDate -> {
                    DittoUpdateStatusAnimation(isUpToDate = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Verified, null, tint = PulseEmerald)
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Atualizado (v${updateState.currentVersion})", style = MaterialTheme.typography.titleMedium, color = PulseEmerald)
                    }
                    OutlinedButton(onClick = onCheck) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Verificar Atualizações")
                    }
                }

                is UpdateState.Available -> {
                    val rel = updateState.release
                    DittoUpdateStatusAnimation(isUpToDate = false)
                    SingleLineText("Nova versão: ${rel.tagName}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Publicado em ${rel.publishedAt} • ${formatBytes(rel.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Text(rel.changelog, modifier = Modifier.fillMaxWidth().padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onDownload(rel) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Baixar e Atualizar (${formatBytes(rel.apkSizeBytes)})")
                    }
                }

                is UpdateState.Downloading -> {
                    val frac = if (updateState.totalBytes > 0) (updateState.bytesDownloaded.toFloat() / updateState.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    SingleLineText("Baixando ${updateState.release.apkName}...", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Text(
                        "${formatBytes(updateState.bytesDownloaded)} / ${formatBytes(updateState.totalBytes)} (${(frac * 100).toInt()}%) • ${formatBytes(updateState.speedBytesPerSec)}/s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                is UpdateState.Verifying -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Verificando integridade SHA-256 e assinatura do APK...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    DittoUpdateStatusAnimation(isUpToDate = false)
                    SingleLineText("APK pronto para instalar!", style = MaterialTheme.typography.titleMedium, color = PulseEmerald)
                    Text(
                        "SHA-256: ${updateState.sha256Actual.take(24)}...",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { onInstall(updateState.apkPath) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.InstallMobile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Instalar ${updateState.release.tagName}")
                    }
                }

                is UpdateState.Error -> {
                    SingleLineText("Erro na atualização", style = MaterialTheme.typography.titleMedium, color = PulseCoral)
                    Text(
                        updateState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(onClick = onCheck) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineText("Tentar Novamente")
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.domain.model.ApduExchange
import io.github.leandromeda.nfcpulse.domain.model.NfcOperationMode
import io.github.leandromeda.nfcpulse.domain.model.RawMemoryBlock
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.NfcApduStreamAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcBenchmarkAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcCloneAnimation
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald

@Composable
fun ToolsScreen(
    rawMemoryBlocks: List<RawMemoryBlock>,
    apduHistory: List<ApduExchange>,
    onStartOperation: (NfcOperationMode) -> Unit
) {
    var showLockWarning by remember { mutableStateOf(false) }
    var lockConfirmedCheck by remember { mutableStateOf(false) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var showRemovePasswordDialog by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var showApduDialog by remember { mutableStateOf(false) }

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
                    Text("Clonar Tag NFC", style = MaterialTheme.typography.titleLarge)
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
                title = "Apagar Tag (Erase NDEF)",
                description = "Como passar a borracha num quadro branco: apaga os registros atuais para reutilizar a tag.",
                accent = MaterialTheme.colorScheme.primary,
                onClick = { onStartOperation(NfcOperationMode.Erase) }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.CleaningServices,
                title = "Formatar Tag para NDEF",
                description = "Como preparar um caderno em branco novo: inicializa chips virgens para aceitar links, Wi-Fi e contatos.",
                accent = MaterialTheme.colorScheme.secondary,
                onClick = { onStartOperation(NfcOperationMode.FormatNdef) }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.Memory,
                title = "Limpar Memória Bruta (NTAG/Ultralight)",
                description = "Como esvaziar completamente todas as gavetas da tag: zera página por página (0x04+) sem deixar sobras.",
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
                title = "Definir Senha (NTAG213 / 215 / 216)",
                description = "Como um cadeado de segredo num diário: só quem sabe a senha altera a tag — e dá para destrancar depois.",
                accent = PulseAmber,
                onClick = { showSetPasswordDialog = true }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.LockOpen,
                title = "Remover Senha (NTAG213 / 215 / 216)",
                description = "Destranca o cadeado usando a senha atual e libera a tag novamente para gravações.",
                accent = PulseEmerald,
                onClick = { showRemovePasswordDialog = true }
            )
        }
        item {
            ToolActionCard(
                icon = Icons.Rounded.Lock,
                title = "Bloquear Permanentemente (Somente Leitura)",
                description = "IRREVERSÍVEL — como escrever de caneta permanente e plastificar: protege para sempre, mas nunca mais pode apagar.",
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
                title = "Engenharia & Diagnóstico RF",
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
                    Text("Leitor Hex Bruto & Console APDU", style = MaterialTheme.typography.titleMedium)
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
                    Text("Benchmark de Acoplamento RF", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Na prática: como um teste de velocidade do Wi-Fi para ver quão forte e rápido o chip responde sobre a antena.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { onStartOperation(NfcOperationMode.SignalBenchmark) }) {
                        Icon(Icons.Rounded.Speed, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Iniciar Benchmark RF")
                    }
                }
            }
        }

        if (apduHistory.isNotEmpty()) {
            item {
                Text("Últimas Transações APDU", style = MaterialTheme.typography.titleMedium)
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
            title = { Text("Bloqueio Permanente!", color = PulseCoral) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            title = { Text("Proteger Tag NTAG21x com Senha") },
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
            title = { Text("Remover Senha NTAG21x") },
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
            title = { Text("Leitura de Memória Bruta (Hex)") },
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
            "NFC Pulse AID" to "00A4040009F04E464350554C5345"
        )
        AlertDialog(
            onDismissRequest = { showApduDialog = false },
            title = { Text("Console APDU (ISO-DEP)") },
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
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

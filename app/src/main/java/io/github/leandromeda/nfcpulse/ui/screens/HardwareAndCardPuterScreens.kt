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
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.cardputer.CardPuterAdvBridge
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard
import io.github.leandromeda.nfcpulse.data.nfc.CapabilitySupport
import io.github.leandromeda.nfcpulse.data.nfc.DeviceNfcHardwareReport
import io.github.leandromeda.nfcpulse.data.nfc.NfcHardwareDiagnostics
import io.github.leandromeda.nfcpulse.ui.components.InfoKeyValueRow
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import kotlinx.coroutines.launch

@Composable
fun NfcHardwareDiagnosticsDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val report: DeviceNfcHardwareReport = remember { NfcHardwareDiagnostics.inspectDevice(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PhoneAndroid, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Diagnóstico do Hardware NFC", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        InfoKeyValueRow("Aparelho", report.deviceModel)
                        InfoKeyValueRow("Sistema", report.androidVersion)
                        InfoKeyValueRow("Controlador NFC", report.controllerFamily)
                        InfoKeyValueRow("MIFARE Classic HW", if (report.hasNxpMifareClassic) "Sim (NXP)" else "Não exposto")
                        InfoKeyValueRow("HCE / HCE-F", "${if (report.hasHce) "Sim" else "Não"} / ${if (report.hasHceF) "Sim" else "Não"}")
                        InfoKeyValueRow("eSE / UICC Off-Host", "${if (report.hasOffHostEse) "Sim" else "Não"} / ${if (report.hasOffHostUicc) "Sim" else "Não"}")
                        InfoKeyValueRow("Secure NFC", if (report.supportsSecureNfc) (if (report.isSecureNfcEnabled) "Suportado (Ativo)" else "Suportado") else "Não")
                        InfoKeyValueRow("Observe Mode (API 35)", if (report.supportsObserveMode) "Sim" else "Não")
                        InfoKeyValueRow("BLE / USB-C OTG", "${if (report.hasBle) "Sim" else "Não"} / ${if (report.hasUsbHost) "Sim" else "Não"}")
                    }
                }

                Text("O que seu celular FAZ e o que NÃO faz:", style = MaterialTheme.typography.titleMedium)

                report.capabilities.forEach { item ->
                    val (icon, color, badgeText) = when (item.status) {
                        CapabilitySupport.SUPPORTED -> Triple(Icons.Rounded.CheckCircle, PulseEmerald, "SUPORTADO")
                        CapabilitySupport.PARTIAL_OR_CONDITIONAL -> Triple(Icons.Rounded.Info, PulseAmber, "PARCIAL")
                        CapabilitySupport.UNSUPPORTED_HARDWARE_LIMIT -> Triple(Icons.Rounded.Block, PulseCoral, "LIMITAÇÃO HW")
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = color.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(item.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            }
                            Text(badgeText, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
                            Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!item.workaround.isNullOrBlank()) {
                                Text(
                                    "Solução: ${item.workaround}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Entendi") }
        }
    )
}

@Composable
fun CardPuterAdvScreen(
    savedChameleonCards: List<ChameleonSavedCard>,
    onImportCardToVault: (ChameleonSavedCard) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var wifiIp by remember { mutableStateOf("192.168.4.1") }
    var serialCmd by remember { mutableStateOf("rfid read") }
    var consoleOutput by remember { mutableStateOf("Pronto para conectar ao M5Stack CardPuter Adv (Cap CC1101 & NFC ST25R3916, Unit NFC U216, Unit RFID2 ou PN532).") }
    var nfcFileInput by remember {
        mutableStateOf(
            "Filetype: Flipper NFC device\nVersion: 4\nDevice type: Mifare Classic\nUID: DE AD BE EF\nATQA: 00 04\nSAK: 08"
        )
    }
    var importName by remember { mutableStateOf("Cartão CardPuter") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "M5Stack CardPuter Adv (NFC Bridge)",
                subtitle = "Integre seu CardPuter Adv com Cap ST25R3916, Unit NFC, RFID2 ou PN532 via USB-C, Wi-Fi (Bruce) ou arquivos .nfc",
                icon = Icons.Rounded.DeveloperBoard
            )
        }

        // 1. USB-C OTG Serial Bridge
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, PulseTeal.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Usb, null, tint = PulseTeal)
                        Spacer(Modifier.width(8.dp))
                        Text("Conexão USB-C Serial (ESP32-S3 / Bruce)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Plugue o CardPuter Adv no celular com cabo USB-C OTG para enviar comandos seriais diretamente ao firmware Bruce ou ao sketch NFC Pulse Bridge (ST25R3916 / PN532).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = serialCmd,
                        onValueChange = { serialCmd = it },
                        label = { Text("Comando Serial (ex: rfid read, info, scan)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    consoleOutput = "Enviando via USB-C..."
                                    CardPuterAdvBridge.sendUsbSerialCommand(context, serialCmd).fold(
                                        onSuccess = { consoleOutput = "[USB-C OK]\n$it" },
                                        onFailure = { consoleOutput = "[USB-C]\n${it.message}" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enviar USB-C", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val dev = CardPuterAdvBridge.findConnectedUsbCardPuter(context)
                                consoleOutput = if (dev != null) {
                                    "CardPuter detectado! ${dev.productName ?: "ESP32-S3"} (VID=0x%04X PID=0x%04X)".format(dev.vendorId, dev.productId)
                                } else {
                                    "Nenhum ESP32-S3 conectado na porta USB-C no momento."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Detectar USB", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 2. Wi-Fi / HTTP Bruce WebUI & Companion Sketch Bridge
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, PulseSky.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Wifi, null, tint = PulseSky)
                        Spacer(Modifier.width(8.dp))
                        Text("Ponte Wi-Fi / HTTP (Bruce WebUI ou Bridge)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Conecte o celular ao Wi-Fi do CardPuter Adv (padrão Bruce AP: 192.168.4.1) ou informe o IP local para acionar leitura remota.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = wifiIp,
                        onValueChange = { wifiIp = it },
                        label = { Text("IP do CardPuter Adv (ex: 192.168.4.1)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    consoleOutput = "Consultando CardPuter em $wifiIp..."
                                    CardPuterAdvBridge.sendHttpBridgeCommand(wifiIp, "/api/nfc/scan").fold(
                                        onSuccess = { consoleOutput = "[Wi-Fi OK]\n$it" },
                                        onFailure = { consoleOutput = "[Wi-Fi]\n${it.message}" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ler NFC via Wi-Fi", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    CardPuterAdvBridge.sendHttpBridgeCommand(wifiIp, "/").fold(
                                        onSuccess = { consoleOutput = "[Ping OK] CardPuter acessível em $wifiIp (${it.length} bytes)" },
                                        onFailure = { consoleOutput = "[Ping]\n${it.message}" }
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Testar Ping", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // Live Console Output
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Text(
                    text = consoleOutput,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 3. Flipper / Bruce `.nfc` Importer & Exporter
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.FileUpload, null, tint = PulseAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Importar / Exportar Formato .nfc (Bruce / Flipper)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Cole o conteúdo de qualquer arquivo .nfc salvo no microSD do CardPuter Adv para importar na Carteira (compatível com os 8 slots do Chameleon Ultra!), ou copie cartões da carteira no formato .nfc.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        label = { Text("Nome do cartão importado") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nfcFileInput,
                        onValueChange = { nfcFileInput = it },
                        label = { Text("Conteúdo do arquivo .nfc") },
                        minLines = 4,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            CardPuterAdvBridge.parseBruceFlipperNfcFile(nfcFileInput, importName).fold(
                                onSuccess = { card ->
                                    onImportCardToVault(card)
                                    consoleOutput = "Importado com sucesso para a Carteira!\n${card.name} • ${card.tagType.label} • UID ${card.uidHex}"
                                },
                                onFailure = { err ->
                                    consoleOutput = "Erro ao interpretar .nfc: ${err.message}"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Importar .nfc para a Carteira NFC Pulse / Chameleon")
                    }

                    if (savedChameleonCards.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Exportar cartões salvos para o microSD do CardPuter (.nfc):", style = MaterialTheme.typography.labelMedium)
                        savedChameleonCards.take(4).forEach { card ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(card.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${card.tagType.label} • ${card.uidHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                    }
                                    TextButton(onClick = {
                                        val exported = CardPuterAdvBridge.exportToBruceFlipperNfc(card)
                                        copyToClipboard(context, "Arquivo .nfc", exported)
                                        consoleOutput = "Conteúdo .nfc copiado! Salve como ${card.name.replace(" ", "_")}.nfc no microSD /BruceRFID/."
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copiar .nfc")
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

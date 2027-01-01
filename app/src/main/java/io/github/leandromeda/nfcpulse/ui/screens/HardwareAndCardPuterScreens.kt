package io.github.leandromeda.nfcpulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonDeviceInfo
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard
import io.github.leandromeda.nfcpulse.data.nfc.DeviceNfcHardwareReport
import io.github.leandromeda.nfcpulse.data.nfc.HardwareBadgeState
import io.github.leandromeda.nfcpulse.data.nfc.NfcHardwareDiagnostics
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.DittoCardPuterBridgeAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoHardwareHeroAnimation
import io.github.leandromeda.nfcpulse.ui.components.InfoKeyValueRow
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import kotlinx.coroutines.launch

/**
 * Full-screen Hardware Diagnostics view (NOT a modal!) inspecting both internal NFC hardware
 * and connected peripherals (Chameleon Ultra/Lite, M5Stack CardPuter Adv), showing which hardware
 * handles each action with clear everyday analogies.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HardwareDiagnosticsFullScreen(
    chameleonConnected: Boolean,
    chameleonInfo: ChameleonDeviceInfo?,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val report: DeviceNfcHardwareReport = remember(refreshTick, chameleonConnected, chameleonInfo) {
        NfcHardwareDiagnostics.inspectSystem(
            context = context,
            chameleonConnected = chameleonConnected,
            chameleonInfo = chameleonInfo
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Análise de Hardware NFC", fontWeight = FontWeight.Bold)
                        Text(
                            "Antena interna + dispositivos conectados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = { refreshTick++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reanalisar hardware")
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar análise")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Mascot + Legend
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DittoHardwareHeroAnimation(externalConnected = report.chameleonConnected || report.cardPuterUsbDetected)
                        Spacer(Modifier.height(6.dp))
                        SingleLineText("Mapa do Seu Hardware", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Veja abaixo todos os hardwares NFC/RFID detectados e exatamente qual equipamento usar em cada operação.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendPill("Pronto agora", PulseEmerald)
                            LegendPill("Disponível ao conectar", PulseAmber)
                            LegendPill("Não suportado", PulseCoral)
                        }
                    }
                }
            }

            // 1. Detected & Connected Hardware Units
            item {
                SectionHeader(
                    title = "Hardwares Detectados",
                    subtitle = "Antena interna, Chameleon Ultra/Lite e CardPuter Adv",
                    icon = Icons.Rounded.Memory
                )
            }

            items(report.hardwareUnits) { unit ->
                val accent = if (unit.isReadyNow) PulseEmerald else PulseAmber
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (unit.isReadyNow) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            SingleLineText(unit.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        }
                        Text(unit.statusLabel, style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
                        Text(unit.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // 2. Internal Hardware Technical Telemetry
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        SingleLineText("Ficha da Antena Interna", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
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
            }

            // 3. Action-to-Hardware Matrix with Everyday Analogies
            item {
                SectionHeader(
                    title = "Hardware por Operação",
                    subtitle = "Comparativo direto com analogias simples do dia a dia",
                    icon = Icons.Rounded.Lightbulb
                )
            }

            items(report.capabilities) { item ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SingleLineText(item.title, style = MaterialTheme.typography.titleMedium)

                        // Simple Everyday Analogy Callout
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Na prática: ${item.analogy}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        // Hardware Capability Badges
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.hardwareBadges.forEach { badge ->
                                val (bg, fg, prefix) = when (badge.state) {
                                    HardwareBadgeState.READY_NOW -> Triple(PulseEmerald.copy(alpha = 0.16f), PulseEmerald, "✓ ")
                                    HardwareBadgeState.AVAILABLE_EXT -> Triple(PulseAmber.copy(alpha = 0.16f), PulseAmber, "○ ")
                                    HardwareBadgeState.UNSUPPORTED -> Triple(PulseCoral.copy(alpha = 0.14f), PulseCoral, "✕ ")
                                }
                                Surface(shape = RoundedCornerShape(50), color = bg) {
                                    Text(
                                        text = "$prefix${badge.hardwareName}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SingleLineText("Fechar Análise")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        SingleLineText(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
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
                title = "CardPuter Adv Bridge",
                subtitle = "Integre seu CardPuter Adv com Cap ST25R3916, Unit NFC, RFID2 ou PN532 via USB-C, Wi-Fi (Bruce) ou arquivos .nfc",
                icon = Icons.Rounded.DeveloperBoard
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, PulseSky.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DittoCardPuterBridgeAnimation()
                    SingleLineText(
                        "Ponte RF & Serial NFCitto ↔ CardPuter",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Comunicação direta por cabo USB-C OTG ou Wi-Fi local (Bruce WebUI).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
                        SingleLineText("USB-C Serial (Bruce)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Na prática: funciona como um cabo de controle remoto — envie comandos do NFCitto direto para o CardPuter Adv (ESP32-S3 / Bruce).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = serialCmd,
                        onValueChange = { serialCmd = it },
                        label = { SingleLineText("Comando Serial") },
                        placeholder = { SingleLineText("Ex: rfid read, info, scan") },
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
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Enviar USB-C")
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
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineText("Detectar USB")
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
                        SingleLineText("Ponte Wi-Fi / HTTP", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Conecte ao Wi-Fi do CardPuter Adv (Bruce WebUI / AP: 192.168.4.1) ou informe o IP local para acionar leitura remota.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = wifiIp,
                        onValueChange = { wifiIp = it },
                        label = { SingleLineText("IP do CardPuter Adv") },
                        placeholder = { SingleLineText("192.168.4.1") },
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
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineText("Ler via Wi-Fi")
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
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            SingleLineText("Testar Ping")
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
                        SingleLineText("Importar / Exportar .nfc", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Na prática: como trocar arquivos de cartão entre o microSD do CardPuter Adv, o NFCitto e os 8 slots do Chameleon Ultra.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = importName,
                        onValueChange = { importName = it },
                        label = { SingleLineText("Nome do cartão") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nfcFileInput,
                        onValueChange = { nfcFileInput = it },
                        label = { SingleLineText("Conteúdo .nfc") },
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
                        SingleLineText("Importar .nfc para Carteira")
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
                                        SingleLineText("Copiar .nfc")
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

package io.github.leandromeda.nfcpulse.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val prefs = remember(context) { context.getSharedPreferences("cardputer_prefs", Context.MODE_PRIVATE) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var wifiIp by remember { mutableStateOf(prefs.getString("last_ip", "192.168.4.1") ?: "192.168.4.1") }
    var serialCmd by remember { mutableStateOf("rfid read") }
    var isBusy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf("") }
    var consoleLogs by remember {
        mutableStateOf(
            listOf("[Pronto] Conecte o M5Stack CardPuter Adv (ST25R3916, Unit NFC, RFID2 ou PN532) via USB-C ou Wi-Fi.")
        )
    }
    var detectedBridgeCard by remember { mutableStateOf<ChameleonSavedCard?>(null) }
    var nfcFileInput by remember {
        mutableStateOf(
            "Filetype: Flipper NFC device\nVersion: 4\nDevice type: Mifare Classic\nUID: DE AD BE EF\nATQA: 00 04\nSAK: 08"
        )
    }
    var importName by remember { mutableStateOf("Cartão CardPuter") }
    var showAllExportCards by remember { mutableStateOf(false) }
    var pendingSaveNfcContent by remember { mutableStateOf<String?>(null) }

    fun appendLog(tag: String, message: String) {
        val stamp = timeFmt.format(Date())
        consoleLogs = (listOf("[$stamp] $tag\n$message") + consoleLogs).take(30)
    }

    // SAF Launcher: Open `.nfc` file from Android storage / microSD
    val openNfcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) {
                    nfcFileInput = text
                    val guessedName = uri.lastPathSegment
                        ?.substringAfterLast('/')
                        ?.substringBeforeLast('.')
                        ?.takeIf { it.isNotBlank() }
                    if (guessedName != null) importName = guessedName
                    appendLog("Arquivo .nfc carregado", "${text.lines().size} linhas prontas para importar.")
                    Toast.makeText(context, "Arquivo .nfc carregado!", Toast.LENGTH_SHORT).show()
                }
            }.onFailure { err ->
                appendLog("Erro ao abrir .nfc", err.message ?: "Falha na leitura do arquivo.")
            }
        }
    }

    // SAF Launcher: Save `.nfc` file directly to storage / microSD
    val createNfcLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val content = pendingSaveNfcContent
        pendingSaveNfcContent = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
            }.onSuccess {
                appendLog("Arquivo .nfc salvo", "Salvo com sucesso no armazenamento do dispositivo.")
                Toast.makeText(context, "Arquivo .nfc salvo!", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                appendLog("Erro ao salvar .nfc", err.message ?: "Falha ao gravar arquivo.")
            }
        }
    }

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

        if (isBusy) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (busyLabel.isNotBlank()) {
                        SingleLineText(
                            text = busyLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            val bridgeMode = when {
                isBusy && busyLabel.contains("USB-C") -> "USB_TX"
                isBusy -> "WIFI_TX"
                detectedBridgeCard != null -> "TAG_FOUND"
                else -> "IDLE"
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, (if (bridgeMode == "TAG_FOUND") PulseEmerald else PulseSky).copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DittoCardPuterBridgeAnimation(mode = bridgeMode)
                    SingleLineText(
                        text = when (bridgeMode) {
                            "USB_TX" -> "Transmitindo via Cabo USB-C…"
                            "WIFI_TX" -> "Comunicando via Wi-Fi / HTTP…"
                            "TAG_FOUND" -> "Tag capturada pelo CardPuter!"
                            else -> "Ponte RF & Serial NFCitto ↔ CardPuter"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (bridgeMode == "TAG_FOUND") PulseEmerald else MaterialTheme.colorScheme.onSurface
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
                    // Quick Serial Command Chips
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("rfid read", "scan", "info", "help").forEach { preset ->
                            AssistChip(
                                onClick = { serialCmd = preset },
                                label = { SingleLineText(preset) }
                            )
                        }
                    }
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
                            enabled = !isBusy && serialCmd.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    isBusy = true
                                    busyLabel = "Enviando \"$serialCmd\" via USB-C..."
                                    CardPuterAdvBridge.sendUsbSerialCommand(context, serialCmd).fold(
                                        onSuccess = { resp ->
                                            appendLog("USB-C OK ($serialCmd)", resp)
                                            CardPuterAdvBridge.extractCardFromBridgeOutput(resp)?.let {
                                                detectedBridgeCard = it
                                            }
                                        },
                                        onFailure = { err ->
                                            appendLog("USB-C Erro", err.message ?: "Falha USB-C")
                                        }
                                    )
                                    isBusy = false
                                    busyLabel = ""
                                }
                            },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isBusy && busyLabel.contains("USB-C")) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            SingleLineText("Enviar USB-C")
                        }
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = {
                                val dev = CardPuterAdvBridge.findConnectedUsbCardPuter(context)
                                if (dev != null) {
                                    appendLog(
                                        "USB Detectado",
                                        "${dev.productName ?: "ESP32-S3"} (VID=0x%04X PID=0x%04X)".format(dev.vendorId, dev.productId)
                                    )
                                } else {
                                    appendLog("USB", "Nenhum ESP32-S3 conectado na porta USB-C no momento.")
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
                        onValueChange = { next ->
                            wifiIp = next
                            prefs.edit().putString("last_ip", next.trim()).apply()
                        },
                        label = { SingleLineText("IP do CardPuter Adv (salvo)") },
                        placeholder = { SingleLineText("192.168.4.1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !isBusy && wifiIp.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val targetIp = wifiIp.trim()
                                    prefs.edit().putString("last_ip", targetIp).apply()
                                    isBusy = true
                                    busyLabel = "Consultando CardPuter em $targetIp..."
                                    CardPuterAdvBridge.sendHttpBridgeCommand(targetIp, "/api/nfc/scan").fold(
                                        onSuccess = { resp ->
                                            appendLog("Wi-Fi Scan OK", resp)
                                            CardPuterAdvBridge.extractCardFromBridgeOutput(resp)?.let {
                                                detectedBridgeCard = it
                                            }
                                        },
                                        onFailure = { err ->
                                            appendLog("Wi-Fi Erro", err.message ?: "Falha na consulta HTTP")
                                        }
                                    )
                                    isBusy = false
                                    busyLabel = ""
                                }
                            },
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isBusy && busyLabel.contains("Consultando")) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(6.dp))
                            }
                            SingleLineText("Ler via Wi-Fi")
                        }
                        OutlinedButton(
                            enabled = !isBusy && wifiIp.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    val targetIp = wifiIp.trim()
                                    prefs.edit().putString("last_ip", targetIp).apply()
                                    isBusy = true
                                    busyLabel = "Testando Ping em $targetIp..."
                                    CardPuterAdvBridge.sendHttpBridgeCommand(targetIp, "/").fold(
                                        onSuccess = { resp ->
                                            appendLog("Ping OK", "CardPuter acessível em $targetIp (${resp.length} B)")
                                        },
                                        onFailure = { err ->
                                            appendLog("Ping Erro", err.message ?: "Sem resposta de $targetIp")
                                        }
                                    )
                                    isBusy = false
                                    busyLabel = ""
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

        // Detected Card 1-Tap Save Banner (from USB-C or Wi-Fi response)
        detectedBridgeCard?.let { detected ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = PulseEmerald.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.50f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PulseEmerald, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText("Tag detectada pelo CardPuter!", style = MaterialTheme.typography.titleSmall, color = PulseEmerald)
                                Text(
                                    "${detected.tagType.label} • UID ${detected.uidHex}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { detectedBridgeCard = null }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", modifier = Modifier.size(16.dp))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onImportCardToVault(detected)
                                    appendLog("Salvo na Carteira", "${detected.name} (${detected.uidHex}) enviado para a Carteira do Chameleon.")
                                    Toast.makeText(context, "Tag salva na Carteira!", Toast.LENGTH_SHORT).show()
                                    detectedBridgeCard = null
                                },
                                contentPadding = CompactButtonPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Salvar na Carteira")
                            }
                            OutlinedButton(
                                onClick = { copyToClipboard(context, "UID CardPuter", detected.uidHex) },
                                contentPadding = CompactButtonPadding
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                SingleLineText("UID")
                            }
                        }
                    }
                }
            }
        }

        // Live Console History Output with Copy & Clear
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SingleLineText(
                            text = "Console (${consoleLogs.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { copyToClipboard(context, "Console CardPuter", consoleLogs.joinToString("\n\n")) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineText("Copiar")
                            }
                            TextButton(
                                onClick = { consoleLogs = emptyList() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, null, tint = PulseCoral, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineText("Limpar", color = PulseCoral)
                            }
                        }
                    }
                    if (consoleLogs.isEmpty()) {
                        Text(
                            "Console limpo. Envie um comando USB-C ou Wi-Fi acima.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        consoleLogs.take(8).forEachIndexed { idx, entry ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Text(
                                text = entry,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Flipper / Bruce `.nfc` Importer & Exporter (with SAF Open / Save!)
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
                    io.github.leandromeda.nfcpulse.ui.components.DittoNfcFileTransferAnimation(
                        isSuccess = consoleLogs.firstOrNull()?.contains(".nfc") == true,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text(
                        "Na prática: como trocar arquivos de cartão entre o microSD do CardPuter Adv, o NFCitto e os 8 slots do Chameleon Ultra.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { runCatching { openNfcLauncher.launch(arrayOf("*/*")) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        SingleLineText("Abrir arquivo .nfc do aparelho")
                    }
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
                                    appendLog("Importado .nfc", "${card.name} • ${card.tagType.label} • UID ${card.uidHex}")
                                    Toast.makeText(context, "Cartão importado para a Carteira!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = { err ->
                                    appendLog("Erro .nfc", err.message ?: "Formato inválido")
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SingleLineText("Importar .nfc para Carteira")
                    }

                    if (savedChameleonCards.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Exportar cartões (${savedChameleonCards.size}) para .nfc:",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (savedChameleonCards.size > 4) {
                                TextButton(
                                    onClick = { showAllExportCards = !showAllExportCards },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    SingleLineText(if (showAllExportCards) "Mostrar menos" else "Ver todos (${savedChameleonCards.size})")
                                }
                            }
                        }
                        val visibleCards = if (showAllExportCards) savedChameleonCards else savedChameleonCards.take(4)
                        visibleCards.forEach { card ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SingleLineText(card.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("${card.tagType.label} • ${card.uidHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val exported = CardPuterAdvBridge.exportToBruceFlipperNfc(card)
                                                pendingSaveNfcContent = exported
                                                val safeFile = card.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "cartao" } + ".nfc"
                                                runCatching { createNfcLauncher.launch(safeFile) }.onFailure {
                                                    copyToClipboard(context, "Arquivo .nfc", exported)
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            SingleLineText("Salvar .nfc")
                                        }
                                        TextButton(
                                            onClick = {
                                                val exported = CardPuterAdvBridge.exportToBruceFlipperNfc(card)
                                                copyToClipboard(context, "Arquivo .nfc", exported)
                                                appendLog("Copiado .nfc", "${card.name}.nfc pronto para /BruceRFID/.")
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            SingleLineText("Copiar")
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
}

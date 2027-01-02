package io.github.leandromeda.nfcpulse.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonButtonAction
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonButtonType
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareRelease
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFrequency
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSlotState
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonWriteMode
import io.github.leandromeda.nfcpulse.ui.components.ChameleonMascotAnimation
import io.github.leandromeda.nfcpulse.ui.components.ChameleonSlotLedBar
import io.github.leandromeda.nfcpulse.ui.components.ChameleonSlotPalette
import io.github.leandromeda.nfcpulse.ui.components.ChameleonSniffEyeAnimation
import io.github.leandromeda.nfcpulse.ui.components.ChameleonTongueScanAnimation
import io.github.leandromeda.nfcpulse.ui.components.CompactButtonPadding
import io.github.leandromeda.nfcpulse.ui.components.DittoEmptySearchAnimation
import io.github.leandromeda.nfcpulse.ui.components.FeedbackBanner
import io.github.leandromeda.nfcpulse.ui.components.SectionHeader
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal
import io.github.leandromeda.nfcpulse.ui.viewmodel.ChameleonViewModel

@Composable
fun ChameleonScreen(viewModel: ChameleonViewModel) {
    val context = LocalContext.current
    val isConnected by viewModel.isConnected.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val isScanningBle by viewModel.isScanningBle.collectAsState()
    val discovered by viewModel.discoveredDevices.collectAsState()
    val info by viewModel.deviceInfo.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val emuCfg by viewModel.emulatorConfig.collectAsState()
    val hwSettings by viewModel.hardwareSettings.collectAsState()
    val lastScan by viewModel.lastScanResult.collectAsState()
    val lastMf1Dump by viewModel.lastMf1Dump.collectAsState()
    val mf1Progress by viewModel.mf1OperationProgress.collectAsState()
    val savedCards by viewModel.savedCards.collectAsState()
    val mfkeyEntries by viewModel.mfkey32Entries.collectAsState()
    val sniffLog by viewModel.sniffLog.collectAsState()
    val hfFieldOn by viewModel.hfFieldOn.collectAsState()
    val rawConsoleLog by viewModel.rawConsoleLog.collectAsState()
    val valueBlockInfo by viewModel.valueBlockInfo.collectAsState()
    val keyDictionaries by viewModel.keyDictionaries.collectAsState()
    val selectedDictId by viewModel.selectedDictionaryId.collectAsState()
    val lfSignalAnalysis by viewModel.lfSignalAnalysis.collectAsState()
    val authTraceReport by viewModel.authTraceReport.collectAsState()
    val gen4ConfigSummary by viewModel.gen4ConfigSummary.collectAsState()
    val firmwareState by viewModel.firmwareState.collectAsState()
    val feedback by viewModel.feedback.collectAsState()

    var subTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedLfProtocol by rememberSaveable { mutableStateOf(ChameleonTagType.EM410X) }

    // Dialog & UX states
    var renameDialogFreq by remember { mutableStateOf<ChameleonFrequency?>(null) }
    var pickTagTypeFreq by remember { mutableStateOf<ChameleonFrequency?>(null) }
    var showNewCardDialog by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<ChameleonSavedCard?>(null) }
    var confirmDeleteCard by remember { mutableStateOf<ChameleonSavedCard?>(null) }
    var confirmClearSlotFreq by remember { mutableStateOf<ChameleonFrequency?>(null) }
    var slotPickerCard by remember { mutableStateOf<ChameleonSavedCard?>(null) }
    var vaultSearch by rememberSaveable { mutableStateOf("") }
    var vaultFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Todos, 1=HF, 2=LF
    var expandSniffLog by remember { mutableStateOf(false) }
    var showSaveScanDialog by remember { mutableStateOf(false) }
    var showSaveDumpDialog by remember { mutableStateOf(false) }
    var magicWriteTarget by remember { mutableStateOf<Triple<String, ChameleonTagType, Map<Int, String>>?>(null) }
    var t5577WriteCard by remember { mutableStateOf<Pair<ChameleonTagType, String>?>(null) }
    var showFactoryResetDialog by remember { mutableStateOf(false) }
    var pendingFlashRelease by remember { mutableStateOf<ChameleonFirmwareRelease?>(null) }
    var showDfuRecoveryDialog by remember { mutableStateOf(false) }
    var pendingBleAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val blePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            val action = pendingBleAction
            pendingBleAction = null
            action?.invoke() ?: viewModel.startBleScan()
        }
    }

    fun withBlePermissions(action: () -> Unit) {
        pendingBleAction = action
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        blePermissionsLauncher.launch(perms)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        FeedbackBanner(
            feedback = feedback,
            onDismiss = { viewModel.clearFeedback() },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Always-visible DFU Progress / Result Banner (stays visible even when bootloader disconnects normal BLE)
        when (val fw = firmwareState) {
            is ChameleonFirmwareState.Flashing -> {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, PulseTeal.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        io.github.leandromeda.nfcpulse.ui.components.DittoChameleonDfuAnimation(
                            mode = "FLASHING",
                            progress = fw.progressPercent / 100f,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SystemUpdateAlt, null, tint = PulseTeal, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("Atualizando Firmware (DFU)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("${fw.progressPercent}%", style = MaterialTheme.typography.labelLarge, color = PulseTeal, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (fw.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        Text(fw.stage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Mantenha o Chameleon próximo e não feche o aplicativo durante a gravação.",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseAmber
                        )
                    }
                }
            }
            is ChameleonFirmwareState.Success -> {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        io.github.leandromeda.nfcpulse.ui.components.DittoChameleonDfuAnimation(
                            mode = "SUCCESS",
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PulseEmerald, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            SingleLineText("Firmware Atualizado!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.dismissFirmwareState() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(fw.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!isConnected) {
                            Button(
                                onClick = {
                                    viewModel.dismissFirmwareState()
                                    withBlePermissions { viewModel.startBleScan() }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Reconectar Chameleon")
                            }
                        }
                    }
                }
            }
            is ChameleonFirmwareState.Error -> {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, PulseCoral.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        io.github.leandromeda.nfcpulse.ui.components.DittoChameleonDfuAnimation(
                            mode = "ERROR",
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = PulseCoral, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SingleLineText("Erro no Firmware / DFU", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PulseCoral)
                                Spacer(Modifier.height(2.dp))
                                Text(fw.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.dismissFirmwareState() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "Fechar", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        if (isBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
        }

        if (!isConnected) {
            // Friendly Onboarding & Connection Hub
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ChameleonMascotAnimation(
                                isConnected = false,
                                isReaderMode = false,
                                activeSlot = 0,
                                size = 152.dp
                            )
                            Spacer(Modifier.height(6.dp))
                            SingleLineText("Chameleon Ultra & Lite", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Controle os 8 slots HF/LF, clone cartões 13.56 MHz e 125 kHz (T5577), capture nonces MFKey32, faça sniffing e atualize o firmware oficial — tudo com uma experiência simples e visual.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { withBlePermissions { viewModel.startBleScan() } },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                SingleLineText(if (isScanningBle) "Procurando BLE..." else "Conectar via Bluetooth")
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Conexão automática: se apenas 1 Chameleon for detectado no BLE, ele conecta na hora.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.connectUsb() },
                                    contentPadding = CompactButtonPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Usb, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("USB-C OTG")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.connectSimulator() },
                                    contentPadding = CompactButtonPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("Modo Demo")
                                }
                            }
                        }
                    }
                }

                if (isScanningBle) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Escaneando Chameleon Ultra/Lite próximos...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (discovered.isNotEmpty()) {
                    item {
                        SingleLineText("Dispositivos (${discovered.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(discovered, key = { it.address }) { dev ->
                        Surface(
                            onClick = { viewModel.connectBle(dev.address) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Bluetooth, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    SingleLineText(dev.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${dev.address} • Sinal ${dev.rssi} dBm", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                }
                                SingleLineText("Conectar", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SystemUpdateAlt, null, tint = PulseAmber, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                SingleLineText("Recuperação DFU", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            }
                            Text(
                                "Seu Chameleon já está em modo Bootloader/DFU (LEDs travados ou atualização interrompida)? Baixe e regrave o firmware oficial diretamente via BLE ou USB-C.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showDfuRecoveryDialog = true },
                                enabled = firmwareState !is ChameleonFirmwareState.Flashing,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                SingleLineText("Restaurar via Modo DFU")
                            }
                        }
                    }
                }
            }
        } else {
            // CONNECTED CHAMELEON ULTRA DASHBOARD
            val currentSlot = slots.getOrNull(info.activeSlot) ?: ChameleonSlotState(info.activeSlot)
            val slotAccent = ChameleonSlotPalette[info.activeSlot.coerceIn(0, 7)]

            // Compact Connected Header with Animated Color-Shifting Chameleon (Responsive 2-row layout)
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, slotAccent.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChameleonMascotAnimation(
                            isConnected = true,
                            isReaderMode = info.isReaderMode,
                            activeSlot = info.activeSlot,
                            size = 56.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SingleLineText(
                                text = info.modelName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            SingleLineText(
                                text = "FW ${info.firmwareVersion} • ${info.transportName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setReaderMode(!info.isReaderMode) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                if (info.isReaderMode) Icons.Rounded.CreditCard else Icons.Rounded.Radar,
                                contentDescription = "Alternar Emulador/Leitor",
                                tint = if (info.isReaderMode) PulseAmber else slotAccent
                            )
                        }
                        IconButton(
                            onClick = { viewModel.disconnect() },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = "Desconectar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Horizontal Status Pills Row (Slot / Mode + Battery + Refresh)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (info.isReaderMode) PulseAmber.copy(alpha = 0.18f) else slotAccent.copy(alpha = 0.18f)
                        ) {
                            SingleLineText(
                                text = if (info.isReaderMode) "MODO LEITOR" else "SLOT ${info.activeSlot + 1} ATIVO",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (info.isReaderMode) PulseAmber else slotAccent
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, null, tint = PulseEmerald, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                SingleLineText(
                                    text = if (info.batteryVoltageMv > 0) "${info.batteryPercent}% (${"%.2f".format(info.batteryVoltageMv / 1000.0)}V)" else "USB / Carregando",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.setReaderMode(!info.isReaderMode) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            SingleLineText(
                                text = if (info.isReaderMode) "Ir p/ Emulador" else "Ir p/ Leitor",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Friendly 5-Section Horizontal Chip Bar (compact, scrollable, clear labels)
            val subTabs = listOf("Slots 1–8", "Ler & Clonar", "Carteira (${savedCards.size})", "Pro & Sniff", "Config")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subTabs.forEachIndexed { idx, title ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { SingleLineText(title) }
                    )
                }
            }

            // Active Sub-Screen Content
            when (subTab) {
                // ==================== 0. 8-SLOT MANAGER ====================
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SingleLineText("Seletor dos 8 Slots (LEDs)", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        ChameleonSlotLedBar(
                            slots = slots,
                            activeSlot = info.activeSlot,
                            onSelectSlot = { viewModel.activateSlot(it) }
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Ponto Turquesa = HF 13.56 MHz ativo • Ponto Âmbar = LF 125 kHz ativo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // HF Slot Card
                    item {
                        SlotFrequencyCard(
                            slotIndex = info.activeSlot,
                            frequency = ChameleonFrequency.HF,
                            enabled = currentSlot.hfEnabled,
                            tagType = currentSlot.hfType,
                            nickname = currentSlot.hfNick,
                            accent = PulseTeal,
                            onToggle = { viewModel.toggleSlotFrequency(info.activeSlot, ChameleonFrequency.HF, it) },
                            onChangeType = { pickTagTypeFreq = ChameleonFrequency.HF },
                            onRename = { renameDialogFreq = ChameleonFrequency.HF },
                            onClear = { confirmClearSlotFreq = ChameleonFrequency.HF }
                        )
                    }

                    // LF Slot Card
                    item {
                        SlotFrequencyCard(
                            slotIndex = info.activeSlot,
                            frequency = ChameleonFrequency.LF,
                            enabled = currentSlot.lfEnabled,
                            tagType = currentSlot.lfType,
                            nickname = currentSlot.lfNick,
                            accent = PulseAmber,
                            onToggle = { viewModel.toggleSlotFrequency(info.activeSlot, ChameleonFrequency.LF, it) },
                            onChangeType = { pickTagTypeFreq = ChameleonFrequency.LF },
                            onRename = { renameDialogFreq = ChameleonFrequency.LF },
                            onClear = { confirmClearSlotFreq = ChameleonFrequency.LF }
                        )
                    }

                    // MIFARE Emulator Advanced Options for Active Slot
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SingleLineText("Emulador • Slot ${info.activeSlot + 1}", style = MaterialTheme.typography.titleMedium)
                                SimpleSwitchRow("Detecção MFKey32", "Captura nonces de leitores para recuperar chaves", emuCfg.detectionEnabled) {
                                    viewModel.updateEmulatorConfig(detection = it)
                                }
                                SimpleSwitchRow("Modo Magic Gen1A", "Responde a comandos backdoor Magic Gen1a", emuCfg.gen1aMode) {
                                    viewModel.updateEmulatorConfig(gen1a = it)
                                }
                                SimpleSwitchRow("Modo Magic Gen2 (CUID)", "Permite gravar Bloco 0 diretamente", emuCfg.gen2Mode) {
                                    viewModel.updateEmulatorConfig(gen2 = it)
                                }
                                SimpleSwitchRow("Anti-Colisão do Bloco 0", "Deriva UID/ATQA/SAK do bloco 0 da memória", emuCfg.useBlock0AntiColl) {
                                    viewModel.updateEmulatorConfig(block0 = it)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SingleLineText("Modo de Escrita no Slot", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ChameleonWriteMode.entries.forEach { wm ->
                                        FilterChip(
                                            selected = emuCfg.writeMode == wm,
                                            onClick = { viewModel.updateEmulatorConfig(writeMode = wm) },
                                            label = { SingleLineText(wm.labelPt) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 1. HF + LF READER & CLONER ====================
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ChameleonTongueScanAnimation(
                                    isScanning = isBusy,
                                    isLfFrequency = lastScan?.frequency == ChameleonFrequency.LF
                                )
                                Spacer(Modifier.height(6.dp))
                                SingleLineText("Leitor Dual-Band (HF + LF)", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Aproxime o cartão ou chaveiro na antena do Chameleon Ultra (HF 13.56 MHz ou LF 125 kHz) e escolha a frequência.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.scanHf14A() },
                                        contentPadding = CompactButtonPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Nfc, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Ler HF 13.56")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.checkSector0MifareKeys() },
                                        contentPadding = CompactButtonPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Key, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Chaves MF1")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.dumpFullMifareClassic() },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PulseEmerald,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = CompactButtonPadding,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Memory, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    SingleLineText("Dump Completo MIFARE Classic (Todos Setores)")
                                }
                                mf1Progress?.let { statusMsg ->
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = PulseTeal.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, PulseTeal.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = PulseTeal
                                            )
                                            Text(
                                                statusMsg,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(10.dp))
                                SingleLineText("Protocolo LF 125 kHz:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.Start))
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        ChameleonTagType.EM410X,
                                        ChameleonTagType.HID_PROX,
                                        ChameleonTagType.VIKING,
                                        ChameleonTagType.PAC,
                                        ChameleonTagType.IO_PROX,
                                        ChameleonTagType.JABLOTRON
                                    ).forEach { lf ->
                                        FilterChip(
                                            selected = selectedLfProtocol == lf,
                                            onClick = { selectedLfProtocol = lf },
                                            label = { SingleLineText(lf.label.substringBefore(" ")) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.scanLfAuto() },
                                        colors = ButtonDefaults.buttonColors(containerColor = PulseAmber, contentColor = MaterialTheme.colorScheme.onTertiary),
                                        contentPadding = CompactButtonPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Auto LF 125k")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.scanLf(selectedLfProtocol) },
                                        contentPadding = CompactButtonPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Radar, null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Ler ${selectedLfProtocol.label.substringBefore(" ")}")
                                    }
                                }
                            }
                        }
                    }

                    lastMf1Dump?.let { dump ->
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, PulseEmerald.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Memory, null, tint = PulseEmerald, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        SingleLineText(
                                            "Dump Completo • ${dump.tagType.label}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PulseEmerald,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = PulseEmerald.copy(alpha = 0.16f)
                                        ) {
                                            SingleLineText(
                                                "${dump.unlockedSectors}/${dump.totalSectors} setores",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PulseEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "UID ${dump.uidHex} • ATQA ${dump.atqaHex} • SAK ${dump.sakHex}\n${dump.blocksHex.size}/${dump.totalBlocks} blocos lidos • ${dump.foundKeysA.size} Key A / ${dump.foundKeysB.size} Key B",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showSaveDumpDialog = true },
                                            enabled = dump.blocksHex.isNotEmpty(),
                                            contentPadding = CompactButtonPadding
                                        ) {
                                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineText("Salvar no Cofre")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                slotPickerCard = ChameleonSavedCard(
                                                    name = "${dump.tagType.label} Dump",
                                                    tagType = dump.tagType,
                                                    uidHex = dump.uidHex,
                                                    atqaHex = dump.atqaHex,
                                                    sakHex = dump.sakHex,
                                                    atsHex = dump.atsHex,
                                                    mf1BlocksHex = dump.blocksHex
                                                )
                                            },
                                            enabled = dump.blocksHex.isNotEmpty(),
                                            contentPadding = CompactButtonPadding
                                        ) {
                                            SingleLineText("Emular no Slot…")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                magicWriteTarget = Triple(
                                                    "${dump.tagType.label} (${dump.uidHex})",
                                                    dump.tagType,
                                                    dump.blocksHex
                                                )
                                            },
                                            enabled = dump.blocksHex.isNotEmpty() && !isBusy,
                                            contentPadding = CompactButtonPadding
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(5.dp))
                                            SingleLineText("Gravar Tag Magic…")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    lastScan?.let { scan ->
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = BorderStroke(1.dp, (if (scan.frequency == ChameleonFrequency.LF) PulseAmber else PulseTeal).copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SingleLineText("Tag Capturada • ${scan.tagType.label}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = scan.uidHex,
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { copyToClipboard(context, "UID Chameleon", scan.uidHex) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar UID", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(scan.extraSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(onClick = { showSaveScanDialog = true }, contentPadding = CompactButtonPadding) {
                                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineText("Salvar")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                slotPickerCard = ChameleonSavedCard(
                                                    name = "${scan.tagType.label} Clone",
                                                    tagType = scan.tagType,
                                                    uidHex = scan.uidHex,
                                                    atqaHex = scan.atqaHex,
                                                    sakHex = scan.sakHex,
                                                    atsHex = scan.atsHex
                                                )
                                            },
                                            contentPadding = CompactButtonPadding
                                        ) {
                                            SingleLineText("Enviar p/ Slot…")
                                        }
                                        if (scan.frequency == ChameleonFrequency.LF) {
                                            OutlinedButton(
                                                onClick = { t5577WriteCard = scan.tagType to scan.uidHex },
                                                contentPadding = CompactButtonPadding
                                            ) {
                                                SingleLineText("Clonar T5577")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 2. SAVED CARDS VAULT ====================
                2 -> {
                    val filteredCards = remember(savedCards, vaultSearch, vaultFilter) {
                        val q = vaultSearch.trim()
                        savedCards.filter { c ->
                            val freqOk = when (vaultFilter) {
                                1 -> c.tagType.frequency == ChameleonFrequency.HF
                                2 -> c.tagType.frequency == ChameleonFrequency.LF
                                else -> true
                            }
                            val queryOk = q.isEmpty() ||
                                c.name.contains(q, ignoreCase = true) ||
                                c.uidHex.contains(q, ignoreCase = true) ||
                                c.tagType.label.contains(q, ignoreCase = true)
                            freqOk && queryOk
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SectionHeader(
                                title = "Carteira HF & LF",
                                subtitle = "Carregue qualquer cartão salvo em qualquer Slot (1–8)",
                                icon = Icons.Rounded.CreditCard,
                                action = {
                                    Button(onClick = { showNewCardDialog = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        SingleLineText("Novo")
                                    }
                                }
                            )
                        }

                        if (savedCards.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = vaultSearch,
                                        onValueChange = { vaultSearch = it },
                                        label = { SingleLineText("Buscar cartão") },
                                        placeholder = { SingleLineText("Nome, UID ou protocolo") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        trailingIcon = {
                                            if (vaultSearch.isNotEmpty()) {
                                                IconButton(onClick = { vaultSearch = "" }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "Limpar", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val hfCount = savedCards.count { it.tagType.frequency == ChameleonFrequency.HF }
                                        val lfCount = savedCards.count { it.tagType.frequency == ChameleonFrequency.LF }
                                        FilterChip(
                                            selected = vaultFilter == 0,
                                            onClick = { vaultFilter = 0 },
                                            label = { SingleLineText("Todos (${savedCards.size})") }
                                        )
                                        FilterChip(
                                            selected = vaultFilter == 1,
                                            onClick = { vaultFilter = 1 },
                                            label = { SingleLineText("HF ($hfCount)") }
                                        )
                                        FilterChip(
                                            selected = vaultFilter == 2,
                                            onClick = { vaultFilter = 2 },
                                            label = { SingleLineText("LF ($lfCount)") }
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredCards.isEmpty()) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DittoEmptySearchAnimation(isVirginTag = false)
                                        SingleLineText(
                                            text = if (savedCards.isEmpty()) "Carteira vazia" else "Nenhum cartão encontrado",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (savedCards.isEmpty())
                                                "Leia uma tag HF/LF em Ler & Clonar, importe um arquivo .nfc do CardPuter ou crie um cartão virtual."
                                            else
                                                "Tente ajustar o termo de busca ou o filtro HF/LF.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (savedCards.isEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { subTab = 1 }, contentPadding = CompactButtonPadding) {
                                                    SingleLineText("Ler Tag")
                                                }
                                                OutlinedButton(onClick = { showNewCardDialog = true }, contentPadding = CompactButtonPadding) {
                                                    SingleLineText("Criar Virtual")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filteredCards, key = { it.id }) { card ->
                                val isLf = card.tagType.frequency == ChameleonFrequency.LF
                                val accent = if (isLf) PulseAmber else PulseTeal
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    SingleLineText(card.name, style = MaterialTheme.typography.titleMedium)
                                                    if (card.mf1BlocksHex.isNotEmpty()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = PulseEmerald.copy(alpha = 0.16f)
                                                        ) {
                                                            SingleLineText(
                                                                "${card.mf1BlocksHex.size} blocos",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = PulseEmerald,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    "${card.tagType.label} • ${card.uidHex}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                    color = accent
                                                )
                                            }
                                            IconButton(onClick = { editingCard = card }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { confirmDeleteCard = card }, modifier = Modifier.size(34.dp)) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Excluir", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { slotPickerCard = card },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                SingleLineText("Emular no Slot…")
                                            }
                                            if (card.mf1BlocksHex.isNotEmpty()) {
                                                OutlinedButton(
                                                    onClick = {
                                                        magicWriteTarget = Triple(card.name, card.tagType, card.mf1BlocksHex)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    SingleLineText("Gravar Magic…")
                                                }
                                            }
                                            if (isLf) {
                                                OutlinedButton(
                                                    onClick = { t5577WriteCard = card.tagType to card.uidHex },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    SingleLineText("Gravar T5577")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 3. PRO TOOLS: MFKEY32, SNIFFERS, T55XX, RAW ====================
                3 -> {
                    var t55Block by remember { mutableStateOf("0") }
                    var t55Data by remember { mutableStateOf("000880E0") }
                    var t55Pwd by remember { mutableStateOf("20206666") }
                    var rawCmdId by remember { mutableStateOf("1000") }
                    var rawPayload by remember { mutableStateOf("") }
                    var isRawHf14a by remember { mutableStateOf(false) }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // MFKey32 + Sniffers Hero Card
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ChameleonSniffEyeAnimation(isActive = emuCfg.detectionEnabled || hfFieldOn || isBusy, size = 104.dp)
                                    Spacer(Modifier.height(6.dp))
                                    SingleLineText("MFKey32, Sniffers & RF", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Na prática: como escutar o cumprimento secreto entre uma fechadura e um crachá para descobrir a chave (MFKey32) ou monitorar sinais HF/LF ao vivo.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.fetchMfkey32() },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineText("MFKey32")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.toggleHfField(!hfFieldOn) },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            SingleLineText(if (hfFieldOn) "Campo: ON" else "Campo: OFF")
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.runHfSniffer() },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            SingleLineText("Sniffer HF 14A")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.runLfSniffer() },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            SingleLineText("Sniffer LF 125k")
                                        }
                                    }
                                }
                            }
                        }

                        if (mfkeyEntries.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SingleLineText("Nonces MFKey32 (${mfkeyEntries.size})", style = MaterialTheme.typography.titleMedium)
                                    OutlinedButton(
                                        onClick = {
                                            val allLines = mfkeyEntries.joinToString("\n") { e ->
                                                "mfkey32v2 ${e.uidHex} ${e.ntHex} ${e.nrHex} ${e.arHex}"
                                            }
                                            copyToClipboard(context, "Todos Nonces MFKey32", allLines)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        SingleLineText("Copiar Todos")
                                    }
                                }
                            }
                            items(mfkeyEntries) { e ->
                                val line = "mfkey32v2 ${e.uidHex} ${e.ntHex} ${e.nrHex} ${e.arHex}"
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            SingleLineText("Bloco ${e.block} • Key ${e.keyType} • UID ${e.uidHex}", style = MaterialTheme.typography.labelMedium, color = PulseEmerald)
                                            Text("NT=${e.ntHex} NR=${e.nrHex} AR=${e.arHex}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                        }
                                        IconButton(onClick = { copyToClipboard(context, "MFKey32", line) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar MFKey32", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        if (sniffLog.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SingleLineText("Log do Sniffer (${sniffLog.size})", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(
                                            onClick = { copyToClipboard(context, "Log do Sniffer", sniffLog.joinToString("\n")) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { SingleLineText("Copiar") }
                                        TextButton(
                                            onClick = { viewModel.clearSniffLog() },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) { SingleLineText("Limpar", color = PulseCoral) }
                                    }
                                }
                            }
                            val visibleLogs = if (expandSniffLog) sniffLog else sniffLog.take(6)
                            items(visibleLogs) { logLine ->
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Text(logLine, modifier = Modifier.fillMaxWidth().padding(10.dp), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                }
                            }
                            if (sniffLog.size > 6) {
                                item {
                                    TextButton(
                                        onClick = { expandSniffLog = !expandSniffLog },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        SingleLineText(
                                            if (expandSniffLog) "Recolher log" else "Ver todos (${sniffLog.size} linhas)"
                                        )
                                    }
                                }
                            }
                        }

                        // T55xx Block Editor & Password Cleaner
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SingleLineText("Editor & Senha T5577", style = MaterialTheme.typography.titleMedium)
                                    io.github.leandromeda.nfcpulse.ui.components.DittoT5577FobAnimation(
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = t55Block,
                                            onValueChange = { t55Block = it.filter(Char::isDigit).take(1) },
                                            label = { SingleLineText("Bloco") },
                                            placeholder = { SingleLineText("0-7") },
                                            modifier = Modifier.weight(0.35f),
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = t55Data,
                                            onValueChange = { t55Data = it.uppercase().take(8) },
                                            label = { SingleLineText("Dados (4B Hex)") },
                                            placeholder = { SingleLineText("000880E0") },
                                            modifier = Modifier.weight(0.65f),
                                            singleLine = true
                                        )
                                    }
                                    OutlinedTextField(
                                        value = t55Pwd,
                                        onValueChange = { t55Pwd = it.uppercase().take(8) },
                                        label = { SingleLineText("Senha T5577") },
                                        placeholder = { SingleLineText("Padrão: 20206666") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.writeT55xxBlock(t55Block.toIntOrNull() ?: 0, t55Data, t55Pwd) },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Memory, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineText("Gravar Bloco")
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.cleanT55xxPassword(t55Pwd) },
                                            contentPadding = CompactButtonPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            SingleLineText("Limpar Senha")
                                        }
                                    }
                                }
                            }
                        }

                        // 1. Live Value Blocks (MIFARE Classic)
                        item {
                            LiveValueBlocksCard(
                                valueBlockInfo = valueBlockInfo,
                                onReadBlock = { blk, keyB, key -> viewModel.readMifareValueBlock(blk, keyB, key) },
                                onWriteValue = { blk, keyB, key, value, backup ->
                                    viewModel.writeMifareValueBlock(blk, keyB, key, value, backup)
                                }
                            )
                        }

                        // 2. Dictionary Download & Key Manager
                        item {
                            KeyDictionariesCard(
                                dictionaries = keyDictionaries,
                                selectedDictionaryId = selectedDictId,
                                onSelectDictionary = { viewModel.selectKeyDictionary(it) },
                                onDownloadDictionary = { title, url -> viewModel.downloadKeyDictionary(title, url) },
                                onImportDictionary = { name, raw -> viewModel.importCustomDictionary(name, raw) },
                                onDeleteDictionary = { viewModel.deleteKeyDictionary(it) }
                            )
                        }

                        // 3. LF Signal Analysis (125 kHz Oscilloscope)
                        item {
                            LfSignalAnalysisCard(
                                analysis = lfSignalAnalysis,
                                onCaptureLfSignal = { viewModel.runLfSniffer() }
                            )
                        }

                        // 4. Active Authentication Trace
                        item {
                            ActiveAuthTraceCard(
                                report = authTraceReport,
                                onRunTrace = { blk, keyB, key -> viewModel.runActiveAuthTrace(blk, keyB, key) }
                            )
                        }

                        // 5. MIFARE Classic Gen4 (Magic Card Configurator)
                        item {
                            MifareGen4ConfigCard(
                                configSummary = gen4ConfigSummary,
                                onReadConfig = { pwd -> viewModel.readGen4Config(pwd) },
                                onApplyConfig = { pwd, profile, shadow ->
                                    viewModel.applyGen4Config(pwd, profile, shadow)
                                }
                            )
                        }

                        // Raw Binary / HF 14A Command Console
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SingleLineText("Console de Comandos", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(selected = !isRawHf14a, onClick = { isRawHf14a = false }, label = { SingleLineText("CMD Firmware") })
                                        FilterChip(selected = isRawHf14a, onClick = { isRawHf14a = true }, label = { SingleLineText("HF 14A Raw") })
                                    }
                                    if (!isRawHf14a) {
                                        OutlinedTextField(
                                            value = rawCmdId,
                                            onValueChange = { rawCmdId = it.filter(Char::isDigit) },
                                            label = { SingleLineText("ID do Comando") },
                                            placeholder = { SingleLineText("Ex: 1000=Ver, 1025=Bat") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    OutlinedTextField(
                                        value = rawPayload,
                                        onValueChange = { rawPayload = it.uppercase() },
                                        label = { SingleLineText(if (isRawHf14a) "Frame 14A (Hex)" else "Payload Hex") },
                                        placeholder = { SingleLineText(if (isRawHf14a) "Ex: 26 ou 3000" else "Opcional") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = { viewModel.sendRawCommand(rawCmdId.toIntOrNull() ?: 1000, rawPayload, isRawHf14a) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Terminal, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        SingleLineText("Executar Comando")
                                    }
                                    rawConsoleLog.take(5).forEach { line ->
                                        Text(line, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 4. HARDWARE SETTINGS & MAINTENANCE ====================
                4 -> {
                    var pinDraft by remember(hwSettings.blePin) { mutableStateOf(hwSettings.blePin) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SingleLineText("Animação dos LEDs", style = MaterialTheme.typography.titleMedium)
                                    io.github.leandromeda.nfcpulse.ui.components.ChameleonLedModePreviewAnimation(
                                        mode = hwSettings.animationMode
                                    )
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ChameleonAnimationMode.entries.forEach { m ->
                                            FilterChip(
                                                selected = hwSettings.animationMode == m,
                                                onClick = { viewModel.setAnimationMode(m) },
                                                label = { SingleLineText(m.labelPt) }
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    SingleLineText("Botões Físicos A e B", style = MaterialTheme.typography.titleMedium)
                                    ButtonActionPickerRow("Botão A (Curto)", hwSettings.buttonAShort) { viewModel.setButtonAction(ChameleonButtonType.A, false, it) }
                                    ButtonActionPickerRow("Botão A (Longo)", hwSettings.buttonALong) { viewModel.setButtonAction(ChameleonButtonType.A, true, it) }
                                    ButtonActionPickerRow("Botão B (Curto)", hwSettings.buttonBShort) { viewModel.setButtonAction(ChameleonButtonType.B, false, it) }
                                    ButtonActionPickerRow("Botão B (Longo)", hwSettings.buttonBLong) { viewModel.setButtonAction(ChameleonButtonType.B, true, it) }
                                }
                            }
                        }

                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SingleLineText("Bluetooth & Energia", style = MaterialTheme.typography.titleMedium)
                                    SimpleSwitchRow("Exigir Pareamento BLE", "Solicita PIN de 6 dígitos ao parear novos aparelhos", hwSettings.blePairingEnabled) {
                                        viewModel.setBlePairing(it)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = pinDraft,
                                            onValueChange = { pinDraft = it.filter(Char::isDigit).take(6) },
                                            label = { SingleLineText("PIN BLE (6 dígitos)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            enabled = pinDraft.length == 6,
                                            onClick = { viewModel.setBlePin(pinDraft) },
                                            contentPadding = CompactButtonPadding
                                        ) { SingleLineText("Salvar") }
                                    }
                                    OutlinedButton(onClick = { viewModel.clearBleBonds() }, modifier = Modifier.fillMaxWidth()) {
                                        SingleLineText("Limpar Pareados BLE")
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    SingleLineText("Hibernação (Sleep: ${hwSettings.sleepTimeoutSec}s)", style = MaterialTheme.typography.labelMedium)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(15, 30, 60, 120).forEach { sec ->
                                            FilterChip(selected = hwSettings.sleepTimeoutSec == sec, onClick = { viewModel.setSleepTimeout(sec) }, label = { SingleLineText("${sec}s") })
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SingleLineText("Firmware & Manutenção", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Instalado: FW ${info.firmwareVersion} (${info.modelName})\nChip ID: ${info.chipId.ifBlank { "—" }} • BLE MAC: ${info.bleAddress.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Verifica e grava o firmware oficial do repositório RfidResearchGroup/ChameleonUltra direto pelo protocolo Nordic DFU (BLE ou USB-C).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { viewModel.checkFirmwareUpdates() },
                                        enabled = firmwareState !is ChameleonFirmwareState.Checking && firmwareState !is ChameleonFirmwareState.Flashing,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (firmwareState is ChameleonFirmwareState.Checking) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            Spacer(Modifier.width(8.dp))
                                            SingleLineText("Consultando GitHub...")
                                        } else {
                                            Icon(Icons.Rounded.SystemUpdateAlt, null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(8.dp))
                                            SingleLineText("Verificar Firmware")
                                        }
                                    }

                                    if (firmwareState is ChameleonFirmwareState.Checked) {
                                        val checked = firmwareState as ChameleonFirmwareState.Checked
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                (if (checked.updateAvailable) PulseAmber else PulseEmerald).copy(alpha = 0.55f)
                                            )
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        if (checked.updateAvailable) Icons.Rounded.Download else Icons.Rounded.CheckCircle,
                                                        null,
                                                        tint = if (checked.updateAvailable) PulseAmber else PulseEmerald,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        if (checked.updateAvailable) "Nova versão oficial disponível!" else "Seu Chameleon já está na versão estável mais recente!",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (checked.updateAvailable) PulseAmber else PulseEmerald,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                checked.latestStable?.let { stable ->
                                                    Text(
                                                        "Estável: ${stable.tagName} (${stable.assetName} • ${stable.sizeBytes / 1024} KB)",
                                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                                    )
                                                    Button(
                                                        onClick = { pendingFlashRelease = stable },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        SingleLineText(if (checked.updateAvailable) "Atualizar p/ ${stable.tagName}" else "Reinstalar ${stable.tagName}")
                                                    }
                                                }
                                                checked.latestDev?.let { dev ->
                                                    OutlinedButton(
                                                        onClick = { pendingFlashRelease = dev },
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        SingleLineText("Instalar Dev (${dev.tagName})")
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    OutlinedButton(onClick = { viewModel.refreshAllState() }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Ressincronizar Dispositivo")
                                    }
                                    OutlinedButton(onClick = { viewModel.enterBootloaderDfu() }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.SystemUpdateAlt, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Modo DFU Manual")
                                    }
                                    OutlinedButton(onClick = { viewModel.resetSettings() }, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Resetar Configurações")
                                    }
                                    Button(
                                        onClick = { showFactoryResetDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Warning, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        SingleLineText("Reset de Fábrica")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== DIALOGS ====================

    renameDialogFreq?.let { freq ->
        val slot = slots.getOrNull(info.activeSlot)
        var text by remember { mutableStateOf(if (freq == ChameleonFrequency.HF) slot?.hfNick.orEmpty() else slot?.lfNick.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renameDialogFreq = null },
            title = { SingleLineText("Renomear Slot ${info.activeSlot + 1} (${freq.labelPt})") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(32) },
                    label = { SingleLineText("Apelido (até 32 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameSlot(info.activeSlot, freq, text)
                    renameDialogFreq = null
                }) { SingleLineText("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renameDialogFreq = null }) { SingleLineText("Cancelar") } }
        )
    }

    pickTagTypeFreq?.let { freq ->
        val choices = if (freq == ChameleonFrequency.HF) ChameleonTagType.hfTypes else ChameleonTagType.lfTypes
        AlertDialog(
            onDismissRequest = { pickTagTypeFreq = null },
            title = { SingleLineText("Tipo • Slot ${info.activeSlot + 1} (${freq.labelPt})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    choices.forEach { t ->
                        Surface(
                            onClick = {
                                viewModel.setSlotTagType(info.activeSlot, t)
                                pickTagTypeFreq = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            SingleLineText(t.label, modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickTagTypeFreq = null }) { SingleLineText("Fechar") } }
        )
    }

    if (showSaveScanDialog) {
        var name by remember { mutableStateOf(lastScan?.tagType?.label ?: "Meu Cartão") }
        AlertDialog(
            onDismissRequest = { showSaveScanDialog = false },
            title = { SingleLineText("Salvar Cartão") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { SingleLineText("Nome do cartão") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveLastScanToVault(name)
                    showSaveScanDialog = false
                }) { SingleLineText("Salvar") }
            },
            dismissButton = { TextButton(onClick = { showSaveScanDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    if (showNewCardDialog || editingCard != null) {
        val initial = editingCard
        var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
        var uid by remember(initial?.id) { mutableStateOf(initial?.uidHex ?: "04:A1:B2:C3") }
        var type by remember(initial?.id) { mutableStateOf(initial?.tagType ?: ChameleonTagType.MIFARE_1K) }
        val cardTypes = remember {
            listOf(
                ChameleonTagType.MIFARE_1K,
                ChameleonTagType.MIFARE_4K,
                ChameleonTagType.NTAG_215,
                ChameleonTagType.EM410X,
                ChameleonTagType.HID_PROX,
                ChameleonTagType.VIKING
            )
        }
        AlertDialog(
            onDismissRequest = {
                showNewCardDialog = false
                editingCard = null
            },
            title = { SingleLineText(if (initial != null) "Editar Cartão" else "Criar Cartão Virtual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { SingleLineText("Nome") },
                        placeholder = { SingleLineText("Ex: Portaria") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cardTypes.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { SingleLineText(t.label.substringBefore(" ")) })
                        }
                    }
                    OutlinedTextField(
                        value = uid,
                        onValueChange = { uid = it.uppercase() },
                        label = { SingleLineText("UID / ID (Hex)") },
                        placeholder = { SingleLineText("04:A1:B2:C3") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val saved = if (initial != null) {
                        initial.copy(
                            name = name.ifBlank { type.label },
                            tagType = type,
                            uidHex = uid
                        )
                    } else {
                        ChameleonSavedCard(
                            name = name.ifBlank { type.label },
                            tagType = type,
                            uidHex = uid
                        )
                    }
                    viewModel.saveCard(saved)
                    showNewCardDialog = false
                    editingCard = null
                }) { SingleLineText(if (initial != null) "Salvar" else "Criar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showNewCardDialog = false
                    editingCard = null
                }) { SingleLineText("Cancelar") }
            }
        )
    }

    confirmDeleteCard?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteCard = null },
            title = { SingleLineText("Excluir Cartão?") },
            text = {
                Text(
                    "Remover \"${target.name}\" (${target.tagType.label} • ${target.uidHex}) da Carteira?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        viewModel.deleteSavedCard(target.id)
                        confirmDeleteCard = null
                    }
                ) { SingleLineText("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCard = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    confirmClearSlotFreq?.let { freq ->
        AlertDialog(
            onDismissRequest = { confirmClearSlotFreq = null },
            title = { SingleLineText("Limpar Slot ${info.activeSlot + 1} (${freq.labelPt})?") },
            text = {
                Text(
                    "Os dados emulados em ${freq.labelPt} no Slot ${info.activeSlot + 1} serão apagados do Chameleon. Cartões salvos na Carteira não são afetados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        viewModel.clearSlotFrequency(info.activeSlot, freq)
                        confirmClearSlotFreq = null
                    }
                ) { SingleLineText("Limpar Slot") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSlotFreq = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    if (showSaveDumpDialog) {
        val dump = lastMf1Dump
        var cardName by remember(dump?.uidHex) { mutableStateOf("${dump?.tagType?.label ?: "MIFARE"} Dump") }
        AlertDialog(
            onDismissRequest = { showSaveDumpDialog = false },
            title = { SingleLineText("Salvar Dump na Carteira") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Salva o UID + todos os ${dump?.blocksHex?.size ?: 0} blocos lidos na Carteira (também exportável em .nfc completo para CardPuter Adv / Flipper).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = cardName,
                        onValueChange = { cardName = it },
                        label = { SingleLineText("Nome do cartão / chave") },
                        placeholder = { SingleLineText("Ex: Portaria Principal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveLastMf1DumpToVault(cardName)
                    showSaveDumpDialog = false
                }) { SingleLineText("Salvar Dump") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDumpDialog = false }) { SingleLineText("Cancelar") }
            }
        )
    }

    magicWriteTarget?.let { (label, tagType, blocksHex) ->
        var selectedMode by remember { mutableStateOf(io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode.GEN2_CUID) }
        var keyOrPwd by remember(selectedMode) {
            mutableStateOf(
                if (selectedMode == io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode.GEN4_MAGIC) "00000000"
                else "FFFFFFFFFFFF"
            )
        }
        AlertDialog(
            onDismissRequest = { magicWriteTarget = null },
            title = { SingleLineText("Gravar Dump em Tag Magic") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Origem: $label • ${blocksHex.size} blocos (${tagType.label}).\nEncoste uma tag Magic virgem ou regravável na antena HF do Chameleon Ultra antes de gravar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode.entries.forEach { m ->
                            FilterChip(
                                selected = selectedMode == m,
                                onClick = { selectedMode = m },
                                label = { SingleLineText(m.labelPt) }
                            )
                        }
                    }
                    Text(
                        selectedMode.descPt,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = keyOrPwd,
                        onValueChange = {
                            val maxLen = if (selectedMode == io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode.GEN4_MAGIC) 8 else 12
                            keyOrPwd = it.uppercase().filter { c -> c in '0'..'9' || c in 'A'..'F' }.take(maxLen)
                        },
                        label = {
                            SingleLineText(
                                if (selectedMode == io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode.GEN4_MAGIC)
                                    "Senha Gen4 (8 Hex)"
                                else
                                    "Chave atual da tag destino (12 Hex)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.writeDumpToMagicTag(blocksHex, tagType, selectedMode, keyOrPwd)
                        magicWriteTarget = null
                    }
                ) { SingleLineText("Gravar ${blocksHex.size} Blocos") }
            },
            dismissButton = {
                TextButton(onClick = { magicWriteTarget = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    slotPickerCard?.let { card ->
        val isLf = card.tagType.frequency == ChameleonFrequency.LF
        val freqLabel = if (isLf) "LF 125 kHz" else "HF 13.56 MHz"
        AlertDialog(
            onDismissRequest = { slotPickerCard = null },
            title = { SingleLineText("Escolher Slot Destino") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "${card.name} (${card.tagType.label} • $freqLabel)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    (0..7).forEach { idx ->
                        val st = slots.getOrNull(idx) ?: ChameleonSlotState(idx)
                        val occupied = if (isLf) (st.lfEnabled || st.lfType != ChameleonTagType.UNKNOWN) else (st.hfEnabled || st.hfType != ChameleonTagType.UNKNOWN)
                        val slotLabel = if (isLf) {
                            st.lfNick.ifBlank { if (st.lfType == ChameleonTagType.UNKNOWN) "Vazio ($freqLabel)" else st.lfType.label }
                        } else {
                            st.hfNick.ifBlank { if (st.hfType == ChameleonTagType.UNKNOWN) "Vazio ($freqLabel)" else st.hfType.label }
                        }
                        val isActiveSlot = idx == info.activeSlot
                        Surface(
                            onClick = {
                                viewModel.loadCardToSlot(idx, card)
                                slotPickerCard = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActiveSlot) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isActiveSlot) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else if (!occupied) PulseEmerald.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SingleLineText(
                                        text = if (isActiveSlot) "Slot ${idx + 1} (Atual)" else "Slot ${idx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isActiveSlot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    SingleLineText(
                                        text = slotLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (!occupied) PulseEmerald.copy(alpha = 0.16f) else PulseSky.copy(alpha = 0.14f)
                                ) {
                                    SingleLineText(
                                        text = if (!occupied) "Livre" else "Ocupado",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!occupied) PulseEmerald else PulseSky
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { slotPickerCard = null }) { SingleLineText("Cancelar") }
            }
        )
    }

    t5577WriteCard?.let { (lfType, uidHex) ->
        var newKey by remember { mutableStateOf("20206666") }
        AlertDialog(
            onDismissRequest = { t5577WriteCard = null },
            title = { SingleLineText("Clonar Tag T5577") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    io.github.leandromeda.nfcpulse.ui.components.DittoT5577FobAnimation(
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    Text("Encoste uma tag virgem T5577 na antena LF do Chameleon Ultra para gravar:\n${lfType.label} • $uidHex", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it.uppercase().take(8) },
                        label = { SingleLineText("Chave T5577 (4B Hex)") },
                        placeholder = { SingleLineText("Padrão: 20206666") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.writeLfToT5577(lfType, uidHex, newKey)
                    t5577WriteCard = null
                }) { SingleLineText("Gravar") }
            },
            dismissButton = { TextButton(onClick = { t5577WriteCard = null }) { SingleLineText("Cancelar") } }
        )
    }

    if (showFactoryResetDialog) {
        var confirmed by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showFactoryResetDialog = false },
            title = { SingleLineText("Reset de Fábrica!", color = PulseCoral) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Isto apagará TODOS os 8 slots HF/LF e restaurará o Chameleon Ultra ao estado original de fábrica.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text("Sim, desejo apagar todos os dados do dispositivo.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmed,
                    colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                    onClick = {
                        showFactoryResetDialog = false
                        viewModel.factoryReset()
                    }
                ) { SingleLineText("Executar Reset") }
            },
            dismissButton = { TextButton(onClick = { showFactoryResetDialog = false }) { SingleLineText("Cancelar") } }
        )
    }

    pendingFlashRelease?.let { release ->
        val transportHint = if (info.transportName.contains("USB", ignoreCase = true)) "USB-C OTG" else "Bluetooth LE"
        AlertDialog(
            onDismissRequest = { pendingFlashRelease = null },
            title = { SingleLineText("Gravar ${release.tagName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "O NFCitto vai reiniciar seu ${info.modelName} em Modo Bootloader (DFU) e gravar o pacote oficial ${release.assetName} (${release.sizeBytes / 1024} KB) via $transportHint.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Dica: na prática, funciona como atualizar o sistema operacional de um relógio inteligente. Mantenha o Chameleon com bateria e próximo até chegar em 100%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = release
                    pendingFlashRelease = null
                    if (info.transportName.contains("USB", ignoreCase = true)) {
                        viewModel.flashChameleonFirmware(target, alreadyInDfuMode = false)
                    } else {
                        withBlePermissions { viewModel.flashChameleonFirmware(target, alreadyInDfuMode = false) }
                    }
                }) { SingleLineText("Iniciar DFU") }
            },
            dismissButton = { TextButton(onClick = { pendingFlashRelease = null }) { SingleLineText("Cancelar") } }
        )
    }

    if (showDfuRecoveryDialog) {
        var recoverLite by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showDfuRecoveryDialog = false },
            title = { SingleLineText("Restaurar em Modo DFU") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Selecione o modelo do seu Chameleon já em modo Bootloader/DFU. O app baixará o firmware estável oficial e gravará automaticamente via BLE ou USB-C.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !recoverLite,
                            onClick = { recoverLite = false },
                            label = { SingleLineText("Chameleon Ultra") }
                        )
                        FilterChip(
                            selected = recoverLite,
                            onClick = { recoverLite = true },
                            label = { SingleLineText("Chameleon Lite") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val isLite = recoverLite
                    showDfuRecoveryDialog = false
                    withBlePermissions { viewModel.recoverChameleonInDfuMode(isLite) }
                }) { SingleLineText("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { showDfuRecoveryDialog = false }) { SingleLineText("Cancelar") } }
        )
    }
}

@Composable
private fun SlotFrequencyCard(
    slotIndex: Int,
    frequency: ChameleonFrequency,
    enabled: Boolean,
    tagType: ChameleonTagType,
    nickname: String,
    accent: androidx.compose.ui.graphics.Color,
    onToggle: (Boolean) -> Unit,
    onChangeType: () -> Unit,
    onRename: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    SingleLineText("Slot ${slotIndex + 1} • ${frequency.labelPt}", style = MaterialTheme.typography.labelMedium, color = accent)
                    SingleLineText(nickname.ifBlank { tagType.label }, style = MaterialTheme.typography.titleMedium)
                    Text("Tipo: ${tagType.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = enabled, onCheckedChange = onToggle)
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(onClick = onChangeType, label = { SingleLineText("Tipo") }, leadingIcon = { Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(15.dp)) })
                AssistChip(onClick = onRename, label = { SingleLineText("Renomear") }, leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp)) })
                AssistChip(onClick = onClear, label = { SingleLineText("Limpar") }, leadingIcon = { Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(15.dp)) })
            }
        }
    }
}

@Composable
private fun SimpleSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            SingleLineText(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ButtonActionPickerRow(
    label: String,
    current: ChameleonButtonAction,
    onSelect: (ChameleonButtonAction) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label: ${current.labelPt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ChameleonButtonAction.entries.forEach { act ->
                FilterChip(
                    selected = current == act,
                    onClick = { onSelect(act) },
                    label = { SingleLineText(act.labelPt) }
                )
            }
        }
    }
}

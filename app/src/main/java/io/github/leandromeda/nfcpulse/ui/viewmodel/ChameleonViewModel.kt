package io.github.leandromeda.nfcpulse.ui.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.leandromeda.nfcpulse.NfcPulseApp
import io.github.leandromeda.nfcpulse.data.chameleon.BleChameleonTransport
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonButtonAction
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonButtonType
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonClient
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonDeviceInfo
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonEmulatorConfig
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFrequency
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSavedCard
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonScanResult
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSettingsState
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonSlotState
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTagType
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonTransport
import io.github.leandromeda.nfcpulse.data.chameleon.ChameleonWriteMode
import io.github.leandromeda.nfcpulse.data.chameleon.DiscoveredChameleonDevice
import io.github.leandromeda.nfcpulse.data.chameleon.Mfkey32Entry
import io.github.leandromeda.nfcpulse.data.chameleon.UsbChameleonTransport
import io.github.leandromeda.nfcpulse.data.chameleon.VirtualChameleonTransport
import io.github.leandromeda.nfcpulse.data.local.ChameleonCardEntity
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils
import io.github.leandromeda.nfcpulse.data.nfc.HexUtils.toHex
import io.github.leandromeda.nfcpulse.domain.model.OperationFeedback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ChameleonViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as NfcPulseApp
    private val cardDao = app.database.chameleonCardDao()
    private val client = ChameleonClient()
    private val firmwareUpdater = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareUpdater(app)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val _isConnected = MutableStateFlow(false)
    val isConnected = _isConnected.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy = _isBusy.asStateFlow()

    private val _isScanningBle = MutableStateFlow(false)
    val isScanningBle = _isScanningBle.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredChameleonDevice>>(emptyList())
    val discoveredDevices = _discoveredDevices.asStateFlow()

    private val _deviceInfo = MutableStateFlow(ChameleonDeviceInfo())
    val deviceInfo = _deviceInfo.asStateFlow()

    private val _slots = MutableStateFlow(List(8) { ChameleonSlotState(it) })
    val slots = _slots.asStateFlow()

    private val _emulatorConfig = MutableStateFlow(ChameleonEmulatorConfig())
    val emulatorConfig = _emulatorConfig.asStateFlow()

    private val _hardwareSettings = MutableStateFlow(ChameleonSettingsState())
    val hardwareSettings = _hardwareSettings.asStateFlow()

    private val _lastScanResult = MutableStateFlow<ChameleonScanResult?>(null)
    val lastScanResult = _lastScanResult.asStateFlow()

    private val _lastMf1Dump = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.MifareClassicDumpReport?>(null)
    val lastMf1Dump = _lastMf1Dump.asStateFlow()

    private val _mf1OperationProgress = MutableStateFlow<String?>(null)
    val mf1OperationProgress = _mf1OperationProgress.asStateFlow()

    private val _mfkey32Entries = MutableStateFlow<List<Mfkey32Entry>>(emptyList())
    val mfkey32Entries = _mfkey32Entries.asStateFlow()

    private val _sniffLog = MutableStateFlow<List<String>>(emptyList())
    val sniffLog = _sniffLog.asStateFlow()

    private val _hfFieldOn = MutableStateFlow(false)
    val hfFieldOn = _hfFieldOn.asStateFlow()

    private val _rawConsoleLog = MutableStateFlow<List<String>>(emptyList())
    val rawConsoleLog = _rawConsoleLog.asStateFlow()

    private val _valueBlockInfo = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.MifareValueBlockInfo?>(null)
    val valueBlockInfo = _valueBlockInfo.asStateFlow()

    private val _keyDictionaries = MutableStateFlow<List<io.github.leandromeda.nfcpulse.data.chameleon.KeyDictionaryInfo>>(emptyList())
    val keyDictionaries = _keyDictionaries.asStateFlow()

    private val _selectedDictionaryId = MutableStateFlow("builtin_default")
    val selectedDictionaryId = _selectedDictionaryId.asStateFlow()

    private val _lfSignalAnalysis = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.LfSignalAnalysis?>(null)
    val lfSignalAnalysis = _lfSignalAnalysis.asStateFlow()

    private val _authTraceReport = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.AuthTraceReport?>(null)
    val authTraceReport = _authTraceReport.asStateFlow()

    private val _gen4ConfigSummary = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.Gen4ConfigSummary?>(null)
    val gen4ConfigSummary = _gen4ConfigSummary.asStateFlow()

    private val _firmwareState = MutableStateFlow<io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState>(
        io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Idle
    )
    val firmwareState = _firmwareState.asStateFlow()

    private val _feedback = MutableStateFlow<OperationFeedback?>(null)
    val feedback = _feedback.asStateFlow()

    val savedCards: StateFlow<List<ChameleonSavedCard>> = cardDao.observeAll()
        .map { list -> list.mapNotNull { runCatching { json.decodeFromString<ChameleonSavedCard>(it.cardJson) }.getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var stopBleScanFn: (() -> Unit)? = null
    private var autoConnectJob: kotlinx.coroutines.Job? = null
    private var scanTimeoutJob: kotlinx.coroutines.Job? = null

    init {
        seedInitialCardsIfEmpty()
        refreshKeyDictionaries()
    }

    private fun seedInitialCardsIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = cardDao.observeAll().first()
            if (list.isEmpty()) {
                val samples = listOf(
                    ChameleonSavedCard(
                        name = "Cartão Exemplo MIFARE 1K",
                        tagType = ChameleonTagType.MIFARE_1K,
                        uidHex = "DE:AD:BE:EF",
                        atqaHex = "0004",
                        sakHex = "08",
                        extraNotes = "Cartão HF 13.56 MHz pronto para carregar em qualquer slot."
                    ),
                    ChameleonSavedCard(
                        name = "Chaveiro Exemplo EM410X",
                        tagType = ChameleonTagType.EM410X,
                        uidHex = "10:00:4A:8F:2C",
                        extraNotes = "Cartão LF 125 kHz compatível com T5577."
                    )
                )
                samples.forEach { card ->
                    cardDao.upsert(ChameleonCardEntity(card.id, card.name, card.tagType.code, card.uidHex, json.encodeToString(card), card.createdAt))
                }
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun notifyUser(ok: Boolean, title: String, msg: String) {
        _feedback.value = OperationFeedback(ok, title, msg)
    }

    // ==================== DISCOVERY & AUTO-CONNECT ====================

    fun startBleScan() {
        stopBleScan()
        _discoveredDevices.value = emptyList()
        _isScanningBle.value = true
        stopBleScanFn = BleChameleonTransport.scanForChameleons(app) { found ->
            val updated = _discoveredDevices.updateAndGet { current ->
                val list = current.toMutableList()
                val idx = list.indexOfFirst { it.address == found.address }
                if (idx >= 0) list[idx] = found else list.add(found)
                list
            }
            // If exactly 1 Chameleon is found, wait briefly (1.4s) to make sure no 2nd device is nearby, then auto-connect!
            if (updated.size == 1 && autoConnectJob == null) {
                autoConnectJob = viewModelScope.launch {
                    delay(1400L)
                    val snapshot = _discoveredDevices.value
                    if (snapshot.size == 1 && !_isConnected.value && !_isBusy.value) {
                        val target = snapshot.first()
                        notifyUser(true, "${target.name} Encontrado!", "Conectando automaticamente via Bluetooth LE...")
                        connectBle(target.address)
                    }
                }
            } else if (updated.size > 1) {
                // Multiple Chameleons nearby — cancel auto-connect so user can pick
                autoConnectJob?.cancel()
                autoConnectJob = null
            }
        }
        if (stopBleScanFn == null) {
            _isScanningBle.value = false
            notifyUser(false, "Bluetooth Indisponível", "Ative o Bluetooth e conceda as permissões de busca BLE para encontrar seu Chameleon Ultra.")
            return
        }
        scanTimeoutJob = viewModelScope.launch {
            delay(10_000L)
            stopBleScan()
        }
    }

    fun stopBleScan() {
        autoConnectJob?.cancel()
        autoConnectJob = null
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        stopBleScanFn?.invoke()
        stopBleScanFn = null
        _isScanningBle.value = false
    }

    fun connectBle(address: String) {
        stopBleScan()
        connectWithTransport(BleChameleonTransport(app, address))
    }

    // ==================== FIRMWARE CHECK & NORDIC DFU UPDATE ====================

    fun checkFirmwareUpdates() {
        val info = _deviceInfo.value
        viewModelScope.launch {
            _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Checking
            firmwareUpdater.checkOfficialReleases(isLite = info.isLite).fold(
                onSuccess = { (stable, dev) ->
                    val installed = info.firmwareVersion
                    val hasUpdate = stable != null &&
                        io.github.leandromeda.nfcpulse.data.updater.VersionComparator.compare(stable.tagName, installed) > 0
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Checked(
                        installedVersion = installed,
                        latestStable = stable,
                        latestDev = dev,
                        updateAvailable = hasUpdate
                    )
                },
                onFailure = { err ->
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Error(
                        err.message ?: "Erro ao consultar releases oficiais do Chameleon Ultra."
                    )
                }
            )
        }
    }

    fun dismissFirmwareState() {
        if (_firmwareState.value !is io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Flashing) {
            _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Idle
        }
    }

    fun flashChameleonFirmware(
        release: io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareRelease,
        alreadyInDfuMode: Boolean = false
    ) {
        if (_firmwareState.value is io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Flashing) return
        val preferUsb = _deviceInfo.value.transportName.contains("USB", ignoreCase = true)
        viewModelScope.launch {
            _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Flashing("Preparando atualização DFU...", 2)
            val trigger: (suspend () -> Unit)? = if (!alreadyInDfuMode && client.isConnected) {
                {
                    client.enterBootloader()
                    client.disconnect()
                    _isConnected.value = false
                }
            } else null

            firmwareUpdater.flashFirmware(
                release = release,
                triggerEnterBootloader = trigger,
                preferUsb = preferUsb,
                onProgress = { stage, pct ->
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Flashing(stage, pct)
                }
            ).fold(
                onSuccess = { msg ->
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Success(msg)
                    notifyUser(true, "Firmware Atualizado!", msg)
                },
                onFailure = { err ->
                    val errMsg = err.message ?: "Falha na gravação DFU."
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Error(errMsg)
                    notifyUser(false, "Erro no DFU", errMsg)
                }
            )
        }
    }

    fun recoverChameleonInDfuMode(isLite: Boolean) {
        viewModelScope.launch {
            _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Checking
            firmwareUpdater.checkOfficialReleases(isLite = isLite).fold(
                onSuccess = { (stable, _) ->
                    if (stable == null) {
                        _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Error("Nenhuma release oficial encontrada.")
                    } else {
                        flashChameleonFirmware(stable, alreadyInDfuMode = true)
                    }
                },
                onFailure = { err ->
                    _firmwareState.value = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonFirmwareState.Error(err.message ?: "Falha ao buscar firmware.")
                }
            )
        }
    }

    fun connectUsb() {
        val usbDevices = UsbChameleonTransport.findConnectedUsbChameleons(app)
        if (usbDevices.isEmpty()) {
            notifyUser(false, "Nenhum Chameleon via USB-C", "Conecte o Chameleon Ultra/Lite com um cabo USB-C OTG e tente novamente.")
            return
        }
        val device = usbDevices.first()
        val usbManager = app.getSystemService(Context.USB_SERVICE) as UsbManager
        if (!usbManager.hasPermission(device)) {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pi = PendingIntent.getBroadcast(app, 0, Intent("io.github.leandromeda.nfcpulse.USB_PERMISSION"), flags)
            usbManager.requestPermission(device, pi)
            notifyUser(true, "Permissão USB Solicitada", "Aceite o diálogo USB do Android e toque novamente em Conectar USB-C.")
            return
        }
        connectWithTransport(UsbChameleonTransport(app, device))
    }

    fun connectSimulator() {
        stopBleScan()
        connectWithTransport(VirtualChameleonTransport())
    }

    private fun connectWithTransport(transport: ChameleonTransport) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                client.connect(transport) {
                    _isConnected.value = false
                }
                _isConnected.value = true
                refreshAllState()
            }.onSuccess {
                notifyUser(true, "Chameleon Conectado!", "${_deviceInfo.value.modelName} via ${transport.transportName} • FW ${_deviceInfo.value.firmwareVersion}")
            }.onFailure { err ->
                _isConnected.value = false
                notifyUser(false, "Falha na Conexão", err.message ?: "Não foi possível conectar ao Chameleon.")
            }
            _isBusy.value = false
        }
    }

    fun disconnect() {
        client.disconnect()
        _isConnected.value = false
        _hfFieldOn.value = false
        notifyUser(true, "Chameleon Desconectado", "Conexão encerrada com segurança.")
    }

    fun refreshAllState() {
        if (!client.isConnected) return
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                _deviceInfo.value = client.fetchDeviceInfo()
                _slots.value = client.fetchAllSlots()
                _emulatorConfig.value = runCatching { client.getEmulatorConfig() }.getOrDefault(ChameleonEmulatorConfig())
                _hardwareSettings.value = runCatching { client.fetchHardwareSettings() }.getOrDefault(ChameleonSettingsState())
            }.onFailure { err ->
                notifyUser(false, "Erro ao Sincronizar", err.message ?: "Falha ao ler estado do dispositivo.")
            }
            _isBusy.value = false
        }
    }

    fun setReaderMode(readerMode: Boolean) {
        runChameleonAction(if (readerMode) "Modo Leitor Ativado" else "Modo Emulador Ativado") {
            client.setReaderMode(readerMode)
            _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = readerMode)
        }
    }

    // ==================== 8-SLOT MANAGER ====================

    fun activateSlot(slotIndex: Int) {
        runChameleonAction("Slot ${slotIndex + 1} Ativado") {
            client.activateSlot(slotIndex)
            _deviceInfo.value = _deviceInfo.value.copy(activeSlot = slotIndex)
            _emulatorConfig.value = runCatching { client.getEmulatorConfig() }.getOrDefault(_emulatorConfig.value)
        }
    }

    fun toggleSlotFrequency(slotIndex: Int, freq: ChameleonFrequency, enabled: Boolean) {
        runChameleonAction("Slot ${slotIndex + 1} (${freq.labelPt}) ${if (enabled) "Ativado" else "Pausado"}") {
            client.setSlotEnabled(slotIndex, freq, enabled)
            _slots.value = client.fetchAllSlots()
        }
    }

    fun setSlotTagType(slotIndex: Int, type: ChameleonTagType) {
        runChameleonAction("Slot ${slotIndex + 1} → ${type.label}") {
            client.configureSlotTagType(slotIndex, type, loadDefaults = true)
            _slots.value = client.fetchAllSlots()
        }
    }

    fun renameSlot(slotIndex: Int, freq: ChameleonFrequency, nick: String) {
        runChameleonAction("Nome do Slot ${slotIndex + 1} salvo na Flash") {
            client.setSlotNickname(slotIndex, freq, nick)
            _slots.value = client.fetchAllSlots()
        }
    }

    fun clearSlotFrequency(slotIndex: Int, freq: ChameleonFrequency) {
        runChameleonAction("Slot ${slotIndex + 1} (${freq.labelPt}) limpo") {
            client.deleteSlotData(slotIndex, freq)
            _slots.value = client.fetchAllSlots()
        }
    }

    fun loadCardToSlot(slotIndex: Int, card: ChameleonSavedCard) {
        runChameleonAction("Cartão \"${card.name}\" carregado no Slot ${slotIndex + 1}") {
            client.loadCardIntoActiveSlot(slotIndex, card)
            _deviceInfo.value = _deviceInfo.value.copy(activeSlot = slotIndex, isReaderMode = false)
            _slots.value = client.fetchAllSlots()
        }
    }

    // ==================== EMULATOR OPTIONS & MFKEY32 ====================

    fun updateEmulatorConfig(
        detection: Boolean? = null,
        gen1a: Boolean? = null,
        gen2: Boolean? = null,
        block0: Boolean? = null,
        writeMode: ChameleonWriteMode? = null
    ) {
        runChameleonAction("Configuração do Emulador Atualizada") {
            detection?.let { client.setMf1Detection(it) }
            gen1a?.let { client.setMf1Gen1a(it) }
            gen2?.let { client.setMf1Gen2(it) }
            block0?.let { client.setMf1Block0AntiColl(it) }
            writeMode?.let { client.setMf1WriteMode(it) }
            _emulatorConfig.value = client.getEmulatorConfig()
        }
    }

    fun fetchMfkey32() {
        runChameleonAction("Nonces MFKey32 Coletados") {
            val entries = client.fetchMfkey32Nonces()
            _mfkey32Entries.value = entries
            if (entries.isEmpty()) {
                notifyUser(true, "Nenhum Nonce Capturado", "Ative a Detecção MFKey32 no slot e aproxime o Chameleon de um leitor MIFARE primeiro.")
            } else {
                notifyUser(true, "${entries.size} Nonce(s) MFKey32 Capturados!", "Prontos para copiar e recuperar a chave do leitor.")
            }
        }
    }

    // ==================== HF & LF SCANNER + T5577 CLONER ====================

    fun scanHf14A() {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching { client.scanHf14A() }.fold(
                onSuccess = { res ->
                    _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = true)
                    if (res == null) {
                        notifyUser(false, "Nenhuma Tag HF Detectada", "Aproxime uma tag 13.56 MHz na antena do Chameleon Ultra e tente novamente.")
                    } else {
                        _lastScanResult.value = res
                        notifyUser(true, "Tag HF Lida: ${res.tagType.label}", "UID: ${res.uidHex} • ${res.extraSummary}")
                    }
                },
                onFailure = { err -> notifyUser(false, "Erro na Leitura HF", err.message ?: "Falha na comunicação.") }
            )
            _isBusy.value = false
        }
    }

    fun scanLf(type: ChameleonTagType) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching { client.scanLfTag(type) }.fold(
                onSuccess = { res ->
                    _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = true)
                    if (res == null) {
                        notifyUser(false, "Nenhuma Tag ${type.label} Detectada", "Encoste o chaveiro/cartão 125 kHz na antena LF do Chameleon.")
                    } else {
                        _lastScanResult.value = res
                        notifyUser(true, "Tag LF Lida: ${type.label}", "ID: ${res.uidHex}")
                    }
                },
                onFailure = { err -> notifyUser(false, "Erro na Leitura LF", err.message ?: "Falha na comunicação.") }
            )
            _isBusy.value = false
        }
    }

    fun scanLfAuto() {
        val protocols = listOf(
            ChameleonTagType.EM410X,
            ChameleonTagType.HID_PROX,
            ChameleonTagType.VIKING,
            ChameleonTagType.PAC,
            ChameleonTagType.IO_PROX,
            ChameleonTagType.JABLOTRON
        )
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            var found: ChameleonScanResult? = null
            var lastError: Throwable? = null
            for (proto in protocols) {
                val res = runCatching { client.scanLfTag(proto) }
                res.onSuccess { scan ->
                    if (scan != null && found == null) {
                        found = scan
                    }
                }.onFailure { err ->
                    lastError = err
                }
                if (found != null) break
            }
            _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = true)
            val hit = found
            if (hit != null) {
                _lastScanResult.value = hit
                notifyUser(true, "Tag LF Detectada (${hit.tagType.label})", "ID: ${hit.uidHex}")
            } else if (lastError != null) {
                notifyUser(false, "Erro na Varredura LF", lastError?.message ?: "Falha na comunicação LF.")
            } else {
                notifyUser(
                    false,
                    "Nenhuma Tag LF 125 kHz Detectada",
                    "Testamos EM410X, HID Prox, Viking, PAC, ioProx e Jablotron. Encoste o chaveiro na antena LF e tente novamente."
                )
            }
            _isBusy.value = false
        }
    }

    fun clearSniffLog() {
        _sniffLog.value = emptyList()
    }

    fun checkSector0MifareKeys() {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val activeDict = _keyDictionaries.value.firstOrNull { it.id == _selectedDictionaryId.value }
            val keys = activeDict?.keys ?: io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS
            runCatching { client.checkMifareKeysDictionary(0, keys) }.fold(
                onSuccess = { (kA, kB) ->
                    notifyUser(
                        kA != null || kB != null,
                        "Verificação de Chaves (Setor 0 • ${keys.size} chaves)",
                        "Key A: ${kA ?: "Não encontrada"} | Key B: ${kB ?: "Não encontrada"}"
                    )
                },
                onFailure = { err -> notifyUser(false, "Erro ao Testar Chaves", err.message ?: "Falha.") }
            )
            _isBusy.value = false
        }
    }

    fun dumpFullMifareClassic() {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            _mf1OperationProgress.value = "Detectando cartão MIFARE Classic…"
            val activeDict = _keyDictionaries.value.firstOrNull { it.id == _selectedDictionaryId.value }
            val keys = activeDict?.keys ?: io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.BUILT_IN_DEFAULT_KEYS
            runCatching {
                client.dumpMifareClassicFull(keys) { done, total, unlocked ->
                    _mf1OperationProgress.value = "Lendo setor $done/$total • $unlocked desbloqueado(s)…"
                }
            }.fold(
                onSuccess = { report ->
                    _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = true)
                    _lastMf1Dump.value = report
                    _lastScanResult.value = ChameleonScanResult(
                        frequency = ChameleonFrequency.HF,
                        tagType = report.tagType,
                        uidHex = report.uidHex,
                        atqaHex = report.atqaHex,
                        sakHex = report.sakHex,
                        atsHex = report.atsHex,
                        extraSummary = "Dump: ${report.unlockedSectors}/${report.totalSectors} setores • ${report.blocksHex.size}/${report.totalBlocks} blocos"
                    )
                    val ok = report.blocksHex.isNotEmpty()
                    notifyUser(
                        ok,
                        if (ok) "Dump MIFARE Concluído (${report.unlockedSectors}/${report.totalSectors} setores)" else "Nenhum Setor Desbloqueado",
                        if (ok) "${report.tagType.label} • ${report.blocksHex.size} blocos lidos. Pronto para salvar, emular em Slot ou gravar em tag Magic!"
                        else "As chaves do dicionário atual não abriram os setores. Use o MFKey32 no leitor ou importe um dicionário extra."
                    )
                },
                onFailure = { err ->
                    notifyUser(false, "Erro no Dump MIFARE", err.message ?: "Mantenha o cartão firme sobre a antena do Chameleon.")
                }
            )
            _mf1OperationProgress.value = null
            _isBusy.value = false
        }
    }

    fun saveLastMf1DumpToVault(name: String) {
        val dump = _lastMf1Dump.value ?: return
        val card = ChameleonSavedCard(
            name = name.ifBlank { "${dump.tagType.label} Dump" },
            tagType = dump.tagType,
            uidHex = dump.uidHex,
            atqaHex = dump.atqaHex,
            sakHex = dump.sakHex,
            atsHex = dump.atsHex,
            extraNotes = "Dump completo: ${dump.unlockedSectors}/${dump.totalSectors} setores (${dump.blocksHex.size} blocos)",
            mf1BlocksHex = dump.blocksHex
        )
        saveCard(card)
    }

    fun writeDumpToMagicTag(
        blocksHex: Map<Int, String>,
        tagType: ChameleonTagType,
        mode: io.github.leandromeda.nfcpulse.data.chameleon.MagicWriteMode,
        targetKeyOrGen4PwdHex: String
    ) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            _mf1OperationProgress.value = "Gravando dump em ${mode.labelPt}…"
            runCatching {
                client.writeMifareDumpToMagicTag(
                    blocksHex = blocksHex,
                    tagType = tagType,
                    mode = mode,
                    targetKeyOrGen4PwdHex = targetKeyOrGen4PwdHex
                ) { done, total ->
                    _mf1OperationProgress.value = "Gravando bloco $done/$total (${mode.labelPt})…"
                }
            }.fold(
                onSuccess = { (written, total) ->
                    _deviceInfo.value = _deviceInfo.value.copy(isReaderMode = true)
                    val ok = written > 0
                    notifyUser(
                        ok,
                        if (written == total) "Tag Magic Clonada ($written/$total blocos)!" else "Gravação Parcial ($written/$total blocos)",
                        if (written == total) "Todos os blocos (incluindo Bloco 0 / UID e chaves) foram gravados na ${mode.labelPt}."
                        else "Verifique se a tag de destino é realmente ${mode.labelPt} e se a chave/senha atual está correta."
                    )
                },
                onFailure = { err ->
                    notifyUser(false, "Erro ao Gravar Tag Magic", err.message ?: "Falha na escrita dos blocos.")
                }
            )
            _mf1OperationProgress.value = null
            _isBusy.value = false
        }
    }

    // ==================== 1. LIVE VALUE BLOCKS (MIFARE CLASSIC) ====================

    fun readMifareValueBlock(block: Int, useKeyB: Boolean, keyHex: String) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val keyType = if (useKeyB) 0x61 else 0x60
            runCatching {
                val raw = client.readMifareBlock(block, keyType, keyHex)
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.decodeMifareValueBlock(block, raw)
            }.fold(
                onSuccess = { info ->
                    _valueBlockInfo.value = info
                    if (info.isValidValueBlock) {
                        notifyUser(true, "Value Block #$block Lido", "Valor atual: ${info.value} (Backup #${info.backupAddress})")
                    } else {
                        notifyUser(true, "Bloco #$block Lido (Dados Comuns)", "Este bloco não está formatado como Value Block ainda. Você pode gravar um valor para inicializá-lo.")
                    }
                },
                onFailure = { err -> notifyUser(false, "Falha ao Ler Bloco #$block", err.message ?: "Verifique chave e posicionamento.") }
            )
            _isBusy.value = false
        }
    }

    fun writeMifareValueBlock(block: Int, useKeyB: Boolean, keyHex: String, newValue: Int, backupAddress: Int) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        if (!io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.isSafeDataBlock(block)) {
            notifyUser(false, "Bloco Protegido", "O bloco #$block é bloco 0 (fabricante) ou Sector Trailer. Escolha um bloco de dados (ex: 1, 2, 4, 5).")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val keyType = if (useKeyB) 0x61 else 0x60
            runCatching {
                val encoded = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.encodeMifareValueBlock(newValue, backupAddress)
                client.writeMifareBlock(block, keyType, keyHex, encoded)
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.decodeMifareValueBlock(block, encoded)
            }.fold(
                onSuccess = { info ->
                    _valueBlockInfo.value = info
                    notifyUser(true, "Value Block #$block Atualizado!", "Novo valor gravado: ${info.value} (Backup #${info.backupAddress})")
                },
                onFailure = { err -> notifyUser(false, "Erro ao Gravar Value Block", err.message ?: "Falha na gravação.") }
            )
            _isBusy.value = false
        }
    }

    // ==================== 2. KEY DICTIONARY MANAGER & DOWNLOADER ====================

    fun refreshKeyDictionaries() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.loadSavedDictionaries(app)
            _keyDictionaries.value = loaded
            if (loaded.none { it.id == _selectedDictionaryId.value }) {
                _selectedDictionaryId.value = loaded.firstOrNull()?.id ?: "builtin_default"
            }
        }
    }

    fun selectKeyDictionary(id: String) {
        _selectedDictionaryId.value = id
    }

    fun downloadKeyDictionary(title: String, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.downloadDictionary(app, title, url).fold(
                onSuccess = { dict ->
                    refreshKeyDictionaries()
                    _selectedDictionaryId.value = dict.id
                    notifyUser(true, "Dicionário Baixado!", "\"${dict.name}\" pronto com ${dict.keys.size} chave(s) MIFARE.")
                },
                onFailure = { err ->
                    notifyUser(false, "Erro no Download", err.message ?: "Não foi possível baixar o dicionário.")
                }
            )
            _isBusy.value = false
        }
    }

    fun importCustomDictionary(name: String, rawText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.saveCustomDictionary(app, name, rawText).fold(
                onSuccess = { dict ->
                    refreshKeyDictionaries()
                    _selectedDictionaryId.value = dict.id
                    notifyUser(true, "Dicionário Salvo!", "\"${dict.name}\" importado com ${dict.keys.size} chave(s).")
                },
                onFailure = { err ->
                    notifyUser(false, "Importação Inválida", err.message ?: "Nenhuma chave Hex válida encontrada.")
                }
            )
        }
    }

    fun deleteKeyDictionary(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.deleteCustomDictionary(app, id)
            refreshKeyDictionaries()
        }
    }

    // ==================== 3. ACTIVE AUTHENTICATION TRACE ====================

    fun runActiveAuthTrace(block: Int, useKeyB: Boolean, keyHex: String) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val keyType = if (useKeyB) 0x61 else 0x60
            runCatching { client.runActiveAuthTrace(block, keyType, keyHex) }.fold(
                onSuccess = { report ->
                    _authTraceReport.value = report
                    notifyUser(
                        report.authenticated,
                        if (report.authenticated) "Trace de Autenticação OK!" else "Autenticação Recusada",
                        "UID ${report.uidHex} • Bloco #${report.block} • ${report.steps.size} etapa(s) registradas."
                    )
                },
                onFailure = { err -> notifyUser(false, "Erro no Auth Trace", err.message ?: "Falha na inspeção.") }
            )
            _isBusy.value = false
        }
    }

    // ==================== 4. MIFARE CLASSIC GEN4 (MAGIC CARD) ====================

    fun readGen4Config(passwordHex: String) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                val cmd = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.buildGen4GetConfigCommand(passwordHex)
                val resp = client.sendRawHf14A(cmd.toHex())
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.parseGen4ConfigResponse(resp)
            }.fold(
                onSuccess = { summary ->
                    _gen4ConfigSummary.value = summary
                    notifyUser(true, "Configuração Gen4 Lida", "${summary.profileLabel} • ${summary.shadowModeLabel} • UID ${summary.uidLengthBytes}B")
                },
                onFailure = { err -> notifyUser(false, "Falha ao Ler Gen4", err.message ?: "Encoste um cartão mágico Gen4 GTU e confira a senha.") }
            )
            _isBusy.value = false
        }
    }

    fun applyGen4Config(
        passwordHex: String,
        profile: io.github.leandromeda.nfcpulse.data.chameleon.Gen4CardProfile,
        shadowMode: io.github.leandromeda.nfcpulse.data.chameleon.Gen4ShadowMode
    ) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte o Chameleon Ultra ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                val cmd = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.buildGen4SetConfigCommand(
                    passwordHex = passwordHex,
                    profile = profile,
                    shadowMode = shadowMode
                )
                client.sendRawHf14A(cmd.toHex())
                val readBack = client.sendRawHf14A(
                    io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.buildGen4GetConfigCommand(passwordHex).toHex()
                )
                io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.parseGen4ConfigResponse(readBack)
            }.fold(
                onSuccess = { summary ->
                    _gen4ConfigSummary.value = summary
                    notifyUser(true, "Cartão Gen4 Configurado!", "${profile.labelPt} • Shadow: ${shadowMode.labelPt}")
                },
                onFailure = { err -> notifyUser(false, "Erro ao Configurar Gen4", err.message ?: "Verifique se o cartão é Gen4 GTU e a senha.") }
            )
            _isBusy.value = false
        }
    }

    fun writeLfToT5577(type: ChameleonTagType, uidHex: String, newKeyHex: String) {
        runChameleonAction("Tag T5577 Gravada com Sucesso! (${type.label})") {
            client.writeLfToT5577(type, uidHex, newKeyHex)
        }
    }

    fun writeT55xxBlock(block: Int, dataHex: String, passwordHex: String) {
        runChameleonAction("Bloco T55xx #$block gravado com sucesso!") {
            client.writeT55xxBlock(block, dataHex, passwordHex)
        }
    }

    fun cleanT55xxPassword(knownPasswordHex: String) {
        runChameleonAction("Configuração padrão T5577 restaurada (senha removida)!") {
            // Standard T5577 reset config block 0 (000880E0 = EM410X RF/64 Manchester without password)
            client.writeT55xxBlock(0, "000880E0", knownPasswordHex)
        }
    }

    // ==================== SNIFFERS, LF SIGNAL ANALYSIS, FIELD & RAW CONSOLE ====================

    fun runHfSniffer() {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching { client.sniffHf(4000) }.fold(
                onSuccess = { data ->
                    val entry = if (data.isEmpty()) "[HF Sniff] Nenhum tráfego 14443-A capturado." else "[HF Sniff • ${data.size} B] ${data.toHex(" ")}"
                    _sniffLog.value = (listOf(entry) + _sniffLog.value).take(30)
                    notifyUser(true, "Sniffer HF Concluído", entry)
                },
                onFailure = { err -> notifyUser(false, "Erro no Sniffer HF", err.message ?: "Falha.") }
            )
            _isBusy.value = false
        }
    }

    fun runLfSniffer() {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching { client.sniffLf(3000) }.fold(
                onSuccess = { data ->
                    val analysis = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonToolsHelper.analyzeLfSignal(data)
                    _lfSignalAnalysis.value = analysis
                    val entry = if (data.isEmpty()) "[LF Sniff] Nenhum sinal 125 kHz capturado." else "[LF • ${data.size} amostras • ${analysis.estimatedModulation}] ${analysis.rawHexPreview}"
                    _sniffLog.value = (listOf(entry) + _sniffLog.value).take(30)
                    notifyUser(true, "Análise LF Concluída", "${data.size} amostras • ${analysis.estimatedModulation}")
                },
                onFailure = { err -> notifyUser(false, "Erro no Sniffer LF", err.message ?: "Falha.") }
            )
            _isBusy.value = false
        }
    }

    fun toggleHfField(on: Boolean) {
        runChameleonAction(if (on) "Campo RF 13.56 MHz Ligado" else "Campo RF 13.56 MHz Desligado") {
            client.setHfField(on)
            _hfFieldOn.value = on
        }
    }

    fun sendRawCommand(cmdNumber: Int, payloadHex: String, isHf14aRaw: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching {
                if (isHf14aRaw) {
                    val resp = client.sendRawHf14A(payloadHex)
                    "HF14A TX[$payloadHex] → RX[${resp.toHex(" ")}]"
                } else {
                    val bytes = if (payloadHex.isBlank()) ByteArray(0) else HexUtils.hexToBytes(payloadHex)
                    val resp = client.sendRawCmd(cmdNumber, bytes)
                    "CMD #$cmdNumber (status=${resp.status}) → [${resp.data.toHex(" ")}]"
                }
            }.fold(
                onSuccess = { line ->
                    _rawConsoleLog.value = (listOf(line) + _rawConsoleLog.value).take(40)
                    notifyUser(true, "Comando Executado", line)
                },
                onFailure = { err -> notifyUser(false, "Erro no Comando Bruto", err.message ?: "Falha.") }
            )
            _isBusy.value = false
        }
    }

    // ==================== SAVED CARDS VAULT ====================

    fun saveCard(card: ChameleonSavedCard) {
        viewModelScope.launch(Dispatchers.IO) {
            cardDao.upsert(ChameleonCardEntity(card.id, card.name, card.tagType.code, card.uidHex, json.encodeToString(card), card.createdAt))
            notifyUser(true, "Cartão Salvo na Carteira", "\"${card.name}\" (${card.tagType.label}) salvo localmente.")
        }
    }

    fun saveLastScanToVault(name: String) {
        val scan = _lastScanResult.value ?: return
        saveCard(
            ChameleonSavedCard(
                name = name.ifBlank { "${scan.tagType.label} (${scan.uidHex.take(11)})" },
                tagType = scan.tagType,
                uidHex = scan.uidHex,
                atqaHex = scan.atqaHex,
                sakHex = scan.sakHex,
                atsHex = scan.atsHex,
                extraNotes = scan.extraSummary
            )
        )
    }

    fun deleteSavedCard(id: String) {
        viewModelScope.launch(Dispatchers.IO) { cardDao.deleteById(id) }
    }

    // ==================== HARDWARE SETTINGS & MAINTENANCE ====================

    fun setAnimationMode(mode: ChameleonAnimationMode) {
        runChameleonAction("Animação LED: ${mode.labelPt}") {
            client.setAnimationMode(mode)
            _hardwareSettings.value = _hardwareSettings.value.copy(animationMode = mode)
        }
    }

    fun setButtonAction(button: ChameleonButtonType, longPress: Boolean, action: ChameleonButtonAction) {
        runChameleonAction("${button.labelPt} (${if (longPress) "Longo" else "Curto"}): ${action.labelPt}") {
            client.setButtonConfig(button, longPress, action)
            _hardwareSettings.value = client.fetchHardwareSettings()
        }
    }

    fun setBlePairing(enabled: Boolean) {
        runChameleonAction("Pareamento BLE ${if (enabled) "Ativado" else "Desativado"}") {
            client.setBlePairing(enabled)
            _hardwareSettings.value = _hardwareSettings.value.copy(blePairingEnabled = enabled)
        }
    }

    fun setBlePin(pin: String) {
        runChameleonAction("PIN BLE atualizado para $pin") {
            client.setBlePin(pin)
            _hardwareSettings.value = _hardwareSettings.value.copy(blePin = pin)
        }
    }

    fun clearBleBonds() {
        runChameleonAction("Dispositivos BLE pareados removidos") {
            client.clearBleBonds()
        }
    }

    fun setSleepTimeout(seconds: Int) {
        runChameleonAction("Tempo de espera definido para ${seconds}s") {
            client.setSleepTimeout(seconds)
            _hardwareSettings.value = _hardwareSettings.value.copy(sleepTimeoutSec = seconds)
        }
    }

    fun enterBootloaderDfu() {
        runChameleonAction("Chameleon reiniciado em Modo DFU (Bootloader)") {
            client.enterBootloader()
            disconnect()
        }
    }

    fun resetSettings() {
        runChameleonAction("Configurações restauradas ao padrão") {
            client.resetSettings()
            _hardwareSettings.value = client.fetchHardwareSettings()
        }
    }

    fun factoryReset() {
        runChameleonAction("Reset de Fábrica enviado ao Chameleon") {
            client.factoryReset()
            disconnect()
        }
    }

    private fun runChameleonAction(successTitle: String, block: suspend () -> Unit) {
        if (!client.isConnected) {
            notifyUser(false, "Chameleon Desconectado", "Conecte seu Chameleon via BLE, USB-C ou use o Modo Demo primeiro.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            runCatching { block() }.fold(
                onSuccess = { notifyUser(true, successTitle, "Sincronizado com ${_deviceInfo.value.modelName}.") },
                onFailure = { err -> notifyUser(false, "Operação Falhou", err.message ?: "Erro de comunicação.") }
            )
            _isBusy.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopBleScan()
        client.disconnect()
    }
}

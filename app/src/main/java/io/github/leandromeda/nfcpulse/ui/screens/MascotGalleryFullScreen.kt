package io.github.leandromeda.nfcpulse.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.leandromeda.nfcpulse.ui.components.DittoCardPuterBridgeAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoDeveloperWaveAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoEmptySearchAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoHardwareHeroAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoNxpDetectiveAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoSleepyNfcAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoTagDiffAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoUpdateProgressAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoUpdateStatusAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoVaultGuardianAnimation
import io.github.leandromeda.nfcpulse.ui.components.DittoWriterCreateAnimation
import io.github.leandromeda.nfcpulse.ui.components.MorphBlobPink
import io.github.leandromeda.nfcpulse.ui.components.NfcApduStreamAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcAutomationAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcBenchmarkAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcCloneAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcEraseAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcRawMemoryWipeAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcHceBroadcastAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcLockAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcScanAnimation
import io.github.leandromeda.nfcpulse.ui.components.NfcWriteAnimation
import io.github.leandromeda.nfcpulse.ui.components.SingleLineText
import io.github.leandromeda.nfcpulse.ui.theme.PulseAmber
import io.github.leandromeda.nfcpulse.ui.theme.PulseCoral
import io.github.leandromeda.nfcpulse.ui.theme.PulseEmerald
import io.github.leandromeda.nfcpulse.ui.theme.PulseSky
import io.github.leandromeda.nfcpulse.ui.theme.PulseTeal

private enum class MascotCategory(val labelPt: String) {
    ALL("Todas"),
    READ_WRITE("Ler & Gravar"),
    TOOLS_RF("Funções & RF"),
    SECURITY("Segurança"),
    SYSTEM("Sistema & Extras")
}

private data class MascotGalleryItem(
    val id: String,
    val title: String,
    val whereUsed: String,
    val category: MascotCategory,
    val accent: Color,
    val content: @Composable () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MascotGalleryFullScreen(
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var selectedCategory by remember { mutableStateOf(MascotCategory.ALL) }

    val allItems = remember {
        listOf(
            MascotGalleryItem(
                id = "scan_idle",
                title = "Leitor NFC (Escaneando)",
                whereUsed = "Aba Ler • Tela de espera aguardando tag",
                category = MascotCategory.READ_WRITE,
                accent = PulseTeal
            ) { NfcScanAnimation(size = 136.dp, isSuccess = false) },
            MascotGalleryItem(
                id = "scan_success",
                title = "Leitor NFC (Leitura Concluída!)",
                whereUsed = "Aba Ler • Card de resumo após ler uma tag",
                category = MascotCategory.READ_WRITE,
                accent = PulseEmerald
            ) { NfcScanAnimation(size = 128.dp, isSuccess = true) },
            MascotGalleryItem(
                id = "writer_create",
                title = "NFCitto Escriba (Criando)",
                whereUsed = "Aba Gravar • Estado inicial do construtor NDEF",
                category = MascotCategory.READ_WRITE,
                accent = MorphBlobPink
            ) { DittoWriterCreateAnimation() },
            MascotGalleryItem(
                id = "write_beam",
                title = "Gravação NFC (Transmitindo)",
                whereUsed = "Aba Gravar • Fila pronta e modal de gravação",
                category = MascotCategory.READ_WRITE,
                accent = PulseTeal
            ) { NfcWriteAnimation(size = 132.dp) },
            MascotGalleryItem(
                id = "empty_history",
                title = "Lupa Curiosa (Histórico Vazio)",
                whereUsed = "Aba Ler → Histórico • Sem leituras ou busca vazia",
                category = MascotCategory.READ_WRITE,
                accent = PulseSky
            ) { DittoEmptySearchAnimation(isVirginTag = false) },
            MascotGalleryItem(
                id = "virgin_tag",
                title = "Tag Virgem (Sem NDEF)",
                whereUsed = "Aba Ler • Quando a tag ainda está vazia",
                category = MascotCategory.READ_WRITE,
                accent = PulseTeal
            ) { DittoEmptySearchAnimation(isVirginTag = true) },
            MascotGalleryItem(
                id = "clone_capture",
                title = "Clonagem (1/2: Capturar Origem)",
                whereUsed = "Funções → NFC • Card Clonar Tag e modal Passo 1",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { NfcCloneAnimation(isWritingTargetPhase = false, size = 132.dp) },
            MascotGalleryItem(
                id = "clone_write",
                title = "Clonagem (2/2: Gravar Destino)",
                whereUsed = "Funções → NFC • Modal de gravação do clone",
                category = MascotCategory.TOOLS_RF,
                accent = PulseEmerald
            ) { NfcCloneAnimation(isWritingTargetPhase = true, size = 132.dp) },
            MascotGalleryItem(
                id = "erase_format",
                title = "Apagar / Formatar Tag (NDEF)",
                whereUsed = "Funções → NFC • Limpeza NDEF e inicialização de tags virgens",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { NfcEraseAnimation(size = 132.dp) },
            MascotGalleryItem(
                id = "raw_memory_wipe",
                title = "Zerador de Chip (Memória Bruta)",
                whereUsed = "Funções → NFC • Limpar Memória Bruta (NTAG21x / Ultralight)",
                category = MascotCategory.TOOLS_RF,
                accent = PulseAmber
            ) { NfcRawMemoryWipeAnimation(size = 132.dp) },
            MascotGalleryItem(
                id = "apdu_hacker",
                title = "NFCitto Hacker (APDU & Hex)",
                whereUsed = "Funções → NFC • Leitor Hex e Console APDU",
                category = MascotCategory.TOOLS_RF,
                accent = PulseSky
            ) { NfcApduStreamAnimation() },
            MascotGalleryItem(
                id = "rf_surfer",
                title = "Surfista RF (Benchmark)",
                whereUsed = "Funções → NFC • Benchmark de Sinal RF",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { NfcBenchmarkAnimation() },
            MascotGalleryItem(
                id = "diff_idle",
                title = "Juiz Comparador (Analisando)",
                whereUsed = "Funções → NFC • Comparar Tags (Diff) em espera",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { DittoTagDiffAnimation(isIdentical = null) },
            MascotGalleryItem(
                id = "diff_same",
                title = "Juiz Comparador (Idênticas!)",
                whereUsed = "Funções → NFC • Quando Tag A e Tag B têm NDEF igual",
                category = MascotCategory.TOOLS_RF,
                accent = PulseEmerald
            ) { DittoTagDiffAnimation(isIdentical = true) },
            MascotGalleryItem(
                id = "diff_diff",
                title = "Juiz Comparador (Diferenças!)",
                whereUsed = "Funções → NFC • Quando há diferenças entre A e B",
                category = MascotCategory.TOOLS_RF,
                accent = PulseAmber
            ) { DittoTagDiffAnimation(isIdentical = false) },
            MascotGalleryItem(
                id = "hce_idle",
                title = "Emulação HCE (Em Espera)",
                whereUsed = "Funções → HCE & Auto • Emulador pausado",
                category = MascotCategory.TOOLS_RF,
                accent = PulseSky
            ) { NfcHceBroadcastAnimation(isActive = false, size = 132.dp) },
            MascotGalleryItem(
                id = "hce_active",
                title = "Emulação HCE (Morfado em Cartão!)",
                whereUsed = "Funções → HCE & Auto • Emulação ativa",
                category = MascotCategory.TOOLS_RF,
                accent = PulseEmerald
            ) { NfcHceBroadcastAnimation(isActive = true, size = 132.dp) },
            MascotGalleryItem(
                id = "automation_chain",
                title = "Dominó de Automações",
                whereUsed = "Funções → HCE & Auto • Execução de regras NFC",
                category = MascotCategory.TOOLS_RF,
                accent = MorphBlobPink
            ) { NfcAutomationAnimation(activeStep = 1) },
            MascotGalleryItem(
                id = "automation_gears",
                title = "Construtor de Engrenagens",
                whereUsed = "Funções → HCE & Auto • Quando não há regras criadas",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoAutomationGearsAnimation() },
            MascotGalleryItem(
                id = "apdu_radar",
                title = "Radar APDU (HCE em Escuta)",
                whereUsed = "Funções → HCE & Auto • Monitor APDU aguardando leitor",
                category = MascotCategory.TOOLS_RF,
                accent = PulseEmerald
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoApduRadarAnimation() },
            MascotGalleryItem(
                id = "hex_matrix",
                title = "Inspetor de Matriz Hex",
                whereUsed = "Aba Ler → Hex • Convite para leitura de memória bruta",
                category = MascotCategory.READ_WRITE,
                accent = PulseSky
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoHexMatrixAnimation() },
            MascotGalleryItem(
                id = "qr_peek",
                title = "NFCitto Espiando o QR Code",
                whereUsed = "Diálogo de QR Code de backup (Ler e Gravar)",
                category = MascotCategory.READ_WRITE,
                accent = PulseTeal
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoQrPeekAnimation(size = 76.dp) },
            MascotGalleryItem(
                id = "cardputer_bridge",
                title = "Ponte CardPuter Adv (Em Espera)",
                whereUsed = "Funções → CardPuter • Pronto para USB-C / Wi-Fi",
                category = MascotCategory.TOOLS_RF,
                accent = PulseSky
            ) { DittoCardPuterBridgeAnimation(mode = "IDLE") },
            MascotGalleryItem(
                id = "cardputer_usb",
                title = "CardPuter Adv (Transmitindo USB-C)",
                whereUsed = "Funções → CardPuter • Envio de comandos Serial USB-C",
                category = MascotCategory.TOOLS_RF,
                accent = PulseTeal
            ) { DittoCardPuterBridgeAnimation(mode = "USB_TX") },
            MascotGalleryItem(
                id = "cardputer_wifi",
                title = "CardPuter Adv (Ondas Wi-Fi / HTTP)",
                whereUsed = "Funções → CardPuter • Consulta remota Bruce WebUI",
                category = MascotCategory.TOOLS_RF,
                accent = PulseSky
            ) { DittoCardPuterBridgeAnimation(mode = "WIFI_TX") },
            MascotGalleryItem(
                id = "cardputer_found",
                title = "CardPuter Adv (Tag Capturada!)",
                whereUsed = "Funções → CardPuter • Comemoração ao detectar UID",
                category = MascotCategory.TOOLS_RF,
                accent = PulseEmerald
            ) { DittoCardPuterBridgeAnimation(mode = "TAG_FOUND") },
            MascotGalleryItem(
                id = "cardputer_nfc_sd",
                title = "Transferência `.nfc` / microSD",
                whereUsed = "Funções → CardPuter • Importar e exportar arquivos .nfc",
                category = MascotCategory.TOOLS_RF,
                accent = PulseAmber
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoNfcFileTransferAnimation(isSuccess = false) },
            MascotGalleryItem(
                id = "chameleon_t5577",
                title = "Gravador T5577 (125 kHz LF)",
                whereUsed = "Chameleon → Pro & Clonagem T5577 • Chaveiro 125 kHz",
                category = MascotCategory.TOOLS_RF,
                accent = PulseAmber
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoT5577FobAnimation() },
            MascotGalleryItem(
                id = "chameleon_magic_gen4",
                title = "Mágico Gen4 (Cartão Mágico)",
                whereUsed = "Chameleon → Pro • Configurador MIFARE Classic Gen4",
                category = MascotCategory.TOOLS_RF,
                accent = MorphBlobPink
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoMagicGen4Animation() },
            MascotGalleryItem(
                id = "chameleon_key_dict",
                title = "Chaveiro MIFARE (.dic)",
                whereUsed = "Chameleon → Pro • Dicionários de chaves MIFARE Classic",
                category = MascotCategory.SECURITY,
                accent = PulseAmber
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoKeyDictionaryAnimation() },
            MascotGalleryItem(
                id = "chameleon_dfu_flash",
                title = "Chameleon DFU (Gravando Firmware)",
                whereUsed = "Chameleon → Banner DFU • Transferência de firmware",
                category = MascotCategory.SYSTEM,
                accent = PulseTeal
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoChameleonDfuAnimation(mode = "FLASHING", progress = 0.65f) },
            MascotGalleryItem(
                id = "chameleon_dfu_ok",
                title = "Chameleon DFU (Atualizado!)",
                whereUsed = "Chameleon → Banner DFU • Conclusão com sucesso",
                category = MascotCategory.SYSTEM,
                accent = PulseEmerald
            ) { io.github.leandromeda.nfcpulse.ui.components.DittoChameleonDfuAnimation(mode = "SUCCESS") },
            MascotGalleryItem(
                id = "chameleon_led_preview",
                title = "Prévia dos 8 LEDs Chameleon",
                whereUsed = "Chameleon → Config • Simulação ao vivo dos LEDs",
                category = MascotCategory.SYSTEM,
                accent = PulseSky
            ) {
                io.github.leandromeda.nfcpulse.ui.components.ChameleonLedModePreviewAnimation(
                    mode = io.github.leandromeda.nfcpulse.data.chameleon.ChameleonAnimationMode.FULL
                )
            },
            MascotGalleryItem(
                id = "lock_pwd",
                title = "Guardião de Senha (NTAG21x)",
                whereUsed = "Funções → NFC • Definir ou remover senha NTAG",
                category = MascotCategory.SECURITY,
                accent = PulseAmber
            ) { NfcLockAnimation(isDangerPermanent = false, size = 132.dp) },
            MascotGalleryItem(
                id = "lock_perm",
                title = "Bloqueio Permanente (Alerta)",
                whereUsed = "Funções → NFC • Modo somente leitura irreversível",
                category = MascotCategory.SECURITY,
                accent = PulseCoral
            ) { NfcLockAnimation(isDangerPermanent = true, size = 132.dp) },
            MascotGalleryItem(
                id = "nxp_inspect",
                title = "Detetive NXP (Inspecionando ECC)",
                whereUsed = "Funções → NFC • Originalidade NXP & Verificação APK",
                category = MascotCategory.SECURITY,
                accent = PulseTeal
            ) { DittoNxpDetectiveAnimation(isVerifiedOriginal = null) },
            MascotGalleryItem(
                id = "nxp_original",
                title = "Detetive NXP (Original Verificado!)",
                whereUsed = "Funções → NFC • Chip NXP autêntico detectado",
                category = MascotCategory.SECURITY,
                accent = PulseEmerald
            ) { DittoNxpDetectiveAnimation(isVerifiedOriginal = true) },
            MascotGalleryItem(
                id = "nxp_warn",
                title = "Detetive NXP (Alerta / Não Verificado)",
                whereUsed = "Funções → NFC • Assinatura ECC ausente ou atípica",
                category = MascotCategory.SECURITY,
                accent = PulseAmber
            ) { DittoNxpDetectiveAnimation(isVerifiedOriginal = false) },
            MascotGalleryItem(
                id = "vault_locked",
                title = "Agente do Cofre AES-256 (Bloqueado)",
                whereUsed = "Aba Ler • Nota criptografada aguardando senha",
                category = MascotCategory.SECURITY,
                accent = PulseAmber
            ) { DittoVaultGuardianAnimation(isUnlocked = false, size = 84.dp) },
            MascotGalleryItem(
                id = "vault_unlocked",
                title = "Agente do Cofre AES-256 (Liberado!)",
                whereUsed = "Aba Ler • Nota secreta descriptografada",
                category = MascotCategory.SECURITY,
                accent = PulseEmerald
            ) { DittoVaultGuardianAnimation(isUnlocked = true, size = 84.dp) },
            MascotGalleryItem(
                id = "hw_diag",
                title = "Detetive de Hardware",
                whereUsed = "Análise de Hardware NFC • Topo da tela",
                category = MascotCategory.SYSTEM,
                accent = PulseSky
            ) { DittoHardwareHeroAnimation(externalConnected = true) },
            MascotGalleryItem(
                id = "sleepy_nfc",
                title = "NFC Desativado (Cochilando zZz)",
                whereUsed = "Banner superior quando o NFC está desligado",
                category = MascotCategory.SYSTEM,
                accent = PulseAmber
            ) { DittoSleepyNfcAnimation(size = 86.dp) },
            MascotGalleryItem(
                id = "upd_happy",
                title = "App Atualizado (Feliz!)",
                whereUsed = "Aba Mais • Quando está na última versão",
                category = MascotCategory.SYSTEM,
                accent = PulseEmerald
            ) { DittoUpdateStatusAnimation(isUpToDate = true) },
            MascotGalleryItem(
                id = "upd_wide",
                title = "Nova Versão (Olhos Arregalados!)",
                whereUsed = "Aba Mais • Quando há atualização disponível",
                category = MascotCategory.SYSTEM,
                accent = PulseAmber
            ) { DittoUpdateStatusAnimation(isUpToDate = false) },
            MascotGalleryItem(
                id = "upd_checking",
                title = "Radar de Atualizações",
                whereUsed = "Aba Mais • Consultando GitHub Releases",
                category = MascotCategory.SYSTEM,
                accent = PulseSky
            ) { DittoUpdateProgressAnimation(mode = "CHECKING") },
            MascotGalleryItem(
                id = "upd_downloading",
                title = "Baixando Nova Versão",
                whereUsed = "Aba Mais • Progresso animado do download do APK",
                category = MascotCategory.SYSTEM,
                accent = PulseTeal
            ) { DittoUpdateProgressAnimation(mode = "DOWNLOADING", progress = 0.68f) },
            MascotGalleryItem(
                id = "upd_error",
                title = "Ops! Erro na Atualização (Tonto)",
                whereUsed = "Aba Mais • Quando ocorre falha de conexão",
                category = MascotCategory.SYSTEM,
                accent = PulseCoral
            ) { DittoUpdateProgressAnimation(mode = "ERROR") },
            MascotGalleryItem(
                id = "dev_wave",
                title = "NFCitto Entusiasta (Coração)",
                whereUsed = "Aba Mais • Card do desenvolvedor @Leandromeda",
                category = MascotCategory.SYSTEM,
                accent = MorphBlobPink
            ) { DittoDeveloperWaveAnimation(size = 86.dp) }
        )
    }

    val filtered = remember(selectedCategory, allItems) {
        if (selectedCategory == MascotCategory.ALL) allItems
        else allItems.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MorphBlobPink,
                                modifier = Modifier.size(20.dp)
                            )
                            SingleLineText(
                                "Galeria do NFCitto",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SingleLineText(
                            "Easter Egg desbloqueado • ${allItems.size} animações",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar galeria")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MascotCategory.entries.forEach { cat ->
                    val count = if (cat == MascotCategory.ALL) allItems.size else allItems.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { SingleLineText("${cat.labelPt} ($count)") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, item.accent.copy(alpha = 0.28f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SingleLineText(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = item.accent.copy(alpha = 0.14f)
                                ) {
                                    SingleLineText(
                                        text = item.category.labelPt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = item.accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    item.content()
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = item.whereUsed,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

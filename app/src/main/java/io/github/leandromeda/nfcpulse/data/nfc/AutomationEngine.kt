package io.github.leandromeda.nfcpulse.data.nfc

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import io.github.leandromeda.nfcpulse.R
import io.github.leandromeda.nfcpulse.data.pickers.DevicePickersHelper
import io.github.leandromeda.nfcpulse.data.pickers.WifiSsidResult
import io.github.leandromeda.nfcpulse.domain.model.AutomationAction
import io.github.leandromeda.nfcpulse.domain.model.AutomationActionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationCondition
import io.github.leandromeda.nfcpulse.domain.model.AutomationConditionType
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class AutomationEngine(private val context: Context) {

    private var torchEnabled = false
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale("pt", "BR")
                    ttsReady = true
                }
            }
        }
    }

    suspend fun executeRule(
        rule: AutomationRule,
        ignoreConditions: Boolean = false,
        onStepProgress: (stepIndex: Int, description: String) -> Unit
    ): List<String> {
        if (!ignoreConditions && rule.conditions.isNotEmpty()) {
            val failed = checkFirstUnmetCondition(rule.conditions)
            if (failed != null) {
                return listOf("Ignorada (condição não atendida): ${failed.summaryPt()}")
            }
        }
        val log = mutableListOf<String>()
        rule.actions.forEachIndexed { index, action ->
            onStepProgress(index, action.type.labelPt)
            val result = executeAction(action)
            log += "${index + 1}. ${action.type.labelPt}: $result"
        }
        return log
    }

    private fun checkFirstUnmetCondition(conditions: List<AutomationCondition>): AutomationCondition? {
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Calendar.SUNDAY=1 .. SATURDAY=7
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.takeIf { it > 0 } ?: 100
        val batteryPct = if (level >= 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val currentSsid = (DevicePickersHelper.getCurrentWifiSsid(context) as? WifiSsidResult.Found)?.ssid

        return conditions.firstOrNull { cond ->
            !evaluateCondition(
                condition = cond,
                nowMinutesOfDay = nowMinutes,
                calendarDayOfWeek = dayOfWeek,
                batteryPercent = batteryPct,
                isCharging = isCharging,
                currentWifiSsid = currentSsid
            )
        }
    }

    private suspend fun executeAction(action: AutomationAction): String = when (action.type) {
        AutomationActionType.OPEN_URL -> withContext(Dispatchers.Main) {
            val url = action.param1.trim().let { if (it.contains("://")) it else "https://$it" }
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Aberto: $url"
            }.getOrElse { "Erro ao abrir URL: ${it.message}" }
        }

        AutomationActionType.LAUNCH_APP -> withContext(Dispatchers.Main) {
            val pkg = action.param1.trim()
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                "App iniciado: $pkg"
            } else {
                "Pacote não encontrado: $pkg"
            }
        }

        AutomationActionType.TOGGLE_TORCH -> withContext(Dispatchers.Main) {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val backId = cm.cameraIdList.firstOrNull { id ->
                    val chars = cm.getCameraCharacteristics(id)
                    chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                        chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                } ?: cm.cameraIdList.first()
                torchEnabled = !torchEnabled
                cm.setTorchMode(backId, torchEnabled)
                if (torchEnabled) "Lanterna ligada" else "Lanterna desligada"
            }.getOrElse { "Lanterna indisponível: ${it.message}" }
        }

        AutomationActionType.SET_RINGER_MODE -> withContext(Dispatchers.Main) {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val mode = when (action.param1.uppercase()) {
                    "SILENCIOSO", "SILENT" -> AudioManager.RINGER_MODE_SILENT
                    "VIBRAR", "VIBRATE" -> AudioManager.RINGER_MODE_VIBRATE
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                am.ringerMode = mode
                "Modo de som: ${action.param1.ifBlank { "Normal" }}"
            }.getOrElse { "Permissão Não Perturbe necessária: ${it.message}" }
        }

        AutomationActionType.TOGGLE_DND -> withContext(Dispatchers.Main) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!nm.isNotificationPolicyAccessGranted) {
                    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    "Autorize acesso ao Não Perturbe nas configurações"
                } else {
                    val currentlyOn = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
                    val next = if (currentlyOn) {
                        NotificationManager.INTERRUPTION_FILTER_ALL
                    } else {
                        NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    }
                    nm.setInterruptionFilter(next)
                    if (currentlyOn) "Não Perturbe desativado" else "Não Perturbe ativado"
                }
            }.getOrElse { "Erro no Não Perturbe: ${it.message}" }
        }

        AutomationActionType.SET_MEDIA_VOLUME -> withContext(Dispatchers.Main) {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val pct = action.param1.toIntOrNull()?.coerceIn(0, 100) ?: 50
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = (max * pct) / 100
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
                "Volume ajustado para $pct%"
            }.getOrElse { "Erro no volume: ${it.message}" }
        }

        AutomationActionType.MEDIA_PLAY_PAUSE -> withContext(Dispatchers.Main) {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val now = SystemClock.uptimeMillis()
                am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0))
                am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 0))
                "Play/Pause enviado à mídia"
            }.getOrElse { "Erro ao controlar mídia: ${it.message}" }
        }

        AutomationActionType.SET_ALARM -> withContext(Dispatchers.Main) {
            val parts = action.param1.trim().split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
            val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            runCatching {
                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, action.param2.ifBlank { "NFC Pulse" })
                    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Alarme definido para %02d:%02d".format(hour, minute)
            }.getOrElse { "Erro ao criar alarme: ${it.message}" }
        }

        AutomationActionType.START_TIMER -> withContext(Dispatchers.Main) {
            val seconds = action.param1.trim().toIntOrNull()?.coerceIn(5, 86400) ?: 300
            runCatching {
                val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                    putExtra(AlarmClock.EXTRA_MESSAGE, action.param2.ifBlank { "Timer NFC Pulse" })
                    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Timer iniciado (${seconds}s)"
            }.getOrElse { "Erro ao iniciar timer: ${it.message}" }
        }

        AutomationActionType.OPEN_NAVIGATION -> withContext(Dispatchers.Main) {
            val dest = action.param1.trim()
            if (dest.isBlank()) return@withContext "Destino vazio"
            runCatching {
                val encoded = URLEncoder.encode(dest, "UTF-8")
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                "Navegação iniciada para $dest"
            }.getOrElse { "Erro ao abrir navegação: ${it.message}" }
        }

        AutomationActionType.SPEAK_TTS -> withContext(Dispatchers.Main) {
            val text = action.param1.ifBlank { "Automação NFC Pulse executada" }
            if (ttsReady) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nfcpulse_${System.currentTimeMillis()}")
                "Falando: \"$text\""
            } else {
                "TTS inicializando — tente novamente em instantes"
            }
        }

        AutomationActionType.COPY_CLIPBOARD -> withContext(Dispatchers.Main) {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("NFC Pulse", action.param1))
            "Copiado para a área de transferência"
        }

        AutomationActionType.SHOW_NOTIFICATION -> withContext(Dispatchers.Main) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channelId = "nfc_pulse_automations"
                val channel = NotificationChannel(channelId, "Automações NFC Pulse", NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(channel)
                val notif = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_splash_logo)
                    .setContentTitle(action.param1.ifBlank { "NFC Pulse" })
                    .setContentText(action.param2.ifBlank { "Automação disparada com sucesso!" })
                    .setAutoCancel(true)
                    .build()
                nm.notify(System.currentTimeMillis().toInt(), notif)
                "Notificação exibida"
            }.getOrElse { "Sem permissão de notificação: ${it.message}" }
        }

        AutomationActionType.HTTP_WEBHOOK -> withContext(Dispatchers.IO) {
            val url = action.param1.trim()
            val method = action.param2.uppercase().ifBlank { "GET" }
            val bodyJson = action.param3
            if (url.isBlank()) return@withContext "URL do webhook vazia"
            runCatching {
                val reqBuilder = Request.Builder().url(url)
                if (method == "POST") {
                    val mediaType = "application/json; charset=utf-8".toMediaType()
                    reqBuilder.post((bodyJson.ifBlank { "{}" }).toRequestBody(mediaType))
                } else {
                    reqBuilder.get()
                }
                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    "HTTP ${resp.code} ${resp.message}"
                }
            }.getOrElse { "Falha HTTP: ${it.message}" }
        }

        AutomationActionType.OPEN_SETTINGS_PANEL -> withContext(Dispatchers.Main) {
            val intentAction = when (action.param1.uppercase()) {
                "WIFI" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
                "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS
                "NFC" -> Settings.ACTION_NFC_SETTINGS
                "VOLUME" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_VOLUME else Settings.ACTION_SOUND_SETTINGS
                else -> Settings.ACTION_SETTINGS
            }
            runCatching {
                context.startActivity(Intent(intentAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                "Painel aberto: ${action.param1.ifBlank { "Configurações" }}"
            }.getOrElse { "Erro ao abrir painel: ${it.message}" }
        }

        AutomationActionType.VIBRATE -> withContext(Dispatchers.Main) {
            vibratePulse(context)
            "Vibração executada"
        }

        AutomationActionType.DELAY -> {
            val sec = action.param1.toLongOrNull()?.coerceIn(1L, 30L) ?: 2L
            delay(sec * 1000L)
            "Aguardou ${sec}s"
        }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
    }

    companion object {
        fun evaluateCondition(
            condition: AutomationCondition,
            nowMinutesOfDay: Int,
            calendarDayOfWeek: Int,
            batteryPercent: Int,
            isCharging: Boolean,
            currentWifiSsid: String?
        ): Boolean = when (condition.type) {
            AutomationConditionType.TIME_WINDOW -> {
                val parts = condition.value.split("-").map { it.trim() }
                val start = parseMinutes(parts.getOrNull(0))
                val end = parseMinutes(parts.getOrNull(1))
                if (start == null || end == null) true
                else if (start <= end) nowMinutesOfDay in start..end
                else nowMinutesOfDay >= start || nowMinutesOfDay <= end // Overnight e.g. 22:00-07:00
            }
            AutomationConditionType.WEEKDAYS -> {
                val tokens = condition.value.uppercase().split(",", ";", " ").map { it.trim() }.filter { it.isNotBlank() }
                if (tokens.isEmpty()) true else {
                    val todayPt = when (calendarDayOfWeek) {
                        Calendar.SUNDAY -> "DOM"
                        Calendar.MONDAY -> "SEG"
                        Calendar.TUESDAY -> "TER"
                        Calendar.WEDNESDAY -> "QUA"
                        Calendar.THURSDAY -> "QUI"
                        Calendar.FRIDAY -> "SEX"
                        Calendar.SATURDAY -> "SAB"
                        else -> ""
                    }
                    tokens.any { it.startsWith(todayPt.take(3)) }
                }
            }
            AutomationConditionType.BATTERY_BELOW -> {
                val threshold = condition.value.filter(Char::isDigit).toIntOrNull() ?: 30
                batteryPercent <= threshold
            }
            AutomationConditionType.CHARGING_ONLY -> isCharging
            AutomationConditionType.WIFI_SSID -> {
                val expected = condition.value.trim()
                if (expected.isBlank()) !currentWifiSsid.isNullOrBlank()
                else currentWifiSsid.equals(expected, ignoreCase = true)
            }
        }

        private fun parseMinutes(hhmm: String?): Int? {
            if (hhmm.isNullOrBlank()) return null
            val p = hhmm.split(":")
            val h = p.getOrNull(0)?.toIntOrNull() ?: return null
            val m = p.getOrNull(1)?.toIntOrNull() ?: 0
            if (h !in 0..23 || m !in 0..59) return null
            return h * 60 + m
        }

        fun vibratePulse(context: Context) {
            runCatching {
                val effect = VibrationEffect.createOneShot(65L, VibrationEffect.DEFAULT_AMPLITUDE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    v.vibrate(effect)
                }
            }
        }
    }
}

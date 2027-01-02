package io.github.leandromeda.nfcpulse.data.nfc

import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.nfc.NfcAdapter
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.leandromeda.nfcpulse.MainActivity
import io.github.leandromeda.nfcpulse.R
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule
import io.github.leandromeda.nfcpulse.domain.model.HceProfile

object AutomationShortcutHelper {

    const val ACTION_RUN_AUTOMATION = "io.github.leandromeda.nfcpulse.action.RUN_AUTOMATION"
    const val EXTRA_RULE_ID = "extra_automation_rule_id"

    const val ACTION_EMULATE_HCE = "io.github.leandromeda.nfcpulse.action.EMULATE_HCE"
    const val EXTRA_HCE_PROFILE_ID = "extra_hce_profile_id"

    /**
     * Returns true when the launch intent originates from an NFC tag tap, an app-generated
     * home-screen shortcut (automation or HCE card), or a USB device attach — all of which
     * must open NFCitto directly without showing the animated intro splash screen.
     */
    fun shouldSkipIntroSplash(
        action: String?,
        hasNfcTagExtra: Boolean = false,
        hasShortcutExtra: Boolean = false
    ): Boolean {
        if (hasNfcTagExtra || hasShortcutExtra) return true
        return when (action) {
            ACTION_RUN_AUTOMATION,
            ACTION_EMULATE_HCE,
            NfcAdapter.ACTION_NDEF_DISCOVERED,
            NfcAdapter.ACTION_TECH_DISCOVERED,
            NfcAdapter.ACTION_TAG_DISCOVERED,
            UsbManager.ACTION_USB_DEVICE_ATTACHED -> true
            else -> false
        }
    }

    fun sanitizeShortcutLabel(customLabel: String, fallback: String): String {
        val cleaned = customLabel.trim().ifBlank { fallback.trim() }.ifBlank { "NFCitto" }
        return cleaned.take(28)
    }

    fun pinAutomationShortcut(
        context: Context,
        rule: AutomationRule,
        customLabel: String = rule.name
    ): Result<String> {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return Result.failure(
                IllegalStateException("O launcher deste aparelho não suporta atalhos fixados na tela inicial.")
            )
        }
        val label = sanitizeShortcutLabel(customLabel, rule.name)
        return runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_RUN_AUTOMATION
                putExtra(EXTRA_RULE_ID, rule.id)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            val shortcutId = "auto_${rule.id}_${label.lowercase().hashCode().toUInt()}"
            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(label)
                .setLongLabel("Executar: $label")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_shortcut_auto))
                .setIntent(intent)
                .build()

            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) {
                "Atalho \"$label\" solicitado para a tela inicial!"
            } else {
                error("Não foi possível criar o atalho na tela inicial.")
            }
        }
    }

    fun pinHceCardShortcut(
        context: Context,
        profile: HceProfile,
        customLabel: String = profile.name
    ): Result<String> {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return Result.failure(
                IllegalStateException("O launcher deste aparelho não suporta atalhos fixados na tela inicial.")
            )
        }
        val label = sanitizeShortcutLabel(customLabel, profile.name)
        return runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_EMULATE_HCE
                putExtra(EXTRA_HCE_PROFILE_ID, profile.id)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
            val shortcutId = "hce_${profile.id}_${label.lowercase().hashCode().toUInt()}"
            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(label)
                .setLongLabel("Emular cartão: $label")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_shortcut_hce))
                .setIntent(intent)
                .build()

            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) {
                "Atalho do cartão \"$label\" solicitado para a tela inicial!"
            } else {
                error("Não foi possível criar o atalho do cartão na tela inicial.")
            }
        }
    }
}

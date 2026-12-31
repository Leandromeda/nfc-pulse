package io.github.leandromeda.nfcpulse.data.nfc

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.leandromeda.nfcpulse.MainActivity
import io.github.leandromeda.nfcpulse.R
import io.github.leandromeda.nfcpulse.domain.model.AutomationRule

object AutomationShortcutHelper {

    const val ACTION_RUN_AUTOMATION = "io.github.leandromeda.nfcpulse.action.RUN_AUTOMATION"
    const val EXTRA_RULE_ID = "extra_automation_rule_id"

    fun pinAutomationShortcut(context: Context, rule: AutomationRule): Result<String> {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return Result.failure(
                IllegalStateException("O launcher deste aparelho não suporta atalhos fixados na tela inicial.")
            )
        }
        return runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_RUN_AUTOMATION
                putExtra(EXTRA_RULE_ID, rule.id)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "auto_${rule.id}")
                .setShortLabel(rule.name.take(24).ifBlank { "Automação NFC" })
                .setLongLabel("Executar: ${rule.name}")
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(intent)
                .build()

            val ok = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            if (ok) {
                "Atalho \"${rule.name}\" solicitado para a tela inicial!"
            } else {
                error("Não foi possível criar o atalho na tela inicial.")
            }
        }
    }
}

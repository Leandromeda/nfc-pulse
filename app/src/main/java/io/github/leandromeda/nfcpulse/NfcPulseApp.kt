package io.github.leandromeda.nfcpulse

import android.app.Application
import io.github.leandromeda.nfcpulse.data.local.NfcPulseDatabase
import io.github.leandromeda.nfcpulse.data.nfc.AutomationEngine
import io.github.leandromeda.nfcpulse.data.updater.AppUpdater

class NfcPulseApp : Application() {
    val database: NfcPulseDatabase by lazy { NfcPulseDatabase.getInstance(this) }
    val automationEngine: AutomationEngine by lazy { AutomationEngine(this) }
    val appUpdater: AppUpdater by lazy { AppUpdater(this) }

    override fun onTerminate() {
        super.onTerminate()
        automationEngine.shutdown()
    }
}

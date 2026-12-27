package com.whatsauto.agent.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.whatsauto.agent.WhatsAutoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) {
            return
        }

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Always ask Android to rebind the NotificationListenerService after reboot/update
                ServiceHealthManager.requestListenerRebind(appContext)

                val app = appContext as? WhatsAutoApplication
                val settings = app?.container?.settingsRepository?.getSettings()
                if (settings?.masterEnabled == true) {
                    ServiceHealthManager.ensureAgentRunning(appContext, masterEnabled = true)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_USER_UNLOCKED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON"
        )
    }
}

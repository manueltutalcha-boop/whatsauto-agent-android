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
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? WhatsAutoApplication
                val settings = app?.container?.settingsRepository?.getSettings()
                if (settings?.masterEnabled == true) {
                    AgentForegroundService.start(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

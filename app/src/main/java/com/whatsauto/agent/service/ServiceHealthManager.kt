package com.whatsauto.agent.service

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.util.Log
import com.whatsauto.agent.security.IntegrityChecker
import com.whatsauto.agent.util.PermissionHelper

object ServiceHealthManager {

    private const val TAG = "ServiceHealthManager"

    fun requestListenerRebind(context: Context) {
        val appContext = context.applicationContext
        if (!PermissionHelper.hasNotificationListenerAccess(appContext)) return
        val componentName = ComponentName(appContext, WhatsAppNotificationListenerService::class.java)
        runCatching {
            NotificationListenerService.requestRebind(componentName)
        }.onFailure { err ->
            Log.w(TAG, "requestRebind fallo: ${err.message}")
        }
    }

    /**
     * Forces Android's NotificationManagerService (including aggressive OEMs like MIUI/OneUI/Motorola)
     * to re-bind the NotificationListenerService after a reboot or process kill.
     */
    fun forceRebindListener(context: Context) {
        val appContext = context.applicationContext
        if (!PermissionHelper.hasNotificationListenerAccess(appContext)) return
        val componentName = ComponentName(appContext, WhatsAppNotificationListenerService::class.java)
        runCatching {
            val pm = appContext.packageManager
            pm.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            NotificationListenerService.requestRebind(componentName)
        }.onFailure { err ->
            Log.w(TAG, "forceRebindListener fallo: ${err.message}")
            requestListenerRebind(appContext)
        }
    }

    fun ensureAgentRunning(context: Context, masterEnabled: Boolean) {
        val appContext = context.applicationContext
        if (IntegrityChecker.isTampered(appContext)) {
            AgentForegroundService.stop(appContext)
            return
        }

        if (PermissionHelper.hasNotificationListenerAccess(appContext) &&
            !WhatsAppNotificationListenerService.isConnected.value
        ) {
            requestListenerRebind(appContext)
        }

        if (masterEnabled) {
            AgentForegroundService.start(appContext)
        } else {
            AgentForegroundService.stop(appContext)
        }
    }
}

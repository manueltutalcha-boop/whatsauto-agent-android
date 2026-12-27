package com.whatsauto.agent.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput as PlatformRemoteInput
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput as CompatRemoteInput
import com.whatsauto.agent.R
import com.whatsauto.agent.WhatsAutoApplication
import com.whatsauto.agent.data.preferences.AgentSettings
import com.whatsauto.agent.di.AppContainer
import com.whatsauto.agent.domain.CallNotificationKind
import com.whatsauto.agent.security.IntegrityChecker
import com.whatsauto.agent.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

class WhatsAppNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var serviceStartTimeMs: Long = System.currentTimeMillis()

    private val cachedReplyActions = ConcurrentHashMap<String, CachedReplyAction>()

    private val container: AppContainer?
        get() = (application as? WhatsAutoApplication)?.container

    override fun onCreate() {
        super.onCreate()
        serviceStartTimeMs = System.currentTimeMillis()
        ensureMissedCallFallbackChannel()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceStartTimeMs = System.currentTimeMillis()
        val appContainer = container ?: return
        serviceScope.launch {
            appContainer.agentRepository.ensureDefaultRulesSeeded()
            val since24h = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
            val recentLogs = appContainer.agentRepository.getLogsSince(since24h)
            for (log in recentLogs) {
                val senderKey = appContainer.ruleMatcherEngine.normalize(log.sender)
                if (senderKey.isNotEmpty()) {
                    appContainer.antiSpamGuard.seedContactCooldown(senderKey, log.timestamp)
                }
            }
            val settings = appContainer.settingsRepository.getSettings()
            if (settings.masterEnabled && !IntegrityChecker.isTampered(applicationContext)) {
                AgentForegroundService.start(applicationContext)
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val packageName = sbn.packageName ?: return
        if (packageName != AgentSettings.WHATSAPP_PACKAGE &&
            packageName != AgentSettings.WHATSAPP_BUSINESS_PACKAGE
        ) {
            return
        }

        if (IntegrityChecker.isTampered(applicationContext)) {
            Log.w(TAG, "Motor desactivado por deteccion de integridad alterada.")
            return
        }

        val notification = sbn.notification ?: return
        val flags = notification.flags
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0 ||
            (flags and Notification.FLAG_ONGOING_EVENT) != 0
        ) {
            return
        }

        if (sbn.postTime < serviceStartTimeMs) {
            return
        }

        val appContainer = container ?: return
        val extras = notification.extras
        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            .orEmpty()
            .ifEmpty { extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty() }
        val rawConversationTitle =
            extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()

        val callKind = appContainer.ruleMatcherEngine.classifyCallNotification(
            category = notification.category,
            title = rawTitle,
            text = rawText
        )

        if (callKind == CallNotificationKind.ACTIVE_OR_INCOMING_CALL) {
            return
        }

        val replyAction = extractReplyAction(notification)

        if (callKind == CallNotificationKind.MISSED_CALL) {
            val sender = cleanSenderTitle(
                appContainer.ruleMatcherEngine.extractMissedCallSender(
                    title = rawTitle,
                    text = rawText,
                    conversationTitle = rawConversationTitle
                )
            )
            if (sender.isBlank()) return
            val summary = rawText.ifBlank { rawTitle.ifBlank { "Llamada perdida de WhatsApp" } }
            serviceScope.launch {
                processMissedCall(
                    appContainer = appContainer,
                    packageName = packageName,
                    sender = sender,
                    callSummary = summary,
                    timestamp = sbn.postTime,
                    directReplyAction = replyAction
                )
            }
            return
        }

        if (replyAction == null) return
        val extracted = extractIncomingMessage(notification, sbn.postTime) ?: return

        if (extracted.messageTimestamp > 0L && extracted.messageTimestamp < serviceStartTimeMs) {
            return
        }

        // Cache valid RemoteInput action for individual contacts (Level 2 missed-call support)
        if (!extracted.isGroup) {
            val contactKey = appContainer.ruleMatcherEngine.normalize(extracted.sender)
            if (contactKey.isNotEmpty()) {
                cacheReplyAction(contactKey, packageName, replyAction)
            }
        }

        serviceScope.launch {
            processIncomingMessage(
                appContainer = appContainer,
                packageName = packageName,
                extracted = extracted,
                replyAction = replyAction
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun cacheReplyAction(
        senderKey: String,
        packageName: String,
        replyAction: ReplyAction
    ) {
        if (cachedReplyActions.size >= MAX_CACHED_ACTIONS) {
            val oldestKey = cachedReplyActions.entries.minByOrNull { it.value.cachedAtMs }?.key
            if (oldestKey != null) {
                cachedReplyActions.remove(oldestKey)
            }
        }
        cachedReplyActions[senderKey] = CachedReplyAction(
            action = replyAction,
            packageName = packageName,
            cachedAtMs = System.currentTimeMillis()
        )
    }

    private suspend fun processMissedCall(
        appContainer: AppContainer,
        packageName: String,
        sender: String,
        callSummary: String,
        timestamp: Long,
        directReplyAction: ReplyAction?
    ) {
        if (IntegrityChecker.isTampered(applicationContext)) return

        val settings = appContainer.settingsRepository.getSettings()
        if (!settings.masterEnabled) return
        if (!settings.isPackageAllowed(packageName)) return

        val engine = appContainer.ruleMatcherEngine
        val now = LocalDateTime.now()
        if (!engine.isWithinSchedule(
                now = now.toLocalTime(),
                startMinutes = settings.scheduleStartMinutes,
                endMinutes = settings.scheduleEndMinutes,
                scheduleEnabled = settings.scheduleEnabled
            )
        ) {
            return
        }

        if (engine.isContactBlocked(
                senderName = sender,
                contactsCsv = settings.excludedContactsCsv,
                useWhitelistMode = settings.useWhitelistMode
            )
        ) {
            return
        }

        val senderKey = engine.normalize(sender).ifEmpty { sender.lowercase() }
        val guard = appContainer.antiSpamGuard
        if (guard.isDuplicateOrMarkSeen(
                packageName = packageName,
                senderKey = senderKey,
                messageText = "missed_call:${engine.normalize(callSummary)}",
                messageTimestamp = timestamp
            )
        ) {
            return
        }

        if (guard.isInCooldown(senderKey, settings.cooldownMinutes)) {
            return
        }

        val activeRules = appContainer.agentRepository.getActiveRules()
        val match = engine.findMissedCallMatch(
            senderName = sender,
            rules = activeRules,
            now = now
        ) ?: return

        val delaySeconds = settings.replyDelaySeconds
        if (delaySeconds > 0) {
            delay(delaySeconds * 1000L)
        }

        val latestSettings = appContainer.settingsRepository.getSettings()
        if (!latestSettings.masterEnabled || IntegrityChecker.isTampered(applicationContext)) return
        if (guard.isInCooldown(senderKey, latestSettings.cooldownMinutes)) return

        // Level 1: Direct RemoteInput attached to the missed call notification
        var sentAutomatically = false
        if (directReplyAction != null) {
            sentAutomatically = sendNativeReply(directReplyAction, match.renderedReply)
        }

        // Level 2: Cached RemoteInput from the contact's latest normal WhatsApp message
        if (!sentAutomatically) {
            val cached = cachedReplyActions[senderKey]
            if (cached != null) {
                sentAutomatically = sendNativeReply(cached.action, match.renderedReply)
                if (!sentAutomatically) {
                    cachedReplyActions.remove(senderKey)
                }
            }
        }

        val normalizedReply = engine.normalize(match.renderedReply)
        if (sentAutomatically) {
            guard.recordReplySent(senderKey, normalizedReply)
            appContainer.agentRepository.recordReply(
                packageName = packageName,
                sender = sender,
                receivedMessage = "[Llamada perdida] $callSummary",
                matchedRuleName = match.rule.name,
                sentReply = match.renderedReply
            )
        } else {
            // Level 3: 1-tap fallback notification + log so the missed call is never lost
            guard.recordReplySent(senderKey, normalizedReply)
            appContainer.agentRepository.recordReply(
                packageName = packageName,
                sender = sender,
                receivedMessage = "[Llamada perdida] $callSummary",
                matchedRuleName = "${match.rule.name} (Respaldo 1 toque)",
                sentReply = match.renderedReply
            )
            postMissedCallFallbackNotification(
                packageName = packageName,
                sender = sender,
                firstName = engine.extractFirstName(sender),
                replyText = match.renderedReply
            )
        }
    }

    private suspend fun processIncomingMessage(
        appContainer: AppContainer,
        packageName: String,
        extracted: ExtractedNotificationMessage,
        replyAction: ReplyAction
    ) {
        if (IntegrityChecker.isTampered(applicationContext)) return

        val settings = appContainer.settingsRepository.getSettings()
        if (!settings.masterEnabled) return
        if (!settings.isPackageAllowed(packageName)) return

        val engine = appContainer.ruleMatcherEngine
        val now = LocalDateTime.now()
        if (!engine.isWithinSchedule(
                now = now.toLocalTime(),
                startMinutes = settings.scheduleStartMinutes,
                endMinutes = settings.scheduleEndMinutes,
                scheduleEnabled = settings.scheduleEnabled
            )
        ) {
            return
        }

        if (extracted.isGroup && settings.ignoreGroups) {
            return
        }

        if (engine.isContactBlocked(
                senderName = extracted.sender,
                contactsCsv = settings.excludedContactsCsv,
                useWhitelistMode = settings.useWhitelistMode
            )
        ) {
            return
        }

        val senderKey = engine.normalize(extracted.sender).ifEmpty { extracted.sender.lowercase() }
        val normalizedIncoming = engine.normalize(extracted.messageText)
        if (normalizedIncoming.isEmpty()) return

        val guard = appContainer.antiSpamGuard
        if (guard.isOwnRecentReply(senderKey, normalizedIncoming)) {
            return
        }

        if (guard.isDuplicateOrMarkSeen(
                packageName = packageName,
                senderKey = senderKey,
                messageText = normalizedIncoming,
                messageTimestamp = extracted.messageTimestamp
            )
        ) {
            return
        }

        if (guard.isInCooldown(senderKey, settings.cooldownMinutes)) {
            return
        }

        val activeRules = appContainer.agentRepository.getActiveRules()
        val match = engine.findMatch(
            incomingMessage = extracted.messageText,
            senderName = extracted.sender,
            rules = activeRules,
            now = now
        ) ?: return

        val delaySeconds = settings.replyDelaySeconds
        if (delaySeconds > 0) {
            delay(delaySeconds * 1000L)
        }

        val latestSettings = appContainer.settingsRepository.getSettings()
        if (!latestSettings.masterEnabled || IntegrityChecker.isTampered(applicationContext)) return
        if (guard.isInCooldown(senderKey, latestSettings.cooldownMinutes)) return

        val sent = sendNativeReply(replyAction, match.renderedReply)
        if (sent) {
            guard.recordReplySent(
                senderKey = senderKey,
                normalizedReplyText = engine.normalize(match.renderedReply)
            )
            appContainer.agentRepository.recordReply(
                packageName = packageName,
                sender = extracted.sender,
                receivedMessage = extracted.messageText,
                matchedRuleName = match.rule.name,
                sentReply = match.renderedReply
            )
        }
    }

    private fun ensureMissedCallFallbackChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(MISSED_CALL_CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                MISSED_CALL_CHANNEL_ID,
                getString(R.string.missed_call_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.missed_call_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun postMissedCallFallbackNotification(
        packageName: String,
        sender: String,
        firstName: String,
        replyText: String
    ) {
        if (!PermissionHelper.hasPostNotificationsPermission(applicationContext)) return
        ensureMissedCallFallbackChannel()

        val encodedText = Uri.encode(replyText)
        val digitsOnly = sender.filter { it.isDigit() }
        val openWhatsAppIntent = if (digitsOnly.length >= 10) {
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/$digitsOnly?text=$encodedText")
            ).apply {
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(packageName)
                putExtra(Intent.EXTRA_TEXT, replyText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val notificationId = MISSED_CALL_NOTIFICATION_BASE_ID + (sender.hashCode() and 0x3FF)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            openWhatsAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, MISSED_CALL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Llamada perdida de $firstName — Toca para enviar respuesta rapida")
            .setContentText(replyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(replyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { manager?.notify(notificationId, notification) }
    }

    private fun extractIncomingMessage(
        notification: Notification,
        fallbackTimestamp: Long
    ): ExtractedNotificationMessage? {
        val extras = notification.extras ?: return null
        val extraTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val extraConversationTitle =
            extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
        val extraIsGroup = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)

        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null) {
            val localUserName = messagingStyle.user.name?.toString()?.trim()
            val localUserKey = messagingStyle.user.key
            val incomingMessages = messagingStyle.messages.filter { msg ->
                val textValid = !msg.text.isNullOrBlank()
                val senderPerson = msg.person
                val isSelf = senderPerson != null && (
                    (!localUserKey.isNullOrBlank() && senderPerson.key == localUserKey) ||
                        (!localUserName.isNullOrBlank() && senderPerson.name?.toString()?.trim() == localUserName)
                    )
                textValid && !isSelf
            }

            val latest = incomingMessages.lastOrNull()
            if (latest != null) {
                val text = latest.text?.toString()?.trim().orEmpty()
                val personName = latest.person?.name?.toString()?.trim().orEmpty()
                val conversationTitle = messagingStyle.conversationTitle?.toString()?.trim()
                    .orEmpty()
                    .ifEmpty { extraConversationTitle }
                val isGroup = extraIsGroup ||
                    messagingStyle.isGroupConversation ||
                    (conversationTitle.isNotEmpty() && personName.isNotEmpty() && conversationTitle != personName) ||
                    looksLikeGroupTitle(extraTitle)
                val sender = personName
                    .ifEmpty { cleanSenderTitle(extraTitle) }
                    .ifEmpty { conversationTitle }

                if (sender.isNotBlank() && text.isNotBlank()) {
                    return ExtractedNotificationMessage(
                        sender = sender,
                        messageText = text,
                        messageTimestamp = if (latest.timestamp > 0L) latest.timestamp else fallbackTimestamp,
                        isGroup = isGroup
                    )
                }
            }
        }

        val rawText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            .orEmpty()
            .ifEmpty { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty() }

        if (rawText.isBlank()) return null

        val isGroup = extraIsGroup ||
            (extraConversationTitle.isNotEmpty() && extraConversationTitle != extraTitle) ||
            looksLikeGroupTitle(extraTitle)

        val sender = cleanSenderTitle(extraTitle.ifEmpty { extraConversationTitle })
        if (sender.isBlank()) return null

        return ExtractedNotificationMessage(
            sender = sender,
            messageText = rawText,
            messageTimestamp = fallbackTimestamp,
            isGroup = isGroup
        )
    }

    private fun looksLikeGroupTitle(title: String): Boolean {
        if (title.isBlank()) return false
        return title.contains(": ") || GROUP_COUNT_PATTERN.containsMatchIn(title)
    }

    private fun cleanSenderTitle(rawTitle: String): String {
        val withoutCount = rawTitle.replace(UNREAD_COUNT_SUFFIX_PATTERN, "").trim()
        return withoutCount.substringBefore(":").trim()
    }

    private fun extractReplyAction(notification: Notification): ReplyAction? {
        notification.actions?.forEach { action ->
            val pendingIntent = action.actionIntent
            val remoteInputs = action.remoteInputs
            if (pendingIntent != null && !remoteInputs.isNullOrEmpty()) {
                val targetInput = remoteInputs.firstOrNull { it.allowFreeFormInput }
                    ?: remoteInputs.first()
                return ReplyAction.Platform(
                    actionIntent = pendingIntent,
                    remoteInputs = remoteInputs,
                    primaryResultKey = targetInput.resultKey
                )
            }
        }

        val wearableExtender = NotificationCompat.WearableExtender(notification)
        wearableExtender.actions.forEach { action ->
            val pendingIntent = action.actionIntent
            val remoteInputs = action.remoteInputs
            if (pendingIntent != null && !remoteInputs.isNullOrEmpty()) {
                val targetInput = remoteInputs.firstOrNull { it.allowFreeFormInput }
                    ?: remoteInputs.first()
                return ReplyAction.Compat(
                    actionIntent = pendingIntent,
                    remoteInputs = remoteInputs,
                    primaryResultKey = targetInput.resultKey
                )
            }
        }

        return null
    }

    private fun sendNativeReply(replyAction: ReplyAction, replyText: String): Boolean {
        return runCatching {
            val replyIntent = Intent()
            val resultsBundle = Bundle().apply {
                putCharSequence(replyAction.primaryResultKey, replyText)
            }
            when (replyAction) {
                is ReplyAction.Platform -> {
                    PlatformRemoteInput.addResultsToIntent(
                        replyAction.remoteInputs,
                        replyIntent,
                        resultsBundle
                    )
                    replyAction.actionIntent.send(applicationContext, 0, replyIntent)
                }

                is ReplyAction.Compat -> {
                    CompatRemoteInput.addResultsToIntent(
                        replyAction.remoteInputs,
                        replyIntent,
                        resultsBundle
                    )
                    replyAction.actionIntent.send(applicationContext, 0, replyIntent)
                }
            }
            true
        }.onFailure { error ->
            Log.e(TAG, "Error enviando respuesta nativa por RemoteInput", error)
        }.getOrDefault(false)
    }

    private data class CachedReplyAction(
        val action: ReplyAction,
        val packageName: String,
        val cachedAtMs: Long
    )

    private data class ExtractedNotificationMessage(
        val sender: String,
        val messageText: String,
        val messageTimestamp: Long,
        val isGroup: Boolean
    )

    private sealed class ReplyAction {
        abstract val actionIntent: PendingIntent
        abstract val primaryResultKey: String

        data class Platform(
            override val actionIntent: PendingIntent,
            val remoteInputs: Array<PlatformRemoteInput>,
            override val primaryResultKey: String
        ) : ReplyAction()

        data class Compat(
            override val actionIntent: PendingIntent,
            val remoteInputs: Array<CompatRemoteInput>,
            override val primaryResultKey: String
        ) : ReplyAction()
    }

    companion object {
        private const val TAG = "WhatsAutoListener"
        private const val MISSED_CALL_CHANNEL_ID = "mc_missed_call_fallback_channel"
        private const val MISSED_CALL_NOTIFICATION_BASE_ID = 5200
        private const val MAX_CACHED_ACTIONS = 100
        private val GROUP_COUNT_PATTERN = Regex("\\(\\d+\\s+mensajes?\\)|\\(\\d+\\s+messages?\\)", RegexOption.IGNORE_CASE)
        private val UNREAD_COUNT_SUFFIX_PATTERN = Regex("\\s*\\(\\d+\\s+(mensajes?|messages?)\\)\\s*$", RegexOption.IGNORE_CASE)
    }
}

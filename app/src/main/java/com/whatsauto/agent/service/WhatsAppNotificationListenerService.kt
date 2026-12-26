package com.whatsauto.agent.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput as PlatformRemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput as CompatRemoteInput
import com.whatsauto.agent.WhatsAutoApplication
import com.whatsauto.agent.data.preferences.AgentSettings
import com.whatsauto.agent.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class WhatsAppNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var serviceStartTimeMs: Long = System.currentTimeMillis()

    private val container: AppContainer?
        get() = (application as? WhatsAutoApplication)?.container

    override fun onCreate() {
        super.onCreate()
        serviceStartTimeMs = System.currentTimeMillis()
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
            if (settings.masterEnabled) {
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

        val replyAction = extractReplyAction(notification) ?: return
        val extracted = extractIncomingMessage(notification, sbn.postTime) ?: return

        if (extracted.messageTimestamp > 0L && extracted.messageTimestamp < serviceStartTimeMs) {
            return
        }

        val appContainer = container ?: return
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

    private suspend fun processIncomingMessage(
        appContainer: AppContainer,
        packageName: String,
        extracted: ExtractedNotificationMessage,
        replyAction: ReplyAction
    ) {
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
        if (!latestSettings.masterEnabled) return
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
        private val GROUP_COUNT_PATTERN = Regex("\\(\\d+\\s+mensajes?\\)|\\(\\d+\\s+messages?\\)", RegexOption.IGNORE_CASE)
        private val UNREAD_COUNT_SUFFIX_PATTERN = Regex("\\s*\\(\\d+\\s+(mensajes?|messages?)\\)\\s*$", RegexOption.IGNORE_CASE)
    }
}

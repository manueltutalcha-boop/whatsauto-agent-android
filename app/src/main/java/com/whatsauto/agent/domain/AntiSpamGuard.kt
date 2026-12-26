package com.whatsauto.agent.domain

import java.security.MessageDigest

class AntiSpamGuard(
    private val maxCacheSize: Int = 500,
    private val duplicateTtlMillis: Long = 10 * 60 * 1000L,
    private val selfEchoTtlMillis: Long = 2 * 60 * 1000L
) {
    private val lock = Any()

    private val seenNotifications = object : LinkedHashMap<String, Long>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean {
            return size > maxCacheSize
        }
    }

    private val contactLastReplyMs = LinkedHashMap<String, Long>(64, 0.75f, true)
    private val recentOutgoingReplies = LinkedHashMap<String, Long>(64, 0.75f, true)

    fun computeNotificationHash(
        packageName: String,
        senderKey: String,
        messageText: String,
        messageTimestamp: Long
    ): String {
        val raw = "$packageName|$senderKey|$messageText|$messageTimestamp"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isDuplicateOrMarkSeen(
        packageName: String,
        senderKey: String,
        messageText: String,
        messageTimestamp: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = synchronized(lock) {
        pruneExpired(seenNotifications, duplicateTtlMillis, nowMillis)
        val hash = computeNotificationHash(packageName, senderKey, messageText, messageTimestamp)
        val previous = seenNotifications[hash]
        if (previous != null && (nowMillis - previous) < duplicateTtlMillis) {
            true
        } else {
            seenNotifications[hash] = nowMillis
            false
        }
    }

    fun isOwnRecentReply(
        senderKey: String,
        normalizedText: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = synchronized(lock) {
        pruneExpired(recentOutgoingReplies, selfEchoTtlMillis, nowMillis)
        val echoKey = "$senderKey|$normalizedText"
        val sentAt = recentOutgoingReplies[echoKey]
        sentAt != null && (nowMillis - sentAt) < selfEchoTtlMillis
    }

    fun isInCooldown(
        senderKey: String,
        cooldownMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = synchronized(lock) {
        if (cooldownMinutes <= 0) return false
        val lastReply = contactLastReplyMs[senderKey] ?: return false
        val cooldownMillis = cooldownMinutes * 60_000L
        (nowMillis - lastReply) < cooldownMillis
    }

    fun recordReplySent(
        senderKey: String,
        normalizedReplyText: String,
        nowMillis: Long = System.currentTimeMillis()
    ) = synchronized(lock) {
        contactLastReplyMs[senderKey] = nowMillis
        recentOutgoingReplies["$senderKey|$normalizedReplyText"] = nowMillis
        pruneExpired(recentOutgoingReplies, selfEchoTtlMillis, nowMillis)
    }

    fun seedContactCooldown(senderKey: String, lastReplyMillis: Long) = synchronized(lock) {
        val existing = contactLastReplyMs[senderKey]
        if (existing == null || lastReplyMillis > existing) {
            contactLastReplyMs[senderKey] = lastReplyMillis
        }
    }

    private fun pruneExpired(map: MutableMap<String, Long>, ttlMillis: Long, nowMillis: Long) {
        val iterator = map.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMillis - entry.value >= ttlMillis) {
                iterator.remove()
            }
        }
    }
}

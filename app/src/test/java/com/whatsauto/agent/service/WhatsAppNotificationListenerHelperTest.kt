package com.whatsauto.agent.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppNotificationListenerHelperTest {

    @Test
    fun detectGroupConversation_doesNotFlagOneOnOneWithUnreadCountAsGroup() {
        assertFalse(
            WhatsAppNotificationListenerService.detectGroupConversation(
                extraIsGroup = false,
                messagingStyleIsGroup = false,
                conversationTitle = "Juan Perez (2 mensajes)",
                personName = "Juan Perez",
                extraTitle = "Juan Perez (2 mensajes)"
            )
        )
        assertFalse(
            WhatsAppNotificationListenerService.detectGroupConversation(
                extraIsGroup = false,
                messagingStyleIsGroup = false,
                conversationTitle = "",
                personName = "",
                extraTitle = "Maria (3 messages)"
            )
        )
    }

    @Test
    fun detectGroupConversation_detectsRealGroupChats() {
        assertTrue(
            WhatsAppNotificationListenerService.detectGroupConversation(
                extraIsGroup = true,
                messagingStyleIsGroup = false,
                conversationTitle = "Familia",
                personName = "Mama",
                extraTitle = "Familia: Mama"
            )
        )
        assertTrue(
            WhatsAppNotificationListenerService.detectGroupConversation(
                extraIsGroup = false,
                messagingStyleIsGroup = false,
                conversationTitle = "Grupo Trabajo (5 mensajes)",
                personName = "Carlos",
                extraTitle = "Grupo Trabajo (5 mensajes)"
            )
        )
        assertTrue(
            WhatsAppNotificationListenerService.detectGroupConversation(
                extraIsGroup = false,
                messagingStyleIsGroup = false,
                conversationTitle = "",
                personName = "",
                extraTitle = "Amigos: Pedro"
            )
        )
    }

    @Test
    fun cleanSenderTitle_stripsUnreadCountAndGroupSuffix() {
        assertEquals("Juan Perez", WhatsAppNotificationListenerService.cleanSenderTitle("Juan Perez (2 mensajes)"))
        assertEquals("Maria", WhatsAppNotificationListenerService.cleanSenderTitle("Maria (4 messages)"))
    }

    @Test
    fun isNotificationTooOld_allowsMinorClockSkewAndRejectsStaleMessages() {
        val now = 1_700_000_000_000L
        assertFalse(WhatsAppNotificationListenerService.isNotificationTooOld(now - 30_000L, now))
        assertFalse(WhatsAppNotificationListenerService.isNotificationTooOld(now + 5_000L, now))
        assertTrue(WhatsAppNotificationListenerService.isNotificationTooOld(now - 10 * 60 * 1000L, now))
    }
}

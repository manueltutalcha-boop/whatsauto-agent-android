package com.whatsauto.agent.data.backup

import com.whatsauto.agent.data.local.DefaultRulesProvider
import com.whatsauto.agent.data.local.MatchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesJsonBackupTest {

    @Test
    fun toJsonAndFromJson_roundTripsAllRulesAccurately() {
        val original = DefaultRulesProvider.defaultRules()
        val json = RulesJsonBackup.toJson(original, exportedAtMillis = 1735267200000L)

        val restoredResult = RulesJsonBackup.fromJson(json)
        assertTrue(restoredResult.isSuccess)

        val restored = restoredResult.getOrThrow()
        assertEquals(original.size, restored.size)
        for (i in original.indices) {
            assertEquals(0L, restored[i].id)
            assertEquals(original[i].name, restored[i].name)
            assertEquals(original[i].keywords, restored[i].keywords)
            assertEquals(original[i].replyTemplate, restored[i].replyTemplate)
            assertEquals(original[i].matchType, restored[i].matchType)
            assertEquals(original[i].priority, restored[i].priority)
            assertEquals(original[i].isEnabled, restored[i].isEnabled)
        }
    }

    @Test
    fun fromJson_supportsPlainArrayAndHandlesInvalidInputSafely() {
        val arrayJson = """
            [
              {
                "name": "Catalogo",
                "keywords": "catalogo, precios",
                "replyTemplate": "Hola {nombre}, aqui tienes el catalogo.",
                "matchType": "KEYWORDS_ANY",
                "priority": 3,
                "isEnabled": true
              }
            ]
        """.trimIndent()

        val parsed = RulesJsonBackup.fromJson(arrayJson).getOrThrow()
        assertEquals(1, parsed.size)
        assertEquals("Catalogo", parsed[0].name)
        assertEquals(MatchType.KEYWORDS_ANY, parsed[0].matchType)

        assertTrue(RulesJsonBackup.fromJson("").isFailure)
        assertTrue(RulesJsonBackup.fromJson("not valid json").isFailure)
        assertTrue(RulesJsonBackup.fromJson("""{"rules": []}""").isFailure)
    }
}

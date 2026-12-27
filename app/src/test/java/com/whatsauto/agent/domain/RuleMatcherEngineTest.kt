package com.whatsauto.agent.domain

import com.whatsauto.agent.data.local.DefaultRulesProvider
import com.whatsauto.agent.data.local.MatchType
import com.whatsauto.agent.data.local.ReplyRuleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class RuleMatcherEngineTest {

    private lateinit var engine: RuleMatcherEngine
    private val fixedNow = LocalDateTime.of(2026, 12, 26, 14, 35)

    @Before
    fun setUp() {
        engine = RuleMatcherEngine()
    }

    @Test
    fun normalize_removesAccentsPunctuationAndExtraSpaces() {
        val raw = "  ¡HÓLA!!  ¿Cuál es la COTIZACIÓN y ubicación, por favor??  "
        val expected = "hola cual es la cotizacion y ubicacion por favor"
        assertEquals(expected, engine.normalize(raw))
    }

    @Test
    fun findMatch_matchesMultipleKeywordsIgnoringAccentsAndCase() {
        val rules = DefaultRulesProvider.defaultRules()

        val result = engine.findMatch(
            incomingMessage = "¿Podrías darme una COTIZACIÓN del catálogo?",
            senderName = "Laura Gomez",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Precios / Costos", result!!.rule.name)
        assertTrue(result.renderedReply.contains("Laura"))
    }

    @Test
    fun findMatch_respectsAscendingPriorityOrder() {
        val rules = listOf(
            ReplyRuleEntity(
                id = 1,
                name = "Baja prioridad",
                keywords = "precio, hola",
                replyTemplate = "Respuesta baja",
                matchType = MatchType.KEYWORDS_ANY,
                priority = 10,
                isEnabled = true
            ),
            ReplyRuleEntity(
                id = 2,
                name = "Alta prioridad",
                keywords = "precio",
                replyTemplate = "Respuesta alta",
                matchType = MatchType.KEYWORDS_ANY,
                priority = 1,
                isEnabled = true
            )
        )

        val result = engine.findMatch(
            incomingMessage = "Hola, cual es el precio?",
            senderName = "Andres",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Alta prioridad", result!!.rule.name)
        assertEquals("Respuesta alta", result.renderedReply)
    }

    @Test
    fun findMatch_usesFallbackOnlyWhenEnabledAndNoPreviousRuleMatches() {
        val disabledFallbackRules = DefaultRulesProvider.defaultRules()
        val noMatch = engine.findMatch(
            incomingMessage = "Te envio el comprobante adjunto",
            senderName = "Mateo Ruiz",
            rules = disabledFallbackRules,
            now = fixedNow
        )
        assertNull(noMatch)

        val enabledFallbackRules = disabledFallbackRules.map { rule ->
            if (rule.matchType == MatchType.FALLBACK) rule.copy(isEnabled = true) else rule
        }
        val fallbackMatch = engine.findMatch(
            incomingMessage = "Te envio el comprobante adjunto",
            senderName = "Mateo Ruiz",
            rules = enabledFallbackRules,
            now = fixedNow
        )

        assertNotNull(fallbackMatch)
        assertEquals(MatchType.FALLBACK, fallbackMatch!!.rule.matchType)
        assertEquals(
            "Hola Mateo, recibi tu mensaje a las 14:35. En este momento no puedo responder personalmente, te escribo pronto.",
            fallbackMatch.renderedReply
        )
    }

    @Test
    fun renderTemplate_replacesNameTimeAndDateVariables() {
        val template = "Hola {nombre}, hoy {fecha} a las {hora} recibimos tu mensaje."
        val rendered = engine.renderTemplate(
            template = template,
            senderName = "Camila Torres",
            now = fixedNow
        )

        assertEquals(
            "Hola Camila, hoy 26/12/2026 a las 14:35 recibimos tu mensaje.",
            rendered
        )
    }

    @Test
    fun renderTemplate_usesFriendlyDefaultWhenSenderBlank() {
        val rendered = engine.renderTemplate(
            template = "Hola {nombre}!",
            senderName = "   ",
            now = fixedNow
        )
        assertEquals("Hola amigo!", rendered)
    }

    @Test
    fun findMatch_supportsContainsAndExactModes() {
        val rules = listOf(
            ReplyRuleEntity(
                id = 1,
                name = "Exacta",
                keywords = "si confirmo",
                replyTemplate = "Confirmado",
                matchType = MatchType.EXACT,
                priority = 1,
                isEnabled = true
            ),
            ReplyRuleEntity(
                id = 2,
                name = "Frase",
                keywords = "quiero agendar",
                replyTemplate = "Te agendamos pronto",
                matchType = MatchType.CONTAINS,
                priority = 2,
                isEnabled = true
            )
        )

        val exactMatch = engine.findMatch("¡Sí, confirmo!", "Ana", rules, fixedNow)
        assertNotNull(exactMatch)
        assertEquals("Exacta", exactMatch!!.rule.name)

        val exactMiss = engine.findMatch("Sí confirmo para mañana", "Ana", rules, fixedNow)
        assertNull(exactMiss)

        val containsMatch = engine.findMatch("Hola, quiero agendar una cita", "Ana", rules, fixedNow)
        assertNotNull(containsMatch)
        assertEquals("Frase", containsMatch!!.rule.name)
    }

    @Test
    fun findMatch_returnsNullWhenNoRuleMatchesOrInputIsBlank() {
        val rules = DefaultRulesProvider.defaultRules()
        assertNull(engine.findMatch("   ", "Pedro", rules, fixedNow))
        assertNull(engine.findMatch("Mensaje totalmente ajeno sin triggers", "Pedro", rules, fixedNow))
    }

    @Test
    fun isWithinSchedule_handlesNormalAndOvernightWindows() {
        assertTrue(engine.isWithinSchedule(LocalTime.of(10, 0), 8 * 60, 20 * 60, true))
        assertFalse(engine.isWithinSchedule(LocalTime.of(22, 0), 8 * 60, 20 * 60, true))
        assertTrue(engine.isWithinSchedule(LocalTime.of(22, 0), 8 * 60, 20 * 60, false))

        assertTrue(engine.isWithinSchedule(LocalTime.of(23, 30), 22 * 60, 7 * 60, true))
        assertTrue(engine.isWithinSchedule(LocalTime.of(6, 15), 22 * 60, 7 * 60, true))
        assertFalse(engine.isWithinSchedule(LocalTime.of(12, 0), 22 * 60, 7 * 60, true))
    }

    @Test
    fun isContactBlocked_handlesBlacklistAndWhitelist() {
        val csv = "Mama, Jefe VIP, Familia"
        assertTrue(engine.isContactBlocked("Mamá ❤️", csv, useWhitelistMode = false))
        assertTrue(engine.isContactBlocked("Mi Jefe VIP", csv, useWhitelistMode = false))
        assertFalse(engine.isContactBlocked("Cliente Nuevo", csv, useWhitelistMode = false))

        assertFalse(engine.isContactBlocked("Mamá", csv, useWhitelistMode = true))
        assertTrue(engine.isContactBlocked("Cliente Nuevo", csv, useWhitelistMode = true))
    }

    @Test
    fun findMissedCallMatch_returnsDefaultMissedCallReplyAndIgnoresNormalTextMatches() {
        val rules = DefaultRulesProvider.defaultRules()

        val missedMatch = engine.findMissedCallMatch(
            senderName = "Juan Pablo",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(missedMatch)
        assertEquals(MatchType.MISSED_CALL, missedMatch!!.rule.matchType)
        assertTrue(missedMatch.renderedReply.contains("¡Quiubo pues Juan!"))

        // Regular message matching must never trigger MISSED_CALL rule
        val normalNoMatch = engine.findMatch(
            incomingMessage = "mensaje sin palabras clave",
            senderName = "Juan Pablo",
            rules = rules,
            now = fixedNow
        )
        assertNull(normalNoMatch)
    }

    @Test
    fun classifyCallNotification_distinguishesMissedFromActiveIncomingCalls() {
        assertEquals(
            CallNotificationKind.MISSED_CALL,
            engine.classifyCallNotification("missed_call", "Carlos", "Llamada de voz perdida")
        )
        assertEquals(
            CallNotificationKind.MISSED_CALL,
            engine.classifyCallNotification(null, "Ana", "Videollamada perdida")
        )
        assertEquals(
            CallNotificationKind.MISSED_CALL,
            engine.classifyCallNotification(null, "Missed voice call from Pedro", "")
        )
        assertEquals(
            CallNotificationKind.ACTIVE_OR_INCOMING_CALL,
            engine.classifyCallNotification("call", "Carlos", "Llamada entrante de WhatsApp")
        )
        assertEquals(
            CallNotificationKind.ACTIVE_OR_INCOMING_CALL,
            engine.classifyCallNotification(null, "Carlos", "Incoming video call")
        )
        assertEquals(
            CallNotificationKind.ACTIVE_OR_INCOMING_CALL,
            engine.classifyCallNotification(null, "Carlos", "Llamada en curso")
        )
        assertEquals(
            CallNotificationKind.NOT_A_CALL,
            engine.classifyCallNotification("msg", "Carlos", "Hola, cual es el precio?")
        )
    }

    @Test
    fun extractMissedCallSender_handlesStandardAndPhraseTitles() {
        assertEquals(
            "Maria Gomez",
            engine.extractMissedCallSender("Maria Gomez", "Llamada de voz perdida")
        )
        assertEquals(
            "Carlos Ruiz",
            engine.extractMissedCallSender("Llamada perdida de Carlos Ruiz", "")
        )
        assertEquals(
            "Sofia",
            engine.extractMissedCallSender("Missed video call from Sofia", "")
        )
    }
}

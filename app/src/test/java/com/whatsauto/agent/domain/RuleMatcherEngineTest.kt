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
    fun defaultRules_containsSevenCleanClientRules() {
        val rules = DefaultRulesProvider.defaultRules()
        assertEquals(7, rules.size)
        assertEquals(6, rules.count { it.isEnabled })
        assertEquals(1, rules.count { it.matchType == MatchType.MISSED_CALL && it.isEnabled })
        assertEquals(1, rules.count { it.matchType == MatchType.FALLBACK && !it.isEnabled })
        assertTrue(rules.any { it.name == "Despedida / Finalizacion" && it.priority == 4 && it.isEnabled })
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
        assertEquals("Precios / Cotizaciones", result!!.rule.name)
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
        val defaultRules = DefaultRulesProvider.defaultRules()
        val noMatch = engine.findMatch(
            incomingMessage = "Te envio el comprobante adjunto",
            senderName = "Mateo Ruiz",
            rules = defaultRules,
            now = fixedNow
        )
        assertNull(noMatch)

        val enabledFallbackRules = defaultRules.map { rule ->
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
        assertTrue(fallbackMatch.renderedReply.contains("Hola Mateo, recibí tu mensaje a las 14:35."))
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
        assertTrue(missedMatch.renderedReply.contains("Hola Juan 📞"))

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

    @Test
    fun textNormalizer_collapsesStretchedLettersAndGeneratesSpanishPhonetics() {
        assertEquals("hola", TextNormalizer.normalize("holaaaaa!!!"))
        assertEquals("buenas", TextNormalizer.normalize("buenaaas"))
        assertEquals("urgente", TextNormalizer.normalize("urgente!!!"))

        assertEquals(TextNormalizer.toSpanishPhonetic("precio"), TextNormalizer.toSpanishPhonetic("presio"))
        assertEquals(TextNormalizer.toSpanishPhonetic("hola"), TextNormalizer.toSpanishPhonetic("olaaaaa"))
        assertEquals(TextNormalizer.toSpanishPhonetic("vale"), TextNormalizer.toSpanishPhonetic("bale"))
        assertEquals(TextNormalizer.toSpanishPhonetic("computador"), TextNormalizer.toSpanishPhonetic("conputador"))
        assertEquals(TextNormalizer.toSpanishPhonetic("ubicacion"), TextNormalizer.toSpanishPhonetic("ubicasion"))
        assertEquals(TextNormalizer.toSpanishPhonetic("cotizacion"), TextNormalizer.toSpanishPhonetic("cotisasion"))
        assertEquals(TextNormalizer.toSpanishPhonetic("televisor"), TextNormalizer.toSpanishPhonetic("telebisor"))
        assertEquals(TextNormalizer.toSpanishPhonetic("llamar"), TextNormalizer.toSpanishPhonetic("yamar"))
        // "ch" must not lose its 'h'
        assertTrue(TextNormalizer.toSpanishPhonetic("chao").startsWith("ch"))
    }

    @Test
    fun fuzzyMatcher_computesDamerauLevenshteinWithTranspositions() {
        assertEquals(0, FuzzyMatcher.damerauLevenshteinDistance("precio", "precio"))
        assertEquals(1, FuzzyMatcher.damerauLevenshteinDistance("preico", "precio"))
        assertEquals(1, FuzzyMatcher.damerauLevenshteinDistance("urgnte", "urgente"))
        assertEquals(1, FuzzyMatcher.damerauLevenshteinDistance("cuamto", "cuanto"))
        assertEquals(2, FuzzyMatcher.damerauLevenshteinDistance("conputadr", "computador"))
    }

    @Test
    fun findMatch_handlesStretchedAndColombianGreetingTypos() {
        val rules = DefaultRulesProvider.defaultRules()

        val result = engine.findMatch(
            incomingMessage = "olaaaaa wenos dias",
            senderName = "Daniela",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(result)
        assertEquals("Saludo", result!!.rule.name)
        assertEquals("hola", result.matchedKeyword)
        assertEquals("\"ola\" ≈ \"hola\"", result.matchedDetail)

        val wenosOnlyRule = listOf(
            ReplyRuleEntity(
                id = 10,
                name = "Buenos dias",
                keywords = "buenos dias",
                replyTemplate = "Buenos dias {nombre}",
                matchType = MatchType.KEYWORDS_ANY,
                priority = 1,
                isEnabled = true
            )
        )
        val wenosMatch = engine.findMatch(
            incomingMessage = "olaaaaa wenos dias",
            senderName = "Daniela",
            rules = wenosOnlyRule,
            now = fixedNow
        )
        assertNotNull(wenosMatch)
        assertEquals("buenos dias", wenosMatch!!.matchedKeyword)
        assertEquals("\"wenos\" + \"dias\" ≈ \"buenos dias\"", wenosMatch.matchedDetail)
    }

    @Test
    fun findMatch_matchesSplitAndMisspelledMultiWordPhrase() {
        val rules = DefaultRulesProvider.defaultRules()

        val result = engine.findMatch(
            incomingMessage = "oye cuamto es q bale ese servicio",
            senderName = "Camilo",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Precios / Cotizaciones", result!!.rule.name)
        assertEquals("cuanto vale", result.matchedKeyword)
        assertEquals("\"cuamto\" + \"bale\" ≈ \"cuanto vale\"", result.matchedDetail)
    }

    @Test
    fun findMatch_matchesLongMisspelledKeywordInSentence() {
        val rules = listOf(
            ReplyRuleEntity(
                id = 20,
                name = "Soporte PC",
                keywords = "computador, televisor",
                replyTemplate = "Revisamos tu equipo, {nombre}.",
                matchType = MatchType.KEYWORDS_ANY,
                priority = 1,
                isEnabled = true
            )
        )

        val result = engine.findMatch(
            incomingMessage = "nesesito areglar mi conputador q esta lento",
            senderName = "Juan",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Soporte PC", result!!.rule.name)
        assertEquals("computador", result.matchedKeyword)
        assertEquals("\"conputador\" ≈ \"computador\"", result.matchedDetail)
    }

    @Test
    fun findMatch_respectsPriorityWhenMultipleMisspelledKeywordsPresent() {
        val rules = DefaultRulesProvider.defaultRules()

        val result = engine.findMatch(
            incomingMessage = "cual es el presio y ubicasion",
            senderName = "Laura",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Precios / Cotizaciones", result!!.rule.name)
        assertEquals("precio", result.matchedKeyword)
        assertEquals("\"presio\" ≈ \"precio\"", result.matchedDetail)
    }

    @Test
    fun findMatch_shortKeywordDoesNotFalseMatchInsideOtherWord() {
        val rules = listOf(
            ReplyRuleEntity(
                id = 30,
                name = "PC corto",
                keywords = "pc, tv, cv, hp",
                replyTemplate = "Respuesta tecnica",
                matchType = MatchType.KEYWORDS_ANY,
                priority = 1,
                isEnabled = true
            )
        )

        val noMatch = engine.findMatch(
            incomingMessage = "una opcion de comida",
            senderName = "Pedro",
            rules = rules,
            now = fixedNow
        )
        assertNull(noMatch)

        val exactTokenMatch = engine.findMatch(
            incomingMessage = "quiero comprar un pc nuevo",
            senderName = "Pedro",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(exactTokenMatch)
        assertEquals("pc", exactTokenMatch!!.matchedKeyword)
    }

    @Test
    fun findMatch_matchesMisspelledUrgentAndPhoneticCallWords() {
        val rules = DefaultRulesProvider.defaultRules()

        val result = engine.findMatch(
            incomingMessage = "urgnte me puedes yamar",
            senderName = "Andres",
            rules = rules,
            now = fixedNow
        )

        assertNotNull(result)
        assertEquals("Urgencias", result!!.rule.name)
        assertEquals("urgente", result.matchedKeyword)
        assertEquals("\"urgnte\" ≈ \"urgente\"", result.matchedDetail)
    }

    @Test
    fun findMatch_omitsShortConnectorsInThreeWordPhrasesAndSupportsContainsExactFuzzy() {
        val rules = listOf(
            ReplyRuleEntity(
                id = 40,
                name = "Hoja de vida",
                keywords = "hoja de vida",
                replyTemplate = "Hacemos tu hoja de vida, {nombre}.",
                matchType = MatchType.CONTAINS,
                priority = 1,
                isEnabled = true
            ),
            ReplyRuleEntity(
                id = 41,
                name = "Confirmacion exacta",
                keywords = "si confirmo",
                replyTemplate = "Confirmado!",
                matchType = MatchType.EXACT,
                priority = 2,
                isEnabled = true
            )
        )

        val phraseMatch = engine.findMatch(
            incomingMessage = "necesito hacer mi oja bida hoy",
            senderName = "Mateo",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(phraseMatch)
        assertEquals("Hoja de vida", phraseMatch!!.rule.name)
        assertEquals("\"oja\" + \"bida\" ≈ \"hoja de vida\"", phraseMatch.matchedDetail)

        val phoneticExactMatch = engine.findMatch(
            incomingMessage = "siiii konfirmo!!",
            senderName = "Mateo",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(phoneticExactMatch)
        assertEquals("Confirmacion exacta", phoneticExactMatch!!.rule.name)
    }

    @Test
    fun findMatch_handlesConversationClosingWithTyposAndRespectsHigherPriorities() {
        val rules = DefaultRulesProvider.defaultRules()

        val closing1 = engine.findMatch(
            incomingMessage = "muchas grasias asta luego",
            senderName = "Valeria",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(closing1)
        assertEquals("Despedida / Finalizacion", closing1!!.rule.name)
        assertTrue(closing1.renderedReply.contains("Valeria"))

        val priorityOverClosing = engine.findMatch(
            incomingMessage = "grasias, cuanto vale el servicio",
            senderName = "Valeria",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(priorityOverClosing)
        assertEquals("Precios / Cotizaciones", priorityOverClosing!!.rule.name)

        val closing2 = engine.findMatch(
            incomingMessage = "todo claro vendiciones",
            senderName = "Valeria",
            rules = rules,
            now = fixedNow
        )
        assertNotNull(closing2)
        assertEquals("Despedida / Finalizacion", closing2!!.rule.name)

        listOf("chaooo", "todo klaro", "eso hera todo", "Listo, hasta luego").forEach { msg ->
            val match = engine.findMatch(
                incomingMessage = msg,
                senderName = "Valeria",
                rules = rules,
                now = fixedNow
            )
            assertNotNull("Expected closing match for: $msg", match)
            assertEquals("Expected Despedida / Finalizacion for: $msg", "Despedida / Finalizacion", match!!.rule.name)
        }
    }
}

package com.whatsauto.agent.data.local

object DefaultRulesProvider {

    fun defaultMissedCallRule(): ReplyRuleEntity = ReplyRuleEntity(
        name = "Llamadas Perdidas de WhatsApp",
        keywords = "",
        replyTemplate = "¡Quiubo pues {nombre}! 🤠📞 Vi que me marcaste por WhatsApp pero ahorita mismo no puedo contestar 😅 Déjame escrito qué necesitas o una nota de voz y apenas me desocupe te devuelvo la llamada o te respondo de una 📲⚡",
        matchType = MatchType.MISSED_CALL,
        priority = 1,
        isEnabled = true
    )

    fun defaultRules(): List<ReplyRuleEntity> = listOf(
        defaultMissedCallRule(),
        ReplyRuleEntity(
            name = "Saludo",
            keywords = "hola, buenas, buenos dias, buenas tardes, buenas noches, hey, que tal",
            replyTemplate = "Hola {nombre}, gracias por escribir. Dime brevemente si necesitas informacion de horarios, precios o disponibilidad y te respondo enseguida.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Precios / Costos",
            keywords = "precio, precios, cuanto cuesta, cuanto vale, valor, cotizacion, tarifa, catalogo",
            replyTemplate = "Hola {nombre}, con gusto. Escribeme exactamente que producto o servicio te interesa para enviarte el precio apenas me desocupe.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 2,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Horarios / Ubicacion",
            keywords = "horario, horarios, abiertos, direccion, ubicacion, donde quedan, atienden",
            replyTemplate = "Nuestro horario de atencion es de lunes a sabado de 8:00 a.m. a 6:00 p.m. Dejame tu consulta y te confirmo apenas pueda.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 3,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Urgencias / Llamadas",
            keywords = "urgente, emergencia, llamame, llamada, rapido, apuro",
            replyTemplate = "Recibi tu mensaje urgente, {nombre}. En cuanto me libere te contacto de inmediato.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 4,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Respuesta General (Respaldo)",
            keywords = "",
            replyTemplate = "Hola {nombre}, recibi tu mensaje a las {hora}. En este momento no puedo responder personalmente, te escribo pronto.",
            matchType = MatchType.FALLBACK,
            priority = 99,
            isEnabled = false
        )
    )
}

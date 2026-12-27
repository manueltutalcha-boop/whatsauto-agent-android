package com.whatsauto.agent.data.local

object DefaultRulesProvider {

    fun defaultMissedCallRule(): ReplyRuleEntity = ReplyRuleEntity(
        name = "Llamadas Perdidas de WhatsApp",
        keywords = "",
        replyTemplate = "Hola {nombre} 📞 Vi tu llamada perdida por WhatsApp, pero en este momento no puedo contestar. Déjame tu mensaje escrito o una nota de voz y te respondo apenas pueda. ¡Gracias!",
        matchType = MatchType.MISSED_CALL,
        priority = 1,
        isEnabled = true
    )

    fun defaultRules(): List<ReplyRuleEntity> = listOf(
        defaultMissedCallRule(),
        ReplyRuleEntity(
            name = "Precios / Cotizaciones",
            keywords = "precio, precios, cuanto cuesta, cuanto vale, valor, cotizacion, tarifa, catalogo",
            replyTemplate = "Hola {nombre} 😊 Con mucho gusto. Escríbeme por favor qué producto o servicio te interesa para enviarte el precio y los detalles apenas me desocupe.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Horarios / Ubicacion",
            keywords = "horario, horarios, abiertos, direccion, ubicacion, donde quedan, atienden",
            replyTemplate = "Hola {nombre} 📍 Nuestro horario de atención es de lunes a sábado de 8:00 a.m. a 6:00 p.m. Déjame tu consulta y te confirmo apenas pueda.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 2,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Urgencias",
            keywords = "urgente, emergencia, llamame, llamada, rapido, apuro",
            replyTemplate = "Hola {nombre} 🚨 Recibí tu mensaje urgente. En cuanto me libere me comunico contigo de inmediato.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 2,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Saludo",
            keywords = "hola, buenas, buenos dias, buenas tardes, buenas noches, hey, que tal",
            replyTemplate = "¡Hola {nombre}! 👋 Gracias por escribir. Cuéntame brevemente en qué te puedo ayudar y te respondo enseguida.",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 3,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Despedida / Finalizacion",
            keywords = "gracias, muchas gracias, mil gracias, hasta luego, hasta pronto, chao, chau, adios, nos vemos, bendiciones, feliz dia, feliz tarde, feliz noche, quedamos asi, hablamos luego, eso era todo, ya quedo, todo claro, listo gracias, ok gracias, vale gracias",
            replyTemplate = "¡Con mucho gusto, {nombre}! 😊 Gracias a ti por escribir. Cualquier otra cosa que necesites, aquí quedo atento. ¡Que tengas un excelente día! 👋✨",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 4,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Respuesta General (Respaldo)",
            keywords = "",
            replyTemplate = "Hola {nombre}, recibí tu mensaje a las {hora}. En este momento estoy ocupado y no puedo responder personalmente, apenas me desocupe te escribo. ¡Gracias por tu paciencia! 🙌",
            matchType = MatchType.FALLBACK,
            priority = 99,
            isEnabled = false
        )
    )
}

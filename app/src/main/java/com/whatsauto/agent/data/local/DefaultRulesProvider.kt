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
            name = "Parceros / Sin Filtro",
            keywords = "parce, parcero, marica, gonorrea, guevon, huevon, pirobo, hp, mka, bro, perro",
            replyTemplate = "¡Quiubo pues gonorrea! 😂🔥 Qué más {nombre}, ¿o qué hp vuelta? Ahorita ando camellando como un verraco y le está respondiendo mi bot 🤖🤠 Hable claro qué necesita o si es pa' tin, que apenas me desocupe le caigo 🍻⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Venta de esta App / Bot de WhatsApp",
            keywords = "bot, asistente, automatico, autoresponder, esta app, quiero ese bot, como lo haces, robot, respuestas automaticas, cuanto vale el bot",
            replyTemplate = "¡Ajá {nombre}, le gustó la jugadita o qué! 🤠🤖 Si quiere un asistente así mismo en su celular pa' que le responda WhatsApp solo y no lo pongan a parir contestando lo mismo todo el día, esta app vale solo \$30.000 pago único 💸🔥\n\nNada de mensualidades ni suscripciones mamadoras. Déjeme un \"la quiero\" y apenas me desocupe se la cuadro de una 📲⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Equipos Streaming / Onn TV",
            keywords = "tv, tv box, onn, stick, netflix, streaming, peliculas, partidos, espn, win, xuper, canales, televisor",
            replyTemplate = "¡Quiubo pues {nombre}! 🤠📺 Pa' que deje de botar plata pagando plataformas cada mes, tengo los equipos Onn listos pa' conectar y gozar (películas, series, YouTube sin anuncios, ESPN, Win y todo el paquete) 🔥⚽\n\n📦 Onn 4K Box: \$170.000\n🔌 Onn Full HD Stick: \$240.000\n\n✅ Cero mensualidades, 12 meses de garantía y pago contraentrega 🇨🇴 Dígame cuál le echó el ojo y apenas me libere cuadramos el envío 🤙",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Páginas Web y Apps Android",
            keywords = "pagina web, sitio web, web, app, apk, aplicacion, tienda online, catalogo, programar, software",
            replyTemplate = "¡Hágale pues {nombre}! 💻🚀 Si anda buscando montar su página web, tienda online o una app Android bien melita pa' su negocio, llegó donde era.\n\nÉchele un ojo a lo que hacemos mientras me desocupo 👉 https://digital-solutions-iota.vercel.app/\n\nCuénteme por encima qué idea tiene y apenas salga de un chicharrón le tiro la cotización sin tanta vuelta 🤠⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Soporte Técnico PC y Celulares",
            keywords = "computador, pc, portatil, celular, formatear, lento, virus, soporte, anydesk, tecnico, arreglar, windows",
            replyTemplate = "¡Eh ave María {nombre}, qué le pasó a esa máquina pues! 😅🛠️ Por acá le hacemos mantenimiento, formateo y soporte técnico a computadores y celulares (remoto por AnyDesk o presencial) desde \$25.000 💻📱\n\nCuénteme qué fallo le está sacando la piedra y apenas me libere le caemos al arreglo de una 🤠⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Hojas de Vida y Diseño Gráfico",
            keywords = "hoja de vida, cv, curriculum, diseño, logo, flyer, publicidad, tarjeta, anuncio, volante",
            replyTemplate = "¡Todo bien pues {nombre}! 🤠🎨 Si necesita una hoja de vida bien chimba pa' conseguir camello rápido o diseños publicitarios (logos, flyers, anuncios) pa' mover su negocio, arrancamos desde \$25.000 📄✨\n\nEscríbame qué necesita exactamente y apenas me desocupe nos ponemos en esas de una 🔥🤙",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 1,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Precios / Costos",
            keywords = "precio, precios, cuanto cuesta, cuanto vale, valor, cotizacion, tarifa, presupuesto",
            replyTemplate = "¡Quiubo pues {nombre}! 🤠💰 Todo bien o qué. Dígame de una qué producto o servicio le echó el ojo pa' tirarle el precio sin tanta güevonada apenas me desocupe 📲🔥",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 2,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Saludo",
            keywords = "hola, buenas, buenos dias, buenas tardes, buenas noches, hey, que tal, quiubo, que mas, qhubo, oe, mano, ve",
            replyTemplate = "¡Ajá pues {nombre}, qué más ome! 🤠🔥 Hable a ver qué es la vuelta, no me deje con la intriga care chimba suelte pues 👀⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 3,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Horarios / Ubicacion",
            keywords = "horario, horarios, abiertos, direccion, ubicacion, donde quedan, atienden",
            replyTemplate = "Vea pues {nombre} 🤠📍 Por acá camellamos juiciosos de lunes a sábado, de 8:00 a.m. a 6:00 p.m. ⏰ Déjeme la razón bien clara y apenas pueda le caigo con la respuesta, ¡todo bien pues! 🤙🔥",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 3,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Urgencias / Llamadas",
            keywords = "urgente, emergencia, llamame, llamada, rapido, apuro",
            replyTemplate = "¡Eh ave María pues {nombre}, cálmese ome! 😅🚨 Ya me llegó el mensaje urgente. Apenas salga de este chicharrón en el que ando le marco o le escribo de una, ¡no se me desespere! 📲⚡",
            matchType = MatchType.KEYWORDS_ANY,
            priority = 4,
            isEnabled = true
        ),
        ReplyRuleEntity(
            name = "Respuesta General (Respaldo)",
            keywords = "",
            replyTemplate = "¡Quiubo {nombre}! 🤖🤠 Soy el asistente de Manuel (el man ahorita está más ocupado que un berraco y no puede coger el celular 😅). Son las {hora}, cuente pues qué pasó 👇\n\n🤫 Si es algo privado, aguante el burro que apenas se libere él mismo le escribe.\n🛠️ Si es por algún servicio o negocio, déjeme el dato de una pa' adelantar. ¡Todo bien pues! 🔥🤙\n\n🤖 PD: ¿Le gustó cómo le contestó este bot? Por solo \$30.000 pago único (sin mensualidades) se lo monto en su cel. Escriba \"bot\" si le interesa. 🤠🔥",
            matchType = MatchType.FALLBACK,
            priority = 99,
            isEnabled = true
        )
    )
}

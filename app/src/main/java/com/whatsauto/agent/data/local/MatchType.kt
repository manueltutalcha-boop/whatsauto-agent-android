package com.whatsauto.agent.data.local

enum class MatchType(
    val label: String,
    val description: String
) {
    KEYWORDS_ANY(
        label = "Palabras clave",
        description = "Coincide si contiene cualquiera de las palabras separadas por comas"
    ),
    CONTAINS(
        label = "Contiene frase",
        description = "Coincide si el mensaje contiene la frase exacta indicada"
    ),
    EXACT(
        label = "Mensaje exacto",
        description = "Coincide solo si todo el mensaje es igual al texto"
    ),
    FALLBACK(
        label = "Respaldo (Fallback)",
        description = "Responde solo si ninguna otra regla anterior coincidio"
    ),
    MISSED_CALL(
        label = "Llamada perdida de WhatsApp",
        description = "Responde automaticamente cuando pierdes una llamada o videollamada de WhatsApp"
    )
}

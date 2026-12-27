package com.whatsauto.agent.data.backup

import com.whatsauto.agent.data.local.MatchType
import com.whatsauto.agent.data.local.ReplyRuleEntity
import org.json.JSONArray
import org.json.JSONObject

object RulesJsonBackup {

    private const val BACKUP_FORMAT_VERSION = 1
    private const val KEY_FORMAT_VERSION = "formatVersion"
    private const val KEY_APP = "app"
    private const val KEY_EXPORTED_AT = "exportedAt"
    private const val KEY_RULES = "rules"

    private const val FIELD_NAME = "name"
    private const val FIELD_KEYWORDS = "keywords"
    private const val FIELD_REPLY_TEMPLATE = "replyTemplate"
    private const val FIELD_MATCH_TYPE = "matchType"
    private const val FIELD_PRIORITY = "priority"
    private const val FIELD_IS_ENABLED = "isEnabled"

    fun toJson(
        rules: List<ReplyRuleEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val rulesArray = JSONArray()
        rules.forEach { rule ->
            val obj = JSONObject().apply {
                put(FIELD_NAME, rule.name)
                put(FIELD_KEYWORDS, rule.keywords)
                put(FIELD_REPLY_TEMPLATE, rule.replyTemplate)
                put(FIELD_MATCH_TYPE, rule.matchType.name)
                put(FIELD_PRIORITY, rule.priority)
                put(FIELD_IS_ENABLED, rule.isEnabled)
            }
            rulesArray.put(obj)
        }

        val root = JSONObject().apply {
            put(KEY_APP, "MC AutoAgent")
            put(KEY_FORMAT_VERSION, BACKUP_FORMAT_VERSION)
            put(KEY_EXPORTED_AT, exportedAtMillis)
            put(KEY_RULES, rulesArray)
        }
        return root.toString(2)
    }

    fun fromJson(jsonText: String): Result<List<ReplyRuleEntity>> {
        return runCatching {
            val trimmed = jsonText.trim()
            if (trimmed.isEmpty()) {
                error("El archivo esta vacio.")
            }

            val array: JSONArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val root = JSONObject(trimmed)
                    root.optJSONArray(KEY_RULES)
                        ?: error("El JSON no contiene el arreglo 'rules'.")
                }
                else -> error("Formato JSON invalido.")
            }

            val parsed = ArrayList<ReplyRuleEntity>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val name = obj.optString(FIELD_NAME, "").trim()
                val replyTemplate = obj.optString(FIELD_REPLY_TEMPLATE, "").trim()
                if (name.isEmpty() || replyTemplate.isEmpty()) continue

                val rawMatchType = obj.optString(FIELD_MATCH_TYPE, MatchType.KEYWORDS_ANY.name).trim()
                val matchType = runCatching { MatchType.valueOf(rawMatchType) }
                    .getOrDefault(MatchType.KEYWORDS_ANY)

                val keywords = if (matchType == MatchType.FALLBACK || matchType == MatchType.MISSED_CALL) {
                    ""
                } else {
                    obj.optString(FIELD_KEYWORDS, "").trim()
                }

                val defaultPriority = when (matchType) {
                    MatchType.FALLBACK -> 99
                    MatchType.MISSED_CALL -> 1
                    else -> 10
                }
                val priority = obj.optInt(FIELD_PRIORITY, defaultPriority).coerceIn(1, 999)
                val isEnabled = obj.optBoolean(FIELD_IS_ENABLED, true)

                parsed.add(
                    ReplyRuleEntity(
                        id = 0L,
                        name = name,
                        keywords = keywords,
                        replyTemplate = replyTemplate,
                        matchType = matchType,
                        priority = priority,
                        isEnabled = isEnabled
                    )
                )
            }

            if (parsed.isEmpty()) {
                error("No se encontraron reglas validas en el archivo.")
            }
            parsed
        }
    }
}

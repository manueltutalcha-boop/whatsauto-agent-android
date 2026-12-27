package com.whatsauto.agent.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.agentDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "whatsauto_agent_prefs"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val ENABLE_WHATSAPP = booleanPreferencesKey("enable_whatsapp")
        val ENABLE_WHATSAPP_BUSINESS = booleanPreferencesKey("enable_whatsapp_business")
        val IGNORE_GROUPS = booleanPreferencesKey("ignore_groups")
        val COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val REPLY_DELAY_SECONDS = intPreferencesKey("reply_delay_seconds")
        val EXCLUDED_CONTACTS_CSV = stringPreferencesKey("excluded_contacts_csv")
        val USE_WHITELIST_MODE = booleanPreferencesKey("use_whitelist_mode")
        val SCHEDULE_ENABLED = booleanPreferencesKey("schedule_enabled")
        val SCHEDULE_START_MINUTES = intPreferencesKey("schedule_start_minutes")
        val SCHEDULE_END_MINUTES = intPreferencesKey("schedule_end_minutes")
        val DEFAULT_RULES_SEEDED = booleanPreferencesKey("default_rules_seeded")
        val MISSED_CALL_RULE_SEEDED = booleanPreferencesKey("missed_call_rule_seeded")
    }

    val settingsFlow: Flow<AgentSettings> = context.agentDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AgentSettings(
                masterEnabled = prefs[Keys.MASTER_ENABLED] ?: false,
                enableWhatsApp = prefs[Keys.ENABLE_WHATSAPP] ?: true,
                enableWhatsAppBusiness = prefs[Keys.ENABLE_WHATSAPP_BUSINESS] ?: true,
                ignoreGroups = prefs[Keys.IGNORE_GROUPS] ?: true,
                cooldownMinutes = (prefs[Keys.COOLDOWN_MINUTES] ?: 3).coerceIn(0, 1440),
                replyDelaySeconds = (prefs[Keys.REPLY_DELAY_SECONDS] ?: 2).coerceIn(0, 30),
                excludedContactsCsv = prefs[Keys.EXCLUDED_CONTACTS_CSV] ?: "",
                useWhitelistMode = prefs[Keys.USE_WHITELIST_MODE] ?: false,
                scheduleEnabled = prefs[Keys.SCHEDULE_ENABLED] ?: false,
                scheduleStartMinutes = (prefs[Keys.SCHEDULE_START_MINUTES] ?: (8 * 60)).coerceIn(0, 1439),
                scheduleEndMinutes = (prefs[Keys.SCHEDULE_END_MINUTES] ?: (20 * 60)).coerceIn(0, 1439),
                defaultRulesSeeded = prefs[Keys.DEFAULT_RULES_SEEDED] ?: false,
                missedCallRuleSeeded = prefs[Keys.MISSED_CALL_RULE_SEEDED] ?: false
            )
        }

    suspend fun getSettings(): AgentSettings = settingsFlow.first()

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.agentDataStore.edit { it[Keys.MASTER_ENABLED] = enabled }
    }

    suspend fun setEnableWhatsApp(enabled: Boolean) {
        context.agentDataStore.edit { it[Keys.ENABLE_WHATSAPP] = enabled }
    }

    suspend fun setEnableWhatsAppBusiness(enabled: Boolean) {
        context.agentDataStore.edit { it[Keys.ENABLE_WHATSAPP_BUSINESS] = enabled }
    }

    suspend fun setIgnoreGroups(ignore: Boolean) {
        context.agentDataStore.edit { it[Keys.IGNORE_GROUPS] = ignore }
    }

    suspend fun setCooldownMinutes(minutes: Int) {
        context.agentDataStore.edit { it[Keys.COOLDOWN_MINUTES] = minutes.coerceIn(0, 1440) }
    }

    suspend fun setReplyDelaySeconds(seconds: Int) {
        context.agentDataStore.edit { it[Keys.REPLY_DELAY_SECONDS] = seconds.coerceIn(0, 30) }
    }

    suspend fun setExcludedContactsCsv(csv: String) {
        context.agentDataStore.edit { it[Keys.EXCLUDED_CONTACTS_CSV] = csv }
    }

    suspend fun setUseWhitelistMode(whitelist: Boolean) {
        context.agentDataStore.edit { it[Keys.USE_WHITELIST_MODE] = whitelist }
    }

    suspend fun setScheduleEnabled(enabled: Boolean) {
        context.agentDataStore.edit { it[Keys.SCHEDULE_ENABLED] = enabled }
    }

    suspend fun setScheduleRange(startMinutes: Int, endMinutes: Int) {
        context.agentDataStore.edit {
            it[Keys.SCHEDULE_START_MINUTES] = startMinutes.coerceIn(0, 1439)
            it[Keys.SCHEDULE_END_MINUTES] = endMinutes.coerceIn(0, 1439)
        }
    }

    suspend fun markDefaultRulesSeeded() {
        context.agentDataStore.edit { it[Keys.DEFAULT_RULES_SEEDED] = true }
    }

    suspend fun markMissedCallRuleSeeded() {
        context.agentDataStore.edit { it[Keys.MISSED_CALL_RULE_SEEDED] = true }
    }
}

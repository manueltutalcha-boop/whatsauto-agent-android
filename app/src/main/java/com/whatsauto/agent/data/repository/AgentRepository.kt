package com.whatsauto.agent.data.repository

import com.whatsauto.agent.data.local.DefaultRulesProvider
import com.whatsauto.agent.data.local.ReplyLogDao
import com.whatsauto.agent.data.local.ReplyLogEntity
import com.whatsauto.agent.data.local.ReplyRuleDao
import com.whatsauto.agent.data.local.ReplyRuleEntity
import com.whatsauto.agent.data.preferences.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId

class AgentRepository(
    private val ruleDao: ReplyRuleDao,
    private val logDao: ReplyLogDao,
    private val settingsRepository: SettingsRepository
) {
    private val seedMutex = Mutex()

    val rulesFlow: Flow<List<ReplyRuleEntity>> = ruleDao.observeAll()
    val recentLogsFlow: Flow<List<ReplyLogEntity>> = logDao.observeRecent()
    val totalRepliesFlow: Flow<Int> = logDao.observeTotalCount()

    fun observeTodayRepliesCount(): Flow<Int> {
        val startOfDayMillis = LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return logDao.observeCountSince(startOfDayMillis)
    }

    suspend fun ensureDefaultRulesSeeded() {
        seedMutex.withLock {
            val settings = settingsRepository.getSettings()
            if (!settings.defaultRulesSeeded) {
                if (ruleDao.count() == 0) {
                    ruleDao.insertAll(DefaultRulesProvider.defaultRules())
                }
                settingsRepository.markDefaultRulesSeeded()
                settingsRepository.markMissedCallRuleSeeded()
            } else if (!settings.missedCallRuleSeeded) {
                if (ruleDao.countByMatchType(com.whatsauto.agent.data.local.MatchType.MISSED_CALL) == 0) {
                    ruleDao.insert(DefaultRulesProvider.defaultMissedCallRule())
                }
                settingsRepository.markMissedCallRuleSeeded()
            }
        }
    }

    suspend fun getActiveRules(): List<ReplyRuleEntity> {
        ensureDefaultRulesSeeded()
        return ruleDao.getActiveRules()
    }

    suspend fun saveRule(rule: ReplyRuleEntity) {
        if (rule.id == 0L) {
            ruleDao.insert(rule)
        } else {
            ruleDao.update(rule)
        }
    }

    suspend fun deleteRule(rule: ReplyRuleEntity) {
        ruleDao.delete(rule)
    }

    suspend fun toggleRule(id: Long, enabled: Boolean) {
        ruleDao.setEnabled(id, enabled)
    }

    suspend fun importRules(rules: List<ReplyRuleEntity>, replaceExisting: Boolean) {
        val sanitized = rules.map { it.copy(id = 0L) }
        if (sanitized.isEmpty()) return
        if (replaceExisting) {
            ruleDao.replaceAll(sanitized)
        } else {
            ruleDao.insertAll(sanitized)
        }
    }

    suspend fun recordReply(
        packageName: String,
        sender: String,
        receivedMessage: String,
        matchedRuleName: String,
        sentReply: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        logDao.insert(
            ReplyLogEntity(
                timestamp = timestamp,
                packageName = packageName,
                sender = sender,
                receivedMessage = receivedMessage,
                matchedRuleName = matchedRuleName,
                sentReply = sentReply
            )
        )
    }

    suspend fun getLogsSince(sinceMillis: Long): List<ReplyLogEntity> =
        logDao.getLogsSince(sinceMillis)

    suspend fun clearHistory() {
        logDao.clearAll()
    }
}

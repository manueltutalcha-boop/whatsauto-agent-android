package com.whatsauto.agent.di

import android.content.Context
import com.whatsauto.agent.data.local.WhatsAutoDatabase
import com.whatsauto.agent.data.preferences.SettingsRepository
import com.whatsauto.agent.data.repository.AgentRepository
import com.whatsauto.agent.domain.AntiSpamGuard
import com.whatsauto.agent.domain.RuleMatcherEngine

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: WhatsAutoDatabase by lazy {
        WhatsAutoDatabase.create(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(appContext)
    }

    val agentRepository: AgentRepository by lazy {
        AgentRepository(
            ruleDao = database.replyRuleDao(),
            logDao = database.replyLogDao(),
            settingsRepository = settingsRepository
        )
    }

    val ruleMatcherEngine: RuleMatcherEngine by lazy {
        RuleMatcherEngine()
    }

    val antiSpamGuard: AntiSpamGuard by lazy {
        AntiSpamGuard()
    }

    val gitHubUpdateChecker: com.whatsauto.agent.update.GitHubUpdateChecker by lazy {
        com.whatsauto.agent.update.GitHubUpdateChecker()
    }
}

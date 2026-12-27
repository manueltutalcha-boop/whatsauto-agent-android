package com.whatsauto.agent.ui.state

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.whatsauto.agent.BuildConfig
import com.whatsauto.agent.data.local.ReplyLogEntity
import com.whatsauto.agent.data.local.ReplyRuleEntity
import com.whatsauto.agent.data.preferences.AgentSettings
import com.whatsauto.agent.di.AppContainer
import com.whatsauto.agent.domain.MatchResult
import com.whatsauto.agent.service.AgentForegroundService
import com.whatsauto.agent.update.ReleaseUpdateInfo
import com.whatsauto.agent.update.UpdateCheckResult
import com.whatsauto.agent.util.PermissionHelper
import com.whatsauto.agent.util.PermissionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class SimulationEvaluation(
    val senderName: String,
    val message: String,
    val matchResult: MatchResult?,
    val blockedByContactFilter: Boolean,
    val outsideSchedule: Boolean,
    val normalizedMessage: String,
    val isMissedCallSimulation: Boolean = false
)

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableRelease: ReleaseUpdateInfo? = null,
    val feedbackMessage: String? = null
)

class MainViewModel(
    private val container: AppContainer
) : ViewModel() {

    val settings: StateFlow<AgentSettings> = container.settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AgentSettings()
        )

    val rules: StateFlow<List<ReplyRuleEntity>> = container.agentRepository.rulesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val logs: StateFlow<List<ReplyLogEntity>> = container.agentRepository.recentLogsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val todayRepliesCount: StateFlow<Int> = container.agentRepository.observeTodayRepliesCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    val totalRepliesCount: StateFlow<Int> = container.agentRepository.totalRepliesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _debugSimulateTamper = MutableStateFlow(false)
    val debugSimulateTamper: StateFlow<Boolean> = _debugSimulateTamper.asStateFlow()

    val listenerConnected: StateFlow<Boolean> =
        com.whatsauto.agent.service.WhatsAppNotificationListenerService.isConnected

    val lastDiagnostic: StateFlow<String> =
        com.whatsauto.agent.service.WhatsAppNotificationListenerService.lastDiagnostic

    init {
        viewModelScope.launch {
            container.agentRepository.ensureDefaultRulesSeeded()
        }
    }

    fun refreshPermissions(context: Context) {
        _permissionStatus.value = PermissionHelper.checkAll(context)
    }

    fun onAppResumed(context: Context) {
        refreshPermissions(context)
        viewModelScope.launch {
            val currentSettings = container.settingsRepository.getSettings()
            com.whatsauto.agent.service.ServiceHealthManager.ensureAgentRunning(
                context = context,
                masterEnabled = currentSettings.masterEnabled
            )
        }
    }

    fun reconnectListener(context: Context) {
        com.whatsauto.agent.service.ServiceHealthManager.forceRebindListener(context)
        viewModelScope.launch {
            val currentSettings = container.settingsRepository.getSettings()
            if (currentSettings.masterEnabled) {
                AgentForegroundService.start(context.applicationContext)
            }
        }
    }

    fun setDebugSimulateTamper(enabled: Boolean) {
        if (BuildConfig.DEBUG) {
            _debugSimulateTamper.value = enabled
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (_updateState.value.isChecking) return
        viewModelScope.launch {
            _updateState.value = _updateState.value.copy(
                isChecking = true,
                feedbackMessage = if (manual) null else _updateState.value.feedbackMessage
            )
            val result = container.gitHubUpdateChecker.checkLatestRelease(
                owner = BuildConfig.GITHUB_OWNER,
                repo = BuildConfig.GITHUB_REPO,
                currentVersion = BuildConfig.VERSION_NAME
            )
            _updateState.value = when (result) {
                is UpdateCheckResult.UpdateAvailable -> UpdateUiState(
                    isChecking = false,
                    availableRelease = result.release,
                    feedbackMessage = "Nueva version disponible: v${result.release.versionName}"
                )

                UpdateCheckResult.UpToDate -> UpdateUiState(
                    isChecking = false,
                    availableRelease = null,
                    feedbackMessage = if (manual) "Ya tienes la ultima version instalada (v${BuildConfig.VERSION_NAME})." else null
                )

                is UpdateCheckResult.Error -> UpdateUiState(
                    isChecking = false,
                    availableRelease = null,
                    feedbackMessage = if (manual) "No se pudo verificar ahora (${result.message})." else null
                )
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = _updateState.value.copy(availableRelease = null)
    }

    fun setMasterEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setMasterEnabled(enabled)
            com.whatsauto.agent.service.ServiceHealthManager.ensureAgentRunning(
                context = context,
                masterEnabled = enabled
            )
        }
    }

    fun setEnableWhatsApp(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setEnableWhatsApp(enabled) }
    }

    fun setEnableWhatsAppBusiness(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setEnableWhatsAppBusiness(enabled) }
    }

    fun setIgnoreGroups(ignore: Boolean) {
        viewModelScope.launch { container.settingsRepository.setIgnoreGroups(ignore) }
    }

    fun setCooldownMinutes(minutes: Int) {
        viewModelScope.launch { container.settingsRepository.setCooldownMinutes(minutes) }
    }

    fun setReplyDelaySeconds(seconds: Int) {
        viewModelScope.launch { container.settingsRepository.setReplyDelaySeconds(seconds) }
    }

    fun setExcludedContactsCsv(csv: String) {
        viewModelScope.launch { container.settingsRepository.setExcludedContactsCsv(csv) }
    }

    fun setUseWhitelistMode(whitelist: Boolean) {
        viewModelScope.launch { container.settingsRepository.setUseWhitelistMode(whitelist) }
    }

    fun setScheduleEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settingsRepository.setScheduleEnabled(enabled) }
    }

    fun setScheduleRange(startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            container.settingsRepository.setScheduleRange(startMinutes, endMinutes)
        }
    }

    fun saveRule(rule: ReplyRuleEntity) {
        viewModelScope.launch { container.agentRepository.saveRule(rule) }
    }

    fun deleteRule(rule: ReplyRuleEntity) {
        viewModelScope.launch { container.agentRepository.deleteRule(rule) }
    }

    fun toggleRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch { container.agentRepository.toggleRule(ruleId, enabled) }
    }

    fun importRules(importedRules: List<ReplyRuleEntity>, replaceExisting: Boolean) {
        viewModelScope.launch {
            container.agentRepository.importRules(importedRules, replaceExisting)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { container.agentRepository.clearHistory() }
    }

    fun simulateMessage(senderName: String, message: String): SimulationEvaluation {
        val currentSettings = settings.value
        val engine = container.ruleMatcherEngine
        val now = LocalDateTime.now()
        val normalized = engine.normalize(message)
        val blocked = engine.isContactBlocked(
            senderName = senderName,
            contactsCsv = currentSettings.excludedContactsCsv,
            useWhitelistMode = currentSettings.useWhitelistMode
        )
        val withinSchedule = engine.isWithinSchedule(
            now = now.toLocalTime(),
            startMinutes = currentSettings.scheduleStartMinutes,
            endMinutes = currentSettings.scheduleEndMinutes,
            scheduleEnabled = currentSettings.scheduleEnabled
        )
        val match = engine.findMatch(
            incomingMessage = message,
            senderName = senderName,
            rules = rules.value,
            now = now
        )
        return SimulationEvaluation(
            senderName = senderName,
            message = message,
            matchResult = match,
            blockedByContactFilter = blocked,
            outsideSchedule = !withinSchedule,
            normalizedMessage = normalized,
            isMissedCallSimulation = false
        )
    }

    fun simulateMissedCall(senderName: String): SimulationEvaluation {
        val currentSettings = settings.value
        val engine = container.ruleMatcherEngine
        val now = LocalDateTime.now()
        val blocked = engine.isContactBlocked(
            senderName = senderName,
            contactsCsv = currentSettings.excludedContactsCsv,
            useWhitelistMode = currentSettings.useWhitelistMode
        )
        val withinSchedule = engine.isWithinSchedule(
            now = now.toLocalTime(),
            startMinutes = currentSettings.scheduleStartMinutes,
            endMinutes = currentSettings.scheduleEndMinutes,
            scheduleEnabled = currentSettings.scheduleEnabled
        )
        val match = engine.findMissedCallMatch(
            senderName = senderName,
            rules = rules.value,
            now = now
        )
        return SimulationEvaluation(
            senderName = senderName,
            message = "📞 Llamada perdida de WhatsApp",
            matchResult = match,
            blockedByContactFilter = blocked,
            outsideSchedule = !withinSchedule,
            normalizedMessage = "llamada perdida",
            isMissedCallSimulation = true
        )
    }

    companion object {
        fun provideFactory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(container) as T
                }
            }
        }
    }
}

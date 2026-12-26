package com.kenji.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.KenjiSettings
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.remote.GitHubUpdater
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.app.data.remote.ReleaseMetadata
import com.kenji.app.data.remote.UpdateCheckResult
import com.kenji.app.data.remote.UpdateDownloadResult
import com.kenji.app.data.repository.TodayRepository
import com.kenji.app.data.sync.SyncEngine
import com.kenji.app.platform.ColorOsHealthChecker
import com.kenji.app.platform.ColorOsHealthStatus
import com.kenji.app.platform.DeadlineAlarmScheduler
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.StudyPhase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data object UpToDate : AppUpdateUiState
    data class Available(val metadata: ReleaseMetadata) : AppUpdateUiState
    data object Downloading : AppUpdateUiState
    data class ReadyToInstall(val intent: Intent) : AppUpdateUiState
    data class NeedsPermission(val intent: Intent) : AppUpdateUiState
    data class Error(val message: String) : AppUpdateUiState
}

data class SettingsUiState(
    val activeTier: ScheduleTier = ScheduleTier.TIER_2_PRE_JOB,
    val studyPhase: StudyPhase = StudyPhase.BASE_MATH_A,
    val languagePhase: LanguagePhase = LanguagePhase.KO_P1,
    val apiBaseUrl: String = "",
    val syncToken: String = "",
    val lastSyncCursorMs: Long = 0L,
    val pendingSyncCount: Int = 0,
    val terminalFailureCount: Int = 0,
    val conflictCount: Int = 0,
    val conflicts: List<SyncConflictLogEntity> = emptyList(),
    val healthStatus: ColorOsHealthStatus = ColorOsHealthStatus(
        postNotificationsGranted = true,
        exactAlarmsAllowed = true,
        ignoringBatteryOptimizations = true,
        ankiDroidInstalled = false,
        ankiDroidPermissionGranted = false
    ),
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val exportedJsonl: String? = null,
    val updateState: AppUpdateUiState = AppUpdateUiState.Idle
) {
    val showDockDot: Boolean
        get() = pendingSyncCount > 0 || terminalFailureCount > 0 || healthStatus.hasCriticalIssue
}

class SettingsViewModel(
    private val appContext: Context,
    private val todayRepository: TodayRepository,
    private val settingsDataStore: SettingsDataStore,
    private val database: KenjiDatabase,
    private val apiClient: KenjiApiClient,
    private val syncEngine: SyncEngine,
    private val gitHubUpdater: GitHubUpdater,
    private val healthChecker: ColorOsHealthChecker,
    private val deadlineAlarmScheduler: DeadlineAlarmScheduler
) : ViewModel() {

    private val todayIst = com.kenji.domain.model.SystemIstClock().todayIst()
    private val healthState = MutableStateFlow(healthChecker.check())
    private val opsState = MutableStateFlow(OpsState())

    private data class OpsState(
        val isSyncing: Boolean = false,
        val syncMessage: String? = null,
        val exportedJsonl: String? = null,
        val updateState: AppUpdateUiState = AppUpdateUiState.Idle
    )

    private val dbStreams = combine(
        todayRepository.observeLangConfig(),
        todayRepository.observeDailyState(todayIst),
        settingsDataStore.settingsFlow,
        database.syncOutboxDao().observePendingCount(),
        database.syncOutboxDao().observeTerminalFailureCount()
    ) { langConfig, dailyState, prefs, pending, terminal ->
        DbSyncData(langConfig, dailyState, prefs, pending, terminal)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        dbStreams,
        database.syncConflictLogDao().observeCount(),
        database.syncConflictLogDao().observeRecent(),
        healthState,
        opsState
    ) { dbData, conflictCount, conflicts, health, ops ->
        val tier = dbData.langConfig?.activeTier
            ?.let { runCatching { ScheduleTier.valueOf(it) }.getOrNull() }
            ?: ScheduleTier.TIER_2_PRE_JOB
        val studyPhase = dbData.dailyState?.studyPhaseSnapshot
            ?.let { runCatching { StudyPhase.valueOf(it) }.getOrNull() }
            ?: StudyPhase.BASE_MATH_A
        val langPhase = dbData.langConfig?.activePhase
            ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
            ?: LanguagePhase.KO_P1

        SettingsUiState(
            activeTier = tier,
            studyPhase = studyPhase,
            languagePhase = langPhase,
            apiBaseUrl = dbData.prefs.apiBaseUrl,
            syncToken = dbData.prefs.syncToken,
            lastSyncCursorMs = dbData.prefs.lastSyncCursorMs,
            pendingSyncCount = dbData.pending,
            terminalFailureCount = dbData.terminal,
            conflictCount = conflictCount,
            conflicts = conflicts,
            healthStatus = health,
            isSyncing = ops.isSyncing,
            syncMessage = ops.syncMessage,
            exportedJsonl = ops.exportedJsonl,
            updateState = ops.updateState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState(healthStatus = healthChecker.check())
    )

    fun refreshHealth() {
        healthState.value = healthChecker.check()
        viewModelScope.launch {
            runCatching { deadlineAlarmScheduler.rescheduleAll() }
        }
    }

    fun switchScheduleTier(tier: ScheduleTier) {
        viewModelScope.launch {
            todayRepository.switchScheduleTier(tier)
        }
    }

    fun switchStudyPhase(phase: StudyPhase) {
        viewModelScope.launch {
            todayRepository.switchStudyPhase(phase)
        }
    }

    fun switchLanguagePhase(phase: LanguagePhase) {
        viewModelScope.launch {
            todayRepository.switchLanguagePhase(phase)
        }
    }

    fun saveSyncConfig(apiBaseUrl: String, syncToken: String) {
        viewModelScope.launch {
            settingsDataStore.updateSyncConfig(apiBaseUrl, syncToken)
            opsState.update { it.copy(syncMessage = "Sync credentials saved") }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            opsState.update { it.copy(isSyncing = true, syncMessage = null) }
            val result = runCatching { syncEngine.syncOnce() }
            result.fold(
                onSuccess = { outcome ->
                    opsState.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = "Pushed ${outcome.pushedCount} · Pulled ${outcome.pulledCount} · Conflicts ${outcome.conflictsLogged}"
                        )
                    }
                },
                onFailure = { err ->
                    opsState.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = err.message ?: "Sync failed"
                        )
                    }
                }
            )
        }
    }

    fun exportJsonl() {
        viewModelScope.launch {
            val prefs = settingsDataStore.getSnapshot()
            if (prefs.apiBaseUrl.isBlank() || prefs.syncToken.isBlank()) {
                opsState.update { it.copy(syncMessage = "Set API URL & Token first") }
                return@launch
            }
            opsState.update { it.copy(isSyncing = true) }
            val result = runCatching { apiClient.exportJsonl(prefs.apiBaseUrl, prefs.syncToken) }
            result.fold(
                onSuccess = { data ->
                    val lines = data.lines().count { it.isNotBlank() }
                    opsState.update {
                        it.copy(
                            isSyncing = false,
                            exportedJsonl = data,
                            syncMessage = "Exported $lines JSONL records"
                        )
                    }
                },
                onFailure = { err ->
                    opsState.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = err.message ?: "Export failed"
                        )
                    }
                }
            )
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            opsState.update { it.copy(updateState = AppUpdateUiState.Checking) }
            when (val res = gitHubUpdater.checkForUpdate()) {
                is UpdateCheckResult.UpToDate ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.UpToDate) }
                is UpdateCheckResult.UpdateAvailable ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.Available(res.metadata)) }
                is UpdateCheckResult.Error ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.Error(res.message)) }
            }
        }
    }

    fun downloadAndInstallUpdate(metadata: ReleaseMetadata) {
        viewModelScope.launch {
            opsState.update { it.copy(updateState = AppUpdateUiState.Downloading) }
            when (val res = gitHubUpdater.downloadAndVerify(metadata)) {
                is UpdateDownloadResult.ReadyToInstall ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.ReadyToInstall(res.installIntent)) }
                is UpdateDownloadResult.NeedsInstallPermission ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.NeedsPermission(res.permissionIntent)) }
                is UpdateDownloadResult.Error ->
                    opsState.update { it.copy(updateState = AppUpdateUiState.Error(res.message)) }
            }
        }
    }

    fun dismissConflict(id: String) {
        viewModelScope.launch {
            database.syncConflictLogDao().dismissById(id)
        }
    }

    fun clearAllConflicts() {
        viewModelScope.launch {
            database.syncConflictLogDao().clearAll()
        }
    }

    fun clearAllLoggedData() {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                database.runInTransaction {
                    val db = database.openHelper.writableDatabase
                    db.execSQL("DELETE FROM study_sessions")
                    db.execSQL("DELETE FROM anki_daily_snapshots")
                    db.execSQL("DELETE FROM daily_state")
                    db.execSQL("DELETE FROM lang_block_completions")
                    db.execSQL(
                        "DELETE FROM sync_outbox WHERE entity_type IN ('study_session', 'anki_snapshot', 'daily_state', 'lang_block')"
                    )
                }
                settingsDataStore.clearActiveTimer()
                database.invalidationTracker.refreshVersionsAsync()
            }
            opsState.update { it.copy(syncMessage = "Cleared all logged sessions & snapshots") }
        }
    }

    fun notificationSettingsIntent(): Intent = healthChecker.notificationSettingsIntent()
    fun exactAlarmSettingsIntent(): Intent = healthChecker.exactAlarmSettingsIntent()
    fun batteryOptimizationIntent(): Intent = healthChecker.batteryOptimizationIntent()
    fun appDetailsIntent(): Intent = healthChecker.appDetailsIntent()

    private data class DbSyncData(
        val langConfig: LangConfigEntity?,
        val dailyState: DailyStateEntity?,
        val prefs: KenjiSettings,
        val pending: Int,
        val terminal: Int
    )
}

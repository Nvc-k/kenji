package com.kenji.app.ui.viewmodel

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.BuildConfig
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.Locale
import java.util.UUID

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

data class ExportShareEvent(
    val id: String,
    val intent: Intent
)

data class SettingsUiState(
    val activeTier: ScheduleTier = ScheduleTier.TIER_2_PRE_JOB,
    val studyPhase: StudyPhase = StudyPhase.BASE_MATH_A,
    val languagePhase: LanguagePhase = LanguagePhase.KO_P1,
    val apiBaseUrl: String = BuildConfig.DEFAULT_API_URL,
    val syncToken: String = BuildConfig.DEFAULT_API_KEY,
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
    val isExporting: Boolean = false,
    val syncMessage: String? = null,
    val exportedJsonl: String? = null,
    val exportShareEvent: ExportShareEvent? = null,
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
        val isExporting: Boolean = false,
        val syncMessage: String? = null,
        val exportedJsonl: String? = null,
        val exportShareEvent: ExportShareEvent? = null,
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
            isExporting = ops.isExporting,
            syncMessage = ops.syncMessage,
            exportedJsonl = ops.exportedJsonl,
            exportShareEvent = ops.exportShareEvent,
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
            val resolvedUrl = apiBaseUrl.trim().ifBlank { BuildConfig.DEFAULT_API_URL }
            settingsDataStore.updateSyncConfig(resolvedUrl, syncToken)
            opsState.update { it.copy(syncMessage = "Sync overrides saved") }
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
            opsState.update { it.copy(isExporting = true, syncMessage = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sessions = database.studySessionDao().getRange("2000-01-01", "2099-12-31")
                    val errors = database.errorEntryDao().getAll()
                    val subjects = database.cbseSubjectDao().getAll()
                    val chapters = database.cbseChapterDao().observeAll().first()
                    val mocks = database.mockExamDao().observeAll().first()
                    val dailyStates = database.dailyStateDao().getRange("2000-01-01", "2099-12-31")
                    val scheduleBlocks = database.scheduleBlockDao().getAll()
                    val ankiSnapshots = database.ankiDailySnapshotDao().getRange("2000-01-01", "2099-12-31")

                    val lines = buildList {
                        sessions.forEach { s ->
                            add(jsonlLine("study_session", buildJsonObject {
                                put("id", s.id)
                                put("date", s.date)
                                put("pillar", s.pillar)
                                s.subjectId?.let { put("subjectId", it) }
                                s.chapterId?.let { put("chapterId", it) }
                                put("mode", s.mode)
                                put("durationSec", s.durationSec)
                                put("penVerified", s.penVerified)
                                put("modeTag", s.modeTag)
                                s.customLabel?.let { put("customLabel", it) }
                                if (s.note.isNotBlank()) put("note", s.note)
                                put("logSource", s.logSource)
                                put("createdAtMs", s.createdAtMs)
                                put("updatedAtMs", s.updatedAtMs)
                            }))
                        }
                        errors.forEach { e ->
                            add(jsonlLine("error_entry", buildJsonObject {
                                put("id", e.id)
                                put("subjectId", e.subjectId)
                                put("chapterId", e.chapterId)
                                put("promptRef", e.promptRef)
                                put("mistakeType", e.mistakeType)
                                if (e.note.isNotBlank()) put("note", e.note)
                                put("createdDateIst", e.createdDateIst)
                                put("dueResolveAt", e.dueResolveAt)
                                put("status", e.status)
                                put("resolveAttempts", e.resolveAttempts)
                                e.lastResolvedAt?.let { put("lastResolvedAt", it) }
                                put("updatedAtMs", e.updatedAtMs)
                            }))
                        }
                        subjects.forEach { sub ->
                            add(jsonlLine("cbse_subject", buildJsonObject {
                                put("id", sub.id)
                                put("name", sub.name)
                                put("practicalBanked", sub.practicalBanked)
                                put("practicalMax", sub.practicalMax)
                                put("theoryMax", sub.theoryMax)
                                put("minPassTheory", sub.minPassTheory)
                                put("baselineMay2026", sub.baselineMay2026)
                                put("targetTheoryMin", sub.targetTheoryMin)
                                put("targetTheoryMax", sub.targetTheoryMax)
                                put("practicalCarryVerified", sub.practicalCarryVerified)
                                put("updatedAtMs", sub.updatedAtMs)
                            }))
                        }
                        chapters.forEach { ch ->
                            add(jsonlLine("cbse_chapter", buildJsonObject {
                                put("id", ch.id)
                                put("subjectId", ch.subjectId)
                                put("phaseGroup", ch.phaseGroup)
                                put("attackOrder", ch.attackOrder)
                                put("title", ch.title)
                                put("unitWeight", ch.unitWeight)
                                put("status", ch.status)
                                put("updatedAtMs", ch.updatedAtMs)
                            }))
                        }
                        mocks.forEach { m ->
                            add(jsonlLine("mock_exam", buildJsonObject {
                                put("id", m.id)
                                put("subjectId", m.subjectId)
                                put("date", m.date)
                                put("durationSec", m.durationSec)
                                put("score", m.score)
                                put("maxScore", m.maxScore)
                                put("paperRef", m.paperRef)
                                put("updatedAtMs", m.updatedAtMs)
                            }))
                        }
                        dailyStates.forEach { d ->
                            add(jsonlLine("daily_state", buildJsonObject {
                                put("date", d.date)
                                put("dayMode", d.dayMode)
                                put("tierSnapshot", d.tierSnapshot)
                                put("studyPhaseSnapshot", d.studyPhaseSnapshot)
                                if (d.notes.isNotBlank()) put("notes", d.notes)
                                put("updatedAtMs", d.updatedAtMs)
                            }))
                        }
                        scheduleBlocks.forEach { b ->
                            add(jsonlLine("schedule_block", buildJsonObject {
                                put("id", b.id)
                                put("window", b.window)
                                put("startTimeIst", b.startTimeIst)
                                put("title", b.title)
                                put("pillar", b.pillar)
                                put("defaultKind", b.defaultKind)
                                put("targetMin", b.targetMin)
                                put("daysMask", b.daysMask)
                                put("isEnabled", b.isEnabled)
                                put("sortOrder", b.sortOrder)
                                put("updatedAtMs", b.updatedAtMs)
                            }))
                        }
                        ankiSnapshots.forEach { a ->
                            add(jsonlLine("anki_snapshot", buildJsonObject {
                                put("id", a.id)
                                put("date", a.date)
                                put("deckName", a.deckName)
                                put("source", a.source)
                                put("durationSec", a.durationSec)
                                put("newCount", a.newCount)
                                put("reviewCount", a.reviewCount)
                                put("correctCount", a.correctCount)
                                put("lapsesCount", a.lapsesCount)
                                put("updatedAtMs", a.updatedAtMs)
                            }))
                        }
                    }

                    val exportDate = com.kenji.domain.model.SystemIstClock().todayIst()
                    val content = lines.joinToString("\n")
                    val exportsDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                    val file = File(exportsDir, "kenji-backup-${exportDate.iso}.jsonl")
                    file.writeText(content)

                    val uri = FileProvider.getUriForFile(
                        appContext,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        file
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/x-ndjson"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Kenji Backup (${exportDate.iso})")
                        clipData = ClipData.newUri(appContext.contentResolver, "Kenji Backup", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(sendIntent, "Export Kenji Backup").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    Triple(content, lines.size, chooser)
                }
            }

            result.fold(
                onSuccess = { (data, count, chooser) ->
                    opsState.update {
                        it.copy(
                            isExporting = false,
                            exportedJsonl = data,
                            exportShareEvent = ExportShareEvent(UUID.randomUUID().toString(), chooser),
                            syncMessage = "Exported $count offline JSONL records"
                        )
                    }
                },
                onFailure = { err ->
                    opsState.update {
                        it.copy(
                            isExporting = false,
                            syncMessage = err.message ?: "Export failed"
                        )
                    }
                }
            )
        }
    }

    fun exportSummaryReport() {
        viewModelScope.launch {
            opsState.update { it.copy(isExporting = true, syncMessage = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sessions = database.studySessionDao().getRange("2000-01-01", "2099-12-31")
                    val errors = database.errorEntryDao().getAll()
                    val subjects = database.cbseSubjectDao().getAll()
                    val chapters = database.cbseChapterDao().observeAll().first()
                    val mocks = database.mockExamDao().observeAll().first()
                    val ankiSnapshots = database.ankiDailySnapshotDao().getRange("2000-01-01", "2099-12-31")
                    val langConfig = database.langConfigDao().getConfig()

                    val totalHours = sessions.sumOf { it.durationSec } / 3600.0
                    val cbseHours = sessions.filter { it.pillar == "CBSE" }.sumOf { it.durationSec } / 3600.0
                    val langHours = sessions.filter { it.pillar == "LANGUAGE" }.sumOf { it.durationSec } / 3600.0
                    val masteredErrors = errors.count { it.status == "MASTERED" }
                    val pendingErrors = errors.count { it.status == "PENDING_RESOLVE" }
                    val totalAnkiReviews = ankiSnapshots.sumOf { it.reviewCount }

                    val exportDate = com.kenji.domain.model.SystemIstClock().todayIst()
                    val report = buildString {
                        appendLine("# Kenji Study Report (${exportDate.iso})")
                        appendLine()
                        appendLine("## Totals")
                        appendLine("- Total Logged: ${String.format(Locale.US, "%.1f", totalHours)}h (${sessions.size} sessions)")
                        appendLine("- CBSE: ${String.format(Locale.US, "%.1f", cbseHours)}h | Language: ${String.format(Locale.US, "%.1f", langHours)}h")
                        appendLine("- Anki Reviews: $totalAnkiReviews across ${ankiSnapshots.size} snapshots")
                        langConfig?.let {
                            appendLine("- KO Base: ${String.format(Locale.US, "%.1f", it.totalKoBaseSec / 3600.0)}h | JP Base: ${String.format(Locale.US, "%.1f", it.totalJpBaseSec / 3600.0)}h")
                        }
                        appendLine()
                        appendLine("## Error Notebook")
                        appendLine("- Pending: $pendingErrors | Mastered: $masteredErrors | Total: ${errors.size}")
                        appendLine()
                        appendLine("## CBSE Subjects")
                        subjects.forEach { sub ->
                            val subChapters = chapters.filter { it.subjectId == sub.id && it.status != "DELETED_2028" }
                            val practiced = subChapters.count { it.status == "PRACTICED" }
                            val latestMock = mocks.firstOrNull { it.subjectId == sub.id }
                            val mockText = latestMock?.let { "${it.score.toInt()}/${it.maxScore.toInt()} (${it.date})" } ?: "None"
                            appendLine("- ${sub.name} (${sub.id}): $practiced/${subChapters.size} chapters · Latest mock: $mockText")
                        }
                    }

                    val exportsDir = File(appContext.cacheDir, "exports").apply { mkdirs() }
                    val file = File(exportsDir, "kenji-summary-${exportDate.iso}.txt")
                    file.writeText(report)

                    val uri = FileProvider.getUriForFile(
                        appContext,
                        "${BuildConfig.APPLICATION_ID}.fileprovider",
                        file
                    )
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Kenji Summary (${exportDate.iso})")
                        clipData = ClipData.newUri(appContext.contentResolver, "Kenji Summary", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    Intent.createChooser(sendIntent, "Share Kenji Summary").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
            }

            result.fold(
                onSuccess = { chooser ->
                    opsState.update {
                        it.copy(
                            isExporting = false,
                            exportShareEvent = ExportShareEvent(UUID.randomUUID().toString(), chooser),
                            syncMessage = "Summary report ready to share"
                        )
                    }
                },
                onFailure = { err ->
                    opsState.update {
                        it.copy(
                            isExporting = false,
                            syncMessage = err.message ?: "Report export failed"
                        )
                    }
                }
            )
        }
    }

    fun clearExportShareEvent() {
        opsState.update { it.copy(exportShareEvent = null) }
    }

    private fun jsonlLine(type: String, data: JsonObject): String =
        buildJsonObject {
            put("type", type)
            put("data", data)
        }.toString()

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

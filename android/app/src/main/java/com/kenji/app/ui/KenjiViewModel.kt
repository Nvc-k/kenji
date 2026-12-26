package com.kenji.app.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.KenjiRepository
import com.kenji.app.data.SyncResult
import com.kenji.app.data.local.AppSettings
import com.kenji.app.data.remote.AppUpdateChecker
import com.kenji.app.data.remote.AvailableUpdate
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.AnalyticsSnapshot
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DailySummary
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.ErrorEntry
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LanguageHours
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.RollupEngine
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.ScheduleTier
import com.kenji.app.domain.StudyPhase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

enum class KenjiTab(val label: String) {
    LOGGER("Logger"),
    HISTORY("History"),
    ERRORS("Errors"),
    ANALYTICS("Analytics"),
    SETTINGS("Settings"),
}

data class TodayUiState(
    val activeTab: KenjiTab = KenjiTab.LOGGER,
    val selectedDateKey: String = SchedulePresets.getIstDateKey(),
    val todayDateKey: String = SchedulePresets.getIstDateKey(),
    val todayLog: DailyLog? = null,
    val allLogs: List<DailyLog> = emptyList(),
    val summary: DailySummary = DailySummary(0, 0, false, 0, 0, 0),
    val streak: Int = 0,
    val languageHours: LanguageHours = LanguageHours(0.0, 0.0),
    val showComebackBanner: Boolean = false,
    val analytics: AnalyticsSnapshot = AnalyticsSnapshot(
        streak = 0,
        languageHours = LanguageHours(0.0, 0.0),
        lang7dMin = 0,
        cbse7dMin = 0,
        tech7dMin = 0,
        lang30dMin = 0,
        cbse30dMin = 0,
        tech30dMin = 0,
        totalCbseProblems = 0,
        cbseProblemsBySubject = emptyMap(),
        ankiDailyAvgMin = 0.0,
        topSkipReasons = emptyList(),
    ),
    val studyMistakes: List<ErrorEntry> = emptyList(),
    val appErrors: List<ErrorEntry> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val availableUpdate: AvailableUpdate? = null,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Float = 0f,
    val isCheckingUpdate: Boolean = false,
)

class KenjiViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = KenjiRepository(application)
    private val todayKeyFlow = MutableStateFlow(SchedulePresets.getIstDateKey())
    private val selectedDateKeyFlow = MutableStateFlow(todayKeyFlow.value)
    private val activeTabFlow = MutableStateFlow(KenjiTab.LOGGER)
    private val mutationMutex = Mutex()

    private val isSyncing = MutableStateFlow(false)
    private val availableUpdate = MutableStateFlow<AvailableUpdate?>(null)
    private val isDownloadingUpdate = MutableStateFlow(false)
    private val updateProgress = MutableStateFlow(0f)
    private val isCheckingUpdate = MutableStateFlow(false)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private data class UpdateState(
        val available: AvailableUpdate?,
        val downloading: Boolean,
        val progress: Float,
        val checking: Boolean,
    )

    private val updateFlow = combine(
        availableUpdate,
        isDownloadingUpdate,
        updateProgress,
        isCheckingUpdate,
    ) { available, downloading, progress, checking ->
        UpdateState(available, downloading, progress, checking)
    }

    private val metaFlow = combine(
        activeTabFlow,
        todayKeyFlow,
        selectedDateKeyFlow,
        isSyncing,
        updateFlow,
    ) { tab, todayKey, selectedKey, syncing, upd ->
        MetaState(tab, todayKey, selectedKey, syncing, upd)
    }

    private data class MetaState(
        val tab: KenjiTab,
        val todayKey: String,
        val selectedKey: String,
        val syncing: Boolean,
        val update: UpdateState,
    )

    val uiState: StateFlow<TodayUiState> = combine(
        repo.allLogsFlow,
        repo.settingsFlow,
        repo.pendingCountFlow,
        repo.studyMistakesFlow,
        repo.appErrorsFlow,
    ) { logs, settings, pendingCount, mistakes, appErrors ->
        DataBundle(logs, settings, pendingCount, mistakes, appErrors)
    }.combine(metaFlow) { data, meta ->
        val logsByDate = data.logs.associateBy { it.date }
        val activeLog = logsByDate[meta.selectedKey]
        val summary = if (activeLog != null) {
            RollupEngine.computeSummary(activeLog.items, activeLog.extras)
        } else {
            DailySummary(0, 0, false, 0, 0, 0)
        }
        val analytics = RollupEngine.computeAnalytics(
            logs = data.logs,
            todayKey = meta.todayKey,
            koBaselineHours = data.settings.koBaselineHours,
            jaBaselineHours = data.settings.jaBaselineHours,
        )
        val comeback = RollupEngine.shouldShowComebackBanner(logsByDate, meta.selectedKey)

        TodayUiState(
            activeTab = meta.tab,
            selectedDateKey = meta.selectedKey,
            todayDateKey = meta.todayKey,
            todayLog = activeLog,
            allLogs = data.logs,
            summary = summary,
            streak = analytics.streak,
            languageHours = analytics.languageHours,
            showComebackBanner = comeback,
            analytics = analytics,
            studyMistakes = data.mistakes,
            appErrors = data.appErrors,
            settings = data.settings,
            pendingSyncCount = data.pendingCount,
            isSyncing = meta.syncing,
            availableUpdate = meta.update.available,
            isDownloadingUpdate = meta.update.downloading,
            updateProgress = meta.update.progress,
            isCheckingUpdate = meta.update.checking,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    private data class DataBundle(
        val logs: List<DailyLog>,
        val settings: AppSettings,
        val pendingCount: Int,
        val mistakes: List<ErrorEntry>,
        val appErrors: List<ErrorEntry>,
    )

    init {
        viewModelScope.launch {
            ensureLogExists(todayKeyFlow.value)
        }
        viewModelScope.launch {
            availableUpdate.value = AppUpdateChecker.checkForUpdate()
        }
    }

    fun selectTab(tab: KenjiTab) {
        activeTabFlow.value = tab
    }

    fun openDateInLogger(dateKey: String) {
        selectedDateKeyFlow.value = dateKey
        activeTabFlow.value = KenjiTab.LOGGER
        viewModelScope.launch {
            ensureLogExists(dateKey)
        }
    }

    fun stepDate(deltaDays: Long) {
        val current = runCatching { LocalDate.parse(selectedDateKeyFlow.value) }.getOrNull() ?: return
        val today = runCatching { LocalDate.parse(todayKeyFlow.value) }.getOrNull() ?: return
        val next = current.plusDays(deltaDays)
        if (next.isAfter(today)) return
        val nextKey = next.toString()
        selectedDateKeyFlow.value = nextKey
        viewModelScope.launch {
            ensureLogExists(nextKey)
        }
    }

    fun jumpToToday() {
        val today = todayKeyFlow.value
        selectedDateKeyFlow.value = today
        viewModelScope.launch {
            ensureLogExists(today)
        }
    }

    fun refreshTodayIfNeeded() {
        val nowKey = SchedulePresets.getIstDateKey()
        if (nowKey != todayKeyFlow.value) {
            val wasViewingToday = selectedDateKeyFlow.value == todayKeyFlow.value
            todayKeyFlow.value = nowKey
            if (wasViewingToday) {
                selectedDateKeyFlow.value = nowKey
            }
            viewModelScope.launch {
                ensureLogExists(nowKey)
            }
        }
    }

    private suspend fun ensureLogExists(dateKey: String) {
        mutationMutex.withLock {
            val settings = repo.settingsFlow.first()
            repo.getOrCreateTodayLog(dateKey, settings)
        }
    }

    private fun mutateSelectedLog(transform: (DailyLog) -> DailyLog?) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val dateKey = selectedDateKeyFlow.value
                val settings = repo.settingsFlow.first()
                val current = repo.getOrCreateTodayLog(dateKey, settings)
                val updated = transform(current) ?: return@withLock
                if (updated != current) {
                    repo.saveAndEnqueue(updated)
                }
            }
        }
    }

    fun updateDayMode(mode: DayMode) {
        mutateSelectedLog { it.copy(dayMode = mode) }
    }

    fun updateEnergy(energy: Int) {
        mutateSelectedLog { it.copy(energy = energy) }
    }

    fun markRemainingNa() {
        mutateSelectedLog { current ->
            val updatedItems = current.items.map { item ->
                if (item.status == ItemStatus.PENDING) item.copy(status = ItemStatus.NA) else item
            }
            current.copy(items = updatedItems)
        }
    }

    fun applyBusyDay() {
        mutateSelectedLog { current ->
            val keepKeys = setOf("lang_morning_anki", "lang_presleep_anki", "lang_deadtime_audio")
            val updatedItems = current.items.map { item ->
                when {
                    SchedulePresets.isAnkiItem(item.itemKey) -> item.copy(newCards = 0)
                    item.itemKey in keepKeys -> item
                    item.status == ItemStatus.PENDING -> item.copy(status = ItemStatus.NA)
                    else -> item
                }
            }
            current.copy(dayMode = DayMode.CRUNCH, items = updatedItems)
        }
        _toastEvents.tryEmit("Busy Day: Anki (0 new) + Audio kept")
    }

    fun applyTwoMinFloor() {
        mutateSelectedLog { current ->
            val updatedItems = current.items.map { item ->
                when {
                    item.itemKey == "lang_morning_anki" -> item.copy(
                        status = if (item.status == ItemStatus.DONE) ItemStatus.DONE else ItemStatus.PARTIAL,
                        actualMin = if (item.actualMin == 0) 2 else item.actualMin,
                        newCards = 0,
                    )
                    item.status == ItemStatus.PENDING -> item.copy(status = ItemStatus.NA)
                    else -> item
                }
            }
            current.copy(dayMode = DayMode.FLOOR, items = updatedItems)
        }
        _toastEvents.tryEmit("2-Min Floor applied")
    }

    fun updateItem(updatedItem: LogItem) {
        mutateSelectedLog { current ->
            val exists = current.items.any { it.itemKey == updatedItem.itemKey }
            val updatedItems = if (exists) {
                current.items.map { item ->
                    if (item.itemKey == updatedItem.itemKey) updatedItem else item
                }
            } else {
                current.items + updatedItem
            }
            current.copy(items = updatedItems)
        }
    }

    fun addExtra(extra: ExtraEntry) {
        mutateSelectedLog { current ->
            current.copy(extras = current.extras + extra)
        }
    }

    fun deleteExtra(extraId: String) {
        mutateSelectedLog { current ->
            val updatedExtras = current.extras.map {
                if (it.id == extraId) it.copy(isDeleted = true) else it
            }
            current.copy(extras = updatedExtras)
        }
    }

    fun saveNote(note: String?) {
        mutateSelectedLog { current ->
            if (current.note == note) null else current.copy(note = note)
        }
    }

    fun updateStudyPhase(phase: StudyPhase) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings(studyPhase = phase)
            _toastEvents.tryEmit(phase.label)
        }
    }

    fun saveSettings(
        apiUrl: String,
        apiKey: String,
        tier: ScheduleTier,
        activeLang: ActiveLang,
        studyPhase: StudyPhase,
        koBaseline: Double,
        jaBaseline: Double,
    ) {
        viewModelScope.launch {
            mutationMutex.withLock {
                repo.settingsStore.updateSettings(
                    apiUrl = apiUrl,
                    apiKey = apiKey,
                    scheduleTier = tier,
                    activeLang = activeLang,
                    studyPhase = studyPhase,
                    koBaselineHours = koBaseline,
                    jaBaselineHours = jaBaseline,
                )
                val dateKey = selectedDateKeyFlow.value
                val current = repo.getOrCreateTodayLog(
                    dateKey,
                    AppSettings(
                        apiUrl = apiUrl,
                        apiKey = apiKey,
                        scheduleTier = tier,
                        activeLang = activeLang,
                        studyPhase = studyPhase,
                        koBaselineHours = koBaseline,
                        jaBaselineHours = jaBaseline,
                    ),
                )
                if (current.scheduleTier != tier || current.activeLang != activeLang) {
                    val plannedByKey = SchedulePresets.getPlannedItems(dateKey, tier, activeLang)
                        .associateBy { it.itemKey }
                    val defaultLang = if (activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO
                    val updatedItems = current.items.map { item ->
                        if (item.status == ItemStatus.PENDING) {
                            val newTarget = plannedByKey[item.itemKey]?.targetMin ?: item.targetMin
                            val newLang = if (item.pillar == Pillar.LANG && activeLang != ActiveLang.BOTH) {
                                defaultLang
                            } else {
                                item.lang
                            }
                            item.copy(targetMin = newTarget, lang = newLang)
                        } else {
                            item
                        }
                    }
                    repo.saveAndEnqueue(
                        current.copy(
                            scheduleTier = tier,
                            activeLang = activeLang,
                            items = updatedItems,
                        ),
                    )
                }
            }
            _toastEvents.tryEmit("Settings saved")
        }
    }

    fun addStudyMistake(category: String, title: String, detail: String, fixRule: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.addStudyMistake(category, title, detail, fixRule)
            _toastEvents.tryEmit("Mistake logged")
        }
    }

    fun deleteStudyMistake(id: String) {
        viewModelScope.launch {
            repo.deleteStudyMistake(id)
        }
    }

    fun clearAppErrors() {
        viewModelScope.launch {
            repo.clearAppErrors()
            _toastEvents.tryEmit("App logs cleared")
        }
    }

    fun syncNow() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            when (val res = repo.syncNow()) {
                is SyncResult.Success -> {
                    if (res.conflicts > 0) {
                        _toastEvents.tryEmit("Sync conflict — pulled server copy")
                    } else {
                        _toastEvents.tryEmit("Synced (${res.pushed}↑ ${res.pulled}↓)")
                    }
                }
                is SyncResult.Error -> _toastEvents.tryEmit(res.message)
            }
            isSyncing.value = false
        }
    }

    fun exportJsonl() {
        viewModelScope.launch {
            val res = repo.exportJsonlToUri()
            res.onSuccess { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/x-ndjson"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(shareIntent, "Export life_log.jsonl").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                getApplication<Application>().startActivity(chooser)
            }.onFailure { err ->
                val msg = err.message ?: "Unknown export error"
                repo.logAppError("EXPORT", "JSONL export failed", msg)
                _toastEvents.tryEmit("Export failed: $msg")
            }
        }
    }

    fun checkForUpdatesManual() {
        if (isCheckingUpdate.value) return
        viewModelScope.launch {
            isCheckingUpdate.value = true
            val update = AppUpdateChecker.checkForUpdate()
            availableUpdate.value = update
            if (update != null) {
                _toastEvents.tryEmit("Update v${update.versionName} available")
            } else {
                _toastEvents.tryEmit("Already on latest version")
            }
            isCheckingUpdate.value = false
        }
    }

    fun installUpdate(update: AvailableUpdate) {
        if (isDownloadingUpdate.value) return
        viewModelScope.launch {
            isDownloadingUpdate.value = true
            updateProgress.value = 0f
            val res = AppUpdateChecker.downloadAndInstall(
                context = getApplication(),
                apkUrl = update.apkUrl,
                onProgress = { updateProgress.value = it },
            )
            res.onFailure { err ->
                val msg = err.message ?: "Update failed"
                repo.logAppError("UPDATE", "APK update failed", msg)
                _toastEvents.tryEmit("Update: $msg")
            }
            isDownloadingUpdate.value = false
        }
    }
}

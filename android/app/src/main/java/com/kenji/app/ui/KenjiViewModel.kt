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
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DailySummary
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LanguageHours
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.RollupEngine
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.ScheduleTier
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

data class TodayUiState(
    val todayLog: DailyLog? = null,
    val summary: DailySummary = DailySummary(0, 0, false, 0, 0, 0),
    val streak: Int = 0,
    val languageHours: LanguageHours = LanguageHours(0.0, 0.0),
    val settings: AppSettings = AppSettings(),
    val pendingSyncCount: Int = 0,
    val isSyncing: Boolean = false,
    val availableUpdate: AvailableUpdate? = null,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Float = 0f,
)

class KenjiViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = KenjiRepository(application)
    private val todayKeyFlow = MutableStateFlow(SchedulePresets.getIstDateKey())
    private val mutationMutex = Mutex()

    private val isSyncing = MutableStateFlow(false)
    private val availableUpdate = MutableStateFlow<AvailableUpdate?>(null)
    private val isDownloadingUpdate = MutableStateFlow(false)
    private val updateProgress = MutableStateFlow(0f)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    val uiState: StateFlow<TodayUiState> = combine(
        repo.allLogsFlow,
        repo.settingsFlow,
        repo.pendingCountFlow,
        todayKeyFlow,
        isSyncing,
    ) { logs, settings, pendingCount, todayKey, syncing ->
        val logsByDate = logs.associateBy { it.date }
        val todayLog = logsByDate[todayKey]
        val summary = if (todayLog != null) {
            RollupEngine.computeSummary(todayLog.items, todayLog.extras)
        } else {
            DailySummary(0, 0, false, 0, 0, 0)
        }
        val streak = RollupEngine.computeStreak(logsByDate, todayKey)
        val hours = RollupEngine.computeLanguageHours(
            logs = logs,
            koBaselineHours = settings.koBaselineHours,
            jaBaselineHours = settings.jaBaselineHours,
        )
        TodayUiState(
            todayLog = todayLog,
            summary = summary,
            streak = streak,
            languageHours = hours,
            settings = settings,
            pendingSyncCount = pendingCount,
            isSyncing = syncing,
        )
    }.combine(
        combine(availableUpdate, isDownloadingUpdate, updateProgress) { update, downloading, progress ->
            Triple(update, downloading, progress)
        },
    ) { state, (update, downloading, progress) ->
        state.copy(
            availableUpdate = update,
            isDownloadingUpdate = downloading,
            updateProgress = progress,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    init {
        viewModelScope.launch {
            ensureTodayLog(todayKeyFlow.value)
        }
        viewModelScope.launch {
            availableUpdate.value = AppUpdateChecker.checkForUpdate()
        }
    }

    fun refreshTodayIfNeeded() {
        val nowKey = SchedulePresets.getIstDateKey()
        if (nowKey != todayKeyFlow.value) {
            todayKeyFlow.value = nowKey
            viewModelScope.launch {
                ensureTodayLog(nowKey)
            }
        }
    }

    private suspend fun ensureTodayLog(dateKey: String) {
        mutationMutex.withLock {
            val settings = repo.settingsFlow.first()
            repo.getOrCreateTodayLog(dateKey, settings)
        }
    }

    private fun mutateTodayLog(transform: (DailyLog) -> DailyLog?) {
        viewModelScope.launch {
            mutationMutex.withLock {
                val dateKey = todayKeyFlow.value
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
        mutateTodayLog { it.copy(dayMode = mode) }
    }

    fun updateEnergy(energy: Int) {
        mutateTodayLog { it.copy(energy = energy) }
    }

    fun markRemainingNa() {
        mutateTodayLog { current ->
            val updatedItems = current.items.map { item ->
                if (item.status == ItemStatus.PENDING) item.copy(status = ItemStatus.NA) else item
            }
            current.copy(items = updatedItems)
        }
    }

    fun updateItem(updatedItem: LogItem) {
        mutateTodayLog { current ->
            val updatedItems = current.items.map { item ->
                if (item.itemKey == updatedItem.itemKey) updatedItem else item
            }
            current.copy(items = updatedItems)
        }
    }

    fun addExtra(extra: ExtraEntry) {
        mutateTodayLog { current ->
            current.copy(extras = current.extras + extra)
        }
    }

    fun deleteExtra(extraId: String) {
        mutateTodayLog { current ->
            val updatedExtras = current.extras.map {
                if (it.id == extraId) it.copy(isDeleted = true) else it
            }
            current.copy(extras = updatedExtras)
        }
    }

    fun saveNote(note: String?) {
        mutateTodayLog { current ->
            if (current.note == note) null else current.copy(note = note)
        }
    }

    fun saveSettings(
        apiUrl: String,
        apiKey: String,
        tier: ScheduleTier,
        activeLang: ActiveLang,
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
                    koBaselineHours = koBaseline,
                    jaBaselineHours = jaBaseline,
                )
                val dateKey = todayKeyFlow.value
                val current = repo.getOrCreateTodayLog(
                    dateKey,
                    AppSettings(
                        apiUrl = apiUrl,
                        apiKey = apiKey,
                        scheduleTier = tier,
                        activeLang = activeLang,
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
            }.onFailure {
                _toastEvents.tryEmit("Export failed: ${it.message}")
            }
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
            res.onFailure {
                _toastEvents.tryEmit("Update: ${it.message}")
            }
            isDownloadingUpdate.value = false
        }
    }
}

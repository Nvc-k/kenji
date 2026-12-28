package com.kenji.app.ui.viewmodel

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.anki.AnkiDeckMapper
import com.kenji.app.data.anki.AnkiLiveSummary
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.data.repository.ErrorRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.data.repository.TodayRepository
import com.kenji.app.data.sync.SyncWorker
import com.kenji.app.platform.StudyTimerService
import com.kenji.domain.engine.AdaptiveBacklogEngine
import com.kenji.domain.engine.AdaptiveBacklogSummary
import com.kenji.domain.engine.DailyPillarBalance
import com.kenji.domain.engine.DailyTargets
import com.kenji.domain.engine.DeadlineCalculator
import com.kenji.domain.engine.IstWindow
import com.kenji.domain.engine.PenOverScreenCalculator
import com.kenji.domain.engine.PenOverScreenSummary
import com.kenji.domain.engine.ScheduleBlock
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.engine.StudySessionRecord
import com.kenji.domain.engine.TodayBlockKind
import com.kenji.domain.engine.TodayScheduleBlock
import com.kenji.domain.engine.TodaySchedulePlan
import com.kenji.domain.engine.TodaySchedulePlanner
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

data class ActiveDeadlineBanner(
    val entity: DeadlineEntity,
    val severity: DeadlineSeverity,
    val daysRemaining: Long,
    val isAcknowledged: Boolean
)

data class TodayUiState(
    val todayIst: IstDate,
    val isLoading: Boolean = false,
    val dayMode: DayMode = DayMode.NORMAL,
    val activeTier: ScheduleTier = ScheduleTier.TIER_2_PRE_JOB,
    val studyPhase: StudyPhase = StudyPhase.BASE_MATH_A,
    val languagePhase: LanguagePhase = LanguagePhase.KO_P1,
    val targets: DailyTargets = StudyCurriculumDefaults.calculateDailyTargets(
        DayMode.NORMAL,
        ScheduleTier.TIER_2_PRE_JOB,
        IstDate("2027-01-01")
    ),
    val cbseLoggedSec: Int = 0,
    val langLoggedSec: Int = 0,
    val videoSec: Int = 0,
    val solveSec: Int = 0,
    val penOverScreenSummaries: List<PenOverScreenSummary> = emptyList(),
    val totalSolveDeficitSec: Int = 0,
    val subjects: List<CbseSubjectEntity> = emptyList(),
    val chapters: List<CbseChapterEntity> = emptyList(),
    val nextAttackChapter: CbseChapterEntity? = null,
    val sessions: List<StudySessionEntity> = emptyList(),
    val ankiSnapshots: List<AnkiDailySnapshotEntity> = emptyList(),
    val ankiTotalDurationSec: Int = 0,
    val ankiTotalReviews: Int = 0,
    val ankiTotalNewCards: Int = 0,
    val ankiReadResult: AnkiReadResult? = null,
    val ankiLiveSummary: AnkiLiveSummary = AnkiLiveSummary(
        decks = emptyList(),
        totalDueCount = 0,
        totalNewCount = 0,
        readResult = null
    ),
    val brakeState: AnkiBrakeState = AnkiBrakeState.NORMAL_CARDS,
    val comebackRemainingDays: Int = 0,
    val scheduleBlocks: List<ScheduleBlockEntity> = emptyList(),
    val activeDeadlines: List<ActiveDeadlineBanner> = emptyList(),
    val errorsDueCount: Int = 0,
    val schedulePlan: TodaySchedulePlan = TodaySchedulePlanner.plan(
        timeIst = LocalTime.of(12, 0),
        dateIst = IstDate("2027-01-01"),
        dayMode = DayMode.NORMAL,
        tier = ScheduleTier.TIER_2_PRE_JOB,
        languagePhase = LanguagePhase.KO_P1,
        studyPhase = StudyPhase.BASE_MATH_A,
        cbseLoggedSec = 0,
        ankiLoggedSec = 0,
        ankiDueCount = 0,
        immersionLoggedSec = 0
    ),
    val adaptiveBacklog: AdaptiveBacklogSummary = AdaptiveBacklogSummary(),
    val streakEvaluation: StreakEvaluation = StreakEvaluation(
        status = StreakStatus.UNLIT,
        streakDays = 0,
        microCopy = "0d"
    ),
    val timerRunning: Boolean = false,
    val timerStartedAtMs: Long? = null,
    val timerKind: SessionKind = SessionKind.SOLVE_PEN,
    val timerSubjectId: String? = null,
    val timerChapterId: String? = null,
    val timerStartDateIst: String? = null,
    val timerNote: String = "",
    val nowIstMinuteOfDay: Int = 12 * 60
) {
    val forceZeroNewCards: Boolean
        get() = brakeState == AnkiBrakeState.NEW_CARDS_LOCKED || comebackRemainingDays > 0
}

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val appContext: Context,
    private val todayRepository: TodayRepository,
    private val studyRepository: StudyRepository,
    private val errorRepository: ErrorRepository,
    private val settingsDataStore: SettingsDataStore,
    private val penOverScreenCalculator: PenOverScreenCalculator,
    private val deadlineCalculator: DeadlineCalculator,
    private val clock: IstClock
) : ViewModel() {

    private val todayIstFlow = MutableStateFlow(clock.todayIst())
    private val istClockTick = MutableStateFlow(clock.nowEpochMs())
    private val streakEvaluationFlow = MutableStateFlow(
        StreakEvaluation(status = StreakStatus.UNLIT, streakDays = 0, microCopy = "0d")
    )
    private val rolling14dBalanceFlow = MutableStateFlow<List<DailyPillarBalance>>(emptyList())
    private val transientState = MutableStateFlow(TransientTodayState())

    private data class TransientTodayState(
        val ankiReadResult: AnkiReadResult? = null
    )

    init {
        refreshToday(clock.todayIst())
        viewModelScope.launch {
            while (true) {
                val nowInstant = Instant.ofEpochMilli(clock.nowEpochMs())
                val delayMs = TodaySchedulePlanner.msUntilNextIstBoundary(nowInstant)
                delay(delayMs)
                refreshToday(clock.todayIst())
            }
        }
    }

    private fun refreshToday(date: IstDate) {
        todayIstFlow.value = date
        istClockTick.value = clock.nowEpochMs()
        viewModelScope.launch {
            todayRepository.ensureDailyState(date)
            todayRepository.clearDismissedBacklogIfStale(date)
            refreshStreak(date)
            rolling14dBalanceFlow.value = todayRepository.computeRolling14DayBalance(date)
            refreshAnki()
        }
    }

    private fun refreshStreak(date: IstDate = todayIstFlow.value) {
        viewModelScope.launch {
            val hourIst = Instant.ofEpochMilli(clock.nowEpochMs()).atZone(IstDate.IST_ZONE).hour
            streakEvaluationFlow.value = todayRepository.computeStreakEvaluation(date, hourIst)
        }
    }

    private val coreStreams = todayIstFlow.flatMapLatest { date ->
        combine(
            todayRepository.observeDailyState(date),
            todayRepository.observeSessions(date),
            todayRepository.observeAnkiSnapshots(date),
            todayRepository.observeLangConfig(),
            todayRepository.observeLangBlocks(date)
        ) { dailyState, sessions, ankiSnapshots, langConfig, langBlocks ->
            CoreTodayData(date, dailyState, sessions, ankiSnapshots, langConfig, langBlocks)
        }
    }

    private val dueCountStream = todayIstFlow.flatMapLatest { date ->
        errorRepository.observeDueCount(date)
    }

    private val secondaryStreams = combine(
        studyRepository.observeSubjects(),
        studyRepository.observeAllChapters(),
        todayRepository.observeDeadlines(),
        dueCountStream,
        settingsDataStore.settingsFlow
    ) { subjects, chapters, deadlines, dueCount, settings ->
        SecondaryTodayData(subjects, chapters, deadlines, dueCount, settings)
    }

    private val metaStreams = combine(
        todayRepository.ankiLiveSummary,
        istClockTick,
        streakEvaluationFlow,
        todayRepository.observeScheduleBlocks(),
        rolling14dBalanceFlow,
        transientState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MetaTodayData(
            ankiLive = values[0] as AnkiLiveSummary,
            clockEpochMs = values[1] as Long,
            streakEval = values[2] as StreakEvaluation,
            scheduleBlocks = values[3] as List<ScheduleBlockEntity>,
            rolling14d = values[4] as List<DailyPillarBalance>,
            transient = values[5] as TransientTodayState
        )
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreStreams,
        secondaryStreams,
        metaStreams
    ) { core, sec, meta ->
        val todayIst = core.date
        val dayMode = core.dailyState?.dayMode?.let { runCatching { DayMode.valueOf(it) }.getOrNull() }
            ?: DayMode.NORMAL
        val tier = core.dailyState?.tierSnapshot?.let { runCatching { ScheduleTier.valueOf(it) }.getOrNull() }
            ?: core.langConfig?.activeTier?.let { runCatching { ScheduleTier.valueOf(it) }.getOrNull() }
            ?: ScheduleTier.TIER_2_PRE_JOB
        val studyPhase = core.dailyState?.studyPhaseSnapshot?.let { runCatching { StudyPhase.valueOf(it) }.getOrNull() }
            ?: StudyPhase.BASE_MATH_A
        val langPhase = core.langConfig?.activePhase?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
            ?: LanguagePhase.KO_P1

        val targets = StudyCurriculumDefaults.calculateDailyTargets(dayMode, tier, todayIst)
        val cbseLoggedSec = core.sessions.filter { it.pillar == Pillar.CBSE.name }.sumOf { it.durationSec }
        val langSessionSec = core.sessions.filter { it.pillar == Pillar.LANGUAGE.name }.sumOf { it.durationSec }
        val ankiDurationSec = core.ankiSnapshots.sumOf { it.durationSec }
        val ankiReviews = core.ankiSnapshots.sumOf { it.reviewCount }
        val ankiNewCards = core.ankiSnapshots.sumOf { it.newCount }
        val langLoggedSec = langSessionSec + ankiDurationSec

        val videoSec = core.sessions
            .filter { it.pillar == Pillar.CBSE.name && it.mode == SessionKind.VIDEO.name }
            .sumOf { it.durationSec }
        val solveSec = core.sessions
            .filter {
                it.pillar == Pillar.CBSE.name &&
                    (it.mode == SessionKind.SOLVE.name || it.mode == SessionKind.SOLVE_PEN.name)
            }
            .sumOf { it.durationSec }

        val sessionRecords = core.sessions.mapNotNull { s ->
            val pillar = runCatching { Pillar.valueOf(s.pillar) }.getOrNull() ?: return@mapNotNull null
            val kind = runCatching { SessionKind.valueOf(s.mode) }.getOrNull() ?: return@mapNotNull null
            StudySessionRecord(
                date = IstDate(s.date),
                pillar = pillar,
                subjectId = s.subjectId?.let { SubjectId(it) },
                kind = kind,
                durationSec = s.durationSec
            )
        }
        val penSummaries = penOverScreenCalculator.calculateAllSubjects(todayIst, sessionRecords)
        val totalDeficit = penSummaries.sumOf { it.solveDeficitSec }

        val nextChapter = sec.chapters
            .filter {
                it.status != ChapterStatus.PRACTICED.name &&
                    it.status != ChapterStatus.DELETED_2028.name
            }
            .sortedWith(compareBy<CbseChapterEntity> {
                if (it.subjectId == "041") 0 else 1
            }.thenBy { it.attackOrder })
            .firstOrNull()

        val brakeState = core.langConfig?.brakeState
            ?.let { runCatching { AnkiBrakeState.valueOf(it) }.getOrNull() }
            ?: AnkiBrakeState.NORMAL_CARDS
        val comebackDays = core.langConfig?.comebackRemainingDays ?: 0

        val activeDeadlines = sec.deadlines.mapNotNull { d ->
            val window = runCatching { DeadlineWindow.valueOf(d.windowGroup) }.getOrNull()
                ?: return@mapNotNull null
            val sev = deadlineCalculator.evaluateSeverity(window, todayIst)
            if (sev == DeadlineSeverity.NONE) return@mapNotNull null
            val targetDate = IstDate(d.targetDateIst)
            val daysRem = todayIst.daysBetween(targetDate)
            ActiveDeadlineBanner(
                entity = d,
                severity = sev,
                daysRemaining = daysRem,
                isAcknowledged = d.acknowledgedAtMs != null
            )
        }

        val timerStarted = sec.settings.timerStartedAtMs
        val timerKind = sec.settings.timerKind
            ?.let { runCatching { SessionKind.valueOf(it) }.getOrNull() }
            ?: SessionKind.SOLVE_PEN

        val nowIstTime = Instant.ofEpochMilli(meta.clockEpochMs).atZone(IstDate.IST_ZONE).toLocalTime()
        val completedBlockKeys = core.langBlocks.filter { it.completed }.map { it.blockKey }.toSet()
        val loggedSecByBlockId = core.sessions
            .filter { it.scheduledBlockId != null }
            .groupBy { it.scheduledBlockId!! }
            .mapValues { (_, list) -> list.sumOf { it.durationSec } }
        val domainScheduleBlocks = meta.scheduleBlocks.mapNotNull { b ->
            val w = runCatching { IstWindow.valueOf(b.window) }.getOrNull() ?: return@mapNotNull null
            val p = runCatching { Pillar.valueOf(b.pillar) }.getOrNull() ?: Pillar.OTHER
            val k = runCatching { SessionKind.valueOf(b.defaultKind) }.getOrNull() ?: SessionKind.CUSTOM
            ScheduleBlock(
                id = b.id,
                window = w,
                startTimeIst = b.startTimeIst,
                title = b.title,
                pillar = p,
                defaultKind = k,
                targetMin = b.targetMin,
                daysMask = b.daysMask,
                isEnabled = b.isEnabled,
                sortOrder = b.sortOrder
            )
        }
        val schedulePlan = TodaySchedulePlanner.plan(
            timeIst = nowIstTime,
            dateIst = todayIst,
            dayMode = dayMode,
            tier = tier,
            languagePhase = langPhase,
            studyPhase = studyPhase,
            cbseLoggedSec = cbseLoggedSec,
            ankiLoggedSec = ankiDurationSec,
            ankiDueCount = meta.ankiLive.totalDueCount,
            immersionLoggedSec = langSessionSec,
            loggedBlocks = completedBlockKeys,
            dismissedKeys = emptySet(),
            scheduleBlocks = domainScheduleBlocks,
            loggedSecByBlockId = loggedSecByBlockId
        )

        val todayExtraSecByPillar = buildMap<Pillar, Int> {
            for (p in listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER)) {
                val unlinkedSec = core.sessions
                    .filter { it.scheduledBlockId == null && it.pillar == p.name }
                    .sumOf { it.durationSec }
                val linkedSurplus = domainScheduleBlocks
                    .filter { it.pillar == p }
                    .sumOf { b -> ((loggedSecByBlockId[b.id] ?: 0) - b.targetMin * 60).coerceAtLeast(0) }
                put(p, unlinkedSec + linkedSurplus)
            }
        }
        val adaptiveBacklog = AdaptiveBacklogEngine.allocate(
            todayIst = todayIst,
            todayWaitingBlocks = schedulePlan.waitingBlocks,
            todayExtraSecByPillar = todayExtraSecByPillar,
            rollingHistory14d = meta.rolling14d
        )

        val streakEvaluation = meta.streakEval

        TodayUiState(
            todayIst = todayIst,
            isLoading = false,
            dayMode = dayMode,
            activeTier = tier,
            studyPhase = studyPhase,
            languagePhase = langPhase,
            targets = targets,
            cbseLoggedSec = cbseLoggedSec,
            langLoggedSec = langLoggedSec,
            videoSec = videoSec,
            solveSec = solveSec,
            penOverScreenSummaries = penSummaries,
            totalSolveDeficitSec = totalDeficit,
            subjects = sec.subjects,
            chapters = sec.chapters,
            nextAttackChapter = nextChapter,
            sessions = core.sessions,
            ankiSnapshots = core.ankiSnapshots,
            ankiTotalDurationSec = ankiDurationSec,
            ankiTotalReviews = ankiReviews,
            ankiTotalNewCards = ankiNewCards,
            ankiReadResult = meta.transient.ankiReadResult,
            ankiLiveSummary = meta.ankiLive,
            brakeState = brakeState,
            comebackRemainingDays = comebackDays,
            scheduleBlocks = meta.scheduleBlocks,
            activeDeadlines = activeDeadlines,
            errorsDueCount = sec.dueCount,
            schedulePlan = schedulePlan,
            adaptiveBacklog = adaptiveBacklog,
            streakEvaluation = streakEvaluation,
            timerRunning = timerStarted != null,
            timerStartedAtMs = timerStarted,
            timerKind = timerKind,
            timerSubjectId = sec.settings.timerSubjectId,
            timerChapterId = sec.settings.timerChapterId,
            timerStartDateIst = sec.settings.timerStartDateIst,
            timerNote = sec.settings.timerNote,
            nowIstMinuteOfDay = nowIstTime.hour * 60 + nowIstTime.minute
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = TodayUiState(todayIst = todayIstFlow.value, isLoading = true)
        )

    fun onResumeRefresh() {
        refreshToday(clock.todayIst())
    }

    fun refreshAnki() {
        val currentDate = todayIstFlow.value
        viewModelScope.launch {
            val result = todayRepository.syncAnkiFromContentProvider(currentDate)
            transientState.update { it.copy(ankiReadResult = result) }
        }
    }

    fun quickLog(
        pillar: Pillar,
        subjectId: SubjectId?,
        chapterId: ChapterId?,
        kind: SessionKind,
        durationMin: Int,
        penVerified: Boolean = kind.isPenVerified(),
        modeTag: DayMode = DayMode.NORMAL,
        customLabel: String? = null,
        note: String = "",
        scheduledBlockId: String? = null,
        loggedAtMsOverride: Long? = null,
        logSource: LogSource = LogSource.LOG_NOW,
        timeVarianceMin: Int = 0
    ) {
        if (durationMin <= 0) return
        val currentDate = todayIstFlow.value
        viewModelScope.launch {
            todayRepository.logStudySession(
                date = currentDate,
                pillar = pillar,
                subjectId = subjectId,
                chapterId = chapterId,
                kind = kind,
                durationSec = durationMin * 60,
                penVerified = penVerified,
                modeTag = modeTag,
                customLabel = customLabel,
                note = note,
                scheduledBlockId = scheduledBlockId,
                loggedAtMsOverride = loggedAtMsOverride,
                logSource = logSource,
                timeVarianceMin = timeVarianceMin
            )
            refreshStreak(currentDate)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun startTimer(
        kind: SessionKind,
        subjectId: String?,
        chapterId: String?,
        label: String,
        note: String = ""
    ) {
        val intent = StudyTimerService.startIntent(
            context = appContext,
            kind = kind.name,
            label = label,
            subjectId = subjectId,
            chapterId = chapterId,
            note = note
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        } catch (_: SecurityException) {
            viewModelScope.launch {
                settingsDataStore.saveActiveTimer(
                    startedAtMs = System.currentTimeMillis(),
                    kind = kind.name,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    startDateIst = clock.todayIst().iso,
                    note = note
                )
            }
        } catch (_: IllegalStateException) {
            viewModelScope.launch {
                settingsDataStore.saveActiveTimer(
                    startedAtMs = System.currentTimeMillis(),
                    kind = kind.name,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    startDateIst = clock.todayIst().iso,
                    note = note
                )
            }
        }
    }

    fun stopAndSaveTimer() {
        val currentDate = todayIstFlow.value
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val startedAt = snap.timerStartedAtMs
            val startDate = snap.timerStartDateIst?.let { runCatching { IstDate(it) }.getOrNull() } ?: currentDate
            val kind = snap.timerKind?.let { runCatching { SessionKind.valueOf(it) }.getOrNull() } ?: SessionKind.SOLVE_PEN
            val subjectId = snap.timerSubjectId?.let { SubjectId(it) }
            val chapterId = snap.timerChapterId?.let { ChapterId(it) }

            appContext.startService(StudyTimerService.stopIntent(appContext))

            if (startedAt != null) {
                val elapsedSec = ((clock.nowEpochMs() - startedAt) / 1000L).toInt().coerceAtLeast(60)
                val pillar = when (kind) {
                    SessionKind.ANKI, SessionKind.IMMERSION, SessionKind.READING, SessionKind.OUTPUT -> Pillar.LANGUAGE
                    SessionKind.OTHER -> Pillar.OTHER
                    else -> Pillar.CBSE
                }
                todayRepository.logStudySession(
                    date = startDate,
                    pillar = pillar,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    kind = kind,
                    durationSec = elapsedSec,
                    penVerified = kind.isPenVerified(),
                    note = snap.timerNote,
                    logSource = LogSource.LOG_NOW,
                    timeVarianceMin = 0
                )
                refreshStreak(startDate)
                SyncWorker.enqueueImmediate(appContext)
            }
        }
    }

    fun discardTimer() {
        appContext.startService(StudyTimerService.stopIntent(appContext))
    }

    fun logManualAnki(
        deckName: String,
        durationMin: Int,
        newCount: Int,
        reviewCount: Int
    ) {
        val currentDate = todayIstFlow.value
        val fallbackDeck = AnkiDeckMapper.defaultDeckNameForPhase(uiState.value.languagePhase)
        viewModelScope.launch {
            todayRepository.logManualAnki(
                date = currentDate,
                deckName = deckName.ifBlank { fallbackDeck },
                durationSec = (durationMin.coerceAtLeast(0)) * 60,
                newCount = newCount.coerceAtLeast(0),
                reviewCount = reviewCount.coerceAtLeast(0)
            )
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun dismissBacklogBlock(blockKey: String) {
        val currentDate = todayIstFlow.value
        viewModelScope.launch {
            todayRepository.dismissBacklogBlock(currentDate, blockKey)
        }
    }

    fun confirmScheduleBlock(
        block: TodayScheduleBlock,
        modeTag: DayMode = DayMode.NORMAL,
        loggedAtMsOverride: Long? = null,
        logSource: LogSource = LogSource.LOG_NOW,
        timeVarianceMin: Int = 0
    ) {
        val remainingMin = ((block.targetSec - block.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
        val blockId = block.id.ifBlank { null }
        when {
            block.defaultKind == SessionKind.ANKI -> {
                val currentDate = todayIstFlow.value
                val fallbackDeck = AnkiDeckMapper.defaultDeckNameForPhase(uiState.value.languagePhase)
                viewModelScope.launch {
                    todayRepository.logManualAnki(
                        date = currentDate,
                        deckName = fallbackDeck,
                        durationSec = remainingMin * 60,
                        newCount = 0,
                        reviewCount = 1
                    )
                    todayRepository.logStudySession(
                        date = currentDate,
                        pillar = Pillar.LANGUAGE,
                        subjectId = null,
                        chapterId = null,
                        kind = SessionKind.ANKI,
                        durationSec = remainingMin * 60,
                        penVerified = false,
                        modeTag = modeTag,
                        scheduledBlockId = blockId,
                        loggedAtMsOverride = loggedAtMsOverride,
                        logSource = logSource,
                        timeVarianceMin = timeVarianceMin
                    )
                    refreshStreak(currentDate)
                    SyncWorker.enqueueImmediate(appContext)
                }
            }
            block.pillar == Pillar.CBSE -> {
                val next = uiState.value.nextAttackChapter
                val subjectId = next?.subjectId?.let { SubjectId(it) } ?: SubjectId("041")
                val chapterId = next?.id?.let { ChapterId(it) }
                quickLog(
                    pillar = Pillar.CBSE,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    kind = block.defaultKind,
                    durationMin = remainingMin,
                    penVerified = block.defaultKind.isPenVerified(),
                    modeTag = modeTag,
                    scheduledBlockId = blockId,
                    loggedAtMsOverride = loggedAtMsOverride,
                    logSource = logSource,
                    timeVarianceMin = timeVarianceMin
                )
            }
            else -> {
                quickLog(
                    pillar = block.pillar,
                    subjectId = null,
                    chapterId = null,
                    kind = block.defaultKind,
                    durationMin = remainingMin,
                    penVerified = false,
                    modeTag = modeTag,
                    scheduledBlockId = blockId,
                    loggedAtMsOverride = loggedAtMsOverride,
                    logSource = logSource,
                    timeVarianceMin = timeVarianceMin
                )
            }
        }
    }

    fun saveScheduleBlock(
        id: String?,
        window: IstWindow,
        startTimeIst: String,
        title: String,
        pillar: Pillar,
        defaultKind: SessionKind,
        targetMin: Int,
        daysMask: String
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanTime = startTimeIst.trim().ifBlank { "12:00" }
        viewModelScope.launch {
            val existing = id?.let { targetId -> uiState.value.scheduleBlocks.firstOrNull { it.id == targetId } }
            val maxOrder = uiState.value.scheduleBlocks.maxOfOrNull { it.sortOrder } ?: 0
            val entity = ScheduleBlockEntity(
                id = existing?.id ?: "sched_${UUID.randomUUID().toString().take(8)}",
                window = window.name,
                startTimeIst = cleanTime,
                title = cleanTitle,
                pillar = pillar.name,
                defaultKind = defaultKind.name,
                targetMin = targetMin.coerceAtLeast(1),
                daysMask = daysMask,
                isEnabled = existing?.isEnabled ?: true,
                sortOrder = existing?.sortOrder ?: (maxOrder + 10),
                updatedAtMs = clock.nowEpochMs(),
                deletedAtMs = null
            )
            todayRepository.upsertScheduleBlock(entity)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun toggleScheduleBlock(blockId: String, enabled: Boolean) {
        viewModelScope.launch {
            todayRepository.toggleScheduleBlock(blockId, enabled)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun moveScheduleBlock(blockId: String, moveUp: Boolean) {
        viewModelScope.launch {
            todayRepository.moveScheduleBlock(blockId, moveUp)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun deleteScheduleBlock(blockId: String) {
        viewModelScope.launch {
            todayRepository.deleteScheduleBlock(blockId)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun reorderScheduleBlocks(reorderedBlocks: List<ScheduleBlockEntity>) {
        viewModelScope.launch {
            todayRepository.reorderScheduleBlocks(reorderedBlocks)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun softDeleteSession(sessionId: String) {
        viewModelScope.launch {
            todayRepository.softDeleteStudySession(sessionId)
            refreshStreak()
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun acknowledgeDeadline(deadlineId: String) {
        viewModelScope.launch {
            todayRepository.acknowledgeDeadline(deadlineId)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    private data class CoreTodayData(
        val date: IstDate,
        val dailyState: DailyStateEntity?,
        val sessions: List<StudySessionEntity>,
        val ankiSnapshots: List<AnkiDailySnapshotEntity>,
        val langConfig: LangConfigEntity?,
        val langBlocks: List<LangBlockCompletionEntity>
    )

    private data class SecondaryTodayData(
        val subjects: List<CbseSubjectEntity>,
        val chapters: List<CbseChapterEntity>,
        val deadlines: List<DeadlineEntity>,
        val dueCount: Int,
        val settings: com.kenji.app.data.local.KenjiSettings
    )

    private data class MetaTodayData(
        val ankiLive: AnkiLiveSummary,
        val clockEpochMs: Long,
        val streakEval: StreakEvaluation,
        val scheduleBlocks: List<ScheduleBlockEntity>,
        val rolling14d: List<DailyPillarBalance>,
        val transient: TransientTodayState
    )
}

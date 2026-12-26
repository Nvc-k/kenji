package com.kenji.app.ui.viewmodel

import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.data.repository.ErrorRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.data.repository.TodayRepository
import com.kenji.app.data.sync.SyncWorker
import com.kenji.app.platform.StudyTimerService
import com.kenji.domain.engine.DailyTargets
import com.kenji.domain.engine.DeadlineCalculator
import com.kenji.domain.engine.PenOverScreenCalculator
import com.kenji.domain.engine.PenOverScreenSummary
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.engine.StudySessionRecord
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TierBlockTemplate(
    val key: String,
    val label: String,
    val defaultMinutes: Int
)

data class ActiveDeadlineBanner(
    val entity: DeadlineEntity,
    val severity: DeadlineSeverity,
    val daysRemaining: Long,
    val isAcknowledged: Boolean
)

data class TodayUiState(
    val todayIst: IstDate,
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
    val brakeState: AnkiBrakeState = AnkiBrakeState.NORMAL_CARDS,
    val comebackRemainingDays: Int = 0,
    val langBlocks: List<LangBlockCompletionEntity> = emptyList(),
    val tierBlockTemplates: List<TierBlockTemplate> = emptyList(),
    val activeDeadlines: List<ActiveDeadlineBanner> = emptyList(),
    val errorsDueCount: Int = 0,
    val timerRunning: Boolean = false,
    val timerElapsedSec: Int = 0,
    val timerKind: SessionKind = SessionKind.SOLVE,
    val timerSubjectId: String? = null,
    val timerChapterId: String? = null,
    val timerStartDateIst: String? = null,
    val statusMessage: String? = null
) {
    val forceZeroNewCards: Boolean
        get() = brakeState == AnkiBrakeState.NEW_CARDS_LOCKED || comebackRemainingDays > 0
}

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

    private val todayIst: IstDate = clock.todayIst()
    private val transientState = MutableStateFlow(TransientTodayState(timerTickEpochMs = clock.nowEpochMs()))

    private data class TransientTodayState(
        val ankiReadResult: AnkiReadResult? = null,
        val timerTickEpochMs: Long = 0L,
        val statusMessage: String? = null
    )

    init {
        viewModelScope.launch {
            todayRepository.ensureDailyState(todayIst)
            refreshAnki()
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                transientState.update { it.copy(timerTickEpochMs = clock.nowEpochMs()) }
            }
        }
    }

    private val coreStreams = combine(
        todayRepository.observeDailyState(todayIst),
        todayRepository.observeSessions(todayIst),
        todayRepository.observeAnkiSnapshots(todayIst),
        todayRepository.observeLangConfig(),
        todayRepository.observeLangBlocks(todayIst)
    ) { dailyState, sessions, ankiSnapshots, langConfig, langBlocks ->
        CoreTodayData(dailyState, sessions, ankiSnapshots, langConfig, langBlocks)
    }

    private val secondaryStreams = combine(
        studyRepository.observeSubjects(),
        studyRepository.observeAllChapters(),
        todayRepository.observeDeadlines(),
        errorRepository.observeDueCount(todayIst),
        settingsDataStore.settingsFlow
    ) { subjects, chapters, deadlines, dueCount, settings ->
        SecondaryTodayData(subjects, chapters, deadlines, dueCount, settings)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        coreStreams,
        secondaryStreams,
        transientState
    ) { core, sec, transient ->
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
        val langLoggedSec = langSessionSec + ankiDurationSec

        val videoSec = core.sessions
            .filter { it.pillar == Pillar.CBSE.name && it.mode == SessionKind.VIDEO.name }
            .sumOf { it.durationSec }
        val solveSec = core.sessions
            .filter { it.pillar == Pillar.CBSE.name && it.mode == SessionKind.SOLVE.name }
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
        val timerElapsedSec = if (timerStarted != null) {
            ((transient.timerTickEpochMs - timerStarted) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val timerKind = sec.settings.timerKind
            ?.let { runCatching { SessionKind.valueOf(it) }.getOrNull() }
            ?: SessionKind.SOLVE

        TodayUiState(
            todayIst = todayIst,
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
            ankiTotalReviews = core.ankiSnapshots.sumOf { it.reviewCount },
            ankiTotalNewCards = core.ankiSnapshots.sumOf { it.newCount },
            ankiReadResult = transient.ankiReadResult,
            brakeState = brakeState,
            comebackRemainingDays = comebackDays,
            langBlocks = core.langBlocks,
            tierBlockTemplates = blockTemplatesFor(tier, dayMode, todayIst.isWeekend()),
            activeDeadlines = activeDeadlines,
            errorsDueCount = sec.dueCount,
            timerRunning = timerStarted != null,
            timerElapsedSec = timerElapsedSec,
            timerKind = timerKind,
            timerSubjectId = sec.settings.timerSubjectId,
            timerChapterId = sec.settings.timerChapterId,
            timerStartDateIst = sec.settings.timerStartDateIst,
            statusMessage = transient.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TodayUiState(todayIst = todayIst)
    )

    fun onResumeRefresh() {
        viewModelScope.launch {
            todayRepository.ensureDailyState(todayIst)
            refreshAnki()
        }
    }

    fun refreshAnki() {
        viewModelScope.launch {
            val result = todayRepository.syncAnkiFromContentProvider(todayIst)
            transientState.update { it.copy(ankiReadResult = result) }
        }
    }

    fun setDayMode(mode: DayMode) {
        viewModelScope.launch {
            todayRepository.setDayMode(todayIst, mode)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun quickLog(
        pillar: Pillar,
        subjectId: SubjectId?,
        chapterId: ChapterId?,
        kind: SessionKind,
        durationMin: Int,
        penVerified: Boolean = kind == SessionKind.SOLVE || kind == SessionKind.MOCK
    ) {
        if (durationMin <= 0) return
        viewModelScope.launch {
            todayRepository.logStudySession(
                date = todayIst,
                pillar = pillar,
                subjectId = subjectId,
                chapterId = chapterId,
                kind = kind,
                durationSec = durationMin * 60,
                penVerified = penVerified
            )
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun logThirtyMinSolve() {
        val next = uiState.value.nextAttackChapter
        val subjectId = next?.subjectId?.let { SubjectId(it) } ?: SubjectId("041")
        val chapterId = next?.id?.let { ChapterId(it) }
        quickLog(
            pillar = Pillar.CBSE,
            subjectId = subjectId,
            chapterId = chapterId,
            kind = SessionKind.SOLVE,
            durationMin = 30,
            penVerified = true
        )
    }

    fun startTimer(
        kind: SessionKind,
        subjectId: String?,
        chapterId: String?,
        label: String
    ) {
        val intent = StudyTimerService.startIntent(
            context = appContext,
            kind = kind.name,
            label = label,
            subjectId = subjectId,
            chapterId = chapterId
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.startForegroundService(intent)
        } else {
            appContext.startService(intent)
        }
    }

    fun stopAndSaveTimer() {
        viewModelScope.launch {
            val snap = settingsDataStore.getSnapshot()
            val startedAt = snap.timerStartedAtMs
            val startDate = snap.timerStartDateIst?.let { runCatching { IstDate(it) }.getOrNull() } ?: todayIst
            val kind = snap.timerKind?.let { runCatching { SessionKind.valueOf(it) }.getOrNull() } ?: SessionKind.SOLVE
            val subjectId = snap.timerSubjectId?.let { SubjectId(it) }
            val chapterId = snap.timerChapterId?.let { ChapterId(it) }

            appContext.startService(StudyTimerService.stopIntent(appContext))

            if (startedAt != null) {
                val elapsedSec = ((clock.nowEpochMs() - startedAt) / 1000L).toInt().coerceAtLeast(60)
                val pillar = if (kind == SessionKind.ANKI || kind == SessionKind.IMMERSION || kind == SessionKind.OUTPUT) {
                    Pillar.LANGUAGE
                } else {
                    Pillar.CBSE
                }
                todayRepository.logStudySession(
                    date = startDate,
                    pillar = pillar,
                    subjectId = subjectId,
                    chapterId = chapterId,
                    kind = kind,
                    durationSec = elapsedSec,
                    penVerified = kind == SessionKind.SOLVE || kind == SessionKind.MOCK
                )
                SyncWorker.enqueueImmediate(appContext)
            }
        }
    }

    fun discardTimer() {
        appContext.startService(StudyTimerService.stopIntent(appContext))
    }

    fun toggleLangBlock(blockKey: String, defaultMinutes: Int) {
        viewModelScope.launch {
            val existing = uiState.value.langBlocks.firstOrNull { it.blockKey == blockKey }
            val nextCompleted = !(existing?.completed ?: false)
            val durationSec = if (nextCompleted) (existing?.durationSec?.takeIf { it > 0 } ?: defaultMinutes * 60) else 0
            todayRepository.toggleLangBlock(todayIst, blockKey, nextCompleted, durationSec)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun logManualAnki(
        deckName: String,
        durationMin: Int,
        newCount: Int,
        reviewCount: Int
    ) {
        viewModelScope.launch {
            todayRepository.logManualAnki(
                date = todayIst,
                deckName = deckName.ifBlank { "Korean::어휘::500 Words" },
                durationSec = (durationMin.coerceAtLeast(0)) * 60,
                newCount = newCount.coerceAtLeast(0),
                reviewCount = reviewCount.coerceAtLeast(0)
            )
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun acknowledgeDeadline(deadlineId: String) {
        viewModelScope.launch {
            todayRepository.acknowledgeDeadline(deadlineId)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun softDeleteSession(sessionId: String) {
        viewModelScope.launch {
            todayRepository.softDeleteStudySession(sessionId)
            SyncWorker.enqueueImmediate(appContext)
        }
    }

    fun clearStatusMessage() {
        transientState.update { it.copy(statusMessage = null) }
    }

    private fun blockTemplatesFor(
        tier: ScheduleTier,
        dayMode: DayMode,
        isWeekend: Boolean
    ): List<TierBlockTemplate> = when (dayMode) {
        DayMode.REST -> listOf(
            TierBlockTemplate("commute_audio_opt", "Optional Commute Audio", 20)
        )
        DayMode.FLOOR -> listOf(
            TierBlockTemplate("floor_anki_2m", "2-Min Floor (Anki >= 1 card)", 2)
        )
        DayMode.CRUNCH -> listOf(
            TierBlockTemplate("crunch_anki_due", "Anki Due Reviews Only", 15),
            TierBlockTemplate("crunch_commute_audio", "Commute Audio", 30)
        )
        DayMode.NORMAL -> when (tier) {
            ScheduleTier.TIER_2_PRE_JOB -> if (isWeekend) {
                listOf(
                    TierBlockTemplate("wknd_anki", "Morning Anki", 15),
                    TierBlockTemplate("wknd_walks_audio", "Walks Audio", 55),
                    TierBlockTemplate("wknd_input", "Focused Input", 40)
                )
            } else {
                listOf(
                    TierBlockTemplate("t2_morning_anki", "Morning Anki", 12),
                    TierBlockTemplate("t2_walks_audio", "Walks Audio", 55),
                    TierBlockTemplate("t2_lunch_input", "Lunch Input", 20),
                    TierBlockTemplate("t2_evening_pc", "Evening PC Study", 30),
                    TierBlockTemplate("t2_presleep_anki", "Pre-sleep Anki", 10)
                )
            }
            ScheduleTier.TIER_1_JOB_CBSE -> if (isWeekend) {
                listOf(
                    TierBlockTemplate("t1_wknd_anki", "Morning Anki", 15),
                    TierBlockTemplate("t1_wknd_walks", "Walks Audio", 45),
                    TierBlockTemplate("t1_wknd_input", "Weekend Input", 45)
                )
            } else {
                listOf(
                    TierBlockTemplate("t1_morning_anki", "Morning Anki", 12),
                    TierBlockTemplate("t1_commute_audio", "Commute Audio", 40),
                    TierBlockTemplate("t1_lunch_input", "Lunch Input", 20),
                    TierBlockTemplate("t1_presleep_anki", "Pre-sleep Anki", 10)
                )
            }
        }
    }

    private data class CoreTodayData(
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
}

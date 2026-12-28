package com.kenji.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.local.dao.CalendarDaySummary
import com.kenji.app.data.local.dao.PenScreenRatioRow
import com.kenji.app.data.local.dao.PillarTotalRow
import com.kenji.app.data.local.dao.SubjectMockTrendRow
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.data.repository.ProgressRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.data.repository.TodayRepository
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

enum class ProgressSegment {
    TRENDS,
    HISTORY
}

data class ProgressUiState(
    val selectedSegment: ProgressSegment = ProgressSegment.TRENDS,
    val trendRangeDays: Int = 7,
    val todayIst: IstDate = IstDate("2027-01-01"),
    val dailyTotals: List<CalendarDaySummary> = emptyList(),
    val pillarTotals: List<PillarTotalRow> = emptyList(),
    val penScreenRatio: PenScreenRatioRow = PenScreenRatioRow(0, 0),
    val mockTrends: List<SubjectMockTrendRow> = emptyList(),
    val subjects: List<CbseSubjectEntity> = emptyList(),
    val chapters: List<CbseChapterEntity> = emptyList(),
    val langConfig: LangConfigEntity? = null,
    val selectedMonthPrefix: String = "2027-01",
    val heatmapDays: List<CalendarDaySummary> = emptyList(),
    val selectedDate: IstDate = IstDate("2027-01-01"),
    val selectedDayState: DailyStateEntity? = null,
    val selectedDaySessions: List<StudySessionEntity> = emptyList(),
    val selectedDayAnki: List<AnkiDailySnapshotEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(
    private val progressRepository: ProgressRepository,
    private val studyRepository: StudyRepository,
    private val todayRepository: TodayRepository,
    private val clock: IstClock
) : ViewModel() {

    private val todayIst = clock.todayIst()
    private val controls = MutableStateFlow(
        ProgressControls(
            segment = ProgressSegment.TRENDS,
            rangeDays = 7,
            monthPrefix = todayIst.iso.substring(0, 7),
            selectedDate = todayIst
        )
    )

    private data class ProgressControls(
        val segment: ProgressSegment,
        val rangeDays: Int,
        val monthPrefix: String,
        val selectedDate: IstDate
    )

    private val trendStreams = controls.flatMapLatest { ctrl ->
        val fromDate = todayIst.plusDays(-(ctrl.rangeDays - 1).toLong())
        combine(
            progressRepository.observeDailyTotals(fromDate, todayIst),
            progressRepository.observePillarTotals(fromDate, todayIst),
            progressRepository.observePenScreenRatio(fromDate, todayIst),
            progressRepository.observeMockTrends(),
            studyRepository.observeSubjects(),
            todayRepository.observeLangConfig()
        ) { args ->
            @Suppress("UNCHECKED_CAST")
            TrendData(
                dailyTotals = args[0] as List<CalendarDaySummary>,
                totals = args[1] as List<PillarTotalRow>,
                ratio = args[2] as PenScreenRatioRow,
                mocks = args[3] as List<SubjectMockTrendRow>,
                subjects = args[4] as List<CbseSubjectEntity>,
                langConfig = args[5] as LangConfigEntity?
            )
        }
    }

    private val historyStreams = controls.flatMapLatest { ctrl ->
        combine(
            progressRepository.observeCalendarHeatmap(ctrl.monthPrefix),
            progressRepository.observeDayState(ctrl.selectedDate),
            progressRepository.observeDaySessions(ctrl.selectedDate),
            progressRepository.observeDayAnki(ctrl.selectedDate),
            studyRepository.observeAllChapters()
        ) { heatmap, dayState, sessions, anki, chapters ->
            HistoryData(heatmap, dayState, sessions, anki, chapters)
        }
    }

    val uiState: StateFlow<ProgressUiState> = combine(
        controls,
        trendStreams,
        historyStreams
    ) { ctrl, trends, history ->
        ProgressUiState(
            selectedSegment = ctrl.segment,
            trendRangeDays = ctrl.rangeDays,
            todayIst = todayIst,
            dailyTotals = trends.dailyTotals,
            pillarTotals = trends.totals,
            penScreenRatio = trends.ratio,
            mockTrends = trends.mocks,
            subjects = trends.subjects,
            chapters = history.chapters,
            langConfig = trends.langConfig,
            selectedMonthPrefix = ctrl.monthPrefix,
            heatmapDays = history.heatmap,
            selectedDate = ctrl.selectedDate,
            selectedDayState = history.dayState,
            selectedDaySessions = history.sessions,
            selectedDayAnki = history.anki
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ProgressUiState(
            todayIst = todayIst,
            selectedMonthPrefix = todayIst.iso.substring(0, 7),
            selectedDate = todayIst
        )
    )

    fun selectSegment(segment: ProgressSegment) {
        controls.update { it.copy(segment = segment) }
    }

    fun setTrendRangeDays(days: Int) {
        controls.update { it.copy(rangeDays = days) }
    }

    fun shiftMonth(deltaMonths: Long) {
        controls.update { ctrl ->
            val current = YearMonth.parse(ctrl.monthPrefix)
            val next = current.plusMonths(deltaMonths)
            ctrl.copy(monthPrefix = next.toString())
        }
    }

    fun selectDate(date: IstDate) {
        controls.update { it.copy(selectedDate = date) }
    }

    fun logBackdatedSession(
        date: IstDate,
        pillar: Pillar,
        subjectId: SubjectId?,
        chapterId: ChapterId?,
        kind: SessionKind,
        durationMin: Int
    ) {
        if (durationMin <= 0) return
        viewModelScope.launch {
            progressRepository.logBackdatedSession(
                backdatedDate = date,
                pillar = pillar,
                subjectId = subjectId,
                chapterId = chapterId,
                kind = kind,
                durationSec = durationMin * 60,
                penVerified = kind == SessionKind.SOLVE || kind == SessionKind.MOCK
            )
        }
    }

    fun logBackdatedAnki(
        date: IstDate,
        deckName: String,
        durationMin: Int,
        reviewCount: Int
    ) {
        viewModelScope.launch {
            progressRepository.logBackdatedAnki(
                backdatedDate = date,
                deckName = deckName.ifBlank { "Korean::어휘::500 Words" },
                durationSec = durationMin.coerceAtLeast(0) * 60,
                reviewCount = reviewCount.coerceAtLeast(0)
            )
        }
    }

    fun softDeleteSession(sessionId: String) {
        viewModelScope.launch {
            todayRepository.softDeleteStudySession(sessionId)
        }
    }

    private data class TrendData(
        val dailyTotals: List<CalendarDaySummary>,
        val totals: List<PillarTotalRow>,
        val ratio: PenScreenRatioRow,
        val mocks: List<SubjectMockTrendRow>,
        val subjects: List<CbseSubjectEntity>,
        val langConfig: LangConfigEntity?
    )

    private data class HistoryData(
        val heatmap: List<CalendarDaySummary>,
        val dayState: DailyStateEntity?,
        val sessions: List<StudySessionEntity>,
        val anki: List<AnkiDailySnapshotEntity>,
        val chapters: List<CbseChapterEntity>
    )
}

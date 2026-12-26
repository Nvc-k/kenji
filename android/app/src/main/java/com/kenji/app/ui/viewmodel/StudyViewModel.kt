package com.kenji.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.data.repository.ErrorRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.data.repository.TodayRepository
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudySegment {
    CBSE,
    LANGUAGE
}

data class StudyUiState(
    val selectedSegment: StudySegment = StudySegment.CBSE,
    val studyPhase: StudyPhase = StudyPhase.BASE_MATH_A,
    val activeTier: ScheduleTier = ScheduleTier.TIER_2_PRE_JOB,
    val subjects: List<CbseSubjectEntity> = emptyList(),
    val selectedSubjectId: String = "041",
    val chaptersForSelectedSubject: List<CbseChapterEntity> = emptyList(),
    val allChapters: List<CbseChapterEntity> = emptyList(),
    val mocks: List<MockExamEntity> = emptyList(),
    val langConfig: LangConfigEntity? = null,
    val todayAnkiSnapshots: List<AnkiDailySnapshotEntity> = emptyList(),
    val todayIst: IstDate = IstDate("2027-01-01")
) {
    val totalBankedPractical: Int get() = subjects.sumOf { it.practicalBanked }
    val totalMaxPractical: Int get() = subjects.sumOf { it.practicalMax }
}

class StudyViewModel(
    private val studyRepository: StudyRepository,
    private val todayRepository: TodayRepository,
    private val errorRepository: ErrorRepository,
    private val clock: IstClock
) : ViewModel() {

    private val todayIst = clock.todayIst()
    private val selectionState = MutableStateFlow(SelectionState())

    private data class SelectionState(
        val selectedSegment: StudySegment = StudySegment.CBSE,
        val selectedSubjectId: String = "041"
    )

    private val studyStreams = combine(
        studyRepository.observeSubjects(),
        studyRepository.observeAllChapters(),
        studyRepository.observeAllMocks(),
        todayRepository.observeDailyState(todayIst),
        todayRepository.observeLangConfig()
    ) { subjects, chapters, mocks, dailyState, langConfig ->
        StudyData(subjects, chapters, mocks, dailyState, langConfig)
    }

    val uiState: StateFlow<StudyUiState> = combine(
        studyStreams,
        todayRepository.observeAnkiSnapshots(todayIst),
        selectionState
    ) { data, ankiSnapshots, sel ->
        val studyPhase = data.dailyState?.studyPhaseSnapshot
            ?.let { runCatching { StudyPhase.valueOf(it) }.getOrNull() }
            ?: StudyPhase.BASE_MATH_A
        val activeTier = data.langConfig?.activeTier
            ?.let { runCatching { ScheduleTier.valueOf(it) }.getOrNull() }
            ?: ScheduleTier.TIER_2_PRE_JOB

        val filteredChapters = data.chapters
            .filter { it.subjectId == sel.selectedSubjectId }
            .sortedWith(compareBy<CbseChapterEntity> {
                when (it.phaseGroup) {
                    ChapterPhaseGroup.PHASE_A_NON_CALC.name -> 0
                    ChapterPhaseGroup.PHASE_B_CALC.name -> 1
                    else -> 2
                }
            }.thenBy { it.attackOrder })

        StudyUiState(
            selectedSegment = sel.selectedSegment,
            studyPhase = studyPhase,
            activeTier = activeTier,
            subjects = data.subjects,
            selectedSubjectId = sel.selectedSubjectId,
            chaptersForSelectedSubject = filteredChapters,
            allChapters = data.chapters,
            mocks = data.mocks,
            langConfig = data.langConfig,
            todayAnkiSnapshots = ankiSnapshots,
            todayIst = todayIst
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = StudyUiState(todayIst = todayIst)
    )

    fun selectSegment(segment: StudySegment) {
        selectionState.update { it.copy(selectedSegment = segment) }
    }

    fun selectSubject(subjectId: String) {
        selectionState.update { it.copy(selectedSubjectId = subjectId) }
    }

    fun updateChapterStatus(chapterId: String, status: ChapterStatus) {
        viewModelScope.launch {
            studyRepository.updateChapterStatus(chapterId, status)
            if (status == ChapterStatus.DELETED_2028) {
                errorRepository.archiveDeletedSyllabusForChapter(ChapterId(chapterId))
            }
        }
    }

    fun addChapter(
        subjectId: String,
        title: String,
        phaseGroup: ChapterPhaseGroup,
        unitWeight: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val nextOrder = uiState.value.allChapters
                .filter { it.subjectId == subjectId }
                .maxOfOrNull { it.attackOrder }
                ?.plus(1)
                ?: 1
            studyRepository.addChapter(
                subjectId = SubjectId(subjectId),
                title = title,
                phaseGroup = phaseGroup,
                attackOrder = nextOrder,
                unitWeight = unitWeight
            )
        }
    }

    fun logChapterSession(
        subjectId: String,
        chapterId: String,
        kind: SessionKind,
        durationMin: Int
    ) {
        if (durationMin <= 0) return
        viewModelScope.launch {
            todayRepository.logStudySession(
                date = todayIst,
                pillar = Pillar.CBSE,
                subjectId = SubjectId(subjectId),
                chapterId = ChapterId(chapterId),
                kind = kind,
                durationSec = durationMin * 60,
                penVerified = kind == SessionKind.SOLVE || kind == SessionKind.MOCK
            )
        }
    }

    fun verifyPracticalCarry(subjectId: String, verified: Boolean) {
        viewModelScope.launch {
            studyRepository.verifyPracticalCarry(SubjectId(subjectId), verified)
        }
    }

    fun logMockExam(
        subjectId: String,
        durationMin: Int,
        score: Double,
        maxScore: Double,
        paperRef: String
    ) {
        if (maxScore <= 0.0 || durationMin < 0) return
        viewModelScope.launch {
            studyRepository.logMockExam(
                subjectId = SubjectId(subjectId),
                date = todayIst,
                durationSec = durationMin * 60,
                score = score,
                maxScore = maxScore,
                paperRef = paperRef
            )
        }
    }

    fun softDeleteMockExam(mockId: String) {
        viewModelScope.launch {
            studyRepository.softDeleteMockExam(mockId)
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
                durationSec = durationMin.coerceAtLeast(0) * 60,
                newCount = newCount.coerceAtLeast(0),
                reviewCount = reviewCount.coerceAtLeast(0)
            )
        }
    }

    private data class StudyData(
        val subjects: List<CbseSubjectEntity>,
        val chapters: List<CbseChapterEntity>,
        val mocks: List<MockExamEntity>,
        val dailyState: com.kenji.app.data.local.entity.DailyStateEntity?,
        val langConfig: LangConfigEntity?
    )
}

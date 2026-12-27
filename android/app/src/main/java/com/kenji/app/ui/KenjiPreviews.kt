package com.kenji.app.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kenji.app.data.anki.AnkiDeckStatus
import com.kenji.app.data.anki.AnkiLiveSummary
import com.kenji.app.data.local.dao.CalendarDaySummary
import com.kenji.app.data.local.dao.PenScreenRatioRow
import com.kenji.app.data.local.dao.PillarTotalRow
import com.kenji.app.data.local.dao.SubjectMockTrendRow
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.platform.ColorOsHealthStatus
import com.kenji.app.ui.errors.ErrorsScreen
import com.kenji.app.ui.progress.ProgressScreen
import com.kenji.app.ui.settings.SettingsScreen
import com.kenji.app.ui.study.StudyScreen
import com.kenji.app.ui.today.SkeletonToday
import com.kenji.app.ui.today.TodayScreen
import com.kenji.app.ui.viewmodel.ErrorsFilter
import com.kenji.app.ui.viewmodel.ErrorsUiState
import com.kenji.app.ui.viewmodel.ProgressSegment
import com.kenji.app.ui.viewmodel.ProgressUiState
import com.kenji.app.ui.viewmodel.SettingsUiState
import com.kenji.app.ui.viewmodel.StudySegment
import com.kenji.app.ui.viewmodel.StudyUiState
import com.kenji.app.ui.viewmodel.TodayUiState
import com.kenji.domain.engine.AdaptiveBacklogSummary
import com.kenji.domain.engine.PenOverScreenSummary
import com.kenji.domain.engine.StreakDayDot
import com.kenji.domain.engine.StreakDayState
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.engine.TodaySchedulePlanner
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId

private val PreviewPadding = PaddingValues(top = 16.dp, bottom = 132.dp)
private val PreviewDate = IstDate("2027-01-18")

private val PreviewSubjects = StudyCurriculumDefaults.cbseSubjects.map { s ->
    CbseSubjectEntity(
        id = s.id.code,
        name = s.name,
        practicalBanked = s.practicalBanked,
        practicalMax = s.practicalMax,
        theoryMax = s.theoryMax,
        minPassTheory = s.minPassTheory,
        baselineMay2026 = s.baselineMay2026Theory,
        targetTheoryMin = s.targetTheoryMin,
        targetTheoryMax = s.targetTheoryMax,
        practicalCarryVerified = s.id.code == "041",
        updatedAtMs = 1_768_700_000_000L
    )
}

private val PreviewChapters = listOf(
    CbseChapterEntity(
        id = "ch-math-3",
        subjectId = "041",
        phaseGroup = ChapterPhaseGroup.PHASE_A_NON_CALC.name,
        attackOrder = 1,
        title = "Matrices & Determinants",
        unitWeight = 10,
        status = ChapterStatus.IN_PROGRESS.name,
        updatedAtMs = 1_768_700_000_000L
    ),
    CbseChapterEntity(
        id = "ch-math-5",
        subjectId = "041",
        phaseGroup = ChapterPhaseGroup.PHASE_B_CALC.name,
        attackOrder = 2,
        title = "Continuity & Differentiability",
        unitWeight = 9,
        status = ChapterStatus.NOT_STARTED.name,
        updatedAtMs = 1_768_700_000_000L
    ),
    CbseChapterEntity(
        id = "ch-chem-2",
        subjectId = "043",
        phaseGroup = ChapterPhaseGroup.STANDARD.name,
        attackOrder = 1,
        title = "Solutions",
        unitWeight = 7,
        status = ChapterStatus.PRACTICED.name,
        updatedAtMs = 1_768_700_000_000L
    )
)

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewTodayScreen() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            TodayScreen(
                state = TodayUiState(
                    todayIst = PreviewDate,
                    dayMode = DayMode.NORMAL,
                    activeTier = ScheduleTier.TIER_2_PRE_JOB,
                    studyPhase = StudyPhase.BASE_MATH_A,
                    languagePhase = LanguagePhase.KO_P1,
                    cbseLoggedSec = 45 * 60,
                    langLoggedSec = 67 * 60,
                    videoSec = 20 * 60,
                    solveSec = 15 * 60,
                    penOverScreenSummaries = listOf(
                        PenOverScreenSummary(
                            date = PreviewDate,
                            subjectId = SubjectId("041"),
                            videoSec = 20 * 60,
                            solveSec = 15 * 60,
                            requiredSolveSec = 40 * 60,
                            solveDeficitSec = 25 * 60
                        )
                    ),
                    totalSolveDeficitSec = 25 * 60,
                    subjects = PreviewSubjects,
                    chapters = PreviewChapters,
                    nextAttackChapter = PreviewChapters.first(),
                    sessions = listOf(
                        StudySessionEntity(
                            id = "sess-1",
                            date = PreviewDate.iso,
                            pillar = Pillar.CBSE.name,
                            subjectId = "041",
                            chapterId = "ch-math-3",
                            mode = SessionKind.SOLVE.name,
                            durationSec = 30 * 60,
                            penVerified = true,
                            createdAtMs = 1_768_700_000_000L,
                            updatedAtMs = 1_768_700_000_000L,
                            deletedAtMs = null
                        )
                    ),
                    ankiSnapshots = listOf(
                        AnkiDailySnapshotEntity(
                            id = "anki-1",
                            date = PreviewDate.iso,
                            deckName = "Korean::어휘::500 Words",
                            source = "CONTENT_PROVIDER",
                            baselineRemainingCount = 140,
                            latestRemainingCount = 20,
                            cpDurationSec = 14 * 60,
                            manualDurationSec = 0,
                            durationSec = 14 * 60,
                            newCount = 15,
                            reviewCount = 120,
                            correctCount = 112,
                            lapsesCount = 8,
                            updatedAtMs = 1_768_700_000_000L
                        )
                    ),
                    ankiTotalDurationSec = 14 * 60,
                    ankiTotalReviews = 120,
                    ankiTotalNewCards = 15,
                    errorsDueCount = 2,
                    ankiLiveSummary = AnkiLiveSummary(
                        decks = listOf(
                            AnkiDeckStatus("Korean::어휘::500 Words", "Korean", 18, 5, 120),
                            AnkiDeckStatus("Korean::Extra", "Korean Extra", 4, 0, 12),
                        ),
                        totalDueCount = 22,
                        totalNewCount = 5,
                        readResult = null,
                    ),
                    streakEvaluation = StreakEvaluation(
                        status = StreakStatus.LIT,
                        streakDays = 15,
                        longestStreakDays = 21,
                        last7Days = listOf(
                            StreakDayDot(IstDate("2027-01-12"), isActive = true, state = StreakDayState.ACTIVE),
                            StreakDayDot(IstDate("2027-01-13"), isActive = true, state = StreakDayState.ACTIVE),
                            StreakDayDot(IstDate("2027-01-14"), isActive = false, isRest = true, state = StreakDayState.FROZEN),
                            StreakDayDot(IstDate("2027-01-15"), isActive = true, state = StreakDayState.ACTIVE),
                            StreakDayDot(IstDate("2027-01-16"), isActive = true, state = StreakDayState.ACTIVE),
                            StreakDayDot(IstDate("2027-01-17"), isActive = true, state = StreakDayState.ACTIVE),
                            StreakDayDot(IstDate("2027-01-18"), isActive = false, state = StreakDayState.UPCOMING),
                        ),
                        microCopy = "15d",
                    ),
                    schedulePlan = TodaySchedulePlanner.plan(
                        timeIst = java.time.LocalTime.of(13, 30),
                        dateIst = PreviewDate,
                        dayMode = DayMode.NORMAL,
                        tier = ScheduleTier.TIER_2_PRE_JOB,
                        languagePhase = LanguagePhase.KO_P1,
                        studyPhase = StudyPhase.BASE_MATH_A,
                        cbseLoggedSec = 45 * 60,
                        ankiLoggedSec = 0,
                        ankiDueCount = 22,
                        immersionLoggedSec = 0,
                    ),
                ),
                onQuickLog = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                onConfirmBlock = { _, _, _, _, _ -> },
                onStartTimer = { _, _, _, _, _ -> },
                onStopAndSaveTimer = {},
                onDiscardTimer = {},
                onLogManualAnki = { _, _, _, _ -> },
                onAcknowledgeDeadline = {},
                onSaveScheduleBlock = { _, _, _, _, _, _, _, _ -> },
                onToggleScheduleBlock = { _, _ -> },
                onReorderScheduleBlocks = {},
                onDeleteScheduleBlock = {},
                onSoftDeleteSession = {},
                onJumpToErrors = {},
                onJumpToStudy = {},
                contentPadding = PreviewPadding
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewTodaySkeleton() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            SkeletonToday(contentPadding = PreviewPadding)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewStudyScreen() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            StudyScreen(
                state = StudyUiState(
                    selectedSegment = StudySegment.CBSE,
                    studyPhase = StudyPhase.BASE_MATH_A,
                    activeTier = ScheduleTier.TIER_2_PRE_JOB,
                    subjects = PreviewSubjects,
                    selectedSubjectId = "041",
                    chaptersForSelectedSubject = PreviewChapters.filter { it.subjectId == "041" },
                    allChapters = PreviewChapters,
                    mocks = listOf(
                        MockExamEntity(
                            id = "mock-1",
                            subjectId = "041",
                            date = "2027-01-14",
                            durationSec = 180 * 60,
                            score = 44.0,
                            maxScore = 80.0,
                            paperRef = "CBSE SQP Set 1",
                            updatedAtMs = 1_768_400_000_000L,
                            deletedAtMs = null
                        )
                    ),
                    langConfig = LangConfigEntity(
                        activePhase = LanguagePhase.KO_P1.name,
                        activeTier = ScheduleTier.TIER_2_PRE_JOB.name,
                        totalKoBaseSec = 142L * 3600L,
                        totalJpBaseSec = 0L,
                        brakeState = AnkiBrakeState.NORMAL_CARDS.name,
                        brakeLastEvaluatedDate = null,
                        comebackRemainingDays = 0,
                        comebackLastDecrementedDate = null,
                        updatedAtMs = 1_768_700_000_000L
                    ),
                    todayIst = PreviewDate
                ),
                onSelectSegment = {},
                onSelectSubject = {},
                onUpdateChapterStatus = { _, _ -> },
                onAddChapter = { _, _, _, _ -> },
                onLogChapterSession = { _, _, _, _ -> },
                onVerifyPracticalCarry = { _, _ -> },
                onLogMockExam = { _, _, _, _, _ -> },
                onSoftDeleteMock = {},
                onSwitchLanguagePhase = {},
                onLogManualAnki = { _, _, _, _ -> },
                contentPadding = PreviewPadding
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewErrorsScreen() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            ErrorsScreen(
                state = ErrorsUiState(
                    selectedFilter = ErrorsFilter.DUE_TODAY,
                    todayIst = PreviewDate,
                    dueToday = listOf(
                        ErrorEntryEntity(
                            id = "err-1",
                            subjectId = "041",
                            chapterId = "ch-math-3",
                            promptRef = "NCERT Ex 4.2 Q8 (Determinant property)",
                            mistakeType = MistakeType.PEEKED.name,
                            note = "Apply R1 -> R1 + R2 + R3 before expanding.",
                            photoLocalPath = null,
                            createdDateIst = "2027-01-15",
                            dueResolveAt = PreviewDate.iso,
                            status = "PENDING_RESOLVE",
                            resolveAttempts = 1,
                            lastResolvedAt = null,
                            updatedAtMs = 1_768_450_000_000L
                        )
                    ),
                    subjects = PreviewSubjects,
                    chapters = PreviewChapters
                ),
                onSelectFilter = {},
                onCaptureError = { _, _, _, _, _, _ -> },
                onRecordAttempt = { _, _ -> },
                contentPadding = PreviewPadding
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewProgressScreen() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            ProgressScreen(
                state = ProgressUiState(
                    selectedSegment = ProgressSegment.TRENDS,
                    trendRangeDays = 7,
                    todayIst = PreviewDate,
                    pillarTotals = listOf(
                        PillarTotalRow(Pillar.CBSE.name, 9 * 3600),
                        PillarTotalRow(Pillar.LANGUAGE.name, 12 * 3600)
                    ),
                    penScreenRatio = PenScreenRatioRow(videoSec = 1800, solveSec = 4200),
                    mockTrends = listOf(
                        SubjectMockTrendRow("041", "2027-01-05", 32.0, 80.0),
                        SubjectMockTrendRow("041", "2027-01-14", 44.0, 80.0)
                    ),
                    subjects = PreviewSubjects,
                    chapters = PreviewChapters,
                    langConfig = LangConfigEntity(
                        activePhase = LanguagePhase.KO_P1.name,
                        activeTier = ScheduleTier.TIER_2_PRE_JOB.name,
                        totalKoBaseSec = 142L * 3600L,
                        totalJpBaseSec = 0L,
                        brakeState = AnkiBrakeState.NORMAL_CARDS.name,
                        brakeLastEvaluatedDate = null,
                        comebackRemainingDays = 0,
                        comebackLastDecrementedDate = null,
                        updatedAtMs = 1_768_700_000_000L
                    ),
                    selectedMonthPrefix = "2027-01",
                    heatmapDays = listOf(
                        CalendarDaySummary("2027-01-16", 5400),
                        CalendarDaySummary("2027-01-17", 8200),
                        CalendarDaySummary("2027-01-18", 6800)
                    ),
                    selectedDate = PreviewDate
                ),
                onSelectSegment = {},
                onSetTrendRangeDays = {},
                onShiftMonth = {},
                onSelectDate = {},
                onLogBackdatedSession = { _, _, _, _, _, _ -> },
                onLogBackdatedAnki = { _, _, _, _ -> },
                onSoftDeleteSession = {},
                contentPadding = PreviewPadding
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF161512, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewSettingsScreen() {
    KenjiTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Canvas)
        ) {
            SettingsScreen(
                state = SettingsUiState(
                    activeTier = ScheduleTier.TIER_2_PRE_JOB,
                    studyPhase = StudyPhase.BASE_MATH_A,
                    languagePhase = LanguagePhase.KO_P1,
                    apiBaseUrl = "https://kenji-api.kenji-backend.workers.dev",
                    syncToken = "••••••••",
                    pendingSyncCount = 2,
                    healthStatus = ColorOsHealthStatus(
                        postNotificationsGranted = true,
                        exactAlarmsAllowed = true,
                        ignoringBatteryOptimizations = false,
                        ankiDroidInstalled = true,
                        ankiDroidPermissionGranted = true
                    )
                ),
                onSwitchTier = {},
                onSwitchStudyPhase = {},
                onSwitchLanguagePhase = {},
                onSaveSyncConfig = { _, _ -> },
                onSyncNow = {},
                onExportJsonl = {},
                onCheckUpdates = {},
                onDownloadInstallUpdate = {},
                onRequestAnkiPermission = {},
                onRefreshHealth = {},
                onDismissConflict = {},
                onClearConflicts = {},
                onOpenIntent = {},
                notificationSettingsIntent = { Intent() },
                exactAlarmSettingsIntent = { Intent() },
                batteryOptimizationIntent = { Intent() },
                contentPadding = PreviewPadding
            )
        }
    }
}

package com.kenji.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kenji.app.data.local.AppSettings
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.AnalyticsSnapshot
import com.kenji.app.domain.CbseSubject
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DailySummary
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.DayType
import com.kenji.app.domain.ErrorEntry
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LanguageHours
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.ScheduleTier
import com.kenji.app.domain.SkipReason
import com.kenji.app.domain.SkipReasonCount
import com.kenji.app.domain.StudyPhase

private val sampleItems = listOf(
    LogItem(
        itemKey = "lang_morning_anki",
        pillar = Pillar.LANG,
        status = ItemStatus.DONE,
        targetMin = 12,
        actualMin = 12,
        lang = LangCode.KO,
        newCards = 15,
        deck = "Korean::어휘::500 Words",
        reviewed = 45,
        correct = 42,
        loggedAt = "07:14",
    ),
    LogItem("lang_deadtime_audio", Pillar.LANG, ItemStatus.DONE, 55, 55, lang = LangCode.KO, loggedAt = "12:40"),
    LogItem("cbse_study", Pillar.CBSE, ItemStatus.PARTIAL, 80, 45, subject = CbseSubject.MATH, problems = 14, loggedAt = "08:30"),
    LogItem("tech_block", Pillar.TECH, ItemStatus.PENDING, 60, 0, project = "kenji-v1", gitCommit = true),
)

private val sampleLogs = listOf(
    DailyLog(
        date = "2026-12-26",
        dayType = DayType.WEEKEND,
        scheduleTier = ScheduleTier.TIER_2_OPEN,
        dayMode = DayMode.NORMAL,
        activeLang = ActiveLang.KO,
        energy = 4,
        note = "Finished 500 Words block 1; Math integration practice.",
        items = sampleItems,
    ),
    DailyLog(
        date = "2026-12-25",
        dayType = DayType.WEEKDAY,
        scheduleTier = ScheduleTier.TIER_2_OPEN,
        dayMode = DayMode.CRUNCH,
        activeLang = ActiveLang.KO,
        energy = 3,
        note = "Light day before launch.",
        items = sampleItems.map { it.copy(status = ItemStatus.DONE) },
    ),
)

@Preview(name = "00 Logger Tab", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewLogger() {
    KenjiTheme {
        Box(modifier = Modifier.fillMaxSize().background(KenjiColors.Canvas)) {
            TodayScreenContent(
                state = TodayUiState(
                    selectedDateKey = "2026-12-26",
                    todayDateKey = "2026-12-26",
                    todayLog = sampleLogs.first(),
                    allLogs = sampleLogs,
                    summary = DailySummary(
                        langTotalMin = 67,
                        ankiTotalMin = 12,
                        ankiOver22m = false,
                        cbseTotalMin = 45,
                        cbseTotalProblems = 14,
                        techTotalMin = 0,
                    ),
                    streak = 12,
                    languageHours = LanguageHours(koHours = 42.5, jaHours = 0.0),
                ),
                onInstallUpdate = {},
                onSyncNow = {},
                onExportClick = {},
                onStepDate = {},
                onJumpToday = {},
                onDayModeChange = {},
                onEnergyChange = {},
                onUpdateItem = {},
                onAddExtra = {},
                onDeleteExtra = {},
                onSaveNote = {},
            )
        }
    }
}

@Preview(name = "01 Opening Splash", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewOpeningSplash() {
    KenjiTheme {
        OpeningSplash(onFinished = {})
    }
}

@Preview(name = "02 History Tab", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewHistory() {
    KenjiTheme {
        Box(modifier = Modifier.fillMaxSize().background(KenjiColors.Canvas)) {
            HistoryScreen(
                logs = sampleLogs,
                selectedDateKey = "2026-12-26",
                onSelectDate = {},
            )
        }
    }
}

@Preview(name = "03 Analytics Tab", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewAnalytics() {
    KenjiTheme {
        Box(modifier = Modifier.fillMaxSize().background(KenjiColors.Canvas)) {
            AnalyticsScreen(
                analytics = AnalyticsSnapshot(
                    streak = 12,
                    languageHours = LanguageHours(koHours = 42.5, jaHours = 0.0),
                    lang7dMin = 620,
                    cbse7dMin = 410,
                    tech7dMin = 290,
                    lang30dMin = 2450,
                    cbse30dMin = 1600,
                    tech30dMin = 1120,
                    totalCbseProblems = 184,
                    cbseProblemsBySubject = mapOf(CbseSubject.MATH to 120, CbseSubject.CHEM to 64),
                    ankiDailyAvgMin = 16.4,
                    topSkipReasons = listOf(SkipReasonCount(SkipReason.TIRED, 3)),
                ),
            )
        }
    }
}

@Preview(name = "04 Errors Tab", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewErrors() {
    KenjiTheme {
        Box(modifier = Modifier.fillMaxSize().background(KenjiColors.Canvas)) {
            ErrorLoggerScreen(
                studyMistakes = listOf(
                    ErrorEntry(
                        id = "m1",
                        kind = "study_mistake",
                        category = "MATH",
                        title = "Forgot +C in indefinite integral",
                        detail = "Dropped constant on substitution problem #14",
                        fixRule = "Always write +C before simplifying",
                        createdAt = 1766750000000L,
                        updatedAt = 1766750000000L,
                    ),
                    ErrorEntry(
                        id = "m2",
                        kind = "study_mistake",
                        category = "KO",
                        title = "Confused ㅓ vs ㅗ vowel",
                        detail = "Misheard 서 vs 소 in TTMIK dialogue",
                        fixRule = "Shadow 5x with mouth open wide for ㅓ",
                        createdAt = 1766740000000L,
                        updatedAt = 1766740000000L,
                    ),
                ),
                appErrors = emptyList(),
                onAddMistake = { _, _, _, _ -> },
                onDeleteMistake = {},
                onClearAppErrors = {},
            )
        }
    }
}

@Preview(name = "05 Settings Tab", showBackground = true, backgroundColor = 0xFF21201C, widthDp = 360, heightDp = 800)
@Composable
private fun PreviewSettings() {
    KenjiTheme {
        Box(modifier = Modifier.fillMaxSize().background(KenjiColors.Canvas)) {
            SettingsScreen(
                settings = AppSettings(
                    apiUrl = "https://kenji-api.kenji-backend.workers.dev",
                    apiKey = "configured",
                    scheduleTier = ScheduleTier.TIER_2_OPEN,
                    activeLang = ActiveLang.KO,
                    studyPhase = StudyPhase.PHASE_1_INPUT,
                    koBaselineHours = 0.0,
                    jaBaselineHours = 0.0,
                    syncCursor = 12L,
                ),
                pendingSyncCount = 0,
                isSyncing = false,
                isCheckingUpdate = false,
                onSave = { _, _, _, _, _, _, _ -> },
                onSyncNow = {},
                onExportClick = {},
                onCheckUpdates = {},
            )
        }
    }
}

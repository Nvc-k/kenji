package com.kenji.domain.engine

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.StudyPhase
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime

enum class IstWindow(val label: String) {
    MORNING("MORNING"),
    MIDDAY("MIDDAY"),
    EVENING("EVENING"),
    NIGHT("NIGHT")
}

enum class TodayBlockKind(val key: String, val defaultWindow: IstWindow) {
    MORNING_ANKI("morning_anki", IstWindow.MORNING),
    MIDDAY_CBSE("midday_cbse", IstWindow.MIDDAY),
    EVENING_IMMERSION("evening_immersion", IstWindow.EVENING),
    NIGHT_ANKI_WRAP("night_anki_wrap", IstWindow.NIGHT),
    FLOOR_ANKI("floor_anki", IstWindow.MORNING),
    REST_DAY("rest_day", IstWindow.MORNING)
}

data class TodayScheduleBlock(
    val kind: TodayBlockKind,
    val title: String,
    val targetSec: Int,
    val loggedSec: Int,
    val isCompleted: Boolean
)

data class TodaySchedulePlan(
    val window: IstWindow,
    val primaryFocus: TodayScheduleBlock,
    val waitingBlocks: List<TodayScheduleBlock>,
    val modeMicroHint: String
)

enum class StreakStatus {
    UNLIT,
    LIT,
    PROTECTED,
    AT_RISK
}

data class StreakEvaluation(
    val status: StreakStatus,
    val streakDays: Int,
    val microCopy: String
)

/**
 * Pure Kotlin IST time-aware scheduler and 4-state Streak evaluator for the Today tab.
 */
object TodaySchedulePlanner {

    private val BOUNDARY_HOURS = listOf(0, 5, 11, 17, 20, 21)

    fun windowFor(time: LocalTime): IstWindow = when (time.hour) {
        in 5..10 -> IstWindow.MORNING
        in 11..16 -> IstWindow.MIDDAY
        in 17..20 -> IstWindow.EVENING
        else -> IstWindow.NIGHT
    }

    fun msUntilNextIstBoundary(now: Instant): Long {
        val zoned = now.atZone(IstDate.IST_ZONE)
        return msUntilNextIstBoundary(zoned)
    }

    fun msUntilNextIstBoundary(nowIst: ZonedDateTime): Long {
        val today = nowIst.toLocalDate()
        val candidates = BOUNDARY_HOURS.map { hour ->
            ZonedDateTime.of(today, LocalTime.of(hour, 0), IstDate.IST_ZONE)
        } + ZonedDateTime.of(today.plusDays(1), LocalTime.of(0, 0), IstDate.IST_ZONE)

        val next = candidates.first { it.isAfter(nowIst) }
        return Duration.between(nowIst, next).toMillis().coerceAtLeast(1L)
    }

    fun plan(
        timeIst: LocalTime,
        dateIst: IstDate,
        dayMode: DayMode,
        tier: ScheduleTier,
        languagePhase: LanguagePhase,
        studyPhase: StudyPhase,
        cbseLoggedSec: Int,
        ankiLoggedSec: Int,
        ankiDueCount: Int,
        immersionLoggedSec: Int,
        loggedBlocks: Set<String> = emptySet(),
        dismissedKeys: Set<String> = emptySet()
    ): TodaySchedulePlan {
        val window = windowFor(timeIst)
        val targets = StudyCurriculumDefaults.calculateDailyTargets(dayMode, tier, dateIst)
        val modeHint = modeMicroHint(dayMode, tier, targets)

        return when (dayMode) {
            DayMode.REST -> TodaySchedulePlan(
                window = window,
                primaryFocus = TodayScheduleBlock(
                    kind = TodayBlockKind.REST_DAY,
                    title = "Rest Day Active",
                    targetSec = 0,
                    loggedSec = immersionLoggedSec,
                    isCompleted = true
                ),
                waitingBlocks = emptyList(),
                modeMicroHint = modeHint
            )

            DayMode.FLOOR -> {
                val floorDone = ankiLoggedSec >= targets.ankiTargetSec ||
                    TodayBlockKind.FLOOR_ANKI.key in loggedBlocks
                TodaySchedulePlan(
                    window = window,
                    primaryFocus = TodayScheduleBlock(
                        kind = TodayBlockKind.FLOOR_ANKI,
                        title = "Lock 2m Anki Floor",
                        targetSec = targets.ankiTargetSec,
                        loggedSec = ankiLoggedSec,
                        isCompleted = floorDone
                    ),
                    waitingBlocks = emptyList(),
                    modeMicroHint = modeHint
                )
            }

            DayMode.CRUNCH -> {
                val cbseDone = cbseLoggedSec >= targets.cbseTargetSec ||
                    TodayBlockKind.MIDDAY_CBSE.key in loggedBlocks
                TodaySchedulePlan(
                    window = window,
                    primaryFocus = TodayScheduleBlock(
                        kind = TodayBlockKind.MIDDAY_CBSE,
                        title = cbseFocusTitle(studyPhase),
                        targetSec = targets.cbseTargetSec,
                        loggedSec = cbseLoggedSec,
                        isCompleted = cbseDone
                    ),
                    waitingBlocks = emptyList(),
                    modeMicroHint = modeHint
                )
            }

            DayMode.NORMAL -> {
                val immersionTargetSec = (targets.languageTargetSec - targets.ankiTargetSec).coerceAtLeast(0)
                val morningAnki = TodayScheduleBlock(
                    kind = TodayBlockKind.MORNING_ANKI,
                    title = ankiFocusTitle(languagePhase, isNight = false),
                    targetSec = targets.ankiTargetSec,
                    loggedSec = ankiLoggedSec,
                    isCompleted = (ankiLoggedSec >= targets.ankiTargetSec && ankiDueCount == 0) ||
                        ankiLoggedSec >= targets.ankiTargetSec ||
                        TodayBlockKind.MORNING_ANKI.key in loggedBlocks
                )
                val middayCbse = TodayScheduleBlock(
                    kind = TodayBlockKind.MIDDAY_CBSE,
                    title = cbseFocusTitle(studyPhase),
                    targetSec = targets.cbseTargetSec,
                    loggedSec = cbseLoggedSec,
                    isCompleted = cbseLoggedSec >= targets.cbseTargetSec ||
                        TodayBlockKind.MIDDAY_CBSE.key in loggedBlocks
                )
                val eveningImmersion = TodayScheduleBlock(
                    kind = TodayBlockKind.EVENING_IMMERSION,
                    title = immersionFocusTitle(languagePhase),
                    targetSec = immersionTargetSec,
                    loggedSec = immersionLoggedSec,
                    isCompleted = immersionLoggedSec >= immersionTargetSec ||
                        TodayBlockKind.EVENING_IMMERSION.key in loggedBlocks
                )
                val nightAnki = TodayScheduleBlock(
                    kind = TodayBlockKind.NIGHT_ANKI_WRAP,
                    title = ankiFocusTitle(languagePhase, isNight = true),
                    targetSec = targets.ankiTargetSec,
                    loggedSec = ankiLoggedSec,
                    isCompleted = (ankiLoggedSec > 0 && ankiDueCount == 0) ||
                        TodayBlockKind.NIGHT_ANKI_WRAP.key in loggedBlocks
                )

                val slotBlock = when (window) {
                    IstWindow.MORNING -> morningAnki
                    IstWindow.MIDDAY -> middayCbse
                    IstWindow.EVENING -> eveningImmersion
                    IstWindow.NIGHT -> nightAnki
                }

                val priorityOrder = listOf(middayCbse, eveningImmersion, morningAnki, nightAnki)
                val primary = if (!slotBlock.isCompleted) {
                    slotBlock
                } else {
                    priorityOrder.firstOrNull { !it.isCompleted } ?: slotBlock
                }

                val earlierBlocks = when {
                    window == IstWindow.MIDDAY -> listOf(morningAnki)
                    window == IstWindow.EVENING -> listOf(morningAnki, middayCbse)
                    window == IstWindow.NIGHT && timeIst.hour >= 21 ->
                        listOf(morningAnki, middayCbse, eveningImmersion)
                    else -> emptyList() // 05:00-10:59 or 00:00-04:59 has no earlier-today blocks
                }.filter { block ->
                    !block.isCompleted && block.kind.key !in dismissedKeys
                }

                TodaySchedulePlan(
                    window = window,
                    primaryFocus = primary,
                    waitingBlocks = earlierBlocks,
                    modeMicroHint = modeHint
                )
            }
        }
    }

    fun evaluateStreak(
        streakDays: Int,
        hourIst: Int,
        dayMode: DayMode,
        hasActivityToday: Boolean,
        ankiDurationSecToday: Int
    ): StreakEvaluation {
        return when {
            hasActivityToday -> StreakEvaluation(
                status = StreakStatus.LIT,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Today locked in"
            )
            dayMode == DayMode.REST -> StreakEvaluation(
                status = StreakStatus.PROTECTED,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Protected (Rest)"
            )
            dayMode == DayMode.FLOOR && ankiDurationSecToday >= 120 -> StreakEvaluation(
                status = StreakStatus.PROTECTED,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Protected (Floor)"
            )
            hourIst >= 20 -> StreakEvaluation(
                status = StreakStatus.AT_RISK,
                streakDays = streakDays,
                microCopy = "${streakDays}d · 2m Floor keeps it alive"
            )
            else -> StreakEvaluation(
                status = StreakStatus.UNLIT,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Log 1 block to keep going"
            )
        }
    }

    private fun modeMicroHint(dayMode: DayMode, tier: ScheduleTier, targets: DailyTargets): String = when (dayMode) {
        DayMode.NORMAL -> {
            val cbseMin = targets.cbseTargetSec / 60
            val tierTag = if (tier == ScheduleTier.TIER_1_JOB_CBSE) "Tier 1" else "Tier 2"
            "Balanced · ${cbseMin}m CBSE + Language ($tierTag)"
        }
        DayMode.CRUNCH -> "Exam Sprint · 100% CBSE, language on hold"
        DayMode.FLOOR -> "Low-energy · 2m Anki protects your day"
        DayMode.REST -> "Planned off-day · Streak & Comeback safe"
    }

    private fun ankiFocusTitle(phase: LanguagePhase, isNight: Boolean): String {
        val lang = if (phase == LanguagePhase.JP_P3) "Kaishi 1.5k" else "Korean Anki"
        return if (isNight) "Pre-Sleep $lang" else "Morning $lang"
    }

    private fun immersionFocusTitle(phase: LanguagePhase): String = when (phase) {
        LanguagePhase.KO_P1 -> "Korean Immersion"
        LanguagePhase.KO_P2 -> "Korean CI & Output"
        LanguagePhase.JP_P3 -> "Japanese Immersion"
    }

    private fun cbseFocusTitle(phase: StudyPhase): String = when (phase) {
        StudyPhase.BASE_MATH_A -> "Math · Non-Calculus"
        StudyPhase.BASE_MATH_B -> "Math · Calculus"
        StudyPhase.BRANCH_A_JULY_SPRINT -> "Math · July Sprint"
        StudyPhase.CBSE_PASSED_5_OF_6,
        StudyPhase.BRANCH_B_2028_FLOOR -> "Chem + Math Warm"
        StudyPhase.BRANCH_B_SEP_OCT -> "Chem Org + Physics"
        StudyPhase.BRANCH_B_NOV_DEC -> "Revision + CS"
        StudyPhase.BRANCH_B_JAN_2028 -> "Eng + Paint + Mocks"
        StudyPhase.BRANCH_B_EXAMS_FEB_MAR_2028 -> "CBSE Board Mocks"
    }
}

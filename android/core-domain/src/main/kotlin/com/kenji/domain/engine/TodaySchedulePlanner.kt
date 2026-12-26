package com.kenji.domain.engine

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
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

data class ScheduleBlock(
    val id: String,
    val window: IstWindow,
    val startTimeIst: String,
    val title: String,
    val pillar: Pillar,
    val defaultKind: SessionKind,
    val targetMin: Int,
    val daysMask: String,
    val isEnabled: Boolean,
    val sortOrder: Int
)

data class TodayScheduleBlock(
    val id: String = "",
    val kind: TodayBlockKind,
    val window: IstWindow = kind.defaultWindow,
    val startTimeIst: String = "",
    val title: String,
    val pillar: Pillar = Pillar.CBSE,
    val defaultKind: SessionKind = SessionKind.SOLVE_PEN,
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
    FROZEN,
    AT_RISK
}

enum class StreakDayState {
    ACTIVE,
    FROZEN,
    MISSED,
    UPCOMING
}

data class StreakDayDot(
    val date: IstDate,
    val isActive: Boolean,
    val isRest: Boolean = false,
    val state: StreakDayState = if (isActive) StreakDayState.ACTIVE else StreakDayState.MISSED
)

data class StreakEvaluation(
    val status: StreakStatus,
    val streakDays: Int,
    val longestStreakDays: Int = streakDays,
    val last7Days: List<StreakDayDot> = emptyList(),
    val dayStatesByIso: Map<String, StreakDayState> = emptyMap(),
    val nextFreezeAllowance: Int = 2,
    val microCopy: String = "${streakDays}d"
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
        dismissedKeys: Set<String> = emptySet(),
        scheduleBlocks: List<ScheduleBlock> = emptyList(),
        loggedSecByBlockId: Map<String, Int> = emptyMap()
    ): TodaySchedulePlan {
        val window = windowFor(timeIst)
        val targets = StudyCurriculumDefaults.calculateDailyTargets(dayMode, tier, dateIst)
        val modeHint = modeMicroHint(dayMode, tier, targets)

        if (scheduleBlocks.isNotEmpty()) {
            return planFromScheduleBlocks(
                timeIst = timeIst,
                dateIst = dateIst,
                window = window,
                scheduleBlocks = scheduleBlocks,
                loggedBlocks = loggedBlocks,
                dismissedKeys = dismissedKeys,
                loggedSecByBlockId = loggedSecByBlockId,
                modeHint = modeHint
            )
        }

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

    private fun planFromScheduleBlocks(
        timeIst: LocalTime,
        dateIst: IstDate,
        window: IstWindow,
        scheduleBlocks: List<ScheduleBlock>,
        loggedBlocks: Set<String>,
        dismissedKeys: Set<String>,
        loggedSecByBlockId: Map<String, Int>,
        modeHint: String
    ): TodaySchedulePlan {
        val activeBlocks = scheduleBlocks
            .filter { it.isEnabled && matchesDaysMask(it.daysMask, dateIst) }
            .sortedWith(compareBy<ScheduleBlock> { it.sortOrder }.thenBy { it.startTimeIst })

        if (activeBlocks.isEmpty()) {
            return TodaySchedulePlan(
                window = window,
                primaryFocus = TodayScheduleBlock(
                    id = "fallback_cbse",
                    kind = TodayBlockKind.MIDDAY_CBSE,
                    window = window,
                    startTimeIst = "%02d:00".format(timeIst.hour),
                    title = "Open Study Block",
                    pillar = Pillar.CBSE,
                    defaultKind = SessionKind.SOLVE_PEN,
                    targetSec = 3600,
                    loggedSec = 0,
                    isCompleted = false
                ),
                waitingBlocks = emptyList(),
                modeMicroHint = modeHint
            )
        }

        val todayBlocks = activeBlocks.map { block ->
            val targetSec = block.targetMin.coerceAtLeast(0) * 60
            val rawLogged = loggedSecByBlockId[block.id] ?: 0
            val loggedSec = if (rawLogged == 0 && block.id in loggedBlocks) targetSec else rawLogged
            val isCompleted = block.id in loggedBlocks ||
                (targetSec > 0 && loggedSec >= (targetSec * 8) / 10) ||
                (targetSec == 0 && loggedSec > 0)
            TodayScheduleBlock(
                id = block.id,
                kind = inferBlockKind(block),
                window = block.window,
                startTimeIst = block.startTimeIst,
                title = block.title,
                pillar = block.pillar,
                defaultKind = block.defaultKind,
                targetSec = targetSec,
                loggedSec = loggedSec,
                isCompleted = isCompleted
            )
        }

        val currentWindowIncomplete = todayBlocks.firstOrNull { it.window == window && !it.isCompleted }
        val primary = currentWindowIncomplete
            ?: todayBlocks.firstOrNull { !it.isCompleted }
            ?: todayBlocks.lastOrNull { it.window == window }
            ?: todayBlocks.last()

        val earlierWindows = when {
            window == IstWindow.MIDDAY -> setOf(IstWindow.MORNING)
            window == IstWindow.EVENING -> setOf(IstWindow.MORNING, IstWindow.MIDDAY)
            window == IstWindow.NIGHT && timeIst.hour >= 21 -> setOf(
                IstWindow.MORNING,
                IstWindow.MIDDAY,
                IstWindow.EVENING
            )
            else -> emptySet()
        }

        val waiting = todayBlocks.filter { block ->
            block.window in earlierWindows && !block.isCompleted && block.id !in dismissedKeys
        }

        return TodaySchedulePlan(
            window = window,
            primaryFocus = primary,
            waitingBlocks = waiting,
            modeMicroHint = modeHint
        )
    }

    private fun matchesDaysMask(daysMask: String, dateIst: IstDate): Boolean = when (daysMask.uppercase()) {
        "WEEKEND" -> dateIst.isWeekend()
        "WEEKDAY" -> !dateIst.isWeekend()
        else -> true
    }

    private fun inferBlockKind(block: ScheduleBlock): TodayBlockKind = when {
        block.defaultKind == SessionKind.ANKI && block.window == IstWindow.NIGHT -> TodayBlockKind.NIGHT_ANKI_WRAP
        block.defaultKind == SessionKind.ANKI -> TodayBlockKind.MORNING_ANKI
        block.pillar == Pillar.CBSE -> TodayBlockKind.MIDDAY_CBSE
        else -> TodayBlockKind.EVENING_IMMERSION
    }

    fun computeStreak(
        today: IstDate,
        hourIst: Int,
        activeDates: Set<IstDate>,
        restDates: Set<IstDate> = emptySet()
    ): StreakEvaluation {
        val qualifyingDates = activeDates + restDates
        val earliest = qualifyingDates.minOrNull()?.let { minOf(it, today.plusDays(-89)) } ?: today.plusDays(-89)

        var currentStreak = 0
        var longestStreak = 0
        var freezeAllowance = 2
        var consecutiveFrozen = 0
        var usedFreezeInSegment = false
        val dayStatesByIso = LinkedHashMap<String, StreakDayState>()

        var cursor = earliest
        while (cursor < today) {
            if (cursor in qualifyingDates) {
                currentStreak += 1
                if (currentStreak > longestStreak) longestStreak = currentStreak
                if (usedFreezeInSegment) {
                    freezeAllowance = if (freezeAllowance == 2) 1 else 2
                    usedFreezeInSegment = false
                }
                consecutiveFrozen = 0
                dayStatesByIso[cursor.iso] = StreakDayState.ACTIVE
            } else if (currentStreak > 0 && consecutiveFrozen < freezeAllowance) {
                consecutiveFrozen += 1
                usedFreezeInSegment = true
                dayStatesByIso[cursor.iso] = StreakDayState.FROZEN
            } else {
                currentStreak = 0
                consecutiveFrozen = 0
                usedFreezeInSegment = false
                freezeAllowance = 2
                dayStatesByIso[cursor.iso] = StreakDayState.MISSED
            }
            cursor = cursor.plusDays(1)
        }

        // Evaluate today without prematurely breaking or consuming freeze before day ends
        val todayActive = today in qualifyingDates
        val effectiveNextAllowance: Int
        if (todayActive) {
            currentStreak += 1
            if (currentStreak > longestStreak) longestStreak = currentStreak
            effectiveNextAllowance = if (usedFreezeInSegment) {
                if (freezeAllowance == 2) 1 else 2
            } else {
                freezeAllowance
            }
            dayStatesByIso[today.iso] = StreakDayState.ACTIVE
        } else {
            effectiveNextAllowance = freezeAllowance
            dayStatesByIso[today.iso] = StreakDayState.MISSED
        }

        val last7Days = (0..6).map { offset ->
            val date = today.plusDays((offset - 6).toLong())
            val state = dayStatesByIso[date.iso] ?: StreakDayState.MISSED
            val isRestOnly = date in restDates && date !in activeDates
            StreakDayDot(
                date = date,
                isActive = state == StreakDayState.ACTIVE,
                isRest = isRestOnly,
                state = state
            )
        }

        val status = when {
            today in activeDates -> StreakStatus.LIT
            today in restDates -> StreakStatus.PROTECTED
            currentStreak > 0 && consecutiveFrozen > 0 -> StreakStatus.FROZEN
            hourIst >= 20 -> StreakStatus.AT_RISK
            else -> StreakStatus.UNLIT
        }

        return StreakEvaluation(
            status = status,
            streakDays = currentStreak,
            longestStreakDays = longestStreak,
            last7Days = last7Days,
            dayStatesByIso = dayStatesByIso,
            nextFreezeAllowance = effectiveNextAllowance,
            microCopy = "${currentStreak}d"
        )
    }

    fun weekDots(
        today: IstDate,
        weekOffset: Int,
        dayStatesByIso: Map<String, StreakDayState>,
        restDates: Set<IstDate> = emptySet()
    ): List<StreakDayDot> {
        val localToday = today.toLocalDate()
        val mondayOfCurrentWeek = localToday.minusDays((localToday.dayOfWeek.value - 1).toLong())
        val targetMonday = mondayOfCurrentWeek.plusWeeks(weekOffset.toLong())
        return (0..6).map { dayIdx ->
            val d = IstDate.fromLocalDate(targetMonday.plusDays(dayIdx.toLong()))
            val state = when {
                d > today -> StreakDayState.UPCOMING
                else -> dayStatesByIso[d.iso] ?: StreakDayState.MISSED
            }
            StreakDayDot(
                date = d,
                isActive = state == StreakDayState.ACTIVE,
                isRest = d in restDates,
                state = state
            )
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
                microCopy = "${streakDays}d"
            )
            dayMode == DayMode.REST -> StreakEvaluation(
                status = StreakStatus.PROTECTED,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Protected"
            )
            dayMode == DayMode.FLOOR && ankiDurationSecToday >= 120 -> StreakEvaluation(
                status = StreakStatus.PROTECTED,
                streakDays = streakDays,
                microCopy = "${streakDays}d · Protected"
            )
            hourIst >= 20 -> StreakEvaluation(
                status = StreakStatus.AT_RISK,
                streakDays = streakDays,
                microCopy = "${streakDays}d"
            )
            else -> StreakEvaluation(
                status = StreakStatus.UNLIT,
                streakDays = streakDays,
                microCopy = "${streakDays}d"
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

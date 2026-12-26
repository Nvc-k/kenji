package com.kenji.domain.engine

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalTime
import java.time.ZonedDateTime

class TodaySchedulePlannerTest {

    private val weekday = IstDate("2027-01-18") // Monday

    @Test
    fun `windowFor maps all 24 IST hours to the 4 windows`() {
        assertEquals(IstWindow.MORNING, TodaySchedulePlanner.windowFor(LocalTime.of(5, 0)))
        assertEquals(IstWindow.MORNING, TodaySchedulePlanner.windowFor(LocalTime.of(10, 59)))
        assertEquals(IstWindow.MIDDAY, TodaySchedulePlanner.windowFor(LocalTime.of(11, 0)))
        assertEquals(IstWindow.MIDDAY, TodaySchedulePlanner.windowFor(LocalTime.of(16, 59)))
        assertEquals(IstWindow.EVENING, TodaySchedulePlanner.windowFor(LocalTime.of(17, 0)))
        assertEquals(IstWindow.EVENING, TodaySchedulePlanner.windowFor(LocalTime.of(20, 59)))
        assertEquals(IstWindow.NIGHT, TodaySchedulePlanner.windowFor(LocalTime.of(21, 0)))
        assertEquals(IstWindow.NIGHT, TodaySchedulePlanner.windowFor(LocalTime.of(4, 59)))
    }

    @Test
    fun `msUntilNextIstBoundary targets 00, 05, 11, 17, 20, 21 IST`() {
        val at1959 = ZonedDateTime.of(weekday.toLocalDate(), LocalTime.of(19, 59, 30), IstDate.IST_ZONE)
        assertEquals(30_000L, TodaySchedulePlanner.msUntilNextIstBoundary(at1959))

        val at2350 = ZonedDateTime.of(weekday.toLocalDate(), LocalTime.of(23, 50, 0), IstDate.IST_ZONE)
        assertEquals(10 * 60 * 1000L, TodaySchedulePlanner.msUntilNextIstBoundary(at2350))
    }

    @Test
    fun `normal mode midday promotes CBSE and surfaces uncompleted morning Anki unless dismissed`() {
        val plan = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(14, 0),
            dateIst = weekday,
            dayMode = DayMode.NORMAL,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 12,
            immersionLoggedSec = 0
        )

        assertEquals(IstWindow.MIDDAY, plan.window)
        assertEquals(TodayBlockKind.MIDDAY_CBSE, plan.primaryFocus.kind)
        assertEquals(listOf(TodayBlockKind.MORNING_ANKI), plan.waitingBlocks.map { it.kind })

        val dismissedPlan = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(14, 0),
            dateIst = weekday,
            dayMode = DayMode.NORMAL,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 12,
            immersionLoggedSec = 0,
            dismissedKeys = setOf(TodayBlockKind.MORNING_ANKI.key)
        )
        assertTrue(dismissedPlan.waitingBlocks.isEmpty())
    }

    @Test
    fun `completed current slot promotes next incomplete priority`() {
        val plan = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(8, 30),
            dateIst = weekday,
            dayMode = DayMode.NORMAL,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 22 * 60,
            ankiDueCount = 0,
            immersionLoggedSec = 0
        )

        assertEquals(IstWindow.MORNING, plan.window)
        assertEquals(TodayBlockKind.MIDDAY_CBSE, plan.primaryFocus.kind)
    }

    @Test
    fun `crunch, floor, and rest modes override primary focus and hide waiting blocks`() {
        val crunch = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(19, 0),
            dateIst = weekday,
            dayMode = DayMode.CRUNCH,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_B,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 10,
            immersionLoggedSec = 0
        )
        assertEquals(TodayBlockKind.MIDDAY_CBSE, crunch.primaryFocus.kind)
        assertEquals(180 * 60, crunch.primaryFocus.targetSec)
        assertTrue(crunch.waitingBlocks.isEmpty())

        val floor = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(19, 0),
            dateIst = weekday,
            dayMode = DayMode.FLOOR,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 10,
            immersionLoggedSec = 0
        )
        assertEquals(TodayBlockKind.FLOOR_ANKI, floor.primaryFocus.kind)
        assertEquals(120, floor.primaryFocus.targetSec)
    }

    @Test
    fun `evaluateStreak covers UNLIT, LIT, PROTECTED, and AT_RISK at 20_00 IST`() {
        val unlit = TodaySchedulePlanner.evaluateStreak(14, hourIst = 15, DayMode.NORMAL, false, 0)
        assertEquals(StreakStatus.UNLIT, unlit.status)
        assertEquals("14d", unlit.microCopy)

        val atRisk = TodaySchedulePlanner.evaluateStreak(14, hourIst = 20, DayMode.NORMAL, false, 0)
        assertEquals(StreakStatus.AT_RISK, atRisk.status)
        assertEquals("14d", atRisk.microCopy)

        val lit = TodaySchedulePlanner.evaluateStreak(15, hourIst = 21, DayMode.NORMAL, true, 0)
        assertEquals(StreakStatus.LIT, lit.status)
        assertEquals("15d", lit.microCopy)

        val protectedRest = TodaySchedulePlanner.evaluateStreak(14, hourIst = 21, DayMode.REST, false, 0)
        assertEquals(StreakStatus.PROTECTED, protectedRest.status)
        assertEquals("14d · Protected", protectedRest.microCopy)

        val protectedFloor = TodaySchedulePlanner.evaluateStreak(14, hourIst = 21, DayMode.FLOOR, false, 120)
        assertEquals(StreakStatus.PROTECTED, protectedFloor.status)
        assertEquals("14d · Protected", protectedFloor.microCopy)
    }

    @Test
    fun `plan evaluates custom ScheduleBlocks by IST window, daysMask, and backlog`() {
        val blocks = listOf(
            ScheduleBlock("sched_am", IstWindow.MORNING, "07:00", "Morning Anki", Pillar.LANGUAGE, SessionKind.ANKI, 12, "ALL", true, 10),
            ScheduleBlock("sched_cbse", IstWindow.MIDDAY, "11:00", "CBSE Core", Pillar.CBSE, SessionKind.SOLVE_PEN, 80, "ALL", true, 20),
            ScheduleBlock("sched_wknd", IstWindow.EVENING, "17:30", "Weekend CI", Pillar.LANGUAGE, SessionKind.OUTPUT, 50, "WEEKEND", true, 30),
            ScheduleBlock("sched_wkdy", IstWindow.EVENING, "17:30", "Weekday PC", Pillar.LANGUAGE, SessionKind.IMMERSION, 30, "WEEKDAY", true, 40)
        )

        val middayPlan = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(12, 0),
            dateIst = weekday,
            dayMode = DayMode.NORMAL,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 0,
            immersionLoggedSec = 0,
            scheduleBlocks = blocks
        )

        assertEquals("sched_cbse", middayPlan.primaryFocus.id)
        assertEquals(listOf("sched_am"), middayPlan.waitingBlocks.map { it.id })

        val eveningPlan = TodaySchedulePlanner.plan(
            timeIst = LocalTime.of(18, 0),
            dateIst = weekday,
            dayMode = DayMode.NORMAL,
            tier = ScheduleTier.TIER_2_PRE_JOB,
            languagePhase = LanguagePhase.KO_P1,
            studyPhase = StudyPhase.BASE_MATH_A,
            cbseLoggedSec = 0,
            ankiLoggedSec = 0,
            ankiDueCount = 0,
            immersionLoggedSec = 0,
            loggedBlocks = setOf("sched_am"),
            loggedSecByBlockId = mapOf("sched_cbse" to 80 * 60),
            scheduleBlocks = blocks
        )

        assertEquals("sched_wkdy", eveningPlan.primaryFocus.id)
        assertTrue(eveningPlan.waitingBlocks.isEmpty())
    }

    @Test
    fun `computeStreak applies alternating 2-1-2-1 freeze and builds multi-week dots`() {
        // Day 1..2 active (Jan 1..2) -> streak 2, allowance 2
        // Day 3..4 missed (Jan 3..4) -> 2 days FROZEN
        // Day 5 active (Jan 5) -> streak 3, next allowance toggles to 1
        // Day 6 missed (Jan 6) -> 1 day FROZEN
        // Day 7 active (Jan 7) -> streak 4, next allowance toggles to 2
        // Day 8..10 missed (Jan 8..10) -> Jan 8..9 FROZEN, Jan 10 MISSED -> streak resets to 0, allowance resets to 2
        // Day 11..12 active (Jan 11..12) -> streak 2, allowance 2
        val today = IstDate("2027-01-12")
        val active = setOf(
            IstDate("2027-01-01"),
            IstDate("2027-01-02"),
            IstDate("2027-01-05"),
            IstDate("2027-01-07"),
            IstDate("2027-01-11"),
            IstDate("2027-01-12")
        )

        val eval = TodaySchedulePlanner.computeStreak(today, hourIst = 14, activeDates = active)
        assertEquals(StreakStatus.LIT, eval.status)
        assertEquals(2, eval.streakDays)
        assertEquals(4, eval.longestStreakDays)
        assertEquals(2, eval.nextFreezeAllowance)
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-03"])
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-04"])
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-06"])
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-08"])
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-09"])
        assertEquals(StreakDayState.MISSED, eval.dayStatesByIso["2027-01-10"])
        assertEquals(StreakDayState.ACTIVE, eval.dayStatesByIso["2027-01-12"])

        // Verify next week dots are UPCOMING
        val nextWeek = TodaySchedulePlanner.weekDots(today, weekOffset = 1, eval.dayStatesByIso)
        assertEquals(7, nextWeek.size)
        assertTrue(nextWeek.all { it.state == StreakDayState.UPCOMING })
    }

    @Test
    fun `computeStreak marks FROZEN status today when yesterday was frozen and today not yet active`() {
        val today = IstDate("2027-01-04")
        val active = setOf(IstDate("2027-01-01"), IstDate("2027-01-02"))
        val eval = TodaySchedulePlanner.computeStreak(today, hourIst = 10, activeDates = active)
        assertEquals(StreakStatus.FROZEN, eval.status)
        assertEquals(2, eval.streakDays)
        assertEquals(StreakDayState.FROZEN, eval.dayStatesByIso["2027-01-03"])
    }
}

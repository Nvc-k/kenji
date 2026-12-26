package com.kenji.domain.engine

import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AnkiGuardrailEngineTest {

    private val engine = AnkiGuardrailEngine()

    private fun cleanState() = AnkiGuardrailState(
        brakeState = AnkiBrakeState.NORMAL_CARDS,
        brakeLastEvaluatedDate = null,
        comebackRemainingDays = 0,
        comebackLastDecrementedDate = null
    )

    @Test
    fun `logging over 22m (1321s) locks new cards immediately`() {
        val today = IstDate("2027-01-18")
        val result = engine.evaluateToday(
            currentState = cleanState(),
            todayIst = today,
            todayDurationSec = 1321,
            todayReviews = 40,
            historyLookup = { date -> DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600) }
        )

        assertEquals(AnkiBrakeState.NEW_CARDS_LOCKED, result.state.brakeState)
        assertTrue(result.forceZeroNewCards)
    }

    @Test
    fun `exactly 22m (1320s) does not trigger brake`() {
        val today = IstDate("2027-01-18")
        val result = engine.evaluateToday(
            currentState = cleanState(),
            todayIst = today,
            todayDurationSec = 1320,
            todayReviews = 35,
            historyLookup = { date -> DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600) }
        )

        assertEquals(AnkiBrakeState.NORMAL_CARDS, result.state.brakeState)
        assertFalse(result.forceZeroNewCards)
    }

    @Test
    fun `locked brake unlocks only when completed NORMAL or CRUNCH day logs 1 to 899s`() {
        val lockedState = AnkiGuardrailState(
            brakeState = AnkiBrakeState.NEW_CARDS_LOCKED,
            brakeLastEvaluatedDate = IstDate("2027-01-18"),
            comebackRemainingDays = 0,
            comebackLastDecrementedDate = null
        )

        // FLOOR day with 120s (<15m) must NOT unlock
        val afterFloor = engine.evaluateToday(
            currentState = lockedState,
            todayIst = IstDate("2027-01-19"),
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { date ->
                if (date == IstDate("2027-01-18")) DailyAnkiRecord(date, DayMode.FLOOR, 120, 5, 120)
                else DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
            }
        )
        assertEquals(AnkiBrakeState.NEW_CARDS_LOCKED, afterFloor.state.brakeState)

        // REST day with 0s must NOT unlock
        val afterRest = engine.evaluateToday(
            currentState = lockedState,
            todayIst = IstDate("2027-01-19"),
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { date ->
                if (date == IstDate("2027-01-18")) DailyAnkiRecord(date, DayMode.REST, 0, 0, 0)
                else DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
            }
        )
        assertEquals(AnkiBrakeState.NEW_CARDS_LOCKED, afterRest.state.brakeState)

        // NORMAL day with 899s unlocks
        val afterNormalUnder15 = engine.evaluateToday(
            currentState = lockedState,
            todayIst = IstDate("2027-01-19"),
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { date ->
                if (date == IstDate("2027-01-18")) DailyAnkiRecord(date, DayMode.NORMAL, 899, 15, 3600)
                else DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
            }
        )
        assertEquals(AnkiBrakeState.NORMAL_CARDS, afterNormalUnder15.state.brakeState)
    }

    @Test
    fun `missing 3 consecutive non-REST days including missing daily_state rows triggers 2-day Comeback Recovery`() {
        val today = IstDate("2027-01-20")
        // Jan 19, 18, 17 all missing (null -> treated as NORMAL, 0 reviews, 0 study)
        val result = engine.evaluateToday(
            currentState = cleanState(),
            todayIst = today,
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { date ->
                if (date <= IstDate("2027-01-16")) DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
                else null
            }
        )

        assertEquals(2, result.state.comebackRemainingDays)
        assertTrue(result.forceZeroNewCards)
    }

    @Test
    fun `REST day is excluded from Comeback missed-day streak`() {
        val today = IstDate("2027-01-20")
        // Jan 19 missed, Jan 18 REST, Jan 17 missed -> only 1 consecutive missed day before REST
        val result = engine.evaluateToday(
            currentState = cleanState(),
            todayIst = today,
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { date ->
                when (date) {
                    IstDate("2027-01-19") -> null
                    IstDate("2027-01-18") -> DailyAnkiRecord(date, DayMode.REST, 0, 0, 0)
                    IstDate("2027-01-17") -> null
                    else -> DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
                }
            }
        )

        assertEquals(0, result.state.comebackRemainingDays)
        assertFalse(result.forceZeroNewCards)
    }

    @Test
    fun `Comeback Recovery decrements at most once per distinct IST day with reviews`() {
        val day1 = IstDate("2027-01-20")
        val history: (IstDate) -> DailyAnkiRecord? = { date ->
            if (date <= IstDate("2027-01-16")) DailyAnkiRecord(date, DayMode.NORMAL, 600, 20, 3600)
            else null
        }

        // First review on Day 1 decrements 2 -> 1
        val afterFirstReview = engine.evaluateToday(
            currentState = cleanState(),
            todayIst = day1,
            todayDurationSec = 300,
            todayReviews = 10,
            historyLookup = history
        )
        assertEquals(1, afterFirstReview.state.comebackRemainingDays)
        assertEquals(day1, afterFirstReview.state.comebackLastDecrementedDate)

        // Second evaluation on same Day 1 must NOT decrement again
        val afterSecondEvalSameDay = engine.evaluateToday(
            currentState = afterFirstReview.state,
            todayIst = day1,
            todayDurationSec = 500,
            todayReviews = 20,
            historyLookup = history
        )
        assertEquals(1, afterSecondEvalSameDay.state.comebackRemainingDays)

        // Day 2 with reviews decrements 1 -> 0
        val day2 = IstDate("2027-01-21")
        val afterDay2 = engine.evaluateToday(
            currentState = afterSecondEvalSameDay.state,
            todayIst = day2,
            todayDurationSec = 400,
            todayReviews = 15,
            historyLookup = { date ->
                if (date == day1) DailyAnkiRecord(day1, DayMode.NORMAL, 500, 20, 500)
                else history(date)
            }
        )
        assertEquals(0, afterDay2.state.comebackRemainingDays)
        assertFalse(afterDay2.forceZeroNewCards)
    }

    @Test
    fun `backdating a past Anki session recalculates Comeback state forward to today`() {
        // Originally Jan 17, 18, 19 were missed, so Jan 20 had comebackRemainingDays = 2.
        // User backdates a review on Jan 18, breaking the 3-day gap!
        val today = IstDate("2027-01-20")
        val records = mapOf(
            IstDate("2027-01-16") to DailyAnkiRecord(IstDate("2027-01-16"), DayMode.NORMAL, 600, 20, 3600),
            IstDate("2027-01-18") to DailyAnkiRecord(IstDate("2027-01-18"), DayMode.NORMAL, 400, 12, 400)
        )

        val recalculated = engine.recalculateFrom(
            fromDate = IstDate("2027-01-18"),
            todayIst = today,
            initialState = cleanState(),
            historyLookup = { records[it] }
        )

        assertEquals(0, recalculated.comebackRemainingDays)
        assertEquals(AnkiBrakeState.NORMAL_CARDS, recalculated.brakeState)
    }
}

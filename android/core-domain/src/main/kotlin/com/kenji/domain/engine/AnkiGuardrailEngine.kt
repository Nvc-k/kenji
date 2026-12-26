package com.kenji.domain.engine

import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate

data class DailyAnkiRecord(
    val date: IstDate,
    val dayMode: DayMode,
    val ankiDurationSec: Int,
    val ankiReviews: Int,
    val totalStudySec: Int
) {
    init {
        require(ankiDurationSec >= 0) { "ankiDurationSec must be non-negative" }
        require(ankiReviews >= 0) { "ankiReviews must be non-negative" }
        require(totalStudySec >= 0) { "totalStudySec must be non-negative" }
    }
}

data class AnkiGuardrailState(
    val brakeState: AnkiBrakeState,
    val brakeLastEvaluatedDate: IstDate?,
    val comebackRemainingDays: Int,
    val comebackLastDecrementedDate: IstDate?
) {
    init {
        require(comebackRemainingDays >= 0) { "comebackRemainingDays must be non-negative" }
    }
}

data class AnkiGuardrailResult(
    val state: AnkiGuardrailState,
    val todayDurationSec: Int
) {
    val forceZeroNewCards: Boolean
        get() = state.brakeState == AnkiBrakeState.NEW_CARDS_LOCKED || state.comebackRemainingDays > 0
}

/**
 * Enforces the Anki >22m hysteresis brake (<15m on NORMAL/CRUNCH to unlock)
 * and the 3+ consecutive missed non-REST days Comeback Recovery rule.
 */
class AnkiGuardrailEngine {

    fun evaluateToday(
        currentState: AnkiGuardrailState,
        todayIst: IstDate,
        todayDurationSec: Int,
        todayReviews: Int,
        historyLookup: (IstDate) -> DailyAnkiRecord?
    ): AnkiGuardrailResult {
        require(todayDurationSec >= 0) { "todayDurationSec must be non-negative" }
        require(todayReviews >= 0) { "todayReviews must be non-negative" }

        var brakeState = currentState.brakeState
        var brakeLastEvaluated = currentState.brakeLastEvaluatedDate

        // 1. Evaluate previous completed day once per IST date for hysteresis unlock
        if (brakeState == AnkiBrakeState.NEW_CARDS_LOCKED &&
            (brakeLastEvaluated == null || brakeLastEvaluated < todayIst)
        ) {
            val yesterday = todayIst.plusDays(-1)
            val yesterdayRecord = historyLookup(yesterday)
            val unlocked = yesterdayRecord != null &&
                (yesterdayRecord.dayMode == DayMode.NORMAL || yesterdayRecord.dayMode == DayMode.CRUNCH) &&
                yesterdayRecord.ankiDurationSec in 1..BRAKE_UNLOCK_MAX_SEC
            if (unlocked) {
                brakeState = AnkiBrakeState.NORMAL_CARDS
            }
            brakeLastEvaluated = todayIst
        }

        // 2. Immediate >22m trigger on today's duration
        if (todayDurationSec > BRAKE_TRIGGER_SEC) {
            brakeState = AnkiBrakeState.NEW_CARDS_LOCKED
        }

        // 3. Comeback Rule: count consecutive missed non-REST days backward from yesterday
        var comebackRemaining = currentState.comebackRemainingDays
        var comebackLastDecremented = currentState.comebackLastDecrementedDate

        if (comebackRemaining == 0 && comebackLastDecremented != todayIst) {
            val missedStreak = countConsecutiveMissedDays(todayIst.plusDays(-1), historyLookup)
            if (missedStreak >= COMEBACK_MISSED_DAYS_THRESHOLD) {
                comebackRemaining = COMEBACK_RECOVERY_DAYS
            }
        }

        // 4. Decrement comeback at most once per distinct IST day with reviews > 0
        if (comebackRemaining > 0 && todayReviews > 0 &&
            (comebackLastDecremented == null || comebackLastDecremented < todayIst)
        ) {
            comebackRemaining = (comebackRemaining - 1).coerceAtLeast(0)
            comebackLastDecremented = todayIst
        }

        return AnkiGuardrailResult(
            state = AnkiGuardrailState(
                brakeState = brakeState,
                brakeLastEvaluatedDate = brakeLastEvaluated,
                comebackRemainingDays = comebackRemaining,
                comebackLastDecrementedDate = comebackLastDecremented
            ),
            todayDurationSec = todayDurationSec
        )
    }

    /**
     * Re-evaluates guardrail state chronologically from [fromDate] through [todayIst]
     * after a backdated log or edit in History.
     */
    fun recalculateFrom(
        fromDate: IstDate,
        todayIst: IstDate,
        initialState: AnkiGuardrailState,
        historyLookup: (IstDate) -> DailyAnkiRecord?
    ): AnkiGuardrailState {
        require(fromDate <= todayIst) { "fromDate ($fromDate) must not be after todayIst ($todayIst)" }
        var state = initialState
        var cursor = fromDate
        while (cursor <= todayIst) {
            val record = historyLookup(cursor)
            state = evaluateToday(
                currentState = state,
                todayIst = cursor,
                todayDurationSec = record?.ankiDurationSec ?: 0,
                todayReviews = record?.ankiReviews ?: 0,
                historyLookup = historyLookup
            ).state
            cursor = cursor.plusDays(1)
        }
        return state
    }

    private fun countConsecutiveMissedDays(
        startFrom: IstDate,
        historyLookup: (IstDate) -> DailyAnkiRecord?
    ): Int {
        var count = 0
        var cursor = startFrom
        for (i in 0 until MAX_LOOKBACK_DAYS) {
            val record = historyLookup(cursor)
            val isRest = record?.dayMode == DayMode.REST
            val hadActivity = record != null && (record.ankiReviews > 0 || record.totalStudySec > 0)
            if (isRest || hadActivity) {
                break
            }
            count++
            cursor = cursor.plusDays(-1)
        }
        return count
    }

    companion object {
        const val BRAKE_TRIGGER_SEC = 1320 // 22 minutes
        const val BRAKE_UNLOCK_MAX_SEC = 899 // strictly < 15 minutes (1..899s)
        const val COMEBACK_MISSED_DAYS_THRESHOLD = 3
        const val COMEBACK_RECOVERY_DAYS = 2
        private const val MAX_LOOKBACK_DAYS = 30
    }
}

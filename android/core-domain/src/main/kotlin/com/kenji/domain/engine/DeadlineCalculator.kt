package com.kenji.domain.engine

import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstDate

private data class WindowSchedule(
    val headsUpStart: IstDate,
    val pingStart: IstDate,
    val redAlertStart: IstDate,
    val finalCheckStart: IstDate,
    val windowEnd: IstDate
)

/**
 * Evaluates escalation severity for CBSE Window 1 (July 2027 Supplementary)
 * and Window 2 (CBSE 2028 Private Candidate) on any IST date.
 */
class DeadlineCalculator {

    fun evaluateSeverity(window: DeadlineWindow, todayIst: IstDate): DeadlineSeverity {
        val schedule = scheduleFor(window)
        return when {
            todayIst < schedule.headsUpStart || todayIst > schedule.windowEnd -> DeadlineSeverity.NONE
            todayIst >= schedule.finalCheckStart -> DeadlineSeverity.FINAL_CHECK
            todayIst >= schedule.redAlertStart -> DeadlineSeverity.RED_ALERT
            todayIst >= schedule.pingStart -> DeadlineSeverity.PING
            else -> DeadlineSeverity.HEADS_UP
        }
    }

    fun shouldPingOnDate(window: DeadlineWindow, todayIst: IstDate): Boolean {
        val severity = evaluateSeverity(window, todayIst)
        if (severity == DeadlineSeverity.NONE) return false
        if (severity == DeadlineSeverity.RED_ALERT || severity == DeadlineSeverity.FINAL_CHECK) return true
        val schedule = scheduleFor(window)
        return when (severity) {
            DeadlineSeverity.HEADS_UP -> todayIst == schedule.headsUpStart
            DeadlineSeverity.PING -> schedule.pingStart.daysBetween(todayIst) % 3L == 0L
            else -> false
        }
    }

    private fun scheduleFor(window: DeadlineWindow): WindowSchedule = when (window) {
        DeadlineWindow.JULY_2027_SUPP -> WindowSchedule(
            headsUpStart = IstDate("2027-05-01"),
            pingStart = IstDate("2027-05-15"),
            redAlertStart = IstDate("2027-06-28"),
            finalCheckStart = IstDate("2027-07-05"),
            windowEnd = IstDate("2027-07-14")
        )
        DeadlineWindow.CBSE_2028_PRIVATE -> WindowSchedule(
            headsUpStart = IstDate("2027-08-20"),
            pingStart = IstDate("2027-09-01"),
            redAlertStart = IstDate("2027-10-10"),
            finalCheckStart = IstDate("2027-10-20"),
            windowEnd = IstDate("2027-10-31")
        )
    }
}

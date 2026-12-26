package com.kenji.domain.engine

import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AdaptiveBacklogEngineTest {

    private val today = IstDate("2027-01-18")

    @Test
    fun `unlinked extra study today auto-deducts from same-pillar waiting blocks chronologically`() {
        val waiting = listOf(
            TodayScheduleBlock(
                id = "sched_morning_anki",
                kind = TodayBlockKind.MORNING_ANKI,
                window = IstWindow.MORNING,
                startTimeIst = "07:00",
                title = "Morning Korean Anki",
                pillar = Pillar.LANGUAGE,
                defaultKind = SessionKind.ANKI,
                targetSec = 12 * 60,
                loggedSec = 0,
                isCompleted = false
            ),
            TodayScheduleBlock(
                id = "sched_walks_audio",
                kind = TodayBlockKind.EVENING_IMMERSION,
                window = IstWindow.MORNING,
                startTimeIst = "08:30",
                title = "Walks Audio",
                pillar = Pillar.LANGUAGE,
                defaultKind = SessionKind.IMMERSION,
                targetSec = 55 * 60,
                loggedSec = 0,
                isCompleted = false
            ),
            TodayScheduleBlock(
                id = "sched_midday_cbse",
                kind = TodayBlockKind.MIDDAY_CBSE,
                window = IstWindow.MIDDAY,
                startTimeIst = "11:00",
                title = "CBSE Core",
                pillar = Pillar.CBSE,
                defaultKind = SessionKind.SOLVE_PEN,
                targetSec = 80 * 60,
                loggedSec = 0,
                isCompleted = false
            )
        )

        val result = AdaptiveBacklogEngine.allocate(
            todayIst = today,
            todayWaitingBlocks = waiting,
            todayExtraSecByPillar = mapOf(
                Pillar.LANGUAGE to 20 * 60, // covers 12m Anki + 8m of Walks Audio
                Pillar.CBSE to 0
            ),
            rollingHistory14d = emptyList()
        )

        assertEquals(147 * 60, result.rawBacklogSec)
        assertEquals(20 * 60, result.creditedFromTodaySec)
        assertEquals(0, result.creditedFromRolling14dSec)
        assertEquals(127 * 60, result.netBacklogSec)
        // Morning Anki auto-credited; Walks Audio (47m left) + CBSE Core (80m left) remain
        assertEquals(listOf("sched_walks_audio", "sched_midday_cbse"), result.remainingWaitingBlocks.map { it.id })
        assertEquals(8 * 60, result.remainingWaitingBlocks.first().loggedSec)
    }

    @Test
    fun `14-day rolling surplus credits missed block while isolating pillars`() {
        val waiting = listOf(
            TodayScheduleBlock(
                id = "sched_midday_cbse",
                kind = TodayBlockKind.MIDDAY_CBSE,
                window = IstWindow.MIDDAY,
                startTimeIst = "11:00",
                title = "CBSE Core",
                pillar = Pillar.CBSE,
                defaultKind = SessionKind.SOLVE_PEN,
                targetSec = 80 * 60,
                loggedSec = 0,
                isCompleted = false
            )
        )

        val history = listOf(
            // Yesterday had +90m CBSE surplus -> enough to cover today's 80m CBSE
            DailyPillarBalance(today.plusDays(-1), Pillar.CBSE, loggedSec = 170 * 60, scheduledTargetSec = 80 * 60),
            // 20 days ago is outside 14d window -> ignored
            DailyPillarBalance(today.plusDays(-20), Pillar.CBSE, loggedSec = 200 * 60, scheduledTargetSec = 80 * 60),
            // Language surplus does NOT leak into CBSE
            DailyPillarBalance(today.plusDays(-1), Pillar.LANGUAGE, loggedSec = 120 * 60, scheduledTargetSec = 60 * 60)
        )

        val result = AdaptiveBacklogEngine.allocate(
            todayIst = today,
            todayWaitingBlocks = waiting,
            todayExtraSecByPillar = emptyMap(),
            rollingHistory14d = history
        )

        assertEquals(80 * 60, result.rawBacklogSec)
        assertEquals(80 * 60, result.creditedFromRolling14dSec)
        assertEquals(0, result.netBacklogSec)
        assertTrue(result.remainingWaitingBlocks.isEmpty())
    }
}

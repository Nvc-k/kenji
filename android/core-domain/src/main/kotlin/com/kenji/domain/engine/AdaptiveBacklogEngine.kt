package com.kenji.domain.engine

import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar

data class DailyPillarBalance(
    val date: IstDate,
    val pillar: Pillar,
    val loggedSec: Int,
    val scheduledTargetSec: Int
) {
    val surplusSec: Int get() = (loggedSec - scheduledTargetSec).coerceAtLeast(0)
}

data class AllocatedWaitingBlock(
    val block: TodayScheduleBlock,
    val creditedSec: Int,
    val remainingSec: Int
) {
    val isAutoCredited: Boolean
        get() = remainingSec <= 0 ||
            (block.targetSec > 0 && (block.loggedSec + creditedSec) >= (block.targetSec * 8) / 10)
}

data class AdaptiveBacklogSummary(
    val rawBacklogSec: Int = 0,
    val creditedFromTodaySec: Int = 0,
    val creditedFromRolling14dSec: Int = 0,
    val netBacklogSec: Int = 0,
    val remainingWaitingBlocks: List<TodayScheduleBlock> = emptyList(),
    val allocations: List<AllocatedWaitingBlock> = emptyList()
) {
    val totalCreditedSec: Int get() = creditedFromTodaySec + creditedFromRolling14dSec
}

/**
 * Pure Kotlin allocator that credits today's unlinked/extra study and 14-day rolling surplus
 * per Pillar (CBSE, LANGUAGE, OTHER) chronologically against unconfirmed waiting blocks.
 */
object AdaptiveBacklogEngine {

    fun allocate(
        todayIst: IstDate,
        todayWaitingBlocks: List<TodayScheduleBlock>,
        todayExtraSecByPillar: Map<Pillar, Int>,
        rollingHistory14d: List<DailyPillarBalance>
    ): AdaptiveBacklogSummary {
        if (todayWaitingBlocks.isEmpty()) {
            return AdaptiveBacklogSummary()
        }

        val minDate = todayIst.plusDays(-14)
        val rollingByPillar = rollingHistory14d
            .filter { it.date >= minDate && it.date < todayIst }
            .groupBy { it.pillar }
            .mapValues { (_, list) -> list.sumOf { it.surplusSec } }

        val todayPool = todayExtraSecByPillar.toMutableMap()
        val rollingPool = rollingByPillar.toMutableMap()

        var rawBacklogSec = 0
        var creditedFromTodaySec = 0
        var creditedFromRollingSec = 0
        val allocations = mutableListOf<AllocatedWaitingBlock>()
        val remainingBlocks = mutableListOf<TodayScheduleBlock>()

        val sortedWaiting = todayWaitingBlocks.sortedBy { it.startTimeIst }
        for (block in sortedWaiting) {
            val need = (block.targetSec - block.loggedSec).coerceAtLeast(0)
            rawBacklogSec += need

            val availToday = (todayPool[block.pillar] ?: 0).coerceAtLeast(0)
            val fromToday = minOf(need, availToday)
            todayPool[block.pillar] = availToday - fromToday

            val availRolling = (rollingPool[block.pillar] ?: 0).coerceAtLeast(0)
            val fromRolling = minOf(need - fromToday, availRolling)
            rollingPool[block.pillar] = availRolling - fromRolling

            val applied = fromToday + fromRolling
            val remaining = (need - applied).coerceAtLeast(0)
            creditedFromTodaySec += fromToday
            creditedFromRollingSec += fromRolling

            val alloc = AllocatedWaitingBlock(
                block = block,
                creditedSec = applied,
                remainingSec = remaining
            )
            allocations += alloc
            if (!alloc.isAutoCredited) {
                remainingBlocks += block.copy(loggedSec = block.loggedSec + applied)
            }
        }

        val totalCredited = creditedFromTodaySec + creditedFromRollingSec
        val netBacklogSec = (rawBacklogSec - totalCredited).coerceAtLeast(0)

        return AdaptiveBacklogSummary(
            rawBacklogSec = rawBacklogSec,
            creditedFromTodaySec = creditedFromTodaySec,
            creditedFromRolling14dSec = creditedFromRollingSec,
            netBacklogSec = netBacklogSec,
            remainingWaitingBlocks = remainingBlocks,
            allocations = allocations
        )
    }
}

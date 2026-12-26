package com.kenji.app.data.repository

import com.kenji.app.data.local.dao.AnkiDailySnapshotDao
import com.kenji.app.data.local.dao.DailyStateDao
import com.kenji.app.data.local.dao.LangConfigDao
import com.kenji.app.data.local.dao.StudySessionDao
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.domain.engine.AnkiGuardrailEngine
import com.kenji.domain.engine.AnkiGuardrailState
import com.kenji.domain.engine.DailyAnkiRecord
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.sync.LangConfigPayload
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncOp
import java.util.UUID

/**
 * Coordinates [AnkiGuardrailEngine] evaluation and backdated recalculation
 * against Room DAOs inside an active transaction.
 */
class AnkiGuardrailCoordinator(
    private val dailyStateDao: DailyStateDao,
    private val ankiDao: AnkiDailySnapshotDao,
    private val sessionDao: StudySessionDao,
    private val langConfigDao: LangConfigDao,
    private val outboxEnqueuer: OutboxEnqueuer,
    private val engine: AnkiGuardrailEngine = AnkiGuardrailEngine()
) {
    suspend fun evaluateForToday(todayIst: IstDate, nowMs: Long) {
        val config = langConfigDao.getConfig() ?: return
        val historyMap = buildHistoryMap(todayIst.plusDays(-35), todayIst)
        val todayRecord = historyMap[todayIst]

        val currentState = AnkiGuardrailState(
            brakeState = AnkiBrakeState.valueOf(config.brakeState),
            brakeLastEvaluatedDate = config.brakeLastEvaluatedDate?.let { IstDate(it) },
            comebackRemainingDays = config.comebackRemainingDays,
            comebackLastDecrementedDate = config.comebackLastDecrementedDate?.let { IstDate(it) }
        )

        val result = engine.evaluateToday(
            currentState = currentState,
            todayIst = todayIst,
            todayDurationSec = todayRecord?.ankiDurationSec ?: 0,
            todayReviews = todayRecord?.ankiReviews ?: 0,
            historyLookup = { date -> historyMap[date] }
        )

        persistIfChanged(config, result.state, nowMs)
    }

    suspend fun recalculateFrom(fromDate: IstDate, todayIst: IstDate, nowMs: Long) {
        val config = langConfigDao.getConfig() ?: return
        val effectiveFrom = if (fromDate > todayIst) todayIst else fromDate
        val historyMap = buildHistoryMap(effectiveFrom.plusDays(-35), todayIst)

        val initialState = AnkiGuardrailState(
            brakeState = AnkiBrakeState.NORMAL_CARDS,
            brakeLastEvaluatedDate = null,
            comebackRemainingDays = 0,
            comebackLastDecrementedDate = null
        )

        val recalculated = engine.recalculateFrom(
            fromDate = effectiveFrom,
            todayIst = todayIst,
            initialState = initialState,
            historyLookup = { date -> historyMap[date] }
        )

        persistIfChanged(config, recalculated, nowMs)
    }

    private suspend fun buildHistoryMap(fromDate: IstDate, toDate: IstDate): Map<IstDate, DailyAnkiRecord> {
        val dailyStates = dailyStateDao.getRange(fromDate.iso, toDate.iso).associateBy { IstDate(it.date) }
        val ankiByDate = ankiDao.getRange(fromDate.iso, toDate.iso).groupBy { IstDate(it.date) }
        val sessionsByDate = sessionDao.getRange(fromDate.iso, toDate.iso).groupBy { IstDate(it.date) }

        val allDates = dailyStates.keys + ankiByDate.keys + sessionsByDate.keys
        return allDates.associateWith { date ->
            val mode = dailyStates[date]?.dayMode?.let {
                runCatching { DayMode.valueOf(it) }.getOrDefault(DayMode.NORMAL)
            } ?: DayMode.NORMAL
            val ankiList = ankiByDate[date].orEmpty()
            val ankiSec = ankiList.sumOf { it.durationSec }
            val ankiReviews = ankiList.sumOf { it.reviewCount }
            val studySec = sessionsByDate[date].orEmpty().sumOf { it.durationSec }
            DailyAnkiRecord(
                date = date,
                dayMode = mode,
                ankiDurationSec = ankiSec,
                ankiReviews = ankiReviews,
                totalStudySec = studySec
            )
        }
    }

    private suspend fun persistIfChanged(
        config: LangConfigEntity,
        next: AnkiGuardrailState,
        nowMs: Long
    ) {
        val changed = config.brakeState != next.brakeState.name ||
            config.brakeLastEvaluatedDate != next.brakeLastEvaluatedDate?.iso ||
            config.comebackRemainingDays != next.comebackRemainingDays ||
            config.comebackLastDecrementedDate != next.comebackLastDecrementedDate?.iso

        if (!changed) return

        val updated = config.copy(
            brakeState = next.brakeState.name,
            brakeLastEvaluatedDate = next.brakeLastEvaluatedDate?.iso,
            comebackRemainingDays = next.comebackRemainingDays,
            comebackLastDecrementedDate = next.comebackLastDecrementedDate?.iso,
            updatedAtMs = nowMs
        )
        langConfigDao.upsert(updated)

        outboxEnqueuer.enqueue(
            entityType = "lang_config",
            entityId = "1",
            mutation = SyncMutationInput.LangConfigMutation(
                clientMutationId = UUID.randomUUID().toString(),
                op = SyncOp.UPSERT,
                baseUpdatedAtMs = config.updatedAtMs,
                payload = LangConfigPayload(
                    id = 1,
                    activePhase = LanguagePhase.valueOf(updated.activePhase),
                    activeTier = ScheduleTier.valueOf(updated.activeTier),
                    totalKoBaseSec = updated.totalKoBaseSec,
                    totalJpBaseSec = updated.totalJpBaseSec,
                    brakeState = next.brakeState,
                    brakeLastEvaluatedDate = next.brakeLastEvaluatedDate,
                    comebackRemainingDays = next.comebackRemainingDays,
                    comebackLastDecrementedDate = next.comebackLastDecrementedDate,
                    updatedAtMs = nowMs
                )
            ),
            createdAtMs = nowMs
        )
    }
}

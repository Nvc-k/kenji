package com.kenji.app.data.repository

import androidx.room.withTransaction
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.data.anki.AnkiDeckMapper
import com.kenji.app.data.anki.AnkiDeckStatus
import com.kenji.app.data.anki.AnkiLiveSummary
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.domain.engine.DailyPillarBalance
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.TodaySchedulePlanner
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId
import com.kenji.domain.sync.AnkiSnapshotPayload
import com.kenji.domain.sync.DailyStatePayload
import com.kenji.domain.sync.DeadlinePayload
import com.kenji.domain.sync.LangBlockPayload
import com.kenji.domain.sync.LangConfigPayload
import com.kenji.domain.sync.ScheduleBlockPayload
import com.kenji.domain.sync.StudySessionPayload
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncOp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.util.UUID

class TodayRepository(
    private val db: KenjiDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val ankiReader: AnkiContentProviderReader,
    private val guardrailCoordinator: AnkiGuardrailCoordinator,
    private val outboxEnqueuer: OutboxEnqueuer,
    private val clock: IstClock,
    private val onScheduleChanged: suspend () -> Unit = {}
) {
    private val _ankiLiveSummary = MutableStateFlow(
        AnkiLiveSummary(
            decks = emptyList(),
            totalDueCount = 0,
            totalNewCount = 0,
            readResult = null
        )
    )
    val ankiLiveSummary: StateFlow<AnkiLiveSummary> = _ankiLiveSummary.asStateFlow()
    fun observeDailyState(date: IstDate): Flow<DailyStateEntity?> =
        db.dailyStateDao().observeByDate(date.iso)

    fun observeSessions(date: IstDate): Flow<List<StudySessionEntity>> =
        db.studySessionDao().observeByDate(date.iso)

    fun observeAnkiSnapshots(date: IstDate): Flow<List<AnkiDailySnapshotEntity>> =
        db.ankiDailySnapshotDao().observeByDate(date.iso)

    fun observeLangConfig(): Flow<LangConfigEntity?> =
        db.langConfigDao().observeConfig()

    fun observeLangBlocks(date: IstDate): Flow<List<LangBlockCompletionEntity>> =
        db.langBlockCompletionDao().observeByDate(date.iso)

    fun observeDeadlines(): Flow<List<DeadlineEntity>> =
        db.deadlineDao().observeAll()

    fun observeScheduleBlocks(): Flow<List<ScheduleBlockEntity>> =
        db.scheduleBlockDao().observeAll()

    suspend fun ensureDailyState(date: IstDate = clock.todayIst()): DailyStateEntity {
        return db.withTransaction {
            val existing = db.dailyStateDao().getByDate(date.iso)
            if (existing != null) return@withTransaction existing

            val config = db.langConfigDao().getConfig()
            val tier = config?.activeTier ?: ScheduleTier.TIER_2_PRE_JOB.name
            val nowMs = clock.nowEpochMs()
            val created = DailyStateEntity(
                date = date.iso,
                dayMode = DayMode.NORMAL.name,
                tierSnapshot = tier,
                studyPhaseSnapshot = StudyPhase.BASE_MATH_A.name,
                notes = "",
                updatedAtMs = nowMs
            )
            db.dailyStateDao().upsert(created)
            outboxEnqueuer.enqueue(
                entityType = "daily_state",
                entityId = created.date,
                mutation = SyncMutationInput.DailyStateMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = created.toPayload()
                ),
                createdAtMs = nowMs
            )
            created
        }
    }

    suspend fun setDayMode(date: IstDate, dayMode: DayMode) {
        db.withTransaction {
            val current = ensureDailyState(date)
            if (current.dayMode == dayMode.name) return@withTransaction
            val nowMs = clock.nowEpochMs()
            val updated = current.copy(dayMode = dayMode.name, updatedAtMs = nowMs)
            db.dailyStateDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "daily_state",
                entityId = updated.date,
                mutation = SyncMutationInput.DailyStateMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = current.updatedAtMs,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun switchScheduleTier(tier: ScheduleTier) {
        val todayIst = clock.todayIst()
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val config = db.langConfigDao().getConfig() ?: return@withTransaction
            val updatedConfig = config.copy(activeTier = tier.name, updatedAtMs = nowMs)
            db.langConfigDao().upsert(updatedConfig)
            outboxEnqueuer.enqueue(
                entityType = "lang_config",
                entityId = "1",
                mutation = SyncMutationInput.LangConfigMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = config.updatedAtMs,
                    payload = updatedConfig.toPayload()
                ),
                createdAtMs = nowMs
            )

            // Update today's daily_state only; historical rows remain immutable.
            val todayState = ensureDailyState(todayIst)
            val updatedToday = todayState.copy(tierSnapshot = tier.name, updatedAtMs = nowMs)
            db.dailyStateDao().upsert(updatedToday)
            outboxEnqueuer.enqueue(
                entityType = "daily_state",
                entityId = updatedToday.date,
                mutation = SyncMutationInput.DailyStateMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = todayState.updatedAtMs,
                    payload = updatedToday.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun switchStudyPhase(phase: StudyPhase) {
        val todayIst = clock.todayIst()
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val todayState = ensureDailyState(todayIst)
            val updatedToday = todayState.copy(studyPhaseSnapshot = phase.name, updatedAtMs = nowMs)
            db.dailyStateDao().upsert(updatedToday)
            outboxEnqueuer.enqueue(
                entityType = "daily_state",
                entityId = updatedToday.date,
                mutation = SyncMutationInput.DailyStateMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = todayState.updatedAtMs,
                    payload = updatedToday.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun switchLanguagePhase(phase: LanguagePhase) {
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val config = db.langConfigDao().getConfig() ?: return@withTransaction
            if (config.activePhase == phase.name) return@withTransaction
            val updated = config.copy(activePhase = phase.name, updatedAtMs = nowMs)
            db.langConfigDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "lang_config",
                entityId = "1",
                mutation = SyncMutationInput.LangConfigMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = config.updatedAtMs,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun logStudySession(
        date: IstDate,
        pillar: Pillar,
        subjectId: SubjectId?,
        chapterId: ChapterId?,
        kind: SessionKind,
        durationSec: Int,
        penVerified: Boolean,
        modeTag: DayMode = DayMode.NORMAL,
        customLabel: String? = null,
        note: String = "",
        scheduledBlockId: String? = null,
        loggedAtMsOverride: Long? = null,
        logSource: LogSource = LogSource.LOG_NOW,
        timeVarianceMin: Int = 0
    ): StudySessionEntity {
        require(durationSec >= 0) { "durationSec must be non-negative" }
        val todayIst = clock.todayIst()
        return db.withTransaction {
            ensureDailyState(date)
            val nowMs = clock.nowEpochMs()
            val effectiveLoggedAtMs = loggedAtMsOverride ?: nowMs
            val hourIst = Instant.ofEpochMilli(effectiveLoggedAtMs).atZone(IstDate.IST_ZONE).hour
            val entity = StudySessionEntity(
                id = UUID.randomUUID().toString(),
                date = date.iso,
                pillar = pillar.name,
                subjectId = subjectId?.code,
                chapterId = chapterId?.value,
                mode = kind.name,
                durationSec = durationSec,
                penVerified = penVerified,
                loggedAtMs = effectiveLoggedAtMs,
                loggedHourIst = hourIst,
                modeTag = modeTag.name,
                customLabel = customLabel?.takeIf { it.isNotBlank() },
                note = note.trim(),
                scheduledBlockId = scheduledBlockId,
                logSource = logSource.name,
                timeVarianceMin = timeVarianceMin,
                createdAtMs = nowMs,
                updatedAtMs = nowMs,
                deletedAtMs = null
            )
            db.studySessionDao().upsert(entity)
            outboxEnqueuer.enqueue(
                entityType = "study_session",
                entityId = entity.id,
                mutation = SyncMutationInput.StudySessionMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = entity.toPayload()
                ),
                createdAtMs = nowMs
            )
            if (date < todayIst) {
                guardrailCoordinator.recalculateFrom(date, todayIst, nowMs)
            } else {
                guardrailCoordinator.evaluateForToday(todayIst, nowMs)
            }
            entity
        }
    }

    suspend fun softDeleteStudySession(sessionId: String) {
        val todayIst = clock.todayIst()
        db.withTransaction {
            val existing = db.studySessionDao().getById(sessionId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val deleted = existing.copy(updatedAtMs = nowMs, deletedAtMs = nowMs)
            db.studySessionDao().upsert(deleted)
            outboxEnqueuer.enqueue(
                entityType = "study_session",
                entityId = deleted.id,
                mutation = SyncMutationInput.StudySessionMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.DELETE,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = deleted.toPayload()
                ),
                createdAtMs = nowMs
            )
            val sessionDate = IstDate(existing.date)
            if (sessionDate < todayIst) {
                guardrailCoordinator.recalculateFrom(sessionDate, todayIst, nowMs)
            } else {
                guardrailCoordinator.evaluateForToday(todayIst, nowMs)
            }
        }
    }

    suspend fun syncAnkiFromContentProvider(date: IstDate = clock.todayIst()): AnkiReadResult {
        val result = ankiReader.readDecksRemaining()
        val config = db.langConfigDao().getConfig()
        val activePhase = config?.activePhase?.let {
            runCatching { LanguagePhase.valueOf(it) }.getOrDefault(LanguagePhase.KO_P1)
        } ?: LanguagePhase.KO_P1

        if (result !is AnkiReadResult.Success) {
            _ankiLiveSummary.value = AnkiLiveSummary(
                decks = emptyList(),
                totalDueCount = 0,
                totalNewCount = 0,
                readResult = result
            )
            return result
        }

        val filteredDecks = AnkiDeckMapper.filterForPhase(result.decks, activePhase)
        val todayIst = clock.todayIst()
        val deckStatuses = mutableListOf<AnkiDeckStatus>()

        db.withTransaction {
            ensureDailyState(date)
            val nowMs = clock.nowEpochMs()
            for (deck in filteredDecks) {
                val existing = db.ankiDailySnapshotDao().getByDateAndDeck(date.iso, deck.deckName)
                val merged = AnkiContentProviderReader.mergeContentProviderReading(
                    existing = existing,
                    date = date,
                    deck = deck,
                    nowMs = nowMs
                )
                db.ankiDailySnapshotDao().upsert(merged)
                outboxEnqueuer.enqueue(
                    entityType = "anki_snapshot",
                    entityId = merged.id,
                    mutation = SyncMutationInput.AnkiSnapshotMutation(
                        clientMutationId = UUID.randomUUID().toString(),
                        op = SyncOp.UPSERT,
                        baseUpdatedAtMs = existing?.updatedAtMs ?: 0L,
                        payload = merged.toPayload()
                    ),
                    createdAtMs = nowMs
                )
                deckStatuses += AnkiDeckStatus(
                    rawDeckName = deck.deckName,
                    displayName = AnkiDeckMapper.toDisplayName(deck.deckName),
                    dueCount = deck.dueRemaining,
                    newCount = deck.newRemaining,
                    completedToday = merged.reviewCount
                )
            }
            guardrailCoordinator.evaluateForToday(todayIst, nowMs)
        }

        _ankiLiveSummary.value = AnkiLiveSummary(
            decks = deckStatuses,
            totalDueCount = deckStatuses.sumOf { it.dueCount },
            totalNewCount = deckStatuses.sumOf { it.newCount },
            readResult = result
        )
        return result
    }

    suspend fun dismissBacklogBlock(date: IstDate, blockKey: String) {
        settingsDataStore.dismissBacklogBlock(date, blockKey)
    }

    suspend fun clearDismissedBacklogIfStale(today: IstDate = clock.todayIst()) {
        settingsDataStore.clearDismissedBacklogIfStale(today)
    }

    suspend fun computePriorStreakDays(todayIst: IstDate): Int {
        val fromDate = todayIst.plusDays(-90)
        val toDate = todayIst.plusDays(-1)
        if (toDate < fromDate) return 0

        val dailyStates = db.dailyStateDao().getRange(fromDate.iso, toDate.iso).associateBy { it.date }
        val activeAnkiDates = db.ankiDailySnapshotDao().getRange(fromDate.iso, toDate.iso)
            .filter { it.durationSec > 0 || it.reviewCount > 0 || it.newCount > 0 }
            .map { it.date }
            .toSet()
        val activeSessionDates = db.studySessionDao().getRange(fromDate.iso, toDate.iso)
            .filter { it.deletedAtMs == null && it.durationSec > 0 }
            .map { it.date }
            .toSet()

        var streak = 0
        var cursor = toDate
        while (cursor >= fromDate) {
            val iso = cursor.iso
            val hasActivity = iso in activeSessionDates || iso in activeAnkiDates
            val mode = dailyStates[iso]?.dayMode
            when {
                hasActivity -> streak += 1
                mode == DayMode.REST.name -> {
                    // Rest days preserve the streak without breaking it.
                }
                else -> break
            }
            cursor = cursor.plusDays(-1)
        }
        return streak
    }

    suspend fun computeStreakEvaluation(todayIst: IstDate, hourIst: Int): StreakEvaluation {
        val fromDate = todayIst.plusDays(-120)
        val sessions = db.studySessionDao().getRange(fromDate.iso, todayIst.iso)
            .filter { it.deletedAtMs == null }
        val anki = db.ankiDailySnapshotDao().getRange(fromDate.iso, todayIst.iso)
        val dailyStates = db.dailyStateDao().getRange(fromDate.iso, todayIst.iso)

        val activeDates = mutableSetOf<IstDate>()
        val restDates = mutableSetOf<IstDate>()

        for (s in sessions) {
            val d = IstDate(s.date)
            if (s.durationSec >= 120) {
                activeDates += d
            } else if (s.modeTag == DayMode.REST.name) {
                restDates += d
            }
        }
        for (a in anki) {
            if (a.durationSec >= 120 || a.reviewCount > 0) {
                activeDates += IstDate(a.date)
            }
        }
        for (ds in dailyStates) {
            if (ds.dayMode == DayMode.REST.name) {
                restDates += IstDate(ds.date)
            }
        }

        return TodaySchedulePlanner.computeStreak(
            today = todayIst,
            hourIst = hourIst,
            activeDates = activeDates,
            restDates = restDates
        )
    }

    suspend fun upsertScheduleBlock(block: ScheduleBlockEntity) {
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val existing = db.scheduleBlockDao().getById(block.id)
            val updated = block.copy(updatedAtMs = nowMs, deletedAtMs = null)
            db.scheduleBlockDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "schedule_block",
                entityId = updated.id,
                mutation = SyncMutationInput.ScheduleBlockMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing?.updatedAtMs ?: 0L,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
        onScheduleChanged()
    }

    suspend fun toggleScheduleBlock(blockId: String, enabled: Boolean) {
        db.withTransaction {
            val existing = db.scheduleBlockDao().getById(blockId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val updated = existing.copy(isEnabled = enabled, updatedAtMs = nowMs)
            db.scheduleBlockDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "schedule_block",
                entityId = updated.id,
                mutation = SyncMutationInput.ScheduleBlockMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
        onScheduleChanged()
    }

    suspend fun moveScheduleBlock(blockId: String, moveUp: Boolean) {
        db.withTransaction {
            val all = db.scheduleBlockDao().getAll().toMutableList()
            val idx = all.indexOfFirst { it.id == blockId }
            if (idx == -1) return@withTransaction
            val swapIdx = if (moveUp) idx - 1 else idx + 1
            if (swapIdx !in all.indices) return@withTransaction

            val nowMs = clock.nowEpochMs()
            val current = all[idx]
            val target = all[swapIdx]
            val updatedCurrent = current.copy(sortOrder = target.sortOrder, updatedAtMs = nowMs)
            val updatedTarget = target.copy(sortOrder = current.sortOrder, updatedAtMs = nowMs)

            db.scheduleBlockDao().upsertAll(listOf(updatedCurrent, updatedTarget))
            for ((prev, next) in listOf(current to updatedCurrent, target to updatedTarget)) {
                outboxEnqueuer.enqueue(
                    entityType = "schedule_block",
                    entityId = next.id,
                    mutation = SyncMutationInput.ScheduleBlockMutation(
                        clientMutationId = UUID.randomUUID().toString(),
                        op = SyncOp.UPSERT,
                        baseUpdatedAtMs = prev.updatedAtMs,
                        payload = next.toPayload()
                    ),
                    createdAtMs = nowMs
                )
            }
        }
    }

    suspend fun deleteScheduleBlock(blockId: String) {
        db.withTransaction {
            val existing = db.scheduleBlockDao().getById(blockId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val deleted = existing.copy(updatedAtMs = nowMs, deletedAtMs = nowMs)
            db.scheduleBlockDao().upsert(deleted)
            outboxEnqueuer.enqueue(
                entityType = "schedule_block",
                entityId = deleted.id,
                mutation = SyncMutationInput.ScheduleBlockMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.DELETE,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = deleted.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
        onScheduleChanged()
    }

    suspend fun reorderScheduleBlocks(reorderedBlocks: List<ScheduleBlockEntity>) {
        if (reorderedBlocks.isEmpty()) return
        db.withTransaction {
            val existingById = db.scheduleBlockDao().getAll().associateBy { it.id }
            val nowMs = clock.nowEpochMs()
            val updatedList = mutableListOf<ScheduleBlockEntity>()
            reorderedBlocks.forEachIndexed { idx, next ->
                val existing = existingById[next.id] ?: return@forEachIndexed
                val newOrder = (idx + 1) * 10
                if (existing.sortOrder != newOrder ||
                    existing.startTimeIst != next.startTimeIst ||
                    existing.window != next.window
                ) {
                    val updated = existing.copy(
                        sortOrder = newOrder,
                        startTimeIst = next.startTimeIst,
                        window = next.window,
                        updatedAtMs = nowMs
                    )
                    updatedList += updated
                    outboxEnqueuer.enqueue(
                        entityType = "schedule_block",
                        entityId = updated.id,
                        mutation = SyncMutationInput.ScheduleBlockMutation(
                            clientMutationId = UUID.randomUUID().toString(),
                            op = SyncOp.UPSERT,
                            baseUpdatedAtMs = existing.updatedAtMs,
                            payload = updated.toPayload()
                        ),
                        createdAtMs = nowMs
                    )
                }
            }
            if (updatedList.isNotEmpty()) {
                db.scheduleBlockDao().upsertAll(updatedList)
            }
        }
        onScheduleChanged()
    }

    suspend fun computeRolling14DayBalance(todayIst: IstDate): List<DailyPillarBalance> {
        val fromDate = todayIst.plusDays(-14)
        val toDate = todayIst.plusDays(-1)
        if (toDate < fromDate) return emptyList()

        val sessions = db.studySessionDao().getRange(fromDate.iso, toDate.iso)
            .filter { it.deletedAtMs == null }
        val anki = db.ankiDailySnapshotDao().getRange(fromDate.iso, toDate.iso)
        val blocks = db.scheduleBlockDao().getAll().filter { it.isEnabled && it.deletedAtMs == null }

        val result = mutableListOf<DailyPillarBalance>()
        var cursor = fromDate
        while (cursor <= toDate) {
            val iso = cursor.iso
            val daySessions = sessions.filter { it.date == iso }
            val dayAnkiSec = anki.filter { it.date == iso }.sumOf { it.durationSec }

            for (pillar in listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER)) {
                val sessionSec = daySessions.filter { it.pillar == pillar.name }.sumOf { it.durationSec }
                val loggedSec = if (pillar == Pillar.LANGUAGE) sessionSec + dayAnkiSec else sessionSec
                val targetSec = blocks.filter { b ->
                    b.pillar == pillar.name && when (b.daysMask.uppercase()) {
                        "WEEKEND" -> cursor.isWeekend()
                        "WEEKDAY" -> !cursor.isWeekend()
                        else -> true
                    }
                }.sumOf { it.targetMin * 60 }
                result += DailyPillarBalance(
                    date = cursor,
                    pillar = pillar,
                    loggedSec = loggedSec,
                    scheduledTargetSec = targetSec
                )
            }
            cursor = cursor.plusDays(1)
        }
        return result
    }

    suspend fun logManualAnki(
        date: IstDate,
        deckName: String,
        durationSec: Int,
        newCount: Int = 0,
        reviewCount: Int = 0,
        correctCount: Int = 0,
        lapsesCount: Int = 0
    ) {
        require(durationSec >= 0) { "durationSec must be non-negative" }
        val todayIst = clock.todayIst()
        db.withTransaction {
            ensureDailyState(date)
            val nowMs = clock.nowEpochMs()
            val existing = db.ankiDailySnapshotDao().getByDateAndDeck(date.iso, deckName)
            val cpDur = existing?.cpDurationSec ?: 0
            val manualDur = maxOf(existing?.manualDurationSec ?: 0, durationSec)
            val mergedDur = maxOf(cpDur, manualDur)
            val source = when {
                existing == null -> "MANUAL"
                existing.source == "CONTENT_PROVIDER" || cpDur > 0 -> "MERGED"
                else -> existing.source
            }
            val updated = AnkiDailySnapshotEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                date = date.iso,
                deckName = deckName,
                source = source,
                baselineRemainingCount = existing?.baselineRemainingCount,
                latestRemainingCount = existing?.latestRemainingCount,
                cpDurationSec = cpDur,
                manualDurationSec = manualDur,
                durationSec = mergedDur,
                newCount = maxOf(existing?.newCount ?: 0, newCount),
                reviewCount = maxOf(existing?.reviewCount ?: 0, reviewCount),
                correctCount = maxOf(existing?.correctCount ?: 0, correctCount),
                lapsesCount = maxOf(existing?.lapsesCount ?: 0, lapsesCount),
                updatedAtMs = nowMs
            )
            db.ankiDailySnapshotDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "anki_snapshot",
                entityId = updated.id,
                mutation = SyncMutationInput.AnkiSnapshotMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing?.updatedAtMs ?: 0L,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
            if (date < todayIst) {
                guardrailCoordinator.recalculateFrom(date, todayIst, nowMs)
            } else {
                guardrailCoordinator.evaluateForToday(todayIst, nowMs)
            }
        }
    }

    suspend fun toggleLangBlock(date: IstDate, blockKey: String, completed: Boolean, durationSec: Int) {
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val existing = db.langBlockCompletionDao().getByDateAndKey(date.iso, blockKey)
            val entity = LangBlockCompletionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                date = date.iso,
                blockKey = blockKey,
                completed = completed,
                durationSec = durationSec,
                updatedAtMs = nowMs
            )
            db.langBlockCompletionDao().upsert(entity)
            outboxEnqueuer.enqueue(
                entityType = "lang_block",
                entityId = entity.id,
                mutation = SyncMutationInput.LangBlockMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing?.updatedAtMs ?: 0L,
                    payload = LangBlockPayload(
                        id = entity.id,
                        date = date,
                        blockKey = blockKey,
                        completed = completed,
                        durationSec = durationSec,
                        updatedAtMs = nowMs
                    )
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun acknowledgeDeadline(deadlineId: String) {
        db.withTransaction {
            val existing = db.deadlineDao().getById(deadlineId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val updated = existing.copy(acknowledgedAtMs = nowMs, updatedAtMs = nowMs)
            db.deadlineDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "deadline",
                entityId = updated.id,
                mutation = SyncMutationInput.DeadlineMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = DeadlinePayload(
                        id = updated.id,
                        windowGroup = DeadlineWindow.valueOf(updated.windowGroup),
                        title = updated.title,
                        targetDateIst = IstDate(updated.targetDateIst),
                        escalationLevel = DeadlineSeverity.valueOf(updated.escalationLevel),
                        checklistJson = updated.checklistJson,
                        acknowledgedAtMs = nowMs,
                        updatedAtMs = nowMs
                    )
                ),
                createdAtMs = nowMs
            )
        }
    }
}

private fun DailyStateEntity.toPayload() = DailyStatePayload(
    date = IstDate(date),
    dayMode = DayMode.valueOf(dayMode),
    tierSnapshot = ScheduleTier.valueOf(tierSnapshot),
    studyPhaseSnapshot = StudyPhase.valueOf(studyPhaseSnapshot),
    notes = notes,
    updatedAtMs = updatedAtMs
)

private fun LangConfigEntity.toPayload() = LangConfigPayload(
    id = id,
    activePhase = LanguagePhase.valueOf(activePhase),
    activeTier = ScheduleTier.valueOf(activeTier),
    totalKoBaseSec = totalKoBaseSec,
    totalJpBaseSec = totalJpBaseSec,
    brakeState = AnkiBrakeState.valueOf(brakeState),
    brakeLastEvaluatedDate = brakeLastEvaluatedDate?.let { IstDate(it) },
    comebackRemainingDays = comebackRemainingDays,
    comebackLastDecrementedDate = comebackLastDecrementedDate?.let { IstDate(it) },
    updatedAtMs = updatedAtMs
)

private fun StudySessionEntity.toPayload() = StudySessionPayload(
    id = id,
    date = IstDate(date),
    pillar = Pillar.valueOf(pillar),
    subjectId = subjectId,
    chapterId = chapterId,
    mode = SessionKind.valueOf(mode),
    durationSec = durationSec,
    penVerified = penVerified,
    loggedAtMs = loggedAtMs,
    loggedHourIst = loggedHourIst,
    modeTag = runCatching { DayMode.valueOf(modeTag) }.getOrDefault(DayMode.NORMAL),
    customLabel = customLabel,
    note = note,
    scheduledBlockId = scheduledBlockId,
    logSource = runCatching { LogSource.valueOf(logSource) }.getOrDefault(LogSource.LOG_NOW),
    timeVarianceMin = timeVarianceMin,
    createdAtMs = createdAtMs,
    updatedAtMs = updatedAtMs,
    deletedAtMs = deletedAtMs
)

private fun ScheduleBlockEntity.toPayload() = ScheduleBlockPayload(
    id = id,
    window = window,
    startTimeIst = startTimeIst,
    title = title,
    pillar = Pillar.valueOf(pillar),
    defaultKind = SessionKind.valueOf(defaultKind),
    targetMin = targetMin,
    daysMask = daysMask,
    isEnabled = isEnabled,
    sortOrder = sortOrder,
    updatedAtMs = updatedAtMs,
    deletedAtMs = deletedAtMs
)

private fun AnkiDailySnapshotEntity.toPayload() = AnkiSnapshotPayload(
    id = id,
    date = IstDate(date),
    deckName = deckName,
    source = source,
    baselineRemainingCount = baselineRemainingCount,
    latestRemainingCount = latestRemainingCount,
    cpDurationSec = cpDurationSec,
    manualDurationSec = manualDurationSec,
    durationSec = durationSec,
    newCount = newCount,
    reviewCount = reviewCount,
    correctCount = correctCount,
    lapsesCount = lapsesCount,
    updatedAtMs = updatedAtMs
)

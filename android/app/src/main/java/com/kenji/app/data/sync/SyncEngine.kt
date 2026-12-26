package com.kenji.app.data.sync

import androidx.room.withTransaction
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.local.entity.SyncOutboxEntity
import com.kenji.app.data.remote.KenjiApi
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.domain.model.IstClock
import com.kenji.domain.sync.AnkiSnapshotPayload
import com.kenji.domain.sync.CbseChapterPayload
import com.kenji.domain.sync.CbseSubjectPayload
import com.kenji.domain.sync.DailyStatePayload
import com.kenji.domain.sync.DeadlinePayload
import com.kenji.domain.sync.ErrorEntryPayload
import com.kenji.domain.sync.LangBlockPayload
import com.kenji.domain.sync.LangConfigPayload
import com.kenji.domain.sync.MockExamPayload
import com.kenji.domain.sync.MutationAckStatus
import com.kenji.domain.sync.ScheduleBlockPayload
import com.kenji.domain.sync.StudySessionPayload
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncPushRequest
import com.kenji.domain.sync.SyncRecord
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class SyncCredentials(
    val apiBaseUrl: String,
    val syncToken: String,
    val lastSyncCursorMs: Long
)

data class SyncOutcome(
    val pushedCount: Int,
    val terminalFailures: Int,
    val conflictsLogged: Int,
    val pulledCount: Int,
    val newCursorMs: Long
)

interface SyncStore {
    suspend fun getCredentials(): SyncCredentials
    suspend fun updateLastSyncCursorMs(cursorMs: Long)
    suspend fun getPendingOutboxBatch(limit: Int = 50): List<SyncOutboxEntity>
    suspend fun markOutboxInFlight(ids: List<String>, outboxById: Map<String, SyncOutboxEntity>)
    suspend fun deleteOutbox(clientMutationId: String)
    suspend fun markOutboxRetryable(clientMutationId: String, retryCount: Int, error: String?)
    suspend fun markOutboxTerminal(
        clientMutationId: String,
        retryCount: Int,
        error: String?,
        conflictLog: SyncConflictLogEntity
    )
    suspend fun resolveConflictWithServerRecord(
        clientMutationId: String,
        entityType: String,
        serverPayloadJson: String?,
        conflictLog: SyncConflictLogEntity
    )
    suspend fun applyPulledRecords(records: List<SyncRecord>)
}

class SyncEngine(
    private val api: KenjiApi,
    private val store: SyncStore,
    private val clock: IstClock,
    private val json: Json = KenjiApiClient.DefaultSyncJson
) {
    suspend fun syncOnce(): SyncOutcome {
        val creds = store.getCredentials()
        require(creds.apiBaseUrl.isNotBlank()) { "API base URL is blank" }
        require(creds.syncToken.isNotBlank()) { "Sync token is blank" }

        var pushedCount = 0
        var terminalFailures = 0
        var conflictsLogged = 0

        // 1. Push outbox in batches of up to 50
        while (true) {
            val batch = store.getPendingOutboxBatch(50)
            if (batch.isEmpty()) break

            val byId = batch.associateBy { it.clientMutationId }
            store.markOutboxInFlight(batch.map { it.clientMutationId }, byId)

            val mutations = batch.mapNotNull { outbox ->
                runCatching {
                    json.decodeFromString<SyncMutationInput>(outbox.payloadJson)
                }.getOrNull()
            }

            // If any row was corrupt JSON locally, fail it terminally instead of blocking the queue
            if (mutations.size < batch.size) {
                val decodedIds = mutations.map { it.clientMutationId }.toSet()
                for (row in batch) {
                    if (row.clientMutationId !in decodedIds) {
                        val conflict = SyncConflictLogEntity(
                            id = UUID.randomUUID().toString(),
                            clientMutationId = row.clientMutationId,
                            entityType = row.entityType,
                            entityId = row.entityId,
                            resolution = "LOCAL_DECODE_ERROR",
                            localPayloadJson = row.payloadJson,
                            serverPayloadJson = "{}",
                            occurredAtMs = clock.nowEpochMs()
                        )
                        store.markOutboxTerminal(row.clientMutationId, row.retryCount + 1, "Malformed local outbox JSON", conflict)
                        terminalFailures++
                    }
                }
            }

            if (mutations.isEmpty()) break

            val pushResult = api.push(creds.apiBaseUrl, creds.syncToken, SyncPushRequest(mutations))
            for (ack in pushResult.response.results) {
                val row = byId[ack.clientMutationId] ?: continue
                when (ack.status) {
                    MutationAckStatus.APPLIED,
                    MutationAckStatus.ALREADY_APPLIED -> {
                        store.deleteOutbox(row.clientMutationId)
                        pushedCount++
                    }
                    MutationAckStatus.CONFLICT_LOGGED -> {
                        val conflict = SyncConflictLogEntity(
                            id = UUID.randomUUID().toString(),
                            clientMutationId = row.clientMutationId,
                            entityType = row.entityType,
                            entityId = row.entityId,
                            resolution = ack.errorCode ?: "CONFLICT_LOGGED",
                            localPayloadJson = row.payloadJson,
                            serverPayloadJson = ack.serverRecordJson ?: "{}",
                            occurredAtMs = clock.nowEpochMs()
                        )
                        store.resolveConflictWithServerRecord(
                            clientMutationId = row.clientMutationId,
                            entityType = row.entityType,
                            serverPayloadJson = ack.serverRecordJson,
                            conflictLog = conflict
                        )
                        conflictsLogged++
                        pushedCount++
                    }
                    MutationAckStatus.TERMINAL_ERROR -> {
                        val errMsg = ack.errorMessage ?: ack.errorCode ?: "TERMINAL_ERROR (${pushResult.statusCode})"
                        val conflict = SyncConflictLogEntity(
                            id = UUID.randomUUID().toString(),
                            clientMutationId = row.clientMutationId,
                            entityType = row.entityType,
                            entityId = row.entityId,
                            resolution = ack.errorCode ?: "TERMINAL_ERROR",
                            localPayloadJson = row.payloadJson,
                            serverPayloadJson = ack.serverRecordJson ?: "{}",
                            occurredAtMs = clock.nowEpochMs()
                        )
                        store.markOutboxTerminal(row.clientMutationId, row.retryCount + 1, errMsg, conflict)
                        terminalFailures++
                        conflictsLogged++
                    }
                    MutationAckStatus.RETRYABLE_ERROR -> {
                        store.markOutboxRetryable(
                            clientMutationId = row.clientMutationId,
                            retryCount = row.retryCount + 1,
                            error = ack.errorMessage ?: ack.errorCode
                        )
                    }
                }
            }

            // If every row in the batch hit a retryable/terminal error, break to avoid tight loop
            if (pushResult.response.results.all {
                    it.status == MutationAckStatus.RETRYABLE_ERROR || it.status == MutationAckStatus.TERMINAL_ERROR
                }
            ) {
                break
            }
        }

        // 2. Paginated delta pull
        var cursor = creds.lastSyncCursorMs
        var pulledCount = 0
        var hasMore = true
        while (hasMore) {
            val pullRes = api.pull(creds.apiBaseUrl, creds.syncToken, sinceMs = cursor, limit = 200)
            if (pullRes.changes.isNotEmpty()) {
                store.applyPulledRecords(pullRes.changes)
                pulledCount += pullRes.changes.size
            }
            cursor = pullRes.nextCursor
            store.updateLastSyncCursorMs(cursor)
            hasMore = pullRes.hasMore && pullRes.changes.isNotEmpty()
        }

        return SyncOutcome(
            pushedCount = pushedCount,
            terminalFailures = terminalFailures,
            conflictsLogged = conflictsLogged,
            pulledCount = pulledCount,
            newCursorMs = cursor
        )
    }
}

class RoomSyncStore(
    private val db: KenjiDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val json: Json = KenjiApiClient.DefaultSyncJson,
    private val fileExists: (String) -> Boolean = { path -> File(path).exists() }
) : SyncStore {

    override suspend fun getCredentials(): SyncCredentials {
        val prefs = settingsDataStore.getSnapshot()
        return SyncCredentials(
            apiBaseUrl = prefs.apiBaseUrl,
            syncToken = prefs.syncToken,
            lastSyncCursorMs = prefs.lastSyncCursorMs
        )
    }

    override suspend fun updateLastSyncCursorMs(cursorMs: Long) {
        settingsDataStore.updateLastSyncCursorMs(cursorMs)
    }

    override suspend fun getPendingOutboxBatch(limit: Int): List<SyncOutboxEntity> =
        db.syncOutboxDao().getPendingBatch(limit)

    override suspend fun markOutboxInFlight(ids: List<String>, outboxById: Map<String, SyncOutboxEntity>) {
        db.withTransaction {
            val dao = db.syncOutboxDao()
            for (id in ids) {
                val row = outboxById[id] ?: continue
                dao.updateStatus(id, SyncOutboxEntity.STATUS_IN_FLIGHT, row.retryCount, row.lastError)
            }
        }
    }

    override suspend fun deleteOutbox(clientMutationId: String) {
        db.syncOutboxDao().deleteById(clientMutationId)
    }

    override suspend fun markOutboxRetryable(clientMutationId: String, retryCount: Int, error: String?) {
        db.syncOutboxDao().updateStatus(
            id = clientMutationId,
            status = SyncOutboxEntity.STATUS_FAILED,
            retryCount = retryCount,
            lastError = error
        )
    }

    override suspend fun markOutboxTerminal(
        clientMutationId: String,
        retryCount: Int,
        error: String?,
        conflictLog: SyncConflictLogEntity
    ) {
        db.withTransaction {
            db.syncOutboxDao().updateStatus(
                id = clientMutationId,
                status = SyncOutboxEntity.STATUS_FAILED_TERMINAL,
                retryCount = retryCount,
                lastError = error
            )
            db.syncConflictLogDao().insert(conflictLog)
        }
    }

    override suspend fun resolveConflictWithServerRecord(
        clientMutationId: String,
        entityType: String,
        serverPayloadJson: String?,
        conflictLog: SyncConflictLogEntity
    ) {
        db.withTransaction {
            db.syncConflictLogDao().insert(conflictLog)
            if (!serverPayloadJson.isNullOrBlank()) {
                applyEntityJson(entityType, serverPayloadJson)
            }
            db.syncOutboxDao().deleteById(clientMutationId)
        }
    }

    override suspend fun applyPulledRecords(records: List<SyncRecord>) {
        db.withTransaction {
            for (record in records) {
                applyEntityJson(record.entityType, record.payloadJson)
            }
        }
    }

    private suspend fun applyEntityJson(entityType: String, payloadJson: String) {
        when (entityType) {
            "daily_state" -> {
                val p = json.decodeFromString<DailyStatePayload>(payloadJson)
                db.dailyStateDao().upsert(
                    DailyStateEntity(
                        date = p.date.iso,
                        dayMode = p.dayMode.name,
                        tierSnapshot = p.tierSnapshot.name,
                        studyPhaseSnapshot = p.studyPhaseSnapshot.name,
                        notes = p.notes,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "study_session" -> {
                val p = json.decodeFromString<StudySessionPayload>(payloadJson)
                db.studySessionDao().upsert(
                    StudySessionEntity(
                        id = p.id,
                        date = p.date.iso,
                        pillar = p.pillar.name,
                        subjectId = p.subjectId,
                        chapterId = p.chapterId,
                        mode = p.mode.name,
                        durationSec = p.durationSec,
                        penVerified = p.penVerified,
                        loggedAtMs = p.loggedAtMs,
                        loggedHourIst = p.loggedHourIst,
                        modeTag = p.modeTag.name,
                        customLabel = p.customLabel,
                        note = p.note,
                        scheduledBlockId = p.scheduledBlockId,
                        logSource = p.logSource.name,
                        timeVarianceMin = p.timeVarianceMin,
                        createdAtMs = p.createdAtMs,
                        updatedAtMs = p.updatedAtMs,
                        deletedAtMs = p.deletedAtMs
                    )
                )
            }
            "cbse_subject" -> {
                val p = json.decodeFromString<CbseSubjectPayload>(payloadJson)
                db.cbseSubjectDao().upsert(
                    CbseSubjectEntity(
                        id = p.id,
                        name = p.name,
                        practicalBanked = p.practicalBanked,
                        practicalMax = p.practicalMax,
                        theoryMax = p.theoryMax,
                        minPassTheory = p.minPassTheory,
                        baselineMay2026 = p.baselineMay2026,
                        targetTheoryMin = p.targetTheoryMin,
                        targetTheoryMax = p.targetTheoryMax,
                        practicalCarryVerified = p.practicalCarryVerified,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "cbse_chapter" -> {
                val p = json.decodeFromString<CbseChapterPayload>(payloadJson)
                db.cbseChapterDao().upsert(
                    CbseChapterEntity(
                        id = p.id,
                        subjectId = p.subjectId,
                        phaseGroup = p.phaseGroup.name,
                        attackOrder = p.attackOrder,
                        title = p.title,
                        unitWeight = p.unitWeight,
                        status = p.status.name,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "mock_exam" -> {
                val p = json.decodeFromString<MockExamPayload>(payloadJson)
                db.mockExamDao().upsert(
                    MockExamEntity(
                        id = p.id,
                        subjectId = p.subjectId,
                        date = p.date.iso,
                        durationSec = p.durationSec,
                        score = p.score,
                        maxScore = p.maxScore,
                        paperRef = p.paperRef,
                        updatedAtMs = p.updatedAtMs,
                        deletedAtMs = p.deletedAtMs
                    )
                )
            }
            "error_entry" -> {
                val p = json.decodeFromString<ErrorEntryPayload>(payloadJson)
                val existing = db.errorEntryDao().getById(p.id)
                val preservedPhoto = existing?.photoLocalPath?.takeIf { fileExists(it) } ?: p.photoLocalPath
                db.errorEntryDao().upsert(
                    ErrorEntryEntity(
                        id = p.id,
                        subjectId = p.subjectId,
                        chapterId = p.chapterId,
                        promptRef = p.promptRef,
                        mistakeType = p.mistakeType.name,
                        note = p.note,
                        photoLocalPath = preservedPhoto,
                        createdDateIst = p.createdDateIst.iso,
                        dueResolveAt = p.dueResolveAt.iso,
                        status = p.status.name,
                        resolveAttempts = p.resolveAttempts,
                        lastResolvedAt = p.lastResolvedAt?.iso,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "anki_snapshot" -> {
                val p = json.decodeFromString<AnkiSnapshotPayload>(payloadJson)
                val existing = db.ankiDailySnapshotDao().getByDateAndDeck(p.date.iso, p.deckName)
                val cpDur = maxOf(existing?.cpDurationSec ?: 0, p.cpDurationSec)
                val manualDur = maxOf(existing?.manualDurationSec ?: 0, p.manualDurationSec)
                val mergedDur = maxOf(existing?.durationSec ?: 0, p.durationSec, cpDur, manualDur)
                db.ankiDailySnapshotDao().upsert(
                    AnkiDailySnapshotEntity(
                        id = existing?.id ?: p.id,
                        date = p.date.iso,
                        deckName = p.deckName,
                        source = if (existing != null && existing.source != p.source) "MERGED" else p.source,
                        baselineRemainingCount = existing?.baselineRemainingCount ?: p.baselineRemainingCount,
                        latestRemainingCount = p.latestRemainingCount ?: existing?.latestRemainingCount,
                        cpDurationSec = cpDur,
                        manualDurationSec = manualDur,
                        durationSec = mergedDur,
                        newCount = maxOf(existing?.newCount ?: 0, p.newCount),
                        reviewCount = maxOf(existing?.reviewCount ?: 0, p.reviewCount),
                        correctCount = maxOf(existing?.correctCount ?: 0, p.correctCount),
                        lapsesCount = maxOf(existing?.lapsesCount ?: 0, p.lapsesCount),
                        updatedAtMs = maxOf(existing?.updatedAtMs ?: 0L, p.updatedAtMs)
                    )
                )
            }
            "lang_config" -> {
                val p = json.decodeFromString<LangConfigPayload>(payloadJson)
                db.langConfigDao().upsert(
                    LangConfigEntity(
                        id = 1,
                        activePhase = p.activePhase.name,
                        activeTier = p.activeTier.name,
                        totalKoBaseSec = p.totalKoBaseSec,
                        totalJpBaseSec = p.totalJpBaseSec,
                        brakeState = p.brakeState.name,
                        brakeLastEvaluatedDate = p.brakeLastEvaluatedDate?.iso,
                        comebackRemainingDays = p.comebackRemainingDays,
                        comebackLastDecrementedDate = p.comebackLastDecrementedDate?.iso,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "lang_block" -> {
                val p = json.decodeFromString<LangBlockPayload>(payloadJson)
                val existing = db.langBlockCompletionDao().getByDateAndKey(p.date.iso, p.blockKey)
                db.langBlockCompletionDao().upsert(
                    LangBlockCompletionEntity(
                        id = existing?.id ?: p.id,
                        date = p.date.iso,
                        blockKey = p.blockKey,
                        completed = p.completed,
                        durationSec = p.durationSec,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "deadline" -> {
                val p = json.decodeFromString<DeadlinePayload>(payloadJson)
                db.deadlineDao().upsert(
                    DeadlineEntity(
                        id = p.id,
                        windowGroup = p.windowGroup.name,
                        title = p.title,
                        targetDateIst = p.targetDateIst.iso,
                        escalationLevel = p.escalationLevel.name,
                        checklistJson = p.checklistJson,
                        acknowledgedAtMs = p.acknowledgedAtMs,
                        updatedAtMs = p.updatedAtMs
                    )
                )
            }
            "schedule_block" -> {
                val p = json.decodeFromString<ScheduleBlockPayload>(payloadJson)
                db.scheduleBlockDao().upsert(
                    ScheduleBlockEntity(
                        id = p.id,
                        window = p.window,
                        startTimeIst = p.startTimeIst,
                        title = p.title,
                        pillar = p.pillar.name,
                        defaultKind = p.defaultKind.name,
                        targetMin = p.targetMin,
                        daysMask = p.daysMask,
                        isEnabled = p.isEnabled,
                        sortOrder = p.sortOrder,
                        updatedAtMs = p.updatedAtMs,
                        deletedAtMs = p.deletedAtMs
                    )
                )
            }
        }
    }
}

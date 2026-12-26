package com.kenji.app.data.repository

import androidx.room.withTransaction
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.domain.engine.ErrorEntry
import com.kenji.domain.engine.ErrorResolveQueue
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ErrorEntryId
import com.kenji.domain.model.ErrorStatus
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import com.kenji.domain.model.SubjectId
import com.kenji.domain.sync.ErrorEntryPayload
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncOp
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Manages the 3-day blind re-solve Error Notebook lifecycle.
 * Intentionally exposes NO delete method: entries only transition to MASTERED or ARCHIVED_DELETED_SYLLABUS.
 */
class ErrorRepository(
    private val db: KenjiDatabase,
    private val outboxEnqueuer: OutboxEnqueuer,
    private val clock: IstClock,
    private val resolveQueue: ErrorResolveQueue = ErrorResolveQueue()
) {
    fun observeDueToday(todayIst: IstDate = clock.todayIst()): Flow<List<ErrorEntryEntity>> =
        db.errorEntryDao().observeDueToday(todayIst.iso)

    fun observeUpcoming(todayIst: IstDate = clock.todayIst()): Flow<List<ErrorEntryEntity>> =
        db.errorEntryDao().observeUpcoming(todayIst.iso)

    fun observeMastered(): Flow<List<ErrorEntryEntity>> =
        db.errorEntryDao().observeMastered()

    fun observeDueCount(todayIst: IstDate = clock.todayIst()): Flow<Int> =
        db.errorEntryDao().observeDueCount(todayIst.iso)

    suspend fun createError(
        subjectId: SubjectId,
        chapterId: ChapterId,
        promptRef: String,
        mistakeType: MistakeType,
        note: String = "",
        photoLocalPath: String? = null,
        createdDateIst: IstDate = clock.todayIst()
    ): ErrorEntryEntity {
        val domainEntry = resolveQueue.createError(
            id = ErrorEntryId(UUID.randomUUID().toString()),
            subjectId = subjectId,
            chapterId = chapterId,
            promptRef = promptRef.trim(),
            mistakeType = mistakeType,
            note = note.trim(),
            createdDateIst = createdDateIst
        )
        return db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val entity = domainEntry.toEntity(photoLocalPath = photoLocalPath, updatedAtMs = nowMs)
            db.errorEntryDao().upsert(entity)
            outboxEnqueuer.enqueue(
                entityType = "error_entry",
                entityId = entity.id,
                mutation = SyncMutationInput.ErrorEntryMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = entity.toPayload()
                ),
                createdAtMs = nowMs
            )
            entity
        }
    }

    suspend fun recordAttempt(
        errorId: String,
        outcome: ResolveOutcome,
        todayIst: IstDate = clock.todayIst()
    ): ErrorEntryEntity? {
        return db.withTransaction {
            val existing = db.errorEntryDao().getById(errorId) ?: return@withTransaction null
            val nextDomain = resolveQueue.recordAttempt(existing.toDomain(), outcome, todayIst)
            val nowMs = clock.nowEpochMs()
            val updated = nextDomain.toEntity(
                photoLocalPath = existing.photoLocalPath,
                updatedAtMs = nowMs
            )
            db.errorEntryDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "error_entry",
                entityId = updated.id,
                mutation = SyncMutationInput.ErrorEntryMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = updated.toPayload()
                ),
                createdAtMs = nowMs
            )
            updated
        }
    }

    suspend fun archiveDeletedSyllabusForChapter(chapterId: ChapterId) {
        db.withTransaction {
            val pending = db.errorEntryDao().getPendingByChapter(chapterId.value)
            val nowMs = clock.nowEpochMs()
            for (existing in pending) {
                val archived = resolveQueue.archiveDeletedSyllabus(existing.toDomain())
                    .toEntity(photoLocalPath = existing.photoLocalPath, updatedAtMs = nowMs)
                db.errorEntryDao().upsert(archived)
                outboxEnqueuer.enqueue(
                    entityType = "error_entry",
                    entityId = archived.id,
                    mutation = SyncMutationInput.ErrorEntryMutation(
                        clientMutationId = UUID.randomUUID().toString(),
                        op = SyncOp.UPSERT,
                        baseUpdatedAtMs = existing.updatedAtMs,
                        payload = archived.toPayload()
                    ),
                    createdAtMs = nowMs
                )
            }
        }
    }
}

private fun ErrorEntryEntity.toDomain() = ErrorEntry(
    id = ErrorEntryId(id),
    subjectId = SubjectId(subjectId),
    chapterId = ChapterId(chapterId),
    promptRef = promptRef,
    mistakeType = MistakeType.valueOf(mistakeType),
    note = note,
    createdDateIst = IstDate(createdDateIst),
    dueResolveAt = IstDate(dueResolveAt),
    status = ErrorStatus.valueOf(status),
    resolveAttempts = resolveAttempts,
    lastResolvedAt = lastResolvedAt?.let { IstDate(it) }
)

private fun ErrorEntry.toEntity(photoLocalPath: String?, updatedAtMs: Long) = ErrorEntryEntity(
    id = id.value,
    subjectId = subjectId.code,
    chapterId = chapterId.value,
    promptRef = promptRef,
    mistakeType = mistakeType.name,
    note = note,
    photoLocalPath = photoLocalPath,
    createdDateIst = createdDateIst.iso,
    dueResolveAt = dueResolveAt.iso,
    status = status.name,
    resolveAttempts = resolveAttempts,
    lastResolvedAt = lastResolvedAt?.iso,
    updatedAtMs = updatedAtMs
)

private fun ErrorEntryEntity.toPayload() = ErrorEntryPayload(
    id = id,
    subjectId = subjectId,
    chapterId = chapterId,
    promptRef = promptRef,
    mistakeType = MistakeType.valueOf(mistakeType),
    note = note,
    photoLocalPath = photoLocalPath,
    createdDateIst = IstDate(createdDateIst),
    dueResolveAt = IstDate(dueResolveAt),
    status = ErrorStatus.valueOf(status),
    resolveAttempts = resolveAttempts,
    lastResolvedAt = lastResolvedAt?.let { IstDate(it) },
    updatedAtMs = updatedAtMs
)

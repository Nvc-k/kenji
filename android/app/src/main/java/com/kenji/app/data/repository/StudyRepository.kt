package com.kenji.app.data.repository

import androidx.room.withTransaction
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.ChapterStudyProgressEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.SubjectId
import com.kenji.domain.sync.CbseChapterPayload
import com.kenji.domain.sync.CbseSubjectPayload
import com.kenji.domain.sync.MockExamPayload
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncOp
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class StudyRepository(
    private val db: KenjiDatabase,
    private val outboxEnqueuer: OutboxEnqueuer,
    private val clock: IstClock
) {
    fun observeSubjects(): Flow<List<CbseSubjectEntity>> =
        db.cbseSubjectDao().observeAll()

    fun observeChapters(subjectId: SubjectId): Flow<List<CbseChapterEntity>> =
        db.cbseChapterDao().observeBySubject(subjectId.code)

    fun observeAllChapters(): Flow<List<CbseChapterEntity>> =
        db.cbseChapterDao().observeAll()

    fun observeChapterProgress(): Flow<List<ChapterStudyProgressEntity>> =
        db.chapterStudyProgressDao().observeAll()

    suspend fun toggleChapterTopic(chapterId: String, topic: String) {
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val existing = db.chapterStudyProgressDao().getById(chapterId)
            val currentSet = existing?.completedTopicsJson
                ?.let { raw -> runCatching { Json.decodeFromString<List<String>>(raw) }.getOrNull() }
                ?.toMutableSet()
                ?: linkedSetOf()
            if (!currentSet.add(topic)) {
                currentSet.remove(topic)
            }
            val updated = ChapterStudyProgressEntity(
                chapterId = chapterId,
                completedTopicsJson = Json.encodeToString(currentSet.toList()),
                revisionCount = existing?.revisionCount ?: 0,
                lastRevisedMs = existing?.lastRevisedMs,
                updatedAtMs = nowMs,
            )
            db.chapterStudyProgressDao().upsert(updated)

            val chapter = db.cbseChapterDao().getById(chapterId)
            if (chapter != null && chapter.status != ChapterStatus.DELETED_2028.name) {
                val topics = StudyCurriculumDefaults.topicsForChapter(chapter.id, chapter.title)
                val completedCount = topics.count { it in currentSet }
                val derivedStatus = deriveStatusForTopics(completedCount, topics.size)
                persistChapterStatus(chapter, derivedStatus, nowMs)
            }
        }
    }

    suspend fun logChapterRevision(chapterId: String) {
        db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val existing = db.chapterStudyProgressDao().getById(chapterId)
            val updated = ChapterStudyProgressEntity(
                chapterId = chapterId,
                completedTopicsJson = existing?.completedTopicsJson ?: "[]",
                revisionCount = (existing?.revisionCount ?: 0) + 1,
                lastRevisedMs = nowMs,
                updatedAtMs = nowMs,
            )
            db.chapterStudyProgressDao().upsert(updated)
        }
    }

    fun observeMocks(subjectId: SubjectId): Flow<List<MockExamEntity>> =
        db.mockExamDao().observeBySubject(subjectId.code)

    fun observeAllMocks(): Flow<List<MockExamEntity>> =
        db.mockExamDao().observeAll()

    suspend fun updateChapterStatus(chapterId: String, status: ChapterStatus) {
        db.withTransaction {
            val existing = db.cbseChapterDao().getById(chapterId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val targetStatus = if (
                existing.status == ChapterStatus.DELETED_2028.name &&
                status != ChapterStatus.DELETED_2028
            ) {
                val progress = db.chapterStudyProgressDao().getById(chapterId)
                val completedSet = progress?.completedTopicsJson
                    ?.let { raw -> runCatching { Json.decodeFromString<List<String>>(raw) }.getOrNull() }
                    ?.toSet()
                    ?: emptySet()
                val topics = StudyCurriculumDefaults.topicsForChapter(existing.id, existing.title)
                deriveStatusForTopics(topics.count { it in completedSet }, topics.size)
            } else {
                status
            }
            persistChapterStatus(existing, targetStatus, nowMs)
        }
    }

    private fun deriveStatusForTopics(completedCount: Int, totalCount: Int): ChapterStatus = when {
        completedCount <= 0 -> ChapterStatus.NOT_STARTED
        totalCount > 0 && completedCount >= totalCount -> ChapterStatus.PRACTICED
        else -> ChapterStatus.IN_PROGRESS
    }

    private suspend fun persistChapterStatus(
        existing: CbseChapterEntity,
        status: ChapterStatus,
        nowMs: Long,
    ) {
        if (existing.status == status.name) return
        val updated = existing.copy(status = status.name, updatedAtMs = nowMs)
        db.cbseChapterDao().upsert(updated)
        outboxEnqueuer.enqueue(
            entityType = "cbse_chapter",
            entityId = updated.id,
            mutation = SyncMutationInput.CbseChapterMutation(
                clientMutationId = UUID.randomUUID().toString(),
                op = SyncOp.UPSERT,
                baseUpdatedAtMs = existing.updatedAtMs,
                payload = CbseChapterPayload(
                    id = updated.id,
                    subjectId = updated.subjectId,
                    phaseGroup = ChapterPhaseGroup.valueOf(updated.phaseGroup),
                    attackOrder = updated.attackOrder,
                    title = updated.title,
                    unitWeight = updated.unitWeight,
                    status = status,
                    updatedAtMs = nowMs
                )
            ),
            createdAtMs = nowMs
        )
    }

    suspend fun addChapter(
        subjectId: SubjectId,
        title: String,
        phaseGroup: ChapterPhaseGroup,
        attackOrder: Int,
        unitWeight: Int
    ): CbseChapterEntity {
        return db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val entity = CbseChapterEntity(
                id = UUID.randomUUID().toString(),
                subjectId = subjectId.code,
                phaseGroup = phaseGroup.name,
                attackOrder = attackOrder,
                title = title.trim(),
                unitWeight = unitWeight.coerceAtLeast(1),
                status = ChapterStatus.NOT_STARTED.name,
                updatedAtMs = nowMs
            )
            db.cbseChapterDao().upsert(entity)
            outboxEnqueuer.enqueue(
                entityType = "cbse_chapter",
                entityId = entity.id,
                mutation = SyncMutationInput.CbseChapterMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = CbseChapterPayload(
                        id = entity.id,
                        subjectId = entity.subjectId,
                        phaseGroup = phaseGroup,
                        attackOrder = entity.attackOrder,
                        title = entity.title,
                        unitWeight = entity.unitWeight,
                        status = ChapterStatus.NOT_STARTED,
                        updatedAtMs = nowMs
                    )
                ),
                createdAtMs = nowMs
            )
            entity
        }
    }

    suspend fun verifyPracticalCarry(subjectId: SubjectId, verified: Boolean) {
        db.withTransaction {
            val existing = db.cbseSubjectDao().getById(subjectId.code) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val updated = existing.copy(practicalCarryVerified = verified, updatedAtMs = nowMs)
            db.cbseSubjectDao().upsert(updated)
            outboxEnqueuer.enqueue(
                entityType = "cbse_subject",
                entityId = updated.id,
                mutation = SyncMutationInput.CbseSubjectMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = CbseSubjectPayload(
                        id = updated.id,
                        name = updated.name,
                        practicalBanked = updated.practicalBanked,
                        practicalMax = updated.practicalMax,
                        theoryMax = updated.theoryMax,
                        minPassTheory = updated.minPassTheory,
                        baselineMay2026 = updated.baselineMay2026,
                        targetTheoryMin = updated.targetTheoryMin,
                        targetTheoryMax = updated.targetTheoryMax,
                        practicalCarryVerified = verified,
                        updatedAtMs = nowMs
                    )
                ),
                createdAtMs = nowMs
            )
        }
    }

    suspend fun logMockExam(
        subjectId: SubjectId,
        date: IstDate,
        durationSec: Int,
        score: Double,
        maxScore: Double,
        paperRef: String
    ): MockExamEntity {
        require(durationSec >= 0) { "durationSec must be non-negative" }
        require(maxScore > 0.0) { "maxScore must be positive" }
        return db.withTransaction {
            val nowMs = clock.nowEpochMs()
            val entity = MockExamEntity(
                id = UUID.randomUUID().toString(),
                subjectId = subjectId.code,
                date = date.iso,
                durationSec = durationSec,
                score = score,
                maxScore = maxScore,
                paperRef = paperRef.trim(),
                updatedAtMs = nowMs,
                deletedAtMs = null
            )
            db.mockExamDao().upsert(entity)
            outboxEnqueuer.enqueue(
                entityType = "mock_exam",
                entityId = entity.id,
                mutation = SyncMutationInput.MockExamMutation(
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

    suspend fun softDeleteMockExam(mockId: String) {
        db.withTransaction {
            val existing = db.mockExamDao().getById(mockId) ?: return@withTransaction
            val nowMs = clock.nowEpochMs()
            val deleted = existing.copy(updatedAtMs = nowMs, deletedAtMs = nowMs)
            db.mockExamDao().upsert(deleted)
            outboxEnqueuer.enqueue(
                entityType = "mock_exam",
                entityId = deleted.id,
                mutation = SyncMutationInput.MockExamMutation(
                    clientMutationId = UUID.randomUUID().toString(),
                    op = SyncOp.DELETE,
                    baseUpdatedAtMs = existing.updatedAtMs,
                    payload = deleted.toPayload()
                ),
                createdAtMs = nowMs
            )
        }
    }
}

private fun MockExamEntity.toPayload() = MockExamPayload(
    id = id,
    subjectId = subjectId,
    date = IstDate(date),
    durationSec = durationSec,
    score = score,
    maxScore = maxScore,
    paperRef = paperRef,
    updatedAtMs = updatedAtMs,
    deletedAtMs = deletedAtMs
)

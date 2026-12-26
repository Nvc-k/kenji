package com.kenji.app.data.sync

import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.local.entity.SyncOutboxEntity
import com.kenji.app.data.remote.DailySummaryResponse
import com.kenji.app.data.remote.HealthResponse
import com.kenji.app.data.remote.KenjiApi
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.app.data.remote.PushHttpResult
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.ErrorStatus
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.sync.DailyStatePayload
import com.kenji.domain.sync.ErrorEntryPayload
import com.kenji.domain.sync.MutationAck
import com.kenji.domain.sync.MutationAckStatus
import com.kenji.domain.sync.SyncMutationInput
import com.kenji.domain.sync.SyncOp
import com.kenji.domain.sync.SyncPullResponse
import com.kenji.domain.sync.SyncPushRequest
import com.kenji.domain.sync.SyncPushResponse
import com.kenji.domain.sync.SyncRecord
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEngineTest {

    private val json = KenjiApiClient.DefaultSyncJson

    private val fixedClock = object : IstClock {
        override fun todayIst(): IstDate = IstDate("2027-01-18")
        override fun nowEpochMs(): Long = 1_800_000_000_000L
    }

    @Test
    fun `422 IDEMPOTENCY_KEY_REUSED marks outbox FAILED_TERMINAL and writes conflict log`() = runTest {
        val mutationId = "11111111-1111-4111-8111-111111111111"
        val mutation = SyncMutationInput.DailyStateMutation(
            clientMutationId = mutationId,
            op = SyncOp.UPSERT,
            baseUpdatedAtMs = 0L,
            payload = DailyStatePayload(
                date = IstDate("2027-01-18"),
                dayMode = DayMode.NORMAL,
                tierSnapshot = ScheduleTier.TIER_2_PRE_JOB,
                studyPhaseSnapshot = StudyPhase.BASE_MATH_A,
                notes = "test",
                updatedAtMs = 1000L
            )
        )
        val outboxRow = SyncOutboxEntity(
            clientMutationId = mutationId,
            entityType = "daily_state",
            entityId = "2027-01-18",
            op = "UPSERT",
            payloadJson = json.encodeToString<SyncMutationInput>(mutation),
            baseUpdatedAtMs = 0L,
            status = SyncOutboxEntity.STATUS_PENDING,
            retryCount = 0,
            lastError = null,
            createdAtMs = 1000L
        )
        val store = FakeSyncStore(initialOutbox = listOf(outboxRow))
        val api = object : FakeKenjiApi() {
            override suspend fun push(baseUrl: String, token: String, request: SyncPushRequest): PushHttpResult {
                return PushHttpResult(
                    statusCode = 422,
                    response = SyncPushResponse(
                        results = listOf(
                            MutationAck(
                                clientMutationId = mutationId,
                                status = MutationAckStatus.TERMINAL_ERROR,
                                errorCode = "IDEMPOTENCY_KEY_REUSED",
                                errorMessage = "clientMutationId already exists with a different payload hash"
                            )
                        )
                    )
                )
            }
        }

        val engine = SyncEngine(api, store, fixedClock, json)
        val outcome = engine.syncOnce()

        assertEquals(1, outcome.terminalFailures)
        assertEquals(1, outcome.conflictsLogged)
        val updatedRow = store.outbox[mutationId]!!
        assertEquals(SyncOutboxEntity.STATUS_FAILED_TERMINAL, updatedRow.status)
        assertEquals(1, store.conflicts.size)
        assertEquals("IDEMPOTENCY_KEY_REUSED", store.conflicts.first().resolution)

        // Subsequent syncOnce must NOT re-push FAILED_TERMINAL rows
        val secondOutcome = engine.syncOnce()
        assertEquals(0, secondOutcome.pushedCount)
        assertEquals(0, secondOutcome.terminalFailures)
    }

    @Test
    fun `pull of error_entry preserves valid local photoLocalPath when local file exists`() = runTest {
        val localPhoto = "/data/user/0/com.kenji.app/files/errors/err_1.jpg"
        val existingError = ErrorEntryEntity(
            id = "err-1",
            subjectId = "041",
            chapterId = "math-ch-1",
            promptRef = "Ex 7.2 Q14",
            mistakeType = "CALCULATION",
            note = "Sign error",
            photoLocalPath = localPhoto,
            createdDateIst = "2027-01-10",
            dueResolveAt = "2027-01-13",
            status = "PENDING_RESOLVE",
            resolveAttempts = 0,
            lastResolvedAt = null,
            updatedAtMs = 1000L
        )
        val store = FakeSyncStore(
            initialErrors = mapOf("err-1" to existingError),
            existingFiles = setOf(localPhoto)
        )

        val remotePayload = ErrorEntryPayload(
            id = "err-1",
            subjectId = "041",
            chapterId = "math-ch-1",
            promptRef = "Ex 7.2 Q14",
            mistakeType = MistakeType.CALCULATION,
            note = "Updated note from server",
            photoLocalPath = null, // Server does not have local device path
            createdDateIst = IstDate("2027-01-10"),
            dueResolveAt = IstDate("2027-01-16"),
            status = ErrorStatus.PENDING_RESOLVE,
            resolveAttempts = 1,
            lastResolvedAt = IstDate("2027-01-13"),
            updatedAtMs = 2000L
        )

        val api = object : FakeKenjiApi() {
            override suspend fun pull(baseUrl: String, token: String, sinceMs: Long, limit: Int): SyncPullResponse {
                return SyncPullResponse(
                    changes = listOf(
                        SyncRecord(
                            entityType = "error_entry",
                            entityId = "err-1",
                            updatedAtMs = 2000L,
                            payloadJson = json.encodeToString(remotePayload)
                        )
                    ),
                    nextCursor = 2000L,
                    hasMore = false
                )
            }
        }

        val engine = SyncEngine(api, store, fixedClock, json)
        val outcome = engine.syncOnce()

        assertEquals(1, outcome.pulledCount)
        assertEquals(2000L, outcome.newCursorMs)
        val saved = store.errors["err-1"]!!
        assertEquals(localPhoto, saved.photoLocalPath)
        assertEquals(1, saved.resolveAttempts)
        assertEquals("Updated note from server", saved.note)
    }

    @Test
    fun `pull of error_entry clears stale photoLocalPath when local file does not exist`() = runTest {
        val stalePath = "/data/user/0/com.kenji.app/files/errors/missing.jpg"
        val existingError = ErrorEntryEntity(
            id = "err-2",
            subjectId = "043",
            chapterId = "chem-ch-1",
            promptRef = "Q5",
            mistakeType = "CONCEPT",
            note = "",
            photoLocalPath = stalePath,
            createdDateIst = "2027-01-10",
            dueResolveAt = "2027-01-13",
            status = "PENDING_RESOLVE",
            resolveAttempts = 0,
            lastResolvedAt = null,
            updatedAtMs = 1000L
        )
        val store = FakeSyncStore(
            initialErrors = mapOf("err-2" to existingError),
            existingFiles = emptySet()
        )
        val remotePayload = ErrorEntryPayload(
            id = "err-2",
            subjectId = "043",
            chapterId = "chem-ch-1",
            promptRef = "Q5",
            mistakeType = MistakeType.CONCEPT,
            note = "",
            photoLocalPath = null,
            createdDateIst = IstDate("2027-01-10"),
            dueResolveAt = IstDate("2027-01-13"),
            status = ErrorStatus.PENDING_RESOLVE,
            resolveAttempts = 0,
            lastResolvedAt = null,
            updatedAtMs = 2000L
        )
        val api = object : FakeKenjiApi() {
            override suspend fun pull(baseUrl: String, token: String, sinceMs: Long, limit: Int): SyncPullResponse {
                return SyncPullResponse(
                    changes = listOf(
                        SyncRecord(
                            entityType = "error_entry",
                            entityId = "err-2",
                            updatedAtMs = 2000L,
                            payloadJson = json.encodeToString(remotePayload)
                        )
                    ),
                    nextCursor = 2000L,
                    hasMore = false
                )
            }
        }

        val engine = SyncEngine(api, store, fixedClock, json)
        engine.syncOnce()

        val saved = store.errors["err-2"]!!
        assertTrue(saved.photoLocalPath == null)
    }

    private open class FakeKenjiApi : KenjiApi {
        override suspend fun health(baseUrl: String) = HealthResponse(true, "2.0.0", true, "2027-01-18")
        override suspend fun push(baseUrl: String, token: String, request: SyncPushRequest) =
            PushHttpResult(200, SyncPushResponse(emptyList()))
        override suspend fun pull(baseUrl: String, token: String, sinceMs: Long, limit: Int) =
            SyncPullResponse(emptyList(), sinceMs, false)
        override suspend fun summary(baseUrl: String, token: String, dateIst: IstDate) =
            DailySummaryResponse(dateIst.iso, "NORMAL", 0, 0, 0, 0, 0, 0, 0)
        override suspend fun exportJsonl(baseUrl: String, token: String) = ""
    }

    private inner class FakeSyncStore(
        initialOutbox: List<SyncOutboxEntity> = emptyList(),
        initialErrors: Map<String, ErrorEntryEntity> = emptyMap(),
        private val existingFiles: Set<String> = emptySet()
    ) : SyncStore {
        val outbox = initialOutbox.associateBy { it.clientMutationId }.toMutableMap()
        val conflicts = mutableListOf<SyncConflictLogEntity>()
        val errors = initialErrors.toMutableMap()
        private var cursorMs = 0L

        override suspend fun getCredentials() = SyncCredentials("https://example.workers.dev", "test-token", cursorMs)
        override suspend fun updateLastSyncCursorMs(cursorMs: Long) { this.cursorMs = cursorMs }

        override suspend fun getPendingOutboxBatch(limit: Int): List<SyncOutboxEntity> =
            outbox.values.filter {
                it.status == SyncOutboxEntity.STATUS_PENDING || it.status == SyncOutboxEntity.STATUS_FAILED
            }.take(limit)

        override suspend fun markOutboxInFlight(ids: List<String>, outboxById: Map<String, SyncOutboxEntity>) {
            for (id in ids) {
                outbox[id]?.let { outbox[id] = it.copy(status = SyncOutboxEntity.STATUS_IN_FLIGHT) }
            }
        }

        override suspend fun deleteOutbox(clientMutationId: String) {
            outbox.remove(clientMutationId)
        }

        override suspend fun markOutboxRetryable(clientMutationId: String, retryCount: Int, error: String?) {
            outbox[clientMutationId]?.let {
                outbox[clientMutationId] = it.copy(
                    status = SyncOutboxEntity.STATUS_FAILED,
                    retryCount = retryCount,
                    lastError = error
                )
            }
        }

        override suspend fun markOutboxTerminal(
            clientMutationId: String,
            retryCount: Int,
            error: String?,
            conflictLog: SyncConflictLogEntity
        ) {
            outbox[clientMutationId]?.let {
                outbox[clientMutationId] = it.copy(
                    status = SyncOutboxEntity.STATUS_FAILED_TERMINAL,
                    retryCount = retryCount,
                    lastError = error
                )
            }
            conflicts += conflictLog
        }

        override suspend fun resolveConflictWithServerRecord(
            clientMutationId: String,
            entityType: String,
            serverPayloadJson: String?,
            conflictLog: SyncConflictLogEntity
        ) {
            conflicts += conflictLog
            if (!serverPayloadJson.isNullOrBlank()) {
                applyRecord(entityType, serverPayloadJson)
            }
            outbox.remove(clientMutationId)
        }

        override suspend fun applyPulledRecords(records: List<SyncRecord>) {
            for (r in records) {
                applyRecord(r.entityType, r.payloadJson)
            }
        }

        private fun applyRecord(entityType: String, payloadJson: String) {
            if (entityType == "error_entry") {
                val p = json.decodeFromString<ErrorEntryPayload>(payloadJson)
                val existing = errors[p.id]
                val preservedPhoto = existing?.photoLocalPath?.takeIf { it in existingFiles } ?: p.photoLocalPath
                errors[p.id] = ErrorEntryEntity(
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
            }
        }
    }
}

package com.kenji.domain.sync

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SyncContractsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `SyncPushRequest with polymorphic SyncMutationInput round-trips through JSON`() {
        val request = SyncPushRequest(
            mutations = listOf(
                SyncMutationInput.DailyStateMutation(
                    clientMutationId = "11111111-1111-4111-8111-111111111111",
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 1700000000000L,
                    payload = DailyStatePayload(
                        date = IstDate("2027-01-18"),
                        dayMode = DayMode.NORMAL,
                        tierSnapshot = ScheduleTier.TIER_2_PRE_JOB,
                        studyPhaseSnapshot = StudyPhase.BASE_MATH_A,
                        notes = "Solid Math session",
                        updatedAtMs = 1700000005000L
                    )
                ),
                SyncMutationInput.StudySessionMutation(
                    clientMutationId = "22222222-2222-4222-8222-222222222222",
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = StudySessionPayload(
                        id = "sess-1",
                        date = IstDate("2027-01-18"),
                        pillar = Pillar.CBSE,
                        subjectId = "041",
                        chapterId = "041-matrices",
                        mode = SessionKind.SOLVE_PEN,
                        durationSec = 2400,
                        penVerified = true,
                        loggedAtMs = 1700000001000L,
                        loggedHourIst = 14,
                        modeTag = DayMode.NORMAL,
                        customLabel = null,
                        note = "Matrices ex 3.2",
                        scheduledBlockId = "sched_midday_cbse",
                        logSource = LogSource.CUSTOM_TIME,
                        timeVarianceMin = 15,
                        createdAtMs = 1700000001000L,
                        updatedAtMs = 1700000005000L,
                        deletedAtMs = null
                    )
                ),
                SyncMutationInput.ScheduleBlockMutation(
                    clientMutationId = "33333333-3333-4333-8333-333333333333",
                    op = SyncOp.UPSERT,
                    baseUpdatedAtMs = 0L,
                    payload = ScheduleBlockPayload(
                        id = "sched_midday_cbse",
                        window = "MIDDAY",
                        startTimeIst = "11:00",
                        title = "CBSE Core (Pen > Screen)",
                        pillar = Pillar.CBSE,
                        defaultKind = SessionKind.SOLVE_PEN,
                        targetMin = 80,
                        daysMask = "ALL",
                        isEnabled = true,
                        sortOrder = 30,
                        updatedAtMs = 1700000005000L,
                        deletedAtMs = null
                    )
                )
            )
        )

        val encoded = json.encodeToString(SyncPushRequest.serializer(), request)
        val decoded = json.decodeFromString(SyncPushRequest.serializer(), encoded)
        assertEquals(request, decoded)
    }

    @Test
    fun `SyncPushResponse, SyncPullResponse, and SyncConflictDto serialize cleanly`() {
        val pushResp = SyncPushResponse(
            results = listOf(
                MutationAck(
                    clientMutationId = "11111111-1111-4111-8111-111111111111",
                    status = MutationAckStatus.APPLIED
                )
            )
        )
        val pullResp = SyncPullResponse(
            changes = listOf(
                SyncRecord(
                    entityType = "daily_state",
                    entityId = "2027-01-18",
                    updatedAtMs = 1700000005000L,
                    payloadJson = """{"date":"2027-01-18"}"""
                )
            ),
            nextCursor = 1700000005000L,
            hasMore = false
        )
        val conflict = SyncConflictDto(
            id = "conf-1",
            clientMutationId = "11111111-1111-4111-8111-111111111111",
            entityType = "daily_state",
            entityId = "2027-01-18",
            resolution = "SERVER_WINS",
            localPayloadJson = "{}",
            serverPayloadJson = "{}",
            occurredAtMs = 1700000006000L
        )

        assertEquals(pushResp, json.decodeFromString(SyncPushResponse.serializer(), json.encodeToString(SyncPushResponse.serializer(), pushResp)))
        assertEquals(pullResp, json.decodeFromString(SyncPullResponse.serializer(), json.encodeToString(SyncPullResponse.serializer(), pullResp)))
        assertEquals(conflict, json.decodeFromString(SyncConflictDto.serializer(), json.encodeToString(SyncConflictDto.serializer(), conflict)))
    }
}

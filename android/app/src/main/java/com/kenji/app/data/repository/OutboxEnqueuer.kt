package com.kenji.app.data.repository

import com.kenji.app.data.local.dao.SyncOutboxDao
import com.kenji.app.data.local.entity.SyncOutboxEntity
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.domain.sync.SyncMutationInput
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class OutboxEnqueuer(
    private val outboxDao: SyncOutboxDao,
    private val json: Json = KenjiApiClient.DefaultSyncJson
) {
    suspend fun enqueue(
        entityType: String,
        entityId: String,
        mutation: SyncMutationInput,
        createdAtMs: Long
    ) {
        val payloadJson = json.encodeToString<SyncMutationInput>(mutation)
        outboxDao.insert(
            SyncOutboxEntity(
                clientMutationId = mutation.clientMutationId,
                entityType = entityType,
                entityId = entityId,
                op = mutation.op.name,
                payloadJson = payloadJson,
                baseUpdatedAtMs = mutation.baseUpdatedAtMs,
                status = SyncOutboxEntity.STATUS_PENDING,
                retryCount = 0,
                lastError = null,
                createdAtMs = createdAtMs
            )
        )
    }
}

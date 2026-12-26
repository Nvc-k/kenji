package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_outbox",
    indices = [Index(value = ["status", "created_at_ms"], name = "index_sync_outbox_status")]
)
data class SyncOutboxEntity(
    @PrimaryKey
    @ColumnInfo(name = "client_mutation_id")
    val clientMutationId: String,
    @ColumnInfo(name = "entity_type")
    val entityType: String,
    @ColumnInfo(name = "entity_id")
    val entityId: String,
    @ColumnInfo(name = "op")
    val op: String,
    @ColumnInfo(name = "payload_json")
    val payloadJson: String,
    @ColumnInfo(name = "base_updated_at_ms")
    val baseUpdatedAtMs: Long,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "retry_count")
    val retryCount: Int,
    @ColumnInfo(name = "last_error")
    val lastError: String?,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_IN_FLIGHT = "IN_FLIGHT"
        const val STATUS_FAILED = "FAILED"
        const val STATUS_FAILED_TERMINAL = "FAILED_TERMINAL"
    }
}

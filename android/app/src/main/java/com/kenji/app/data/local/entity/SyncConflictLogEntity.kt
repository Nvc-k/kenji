package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_conflict_log")
data class SyncConflictLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "client_mutation_id")
    val clientMutationId: String,
    @ColumnInfo(name = "entity_type")
    val entityType: String,
    @ColumnInfo(name = "entity_id")
    val entityId: String,
    @ColumnInfo(name = "resolution")
    val resolution: String,
    @ColumnInfo(name = "local_payload_json")
    val localPayloadJson: String,
    @ColumnInfo(name = "server_payload_json")
    val serverPayloadJson: String,
    @ColumnInfo(name = "occurred_at_ms")
    val occurredAtMs: Long
)

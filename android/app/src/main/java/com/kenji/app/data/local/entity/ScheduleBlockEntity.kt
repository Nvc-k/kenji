package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedule_blocks",
    indices = [Index(value = ["sort_order"], name = "idx_schedule_blocks_order")]
)
data class ScheduleBlockEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "window")
    val window: String,
    @ColumnInfo(name = "start_time_ist")
    val startTimeIst: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "pillar")
    val pillar: String,
    @ColumnInfo(name = "default_kind")
    val defaultKind: String,
    @ColumnInfo(name = "target_min")
    val targetMin: Int,
    @ColumnInfo(name = "days_mask")
    val daysMask: String,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long,
    @ColumnInfo(name = "deleted_at_ms")
    val deletedAtMs: Long? = null
)

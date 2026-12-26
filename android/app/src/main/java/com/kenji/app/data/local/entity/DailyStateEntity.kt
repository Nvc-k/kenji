package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_state")
data class DailyStateEntity(
    @PrimaryKey
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "day_mode")
    val dayMode: String,
    @ColumnInfo(name = "tier_snapshot")
    val tierSnapshot: String,
    @ColumnInfo(name = "study_phase_snapshot")
    val studyPhaseSnapshot: String,
    @ColumnInfo(name = "notes")
    val notes: String = "",
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

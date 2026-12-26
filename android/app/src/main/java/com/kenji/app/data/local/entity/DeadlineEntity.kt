package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "deadlines")
data class DeadlineEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "window_group")
    val windowGroup: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "target_date_ist")
    val targetDateIst: String,
    @ColumnInfo(name = "escalation_level")
    val escalationLevel: String,
    @ColumnInfo(name = "checklist_json")
    val checklistJson: String,
    @ColumnInfo(name = "acknowledged_at_ms")
    val acknowledgedAtMs: Long?,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

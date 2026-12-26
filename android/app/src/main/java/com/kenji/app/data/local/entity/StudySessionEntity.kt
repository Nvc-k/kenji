package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_sessions",
    indices = [Index(value = ["date", "deleted_at_ms"], name = "index_study_sessions_date")]
)
data class StudySessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "pillar")
    val pillar: String,
    @ColumnInfo(name = "subject_id")
    val subjectId: String?,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String?,
    @ColumnInfo(name = "mode")
    val mode: String,
    @ColumnInfo(name = "duration_sec")
    val durationSec: Int,
    @ColumnInfo(name = "pen_verified")
    val penVerified: Boolean,
    @ColumnInfo(name = "logged_at_ms")
    val loggedAtMs: Long = 0L,
    @ColumnInfo(name = "logged_hour_ist")
    val loggedHourIst: Int = 0,
    @ColumnInfo(name = "mode_tag")
    val modeTag: String = "NORMAL",
    @ColumnInfo(name = "custom_label")
    val customLabel: String? = null,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "scheduled_block_id")
    val scheduledBlockId: String? = null,
    @ColumnInfo(name = "log_source")
    val logSource: String = "LOG_NOW",
    @ColumnInfo(name = "time_variance_min")
    val timeVarianceMin: Int = 0,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long,
    @ColumnInfo(name = "deleted_at_ms")
    val deletedAtMs: Long?
)

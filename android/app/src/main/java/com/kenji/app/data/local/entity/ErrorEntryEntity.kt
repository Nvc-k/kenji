package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "error_entries",
    indices = [Index(value = ["status", "due_resolve_at"], name = "index_error_entries_queue")]
)
data class ErrorEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "subject_id")
    val subjectId: String,
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    @ColumnInfo(name = "prompt_ref")
    val promptRef: String,
    @ColumnInfo(name = "mistake_type")
    val mistakeType: String,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "photo_local_path")
    val photoLocalPath: String?,
    @ColumnInfo(name = "created_date_ist")
    val createdDateIst: String,
    @ColumnInfo(name = "due_resolve_at")
    val dueResolveAt: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "resolve_attempts")
    val resolveAttempts: Int,
    @ColumnInfo(name = "last_resolved_at")
    val lastResolvedAt: String?,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "mock_exams",
    indices = [Index(value = ["subject_id", "date"], name = "index_mock_exams_subject_date")]
)
data class MockExamEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "subject_id")
    val subjectId: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "duration_sec")
    val durationSec: Int,
    @ColumnInfo(name = "score")
    val score: Double,
    @ColumnInfo(name = "max_score")
    val maxScore: Double,
    @ColumnInfo(name = "paper_ref")
    val paperRef: String,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long,
    @ColumnInfo(name = "deleted_at_ms")
    val deletedAtMs: Long?
)

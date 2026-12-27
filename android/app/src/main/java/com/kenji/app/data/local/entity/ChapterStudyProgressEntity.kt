package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chapter_study_progress")
data class ChapterStudyProgressEntity(
    @PrimaryKey
    @ColumnInfo(name = "chapter_id")
    val chapterId: String,
    @ColumnInfo(name = "completed_topics_json")
    val completedTopicsJson: String,
    @ColumnInfo(name = "revision_count")
    val revisionCount: Int,
    @ColumnInfo(name = "last_revised_ms")
    val lastRevisedMs: Long?,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long,
)

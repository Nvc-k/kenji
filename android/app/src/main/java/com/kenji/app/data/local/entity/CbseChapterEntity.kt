package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cbse_chapters",
    indices = [Index(value = ["subject_id", "attack_order"], name = "index_cbse_chapters_subject_order")]
)
data class CbseChapterEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "subject_id")
    val subjectId: String,
    @ColumnInfo(name = "phase_group")
    val phaseGroup: String,
    @ColumnInfo(name = "attack_order")
    val attackOrder: Int,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "unit_weight")
    val unitWeight: Int,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

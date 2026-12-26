package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "lang_block_completions",
    indices = [Index(value = ["date", "block_key"], unique = true, name = "index_lang_block_completions_date_key")]
)
data class LangBlockCompletionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "block_key")
    val blockKey: String,
    @ColumnInfo(name = "completed")
    val completed: Boolean,
    @ColumnInfo(name = "duration_sec")
    val durationSec: Int,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

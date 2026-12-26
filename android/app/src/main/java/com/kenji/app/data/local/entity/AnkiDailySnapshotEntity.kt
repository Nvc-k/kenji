package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "anki_daily_snapshots",
    indices = [Index(value = ["date", "deck_name"], unique = true, name = "index_anki_daily_snapshots_date_deck")]
)
data class AnkiDailySnapshotEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "deck_name")
    val deckName: String,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "baseline_remaining_count")
    val baselineRemainingCount: Int?,
    @ColumnInfo(name = "latest_remaining_count")
    val latestRemainingCount: Int?,
    @ColumnInfo(name = "cp_duration_sec")
    val cpDurationSec: Int,
    @ColumnInfo(name = "manual_duration_sec")
    val manualDurationSec: Int,
    @ColumnInfo(name = "duration_sec")
    val durationSec: Int,
    @ColumnInfo(name = "new_count")
    val newCount: Int,
    @ColumnInfo(name = "review_count")
    val reviewCount: Int,
    @ColumnInfo(name = "correct_count")
    val correctCount: Int,
    @ColumnInfo(name = "lapses_count")
    val lapsesCount: Int,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

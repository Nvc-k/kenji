package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lang_config")
data class LangConfigEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = 1,
    @ColumnInfo(name = "active_phase")
    val activePhase: String,
    @ColumnInfo(name = "active_tier")
    val activeTier: String,
    @ColumnInfo(name = "total_ko_base_sec")
    val totalKoBaseSec: Long,
    @ColumnInfo(name = "total_jp_base_sec")
    val totalJpBaseSec: Long,
    @ColumnInfo(name = "brake_state")
    val brakeState: String,
    @ColumnInfo(name = "brake_last_evaluated_date")
    val brakeLastEvaluatedDate: String?,
    @ColumnInfo(name = "comeback_remaining_days")
    val comebackRemainingDays: Int,
    @ColumnInfo(name = "comeback_last_decremented_date")
    val comebackLastDecrementedDate: String?,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

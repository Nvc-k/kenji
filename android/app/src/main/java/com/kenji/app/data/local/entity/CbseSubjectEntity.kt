package com.kenji.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cbse_subjects")
data class CbseSubjectEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "practical_banked")
    val practicalBanked: Int,
    @ColumnInfo(name = "practical_max")
    val practicalMax: Int,
    @ColumnInfo(name = "theory_max")
    val theoryMax: Int,
    @ColumnInfo(name = "min_pass_theory")
    val minPassTheory: Int,
    @ColumnInfo(name = "baseline_may_2026")
    val baselineMay2026: Int,
    @ColumnInfo(name = "target_theory_min")
    val targetTheoryMin: Int,
    @ColumnInfo(name = "target_theory_max")
    val targetTheoryMax: Int,
    @ColumnInfo(name = "practical_carry_verified")
    val practicalCarryVerified: Boolean,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long
)

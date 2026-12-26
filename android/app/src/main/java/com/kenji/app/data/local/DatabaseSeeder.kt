package com.kenji.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object DatabaseSeeder {

    fun seed(db: SupportSQLiteDatabase, clock: IstClock) {
        val nowMs = clock.nowEpochMs()
        db.beginTransaction()
        try {
            for (subject in StudyCurriculumDefaults.cbseSubjects) {
                val values = ContentValues().apply {
                    put("id", subject.id.code)
                    put("name", subject.name)
                    put("practical_banked", subject.practicalBanked)
                    put("practical_max", subject.practicalMax)
                    put("theory_max", subject.theoryMax)
                    put("min_pass_theory", subject.minPassTheory)
                    put("baseline_may_2026", subject.baselineMay2026Theory)
                    put("target_theory_min", subject.targetTheoryMin)
                    put("target_theory_max", subject.targetTheoryMax)
                    put("practical_carry_verified", 0)
                    put("updated_at_ms", nowMs)
                }
                db.insert("cbse_subjects", SQLiteDatabase.CONFLICT_IGNORE, values)
            }

            for (deadline in StudyCurriculumDefaults.deadlines) {
                val values = ContentValues().apply {
                    put("id", deadline.id.value)
                    put("window_group", deadline.window.name)
                    put("title", deadline.title)
                    put("target_date_ist", deadline.targetDateIst.iso)
                    put("escalation_level", DeadlineSeverity.NONE.name)
                    put("checklist_json", Json.encodeToString(deadline.mandatoryChecklist))
                    putNull("acknowledged_at_ms")
                    put("updated_at_ms", nowMs)
                }
                db.insert("deadlines", SQLiteDatabase.CONFLICT_IGNORE, values)
            }

            val langConfigValues = ContentValues().apply {
                put("id", 1)
                put("active_phase", LanguagePhase.KO_P1.name)
                put("active_tier", ScheduleTier.TIER_2_PRE_JOB.name)
                put("total_ko_base_sec", 0L)
                put("total_jp_base_sec", 0L)
                put("brake_state", AnkiBrakeState.NORMAL_CARDS.name)
                putNull("brake_last_evaluated_date")
                put("comeback_remaining_days", 0)
                putNull("comeback_last_decremented_date")
                put("updated_at_ms", nowMs)
            }
            db.insert("lang_config", SQLiteDatabase.CONFLICT_IGNORE, langConfigValues)

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

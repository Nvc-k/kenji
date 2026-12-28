package com.kenji.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kenji.domain.engine.StudyCurriculumDefaults
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object DatabaseSeeder {

    @Volatile
    private var chaptersSeededChecked = false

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

            seedScheduleBlocks(db, nowMs)
            insertCbseChapters(db, nowMs)

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun seedCbseChaptersIfEmpty(db: SupportSQLiteDatabase, clock: IstClock) {
        if (chaptersSeededChecked) return
        val count = db.query("SELECT COUNT(*) FROM cbse_chapters").use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
        if (count > 0L) {
            chaptersSeededChecked = true
            return
        }

        val nowMs = clock.nowEpochMs()
        db.beginTransaction()
        try {
            insertCbseChapters(db, nowMs)
            db.setTransactionSuccessful()
            chaptersSeededChecked = true
        } finally {
            db.endTransaction()
        }
    }

    private fun insertCbseChapters(db: SupportSQLiteDatabase, nowMs: Long) {
        for (chapter in StudyCurriculumDefaults.cbseChapters) {
            val values = ContentValues().apply {
                put("id", chapter.id)
                put("subject_id", chapter.subjectId.code)
                put("phase_group", chapter.phaseGroup.name)
                put("attack_order", chapter.attackOrder)
                put("title", chapter.title)
                put("unit_weight", chapter.unitWeight)
                put("status", ChapterStatus.NOT_STARTED.name)
                put("updated_at_ms", nowMs)
            }
            db.insert("cbse_chapters", SQLiteDatabase.CONFLICT_IGNORE, values)
        }
    }

    fun seedScheduleBlocks(db: SupportSQLiteDatabase, nowMs: Long) {
        data class SeedBlock(
            val id: String,
            val window: String,
            val startTimeIst: String,
            val title: String,
            val pillar: String,
            val defaultKind: String,
            val targetMin: Int,
            val daysMask: String,
            val sortOrder: Int
        )

        val blocks = listOf(
            SeedBlock("sched_morning_anki", "MORNING", "07:00", "Morning Korean Anki", "LANGUAGE", "ANKI", 12, "ALL", 10),
            SeedBlock("sched_walks_audio", "MORNING", "08:30", "Walks / Commute Audio", "LANGUAGE", "IMMERSION", 55, "ALL", 20),
            SeedBlock("sched_wknd_am", "MORNING", "09:30", "Weekend Grammar & CI (AM)", "LANGUAGE", "IMMERSION", 45, "WEEKEND", 25),
            SeedBlock("sched_midday_cbse", "MIDDAY", "11:00", "CBSE Core", "CBSE", "SOLVE_PEN", 80, "ALL", 30),
            SeedBlock("sched_lunch_reading", "MIDDAY", "13:30", "Lunch Audio-First Reading", "LANGUAGE", "READING", 20, "WEEKDAY", 40),
            SeedBlock("sched_evening_pc", "EVENING", "17:30", "Evening PC Immersion", "LANGUAGE", "IMMERSION", 30, "WEEKDAY", 50),
            SeedBlock("sched_wknd_pm", "EVENING", "17:30", "Weekend Mined Cards & CI (PM)", "LANGUAGE", "OUTPUT", 50, "WEEKEND", 55),
            SeedBlock("sched_night_anki", "NIGHT", "21:30", "Pre-Sleep Anki Wrap", "LANGUAGE", "ANKI", 10, "ALL", 60)
        )

        for (b in blocks) {
            val values = ContentValues().apply {
                put("id", b.id)
                put("window", b.window)
                put("start_time_ist", b.startTimeIst)
                put("title", b.title)
                put("pillar", b.pillar)
                put("default_kind", b.defaultKind)
                put("target_min", b.targetMin)
                put("days_mask", b.daysMask)
                put("is_enabled", 1)
                put("sort_order", b.sortOrder)
                put("updated_at_ms", nowMs)
                putNull("deleted_at_ms")
            }
            db.insert("schedule_blocks", SQLiteDatabase.CONFLICT_IGNORE, values)
        }
    }
}

package com.kenji.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kenji.app.data.local.dao.AnkiDailySnapshotDao
import com.kenji.app.data.local.dao.CbseChapterDao
import com.kenji.app.data.local.dao.CbseSubjectDao
import com.kenji.app.data.local.dao.ChapterStudyProgressDao
import com.kenji.app.data.local.dao.DailyStateDao
import com.kenji.app.data.local.dao.DeadlineDao
import com.kenji.app.data.local.dao.ErrorEntryDao
import com.kenji.app.data.local.dao.LangBlockCompletionDao
import com.kenji.app.data.local.dao.LangConfigDao
import com.kenji.app.data.local.dao.MockExamDao
import com.kenji.app.data.local.dao.ProgressDao
import com.kenji.app.data.local.dao.ScheduleBlockDao
import com.kenji.app.data.local.dao.StudySessionDao
import com.kenji.app.data.local.dao.SyncConflictLogDao
import com.kenji.app.data.local.dao.SyncOutboxDao
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.ChapterStudyProgressEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.local.entity.SyncOutboxEntity
import com.kenji.app.data.local.view.DailyPillarAggregateView
import com.kenji.app.data.local.view.DailySubjectPenScreenView
import com.kenji.domain.model.IstClock

@Database(
    entities = [
        DailyStateEntity::class,
        StudySessionEntity::class,
        CbseSubjectEntity::class,
        CbseChapterEntity::class,
        ChapterStudyProgressEntity::class,
        MockExamEntity::class,
        ErrorEntryEntity::class,
        AnkiDailySnapshotEntity::class,
        LangConfigEntity::class,
        LangBlockCompletionEntity::class,
        DeadlineEntity::class,
        ScheduleBlockEntity::class,
        SyncOutboxEntity::class,
        SyncConflictLogEntity::class
    ],
    views = [
        DailyPillarAggregateView::class,
        DailySubjectPenScreenView::class
    ],
    version = 4,
    exportSchema = true
)
abstract class KenjiDatabase : RoomDatabase() {
    abstract fun dailyStateDao(): DailyStateDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun cbseSubjectDao(): CbseSubjectDao
    abstract fun cbseChapterDao(): CbseChapterDao
    abstract fun chapterStudyProgressDao(): ChapterStudyProgressDao
    abstract fun mockExamDao(): MockExamDao
    abstract fun errorEntryDao(): ErrorEntryDao
    abstract fun ankiDailySnapshotDao(): AnkiDailySnapshotDao
    abstract fun langConfigDao(): LangConfigDao
    abstract fun langBlockCompletionDao(): LangBlockCompletionDao
    abstract fun deadlineDao(): DeadlineDao
    abstract fun progressDao(): ProgressDao
    abstract fun scheduleBlockDao(): ScheduleBlockDao
    abstract fun syncOutboxDao(): SyncOutboxDao
    abstract fun syncConflictLogDao(): SyncConflictLogDao

    companion object {
        const val DATABASE_NAME = "kenji_v2.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN logged_at_ms INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN logged_hour_ist INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN mode_tag TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN custom_label TEXT")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN scheduled_block_id TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS schedule_blocks (
                        id TEXT PRIMARY KEY NOT NULL,
                        window TEXT NOT NULL,
                        start_time_ist TEXT NOT NULL,
                        title TEXT NOT NULL,
                        pillar TEXT NOT NULL,
                        default_kind TEXT NOT NULL,
                        target_min INTEGER NOT NULL,
                        days_mask TEXT NOT NULL,
                        is_enabled INTEGER NOT NULL,
                        sort_order INTEGER NOT NULL,
                        updated_at_ms INTEGER NOT NULL,
                        deleted_at_ms INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS idx_schedule_blocks_order ON schedule_blocks (sort_order)")
                DatabaseSeeder.seedScheduleBlocks(db, System.currentTimeMillis())
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN log_source TEXT NOT NULL DEFAULT 'LOG_NOW'")
                db.execSQL("ALTER TABLE study_sessions ADD COLUMN time_variance_min INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chapter_study_progress (
                        chapter_id TEXT PRIMARY KEY NOT NULL,
                        completed_topics_json TEXT NOT NULL,
                        revision_count INTEGER NOT NULL,
                        last_revised_ms INTEGER,
                        updated_at_ms INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun create(context: Context, clock: IstClock): KenjiDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                KenjiDatabase::class.java,
                DATABASE_NAME
            )
                // Zero fallbackToDestructiveMigration(): every future schema change requires an explicit Migration(n, n+1).
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        DatabaseSeeder.seed(db, clock)
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        DatabaseSeeder.seedCbseChaptersIfEmpty(db, clock)
                    }
                })
                .build()
        }
    }
}

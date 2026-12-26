package com.kenji.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kenji.app.data.local.dao.AnkiDailySnapshotDao
import com.kenji.app.data.local.dao.CbseChapterDao
import com.kenji.app.data.local.dao.CbseSubjectDao
import com.kenji.app.data.local.dao.DailyStateDao
import com.kenji.app.data.local.dao.DeadlineDao
import com.kenji.app.data.local.dao.ErrorEntryDao
import com.kenji.app.data.local.dao.LangBlockCompletionDao
import com.kenji.app.data.local.dao.LangConfigDao
import com.kenji.app.data.local.dao.MockExamDao
import com.kenji.app.data.local.dao.ProgressDao
import com.kenji.app.data.local.dao.StudySessionDao
import com.kenji.app.data.local.dao.SyncConflictLogDao
import com.kenji.app.data.local.dao.SyncOutboxDao
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.DailyStateEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import com.kenji.app.data.local.entity.MockExamEntity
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
        MockExamEntity::class,
        ErrorEntryEntity::class,
        AnkiDailySnapshotEntity::class,
        LangConfigEntity::class,
        LangBlockCompletionEntity::class,
        DeadlineEntity::class,
        SyncOutboxEntity::class,
        SyncConflictLogEntity::class
    ],
    views = [
        DailyPillarAggregateView::class,
        DailySubjectPenScreenView::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KenjiDatabase : RoomDatabase() {
    abstract fun dailyStateDao(): DailyStateDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun cbseSubjectDao(): CbseSubjectDao
    abstract fun cbseChapterDao(): CbseChapterDao
    abstract fun mockExamDao(): MockExamDao
    abstract fun errorEntryDao(): ErrorEntryDao
    abstract fun ankiDailySnapshotDao(): AnkiDailySnapshotDao
    abstract fun langConfigDao(): LangConfigDao
    abstract fun langBlockCompletionDao(): LangBlockCompletionDao
    abstract fun deadlineDao(): DeadlineDao
    abstract fun progressDao(): ProgressDao
    abstract fun syncOutboxDao(): SyncOutboxDao
    abstract fun syncConflictLogDao(): SyncConflictLogDao

    companion object {
        const val DATABASE_NAME = "kenji_v2.db"

        fun create(context: Context, clock: IstClock): KenjiDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                KenjiDatabase::class.java,
                DATABASE_NAME
            )
                // Zero fallbackToDestructiveMigration(): every future schema change requires an explicit Migration(n, n+1).
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        DatabaseSeeder.seed(db, clock)
                    }
                })
                .build()
        }
    }
}

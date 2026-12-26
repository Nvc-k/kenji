package com.kenji.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DailyLogEntity::class,
        LogItemEntity::class,
        ExtraEntity::class,
        PendingMutationEntity::class,
        ErrorEntryEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class KenjiDatabase : RoomDatabase() {
    abstract fun kenjiDao(): KenjiDao

    companion object {
        @Volatile
        private var INSTANCE: KenjiDatabase? = null

        fun getInstance(context: Context): KenjiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KenjiDatabase::class.java,
                    "kenji.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

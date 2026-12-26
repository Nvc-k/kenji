package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.app.data.local.entity.DeadlineEntity
import com.kenji.app.data.local.entity.LangBlockCompletionEntity
import com.kenji.app.data.local.entity.LangConfigEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnkiDailySnapshotDao {
    @Query("SELECT * FROM anki_daily_snapshots WHERE date = :date ORDER BY deck_name ASC")
    fun observeByDate(date: String): Flow<List<AnkiDailySnapshotEntity>>

    @Query("SELECT * FROM anki_daily_snapshots WHERE date = :date ORDER BY deck_name ASC")
    suspend fun getByDate(date: String): List<AnkiDailySnapshotEntity>

    @Query("SELECT * FROM anki_daily_snapshots WHERE date = :date AND deck_name = :deckName LIMIT 1")
    suspend fun getByDateAndDeck(date: String, deckName: String): AnkiDailySnapshotEntity?

    @Query("SELECT * FROM anki_daily_snapshots WHERE date BETWEEN :fromDate AND :toDate")
    suspend fun getRange(fromDate: String, toDate: String): List<AnkiDailySnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AnkiDailySnapshotEntity)
}

@Dao
interface LangConfigDao {
    @Query("SELECT * FROM lang_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<LangConfigEntity?>

    @Query("SELECT * FROM lang_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): LangConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LangConfigEntity)
}

@Dao
interface LangBlockCompletionDao {
    @Query("SELECT * FROM lang_block_completions WHERE date = :date ORDER BY block_key ASC")
    fun observeByDate(date: String): Flow<List<LangBlockCompletionEntity>>

    @Query("SELECT * FROM lang_block_completions WHERE date = :date AND block_key = :blockKey LIMIT 1")
    suspend fun getByDateAndKey(date: String, blockKey: String): LangBlockCompletionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LangBlockCompletionEntity)
}

@Dao
interface DeadlineDao {
    @Query("SELECT * FROM deadlines ORDER BY target_date_ist ASC")
    fun observeAll(): Flow<List<DeadlineEntity>>

    @Query("SELECT * FROM deadlines ORDER BY target_date_ist ASC")
    suspend fun getAll(): List<DeadlineEntity>

    @Query("SELECT * FROM deadlines WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DeadlineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DeadlineEntity)
}

package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.DailyStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyStateDao {
    @Query("SELECT * FROM daily_state WHERE date = :date LIMIT 1")
    fun observeByDate(date: String): Flow<DailyStateEntity?>

    @Query("SELECT * FROM daily_state WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): DailyStateEntity?

    @Query("SELECT * FROM daily_state WHERE date BETWEEN :fromDate AND :toDate ORDER BY date ASC")
    suspend fun getRange(fromDate: String, toDate: String): List<DailyStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyStateEntity)
}

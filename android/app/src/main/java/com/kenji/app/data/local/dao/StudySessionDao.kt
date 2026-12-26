package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.StudySessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions WHERE date = :date AND deleted_at_ms IS NULL ORDER BY created_at_ms DESC")
    fun observeByDate(date: String): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE date = :date AND deleted_at_ms IS NULL ORDER BY created_at_ms ASC")
    suspend fun getByDate(date: String): List<StudySessionEntity>

    @Query("SELECT * FROM study_sessions WHERE date BETWEEN :fromDate AND :toDate AND deleted_at_ms IS NULL")
    suspend fun getRange(fromDate: String, toDate: String): List<StudySessionEntity>

    @Query("SELECT * FROM study_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StudySessionEntity?

    @Query("SELECT COALESCE(SUM(duration_sec), 0) FROM study_sessions WHERE date = :date AND deleted_at_ms IS NULL")
    suspend fun getTotalDurationSecForDate(date: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudySessionEntity)
}

package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.ErrorEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Intentionally has NO delete() method: Error Notebook entries can only transition
 * to MASTERED or ARCHIVED_DELETED_SYLLABUS via upsert.
 */
@Dao
interface ErrorEntryDao {
    @Query(
        """
        SELECT * FROM error_entries
        WHERE status = 'PENDING_RESOLVE' AND due_resolve_at <= :todayIst
        ORDER BY due_resolve_at ASC, updated_at_ms ASC
        """
    )
    fun observeDueToday(todayIst: String): Flow<List<ErrorEntryEntity>>

    @Query(
        """
        SELECT * FROM error_entries
        WHERE status = 'PENDING_RESOLVE' AND due_resolve_at > :todayIst
        ORDER BY due_resolve_at ASC
        """
    )
    fun observeUpcoming(todayIst: String): Flow<List<ErrorEntryEntity>>

    @Query("SELECT * FROM error_entries WHERE status = 'MASTERED' ORDER BY last_resolved_at DESC")
    fun observeMastered(): Flow<List<ErrorEntryEntity>>

    @Query("SELECT COUNT(*) FROM error_entries WHERE status = 'PENDING_RESOLVE' AND due_resolve_at <= :todayIst")
    fun observeDueCount(todayIst: String): Flow<Int>

    @Query("SELECT * FROM error_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ErrorEntryEntity?

    @Query("SELECT * FROM error_entries WHERE chapter_id = :chapterId AND status = 'PENDING_RESOLVE'")
    suspend fun getPendingByChapter(chapterId: String): List<ErrorEntryEntity>

    @Query("SELECT * FROM error_entries ORDER BY created_date_ist ASC")
    suspend fun getAll(): List<ErrorEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ErrorEntryEntity)
}

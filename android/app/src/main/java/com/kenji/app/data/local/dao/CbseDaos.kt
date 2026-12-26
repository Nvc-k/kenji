package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.MockExamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CbseSubjectDao {
    @Query("SELECT * FROM cbse_subjects ORDER BY id ASC")
    fun observeAll(): Flow<List<CbseSubjectEntity>>

    @Query("SELECT * FROM cbse_subjects ORDER BY id ASC")
    suspend fun getAll(): List<CbseSubjectEntity>

    @Query("SELECT * FROM cbse_subjects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CbseSubjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CbseSubjectEntity)
}

@Dao
interface CbseChapterDao {
    @Query("SELECT * FROM cbse_chapters WHERE subject_id = :subjectId ORDER BY attack_order ASC")
    fun observeBySubject(subjectId: String): Flow<List<CbseChapterEntity>>

    @Query("SELECT * FROM cbse_chapters ORDER BY subject_id ASC, attack_order ASC")
    fun observeAll(): Flow<List<CbseChapterEntity>>

    @Query("SELECT * FROM cbse_chapters WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CbseChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CbseChapterEntity)
}

@Dao
interface MockExamDao {
    @Query("SELECT * FROM mock_exams WHERE subject_id = :subjectId AND deleted_at_ms IS NULL ORDER BY date DESC")
    fun observeBySubject(subjectId: String): Flow<List<MockExamEntity>>

    @Query("SELECT * FROM mock_exams WHERE deleted_at_ms IS NULL ORDER BY date DESC")
    fun observeAll(): Flow<List<MockExamEntity>>

    @Query("SELECT * FROM mock_exams WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MockExamEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MockExamEntity)
}

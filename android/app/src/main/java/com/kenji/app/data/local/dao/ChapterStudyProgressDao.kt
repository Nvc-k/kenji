package com.kenji.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.ChapterStudyProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterStudyProgressDao {
    @Query("SELECT * FROM chapter_study_progress")
    fun observeAll(): Flow<List<ChapterStudyProgressEntity>>

    @Query("SELECT * FROM chapter_study_progress WHERE chapter_id = :chapterId LIMIT 1")
    suspend fun getById(chapterId: String): ChapterStudyProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChapterStudyProgressEntity)
}

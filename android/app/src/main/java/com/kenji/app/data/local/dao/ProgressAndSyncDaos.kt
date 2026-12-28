package com.kenji.app.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.local.entity.SyncOutboxEntity
import kotlinx.coroutines.flow.Flow

data class PillarTotalRow(
    @ColumnInfo(name = "pillar") val pillar: String,
    @ColumnInfo(name = "total_sec") val totalSec: Int
)

data class PenScreenRatioRow(
    @ColumnInfo(name = "video_sec") val videoSec: Int,
    @ColumnInfo(name = "solve_sec") val solveSec: Int
)

data class SubjectMockTrendRow(
    @ColumnInfo(name = "subject_id") val subjectId: String,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "score") val score: Double,
    @ColumnInfo(name = "max_score") val maxScore: Double
)

data class CalendarDaySummary(
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "total_sec") val totalSec: Int
)

@Dao
interface ProgressDao {
    @Query(
        """
        SELECT pillar, COALESCE(SUM(total_sec), 0) AS total_sec
        FROM daily_pillar_aggregate
        WHERE date BETWEEN :fromDate AND :toDate
        GROUP BY pillar
        """
    )
    fun observePillarTotals(fromDate: String, toDate: String): Flow<List<PillarTotalRow>>

    @Query(
        """
        SELECT
            COALESCE(SUM(video_sec), 0) AS video_sec,
            COALESCE(SUM(solve_sec), 0) AS solve_sec
        FROM daily_subject_pen_screen
        WHERE date BETWEEN :fromDate AND :toDate
        """
    )
    fun observePenScreenRatio(fromDate: String, toDate: String): Flow<PenScreenRatioRow>

    @Query(
        """
        SELECT subject_id, date, score, max_score
        FROM mock_exams
        WHERE deleted_at_ms IS NULL
        ORDER BY subject_id ASC, date ASC
        """
    )
    fun observeMockTrends(): Flow<List<SubjectMockTrendRow>>

    @Query(
        """
        SELECT date, COALESCE(SUM(total_sec), 0) AS total_sec
        FROM daily_pillar_aggregate
        WHERE date LIKE :monthPrefix || '%'
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeCalendarHeatmap(monthPrefix: String): Flow<List<CalendarDaySummary>>

    @Query(
        """
        SELECT date, COALESCE(SUM(total_sec), 0) AS total_sec
        FROM daily_pillar_aggregate
        WHERE date BETWEEN :fromDate AND :toDate
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeDailyTotals(fromDate: String, toDate: String): Flow<List<CalendarDaySummary>>
}

@Dao
interface SyncOutboxDao {
    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE status IN ('PENDING', 'FAILED')
        ORDER BY created_at_ms ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingBatch(limit: Int = 50): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status IN ('PENDING', 'FAILED', 'IN_FLIGHT')")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status = 'FAILED_TERMINAL'")
    fun observeTerminalFailureCount(): Flow<Int>

    @Query("SELECT * FROM sync_outbox WHERE status = 'FAILED_TERMINAL' ORDER BY created_at_ms DESC")
    fun observeTerminalFailures(): Flow<List<SyncOutboxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SyncOutboxEntity)

    @Query("UPDATE sync_outbox SET status = :status, last_error = :lastError, retry_count = :retryCount WHERE client_mutation_id = :id")
    suspend fun updateStatus(id: String, status: String, retryCount: Int, lastError: String?)

    @Query("DELETE FROM sync_outbox WHERE client_mutation_id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SyncConflictLogDao {
    @Query("SELECT * FROM sync_conflict_log ORDER BY occurred_at_ms DESC LIMIT 100")
    fun observeRecent(): Flow<List<SyncConflictLogEntity>>

    @Query("SELECT COUNT(*) FROM sync_conflict_log")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SyncConflictLogEntity)

    @Query("DELETE FROM sync_conflict_log WHERE id = :id")
    suspend fun dismissById(id: String)

    @Query("DELETE FROM sync_conflict_log")
    suspend fun clearAll()
}

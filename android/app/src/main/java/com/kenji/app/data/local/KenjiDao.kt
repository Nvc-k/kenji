package com.kenji.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface KenjiDao {
    @Transaction
    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    fun observeAllLogs(): Flow<List<DailyLogWithDetails>>

    @Transaction
    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    suspend fun getLogByDate(date: String): DailyLogWithDetails?

    @Transaction
    @Query("SELECT * FROM daily_logs ORDER BY date ASC")
    suspend fun getAllLogsOnce(): List<DailyLogWithDetails>

    @Upsert
    suspend fun upsertLog(log: DailyLogEntity)

    @Upsert
    suspend fun upsertItems(items: List<LogItemEntity>)

    @Upsert
    suspend fun upsertExtras(extras: List<ExtraEntity>)

    @Query("DELETE FROM log_items WHERE date = :date")
    suspend fun deleteItemsForDate(date: String)

    @Transaction
    suspend fun saveLogWithDetails(
        log: DailyLogEntity,
        items: List<LogItemEntity>,
        extras: List<ExtraEntity>,
    ) {
        upsertLog(log)
        deleteItemsForDate(log.date)
        upsertItems(items)
        if (extras.isNotEmpty()) {
            upsertExtras(extras)
        }
    }

    @Upsert
    suspend fun upsertPendingMutation(mutation: PendingMutationEntity)

    @Query("SELECT * FROM pending_mutations ORDER BY createdAt ASC")
    suspend fun getPendingMutations(): List<PendingMutationEntity>

    @Query("SELECT COUNT(*) FROM pending_mutations")
    fun observePendingCount(): Flow<Int>

    @Query("DELETE FROM pending_mutations WHERE mutationId IN (:ids)")
    suspend fun deletePendingMutations(ids: List<String>)
}

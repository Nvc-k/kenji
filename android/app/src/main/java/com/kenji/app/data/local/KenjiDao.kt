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

    @Query("SELECT * FROM error_entries WHERE kind = 'study_mistake' AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeStudyMistakes(): Flow<List<ErrorEntryEntity>>

    @Query("SELECT * FROM error_entries WHERE kind = 'app_error' AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeAppErrors(): Flow<List<ErrorEntryEntity>>

    @Query("SELECT * FROM error_entries WHERE kind = 'study_mistake' AND isDeleted = 0 ORDER BY createdAt ASC")
    suspend fun getActiveStudyMistakesOnce(): List<ErrorEntryEntity>

    @Query("SELECT * FROM error_entries WHERE kind = 'study_mistake' AND pendingSync = 1 ORDER BY updatedAt ASC")
    suspend fun getPendingErrorEntries(): List<ErrorEntryEntity>

    @Query("SELECT COUNT(*) FROM error_entries WHERE kind = 'study_mistake' AND pendingSync = 1")
    fun observePendingErrorCount(): Flow<Int>

    @Upsert
    suspend fun upsertErrorEntry(entry: ErrorEntryEntity)

    @Upsert
    suspend fun upsertErrorEntries(entries: List<ErrorEntryEntity>)

    @Query("UPDATE error_entries SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markErrorEntriesSynced(ids: List<String>)

    @Query("UPDATE error_entries SET isDeleted = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun softDeleteStudyMistake(id: String, updatedAt: Long)

    @Query("DELETE FROM error_entries WHERE kind = 'app_error'")
    suspend fun clearAppErrors()
}

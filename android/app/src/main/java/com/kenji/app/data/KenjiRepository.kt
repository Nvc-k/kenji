package com.kenji.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.kenji.app.BuildConfig
import com.kenji.app.data.local.AppSettings
import com.kenji.app.data.local.ErrorEntryEntity
import com.kenji.app.data.local.KenjiDatabase
import com.kenji.app.data.local.PendingMutationEntity
import com.kenji.app.data.local.SettingsDataStore
import com.kenji.app.data.local.toDomain
import com.kenji.app.data.local.toEntity
import com.kenji.app.data.remote.KenjiApiClient
import com.kenji.app.data.remote.SyncMutationDto
import com.kenji.app.data.remote.SyncPushRequest
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.ErrorEntry
import com.kenji.app.domain.RollupEngine
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.ScheduleTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.UUID

sealed class SyncResult {
    data class Success(val pushed: Int, val pulled: Int, val conflicts: Int = 0) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class KenjiRepository(private val context: Context) {
    private val db = KenjiDatabase.getInstance(context)
    private val dao = db.kenjiDao()
    val settingsStore = SettingsDataStore(context)
    private val apiClient = KenjiApiClient()

    val allLogsFlow: Flow<List<DailyLog>> = dao.observeAllLogs().map { list ->
        list.map { it.toDomain() }
    }

    val studyMistakesFlow: Flow<List<ErrorEntry>> = dao.observeStudyMistakes().map { list ->
        list.map { it.toDomain() }
    }

    val appErrorsFlow: Flow<List<ErrorEntry>> = dao.observeAppErrors().map { list ->
        list.map { it.toDomain() }
    }

    val pendingCountFlow: Flow<Int> = combine(
        dao.observePendingCount(),
        dao.observePendingErrorCount(),
    ) { logsPending, errorsPending -> logsPending + errorsPending }

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun getOrCreateTodayLog(dateKey: String, settings: AppSettings): DailyLog = withContext(Dispatchers.IO) {
        val existing = dao.getLogByDate(dateKey)?.toDomain()
        if (existing != null) return@withContext existing

        val fresh = DailyLog(
            date = dateKey,
            dayType = SchedulePresets.getDayType(dateKey),
            scheduleTier = settings.scheduleTier,
            dayMode = DayMode.NORMAL,
            activeLang = settings.activeLang,
            energy = 3,
            note = null,
            version = 1,
            syncSeq = 0L,
            items = SchedulePresets.getPlannedItems(dateKey, settings.scheduleTier, settings.activeLang),
            extras = emptyList(),
        )
        dao.saveLogWithDetails(
            log = fresh.toEntity(),
            items = fresh.items.map { it.toEntity(fresh.date) },
            extras = emptyList(),
        )
        fresh
    }

    suspend fun saveAndEnqueue(log: DailyLog) = withContext(Dispatchers.IO) {
        val nextVersion = log.version + 1
        val updated = log.copy(version = nextVersion)
        dao.saveLogWithDetails(
            log = updated.toEntity(),
            items = updated.items.map { it.toEntity(updated.date) },
            extras = updated.extras.map { it.toEntity(updated.date) },
        )

        val mutation = SyncMutationDto(
            mutationId = UUID.randomUUID().toString(),
            date = updated.date,
            version = updated.version,
            dayType = updated.dayType,
            scheduleTier = updated.scheduleTier,
            dayMode = updated.dayMode,
            activeLang = updated.activeLang,
            energy = updated.energy,
            note = updated.note,
            items = updated.items,
            extras = updated.extras,
        )
        val payload = apiClient.json.encodeToString(mutation)
        dao.upsertPendingMutation(
            PendingMutationEntity(
                mutationId = mutation.mutationId,
                date = updated.date,
                payloadJson = payload,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun addStudyMistake(
        category: String,
        title: String,
        detail: String,
        fixRule: String,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = ErrorEntryEntity(
            id = UUID.randomUUID().toString(),
            kind = "study_mistake",
            category = category,
            title = title.trim(),
            detail = detail.trim(),
            fixRule = fixRule.trim(),
            createdAt = now,
            updatedAt = now,
            isDeleted = false,
            pendingSync = true,
        )
        dao.upsertErrorEntry(entity)
    }

    suspend fun deleteStudyMistake(id: String) = withContext(Dispatchers.IO) {
        dao.softDeleteStudyMistake(id = id, updatedAt = System.currentTimeMillis())
    }

    suspend fun clearAppErrors() = withContext(Dispatchers.IO) {
        dao.clearAppErrors()
    }

    suspend fun logAppError(
        category: String,
        title: String,
        detail: String,
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.upsertErrorEntry(
            ErrorEntryEntity(
                id = UUID.randomUUID().toString(),
                kind = "app_error",
                category = category,
                title = title,
                detail = detail,
                fixRule = "",
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = false,
            ),
        )
    }

    suspend fun syncNow(): SyncResult = withContext(Dispatchers.IO) {
        val settings = settingsStore.settingsFlow.first()
        if (settings.apiUrl.isBlank() || settings.apiKey.isBlank()) {
            val msg = "API URL or Bearer Key not configured"
            logAppError("SYNC", "Sync skipped", msg)
            return@withContext SyncResult.Error(msg)
        }

        val pending = dao.getPendingMutations()
        val pendingErrors = dao.getPendingErrorEntries()
        var pushedCount = 0
        var conflictCount = 0

        if (pending.isNotEmpty() || pendingErrors.isNotEmpty()) {
            val dtos = pending.mapNotNull { entity ->
                runCatching { apiClient.json.decodeFromString<SyncMutationDto>(entity.payloadJson) }.getOrNull()
            }
            val errorDtos = pendingErrors.map { it.toDomain() }
            if (dtos.isNotEmpty() || errorDtos.isNotEmpty()) {
                val pushRes = apiClient.push(
                    apiUrl = settings.apiUrl,
                    apiKey = settings.apiKey,
                    request = SyncPushRequest(mutations = dtos, errorEntries = errorDtos),
                )
                val body = pushRes.getOrElse { err ->
                    val msg = err.message ?: "Push failed"
                    logAppError("SYNC", "Sync push failed", msg)
                    return@withContext SyncResult.Error(msg)
                }
                val ackedIds = body.results
                    .filter { it.status == "applied" || it.status == "duplicate" }
                    .map { it.mutationId }
                val conflictIds = body.results
                    .filter { it.status == "conflict" }
                    .map { it.mutationId }
                conflictCount = conflictIds.size
                val toDelete = ackedIds + conflictIds
                if (toDelete.isNotEmpty()) {
                    dao.deletePendingMutations(toDelete)
                    pushedCount = ackedIds.size
                }
                if (pendingErrors.isNotEmpty()) {
                    dao.markErrorEntriesSynced(pendingErrors.map { it.id })
                    pushedCount += pendingErrors.size
                }
            }
        }

        val pullRes = apiClient.pull(settings.apiUrl, settings.apiKey, settings.syncCursor)
        val pullBody = pullRes.getOrElse { err ->
            val msg = err.message ?: "Pull failed"
            logAppError("SYNC", "Sync pull failed", msg)
            return@withContext SyncResult.Error(msg)
        }

        for (remote in pullBody.logs) {
            val domain = DailyLog(
                date = remote.date,
                dayType = remote.dayType ?: SchedulePresets.getDayType(remote.date),
                scheduleTier = remote.scheduleTier ?: ScheduleTier.TIER_2_OPEN,
                dayMode = remote.dayMode ?: DayMode.NORMAL,
                activeLang = remote.activeLang ?: ActiveLang.KO,
                energy = remote.energy ?: 3,
                note = remote.note,
                version = remote.version,
                syncSeq = remote.syncSeq,
                items = remote.items,
                extras = remote.extras,
            )
            dao.saveLogWithDetails(
                log = domain.toEntity(),
                items = domain.items.map { it.toEntity(domain.date) },
                extras = domain.extras.map { it.toEntity(domain.date) },
            )
        }

        if (pullBody.errorEntries.isNotEmpty()) {
            dao.upsertErrorEntries(pullBody.errorEntries.map { it.toEntity(pendingSync = false) })
        }

        if (pullBody.cursor > settings.syncCursor) {
            settingsStore.updateSettings(syncCursor = pullBody.cursor)
        }

        SyncResult.Success(
            pushed = pushedCount,
            pulled = pullBody.logs.size + pullBody.errorEntries.size,
            conflicts = conflictCount,
        )
    }

    suspend fun exportJsonlToUri(): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val logs = dao.getAllLogsOnce().map { it.toDomain() }
            val mistakes = dao.getActiveStudyMistakesOnce().map { it.toDomain() }
            val lines = buildList {
                logs.forEach { add(RollupEngine.toJsonlLine(it)) }
                mistakes.forEach { add(RollupEngine.errorToJsonlLine(it)) }
            }
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "life_log.jsonl")
            file.writeText(lines.joinToString("\n"))
            FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
        }
    }
}

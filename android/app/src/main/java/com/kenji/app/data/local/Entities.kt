package com.kenji.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.CbseSubject
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.DayType
import com.kenji.app.domain.ErrorEntry
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.ScheduleTier
import com.kenji.app.domain.SkipReason

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
    @PrimaryKey val date: String,
    val dayType: String,
    val scheduleTier: String,
    val dayMode: String,
    val activeLang: String,
    val energy: Int,
    val note: String?,
    val version: Int,
    val syncSeq: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "log_items",
    primaryKeys = ["date", "itemKey"],
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["date"],
            childColumns = ["date"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("date")],
)
data class LogItemEntity(
    val date: String,
    val itemKey: String,
    val pillar: String,
    val status: String,
    val targetMin: Int,
    val actualMin: Int,
    val skipReason: String?,
    val lang: String?,
    val newCards: Int?,
    val deck: String?,
    val reviewed: Int?,
    val correct: Int?,
    val loggedAt: String?,
    val subject: String?,
    val problems: Int?,
    val project: String?,
    val gitCommit: Boolean?,
)

@Entity(
    tableName = "extras",
    foreignKeys = [
        ForeignKey(
            entity = DailyLogEntity::class,
            parentColumns = ["date"],
            childColumns = ["date"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("date")],
)
data class ExtraEntity(
    @PrimaryKey val id: String,
    val date: String,
    val pillar: String,
    val label: String,
    val min: Int,
    val lang: String?,
    val isDeleted: Boolean,
)

@Entity(tableName = "pending_mutations")
data class PendingMutationEntity(
    @PrimaryKey val mutationId: String,
    val date: String,
    val payloadJson: String,
    val createdAt: Long,
)

@Entity(tableName = "error_entries")
data class ErrorEntryEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val category: String,
    val title: String,
    val detail: String,
    val fixRule: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false,
)

data class DailyLogWithDetails(
    @Embedded val log: DailyLogEntity,
    @Relation(parentColumn = "date", entityColumn = "date")
    val items: List<LogItemEntity>,
    @Relation(parentColumn = "date", entityColumn = "date")
    val extras: List<ExtraEntity>,
)

fun DailyLogWithDetails.toDomain(): DailyLog = DailyLog(
    date = log.date,
    dayType = enumValueOr(DayType.WEEKDAY) { DayType.valueOf(log.dayType) },
    scheduleTier = enumValueOr(ScheduleTier.TIER_2_OPEN) { ScheduleTier.valueOf(log.scheduleTier) },
    dayMode = enumValueOr(DayMode.NORMAL) { DayMode.valueOf(log.dayMode) },
    activeLang = enumValueOr(ActiveLang.KO) { ActiveLang.valueOf(log.activeLang) },
    energy = log.energy,
    note = log.note,
    version = log.version,
    syncSeq = log.syncSeq,
    items = items.map { it.toDomain() },
    extras = extras.map { it.toDomain() },
)

fun LogItemEntity.toDomain(): LogItem = LogItem(
    itemKey = itemKey,
    pillar = enumValueOr(Pillar.LANG) { Pillar.valueOf(pillar) },
    status = enumValueOr(ItemStatus.PENDING) { ItemStatus.valueOf(status) },
    targetMin = targetMin,
    actualMin = actualMin,
    skipReason = skipReason?.let { v -> enumValueOrNull { SkipReason.valueOf(v) } },
    lang = lang?.let { v -> enumValueOrNull { LangCode.valueOf(v) } },
    newCards = newCards,
    deck = deck,
    reviewed = reviewed,
    correct = correct,
    loggedAt = loggedAt,
    subject = subject?.let { v -> enumValueOrNull { CbseSubject.valueOf(v) } },
    problems = problems,
    project = project,
    gitCommit = gitCommit,
)

fun ExtraEntity.toDomain(): ExtraEntry = ExtraEntry(
    id = id,
    pillar = enumValueOr(Pillar.LIFE) { Pillar.valueOf(pillar) },
    label = label,
    min = min,
    lang = lang?.let { v -> enumValueOrNull { LangCode.valueOf(v) } },
    isDeleted = isDeleted,
)

fun DailyLog.toEntity(updatedAt: Long = System.currentTimeMillis()): DailyLogEntity = DailyLogEntity(
    date = date,
    dayType = dayType.name,
    scheduleTier = scheduleTier.name,
    dayMode = dayMode.name,
    activeLang = activeLang.name,
    energy = energy,
    note = note,
    version = version,
    syncSeq = syncSeq,
    updatedAt = updatedAt,
)

fun LogItem.toEntity(date: String): LogItemEntity = LogItemEntity(
    date = date,
    itemKey = itemKey,
    pillar = pillar.name,
    status = status.name,
    targetMin = targetMin,
    actualMin = actualMin,
    skipReason = skipReason?.name,
    lang = lang?.name,
    newCards = newCards,
    deck = deck,
    reviewed = reviewed,
    correct = correct,
    loggedAt = loggedAt,
    subject = subject?.name,
    problems = problems,
    project = project,
    gitCommit = gitCommit,
)

fun ExtraEntry.toEntity(date: String): ExtraEntity = ExtraEntity(
    id = id,
    date = date,
    pillar = pillar.name,
    label = label,
    min = min,
    lang = lang?.name,
    isDeleted = isDeleted,
)

fun ErrorEntryEntity.toDomain(): ErrorEntry = ErrorEntry(
    id = id,
    kind = kind,
    category = category,
    title = title,
    detail = detail,
    fixRule = fixRule,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
)

fun ErrorEntry.toEntity(pendingSync: Boolean = false): ErrorEntryEntity = ErrorEntryEntity(
    id = id,
    kind = kind,
    category = category,
    title = title,
    detail = detail,
    fixRule = fixRule,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    pendingSync = pendingSync,
)

private inline fun <T> enumValueOr(fallback: T, block: () -> T): T =
    try { block() } catch (_: IllegalArgumentException) { fallback }

private inline fun <T> enumValueOrNull(block: () -> T): T? =
    try { block() } catch (_: IllegalArgumentException) { null }

package com.kenji.domain.engine

import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ErrorEntryId
import com.kenji.domain.model.ErrorStatus
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import com.kenji.domain.model.SubjectId

data class ErrorEntry(
    val id: ErrorEntryId,
    val subjectId: SubjectId,
    val chapterId: ChapterId,
    val promptRef: String,
    val mistakeType: MistakeType,
    val note: String,
    val createdDateIst: IstDate,
    val dueResolveAt: IstDate,
    val status: ErrorStatus,
    val resolveAttempts: Int,
    val lastResolvedAt: IstDate?
) {
    init {
        require(promptRef.isNotBlank()) { "promptRef must not be blank" }
        require(resolveAttempts >= 0) { "resolveAttempts must be non-negative" }
    }
}

/**
 * Manages the 3-day blind re-solve Error Notebook lifecycle with no delete-to-hide path.
 */
class ErrorResolveQueue {

    fun createError(
        id: ErrorEntryId,
        subjectId: SubjectId,
        chapterId: ChapterId,
        promptRef: String,
        mistakeType: MistakeType,
        note: String = "",
        createdDateIst: IstDate
    ): ErrorEntry = ErrorEntry(
        id = id,
        subjectId = subjectId,
        chapterId = chapterId,
        promptRef = promptRef,
        mistakeType = mistakeType,
        note = note,
        createdDateIst = createdDateIst,
        dueResolveAt = createdDateIst.plusDays(RESOLVE_INTERVAL_DAYS),
        status = ErrorStatus.PENDING_RESOLVE,
        resolveAttempts = 0,
        lastResolvedAt = null
    )

    fun recordAttempt(
        entry: ErrorEntry,
        outcome: ResolveOutcome,
        todayIst: IstDate
    ): ErrorEntry {
        require(entry.status == ErrorStatus.PENDING_RESOLVE) {
            "Cannot record attempt for entry in status ${entry.status}"
        }
        return when (outcome) {
            ResolveOutcome.SOLVED_CLEAN -> entry.copy(
                status = ErrorStatus.MASTERED,
                resolveAttempts = entry.resolveAttempts + 1,
                lastResolvedAt = todayIst
            )
            ResolveOutcome.STILL_STUCK -> entry.copy(
                status = ErrorStatus.PENDING_RESOLVE,
                resolveAttempts = entry.resolveAttempts + 1,
                dueResolveAt = todayIst.plusDays(RESOLVE_INTERVAL_DAYS),
                lastResolvedAt = todayIst
            )
        }
    }

    fun archiveDeletedSyllabus(entry: ErrorEntry): ErrorEntry =
        entry.copy(status = ErrorStatus.ARCHIVED_DELETED_SYLLABUS)

    fun dueToday(entries: List<ErrorEntry>, todayIst: IstDate): List<ErrorEntry> =
        entries.filter { it.status == ErrorStatus.PENDING_RESOLVE && it.dueResolveAt <= todayIst }

    fun upcoming(entries: List<ErrorEntry>, todayIst: IstDate): List<ErrorEntry> =
        entries.filter { it.status == ErrorStatus.PENDING_RESOLVE && it.dueResolveAt > todayIst }

    companion object {
        const val RESOLVE_INTERVAL_DAYS = 3L
    }
}

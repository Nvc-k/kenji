package com.kenji.domain.engine

import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ErrorEntryId
import com.kenji.domain.model.ErrorStatus
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import com.kenji.domain.model.SubjectId
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class ErrorResolveQueueTest {

    private val queue = ErrorResolveQueue()
    private val math = SubjectId("041")
    private val chapter = ChapterId("041-matrices")

    @Test
    fun `new error is scheduled for blind re-solve 3 days after creation`() {
        val entry = queue.createError(
            id = ErrorEntryId("err-1"),
            subjectId = math,
            chapterId = chapter,
            promptRef = "NCERT Ex 3.2 Q14",
            mistakeType = MistakeType.PEEKED,
            createdDateIst = IstDate("2027-01-10")
        )

        assertEquals(ErrorStatus.PENDING_RESOLVE, entry.status)
        assertEquals(IstDate("2027-01-13"), entry.dueResolveAt)
        assertEquals(0, entry.resolveAttempts)
    }

    @Test
    fun `dueToday includes entries on or before todayIst and excludes future entries`() {
        val entry = queue.createError(
            id = ErrorEntryId("err-1"),
            subjectId = math,
            chapterId = chapter,
            promptRef = "NCERT Ex 3.2 Q14",
            mistakeType = MistakeType.CONCEPT,
            createdDateIst = IstDate("2027-01-10")
        )

        assertEquals(0, queue.dueToday(listOf(entry), IstDate("2027-01-12")).size)
        assertEquals(1, queue.upcoming(listOf(entry), IstDate("2027-01-12")).size)
        assertEquals(1, queue.dueToday(listOf(entry), IstDate("2027-01-13")).size)
        assertEquals(1, queue.dueToday(listOf(entry), IstDate("2027-01-15")).size)
    }

    @Test
    fun `STILL_STUCK increments resolveAttempts and reschedules +3 days IST`() {
        val entry = queue.createError(
            id = ErrorEntryId("err-1"),
            subjectId = math,
            chapterId = chapter,
            promptRef = "NCERT Ex 3.2 Q14",
            mistakeType = MistakeType.CALCULATION,
            createdDateIst = IstDate("2027-01-10")
        )

        val retried = queue.recordAttempt(entry, ResolveOutcome.STILL_STUCK, IstDate("2027-01-13"))
        assertEquals(ErrorStatus.PENDING_RESOLVE, retried.status)
        assertEquals(1, retried.resolveAttempts)
        assertEquals(IstDate("2027-01-16"), retried.dueResolveAt)
        assertEquals(IstDate("2027-01-13"), retried.lastResolvedAt)
    }

    @Test
    fun `SOLVED_CLEAN transitions to MASTERED and rejects further attempts`() {
        val entry = queue.createError(
            id = ErrorEntryId("err-1"),
            subjectId = math,
            chapterId = chapter,
            promptRef = "NCERT Ex 3.2 Q14",
            mistakeType = MistakeType.CONCEPT,
            createdDateIst = IstDate("2027-01-10")
        )

        val mastered = queue.recordAttempt(entry, ResolveOutcome.SOLVED_CLEAN, IstDate("2027-01-13"))
        assertEquals(ErrorStatus.MASTERED, mastered.status)
        assertEquals(1, mastered.resolveAttempts)

        assertThrows<IllegalArgumentException> {
            queue.recordAttempt(mastered, ResolveOutcome.SOLVED_CLEAN, IstDate("2027-01-14"))
        }
    }

    @Test
    fun `archiveDeletedSyllabus transitions entry without deleting it`() {
        val entry = queue.createError(
            id = ErrorEntryId("err-1"),
            subjectId = math,
            chapterId = chapter,
            promptRef = "Deleted Topic Q1",
            mistakeType = MistakeType.FORMAT,
            createdDateIst = IstDate("2027-01-10")
        )

        val archived = queue.archiveDeletedSyllabus(entry)
        assertEquals(ErrorStatus.ARCHIVED_DELETED_SYLLABUS, archived.status)
        assertEquals(0, queue.dueToday(listOf(archived), IstDate("2027-01-20")).size)
    }
}

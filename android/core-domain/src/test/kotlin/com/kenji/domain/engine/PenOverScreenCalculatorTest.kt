package com.kenji.domain.engine

import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PenOverScreenCalculatorTest {

    private val calculator = PenOverScreenCalculator()
    private val math = SubjectId("041")
    private val chem = SubjectId("043")

    @Test
    fun `20m video requires 40m solve and computes deficit accurately`() {
        val date = IstDate("2027-01-18")
        val sessions = listOf(
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.VIDEO, 1200), // 20m
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.SOLVE, 900)   // 15m
        )

        val summary = calculator.calculateForSubject(date, math, sessions)

        assertEquals(1200, summary.videoSec)
        assertEquals(900, summary.solveSec)
        assertEquals(2400, summary.requiredSolveSec)
        assertEquals(1500, summary.solveDeficitSec) // 25m remaining
        assertTrue(summary.hasDeficit)
    }

    @Test
    fun `meeting or exceeding 2-to-1 ratio yields zero deficit`() {
        val date = IstDate("2027-01-18")
        val sessions = listOf(
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.VIDEO, 1200),
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.SOLVE, 2700)
        )

        val summary = calculator.calculateForSubject(date, math, sessions)

        assertEquals(0, summary.solveDeficitSec)
        assertFalse(summary.hasDeficit)
    }

    @Test
    fun `isolates calculations by startDateIst and subjectId`() {
        val jan18 = IstDate("2027-01-18")
        val jan19 = IstDate("2027-01-19")
        val sessions = listOf(
            StudySessionRecord(jan18, Pillar.CBSE, math, SessionKind.VIDEO, 1200),
            StudySessionRecord(jan18, Pillar.CBSE, chem, SessionKind.SOLVE, 2400), // wrong subject
            StudySessionRecord(jan19, Pillar.CBSE, math, SessionKind.SOLVE, 2400)  // next day
        )

        val mathJan18 = calculator.calculateForSubject(jan18, math, sessions)
        assertEquals(2400, mathJan18.solveDeficitSec)
    }

    @Test
    fun `SOLVE_PEN counts toward pen solving while SOLVE_NO_PEN does not`() {
        val date = IstDate("2027-01-18")
        val sessions = listOf(
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.VIDEO, 1200),       // 20m -> needs 40m
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.SOLVE_NO_PEN, 1800), // 30m ignored
            StudySessionRecord(date, Pillar.CBSE, math, SessionKind.SOLVE_PEN, 1200)     // 20m counted
        )

        val summary = calculator.calculateForSubject(date, math, sessions)

        assertEquals(1200, summary.videoSec)
        assertEquals(1200, summary.solveSec)
        assertEquals(1200, summary.solveDeficitSec)
        assertTrue(summary.hasDeficit)
    }
}

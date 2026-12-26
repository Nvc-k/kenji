package com.kenji.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IstClockTest {

    @Test
    fun `IstDate accepts valid YYYY-MM-DD and rejects invalid formats or calendar dates`() {
        val valid = IstDate("2027-01-18")
        assertEquals("2027-01-18", valid.iso)

        assertThrows<IllegalArgumentException> { IstDate("2027/01/18") }
        assertThrows<IllegalArgumentException> { IstDate("18-01-2027") }
        assertThrows<IllegalArgumentException> { IstDate("2027-02-30") }
        assertThrows<IllegalArgumentException> { IstDate("2027-13-01") }
    }

    @Test
    fun `IstDate plusDays and daysBetween compute calendar arithmetic accurately`() {
        val jan30 = IstDate("2027-01-30")
        assertEquals(IstDate("2027-02-02"), jan30.plusDays(3))
        assertEquals(IstDate("2027-01-27"), jan30.plusDays(-3))
        assertEquals(3L, jan30.daysBetween(IstDate("2027-02-02")))
        assertEquals(-3L, IstDate("2027-02-02").daysBetween(jan30))
    }

    @Test
    fun `IstDate fromEpochMs uses Asia Kolkata timezone for midnight-crossing sessions`() {
        // 2027-01-18T18:29:59Z == 2027-01-18T23:59:59+05:30 (IST)
        val beforeIstMidnight = Instant.parse("2027-01-18T18:29:59Z").toEpochMilli()
        assertEquals(IstDate("2027-01-18"), IstDate.fromEpochMs(beforeIstMidnight))

        // 2027-01-18T18:30:00Z == 2027-01-19T00:00:00+05:30 (IST)
        val atIstMidnight = Instant.parse("2027-01-18T18:30:00Z").toEpochMilli()
        assertEquals(IstDate("2027-01-19"), IstDate.fromEpochMs(atIstMidnight))
    }

    @Test
    fun `StudyPhase enforces valid two-track CBSE transitions`() {
        assertTrue(StudyPhase.BASE_MATH_A.canTransitionTo(StudyPhase.BASE_MATH_B))
        assertTrue(StudyPhase.BASE_MATH_B.canTransitionTo(StudyPhase.BRANCH_A_JULY_SPRINT))
        assertTrue(StudyPhase.BASE_MATH_B.canTransitionTo(StudyPhase.BRANCH_B_2028_FLOOR))
        assertTrue(StudyPhase.BRANCH_A_JULY_SPRINT.canTransitionTo(StudyPhase.CBSE_PASSED_5_OF_6))
        assertTrue(StudyPhase.BRANCH_A_JULY_SPRINT.canTransitionTo(StudyPhase.BRANCH_B_2028_FLOOR))
        assertTrue(StudyPhase.BRANCH_A_JULY_SPRINT.canTransitionTo(StudyPhase.BRANCH_B_SEP_OCT))

        assertFalse(StudyPhase.BASE_MATH_B.canTransitionTo(StudyPhase.BASE_MATH_A))
        assertFalse(StudyPhase.BASE_MATH_A.canTransitionTo(StudyPhase.BRANCH_A_JULY_SPRINT))
    }

    @Test
    fun `LanguagePhase transitions forward only from KO_P1 to KO_P2 to JP_P3`() {
        assertTrue(LanguagePhase.KO_P1.canTransitionTo(LanguagePhase.KO_P2))
        assertTrue(LanguagePhase.KO_P2.canTransitionTo(LanguagePhase.JP_P3))
        assertFalse(LanguagePhase.KO_P1.canTransitionTo(LanguagePhase.JP_P3))
        assertFalse(LanguagePhase.JP_P3.canTransitionTo(LanguagePhase.KO_P2))
    }
}

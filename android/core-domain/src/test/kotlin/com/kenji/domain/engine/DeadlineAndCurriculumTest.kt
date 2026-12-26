package com.kenji.domain.engine

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SubjectId
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeadlineAndCurriculumTest {

    private val deadlineCalculator = DeadlineCalculator()

    @Test
    fun `CBSE seed profile has 6 subjects with 198 of 200 practicals banked`() {
        val subjects = StudyCurriculumDefaults.cbseSubjects
        assertEquals(6, subjects.size)
        assertEquals(198, subjects.sumOf { it.practicalBanked })
        assertEquals(200, subjects.sumOf { it.practicalMax })

        val math = subjects.first { it.id == SubjectId("041") }
        assertEquals(19, math.practicalBanked)
        assertEquals(13, math.baselineMay2026Theory)

        val chem = subjects.first { it.id == SubjectId("043") }
        assertEquals(30, chem.practicalBanked)
        assertEquals(8, chem.baselineMay2026Theory)
    }

    @Test
    fun `Window 1 July 2027 Supp escalates through Heads-up, Ping, Red Alert, and Final Check`() {
        assertEquals(DeadlineSeverity.NONE, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-04-30")))
        assertEquals(DeadlineSeverity.HEADS_UP, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-05-01")))
        assertEquals(DeadlineSeverity.PING, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-05-15")))
        assertEquals(DeadlineSeverity.RED_ALERT, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-06-28")))
        assertEquals(DeadlineSeverity.FINAL_CHECK, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-07-05")))
        assertEquals(DeadlineSeverity.NONE, deadlineCalculator.evaluateSeverity(DeadlineWindow.JULY_2027_SUPP, IstDate("2027-07-15")))
    }

    @Test
    fun `Window 2 CBSE 2028 Private escalates through Heads-up, Ping, Red Alert, and Final Check`() {
        assertEquals(DeadlineSeverity.NONE, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-08-19")))
        assertEquals(DeadlineSeverity.HEADS_UP, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-08-20")))
        assertEquals(DeadlineSeverity.PING, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-09-01")))
        assertEquals(DeadlineSeverity.RED_ALERT, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-10-10")))
        assertEquals(DeadlineSeverity.FINAL_CHECK, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-10-20")))
        assertEquals(DeadlineSeverity.NONE, deadlineCalculator.evaluateSeverity(DeadlineWindow.CBSE_2028_PRIVATE, IstDate("2027-11-01")))
    }

    @Test
    fun `Daily targets adapt to Tier 2 vs Tier 1 and zero out cleanly on FLOOR and REST`() {
        val weekday = IstDate("2027-01-18") // Monday

        val normalT2 = StudyCurriculumDefaults.calculateDailyTargets(DayMode.NORMAL, ScheduleTier.TIER_2_PRE_JOB, weekday)
        assertEquals(80 * 60, normalT2.cbseTargetSec)
        assertEquals(22 * 60, normalT2.ankiTargetSec)
        assertTrue(normalT2.languageTargetSec > normalT2.ankiTargetSec)

        val normalT1 = StudyCurriculumDefaults.calculateDailyTargets(DayMode.NORMAL, ScheduleTier.TIER_1_JOB_CBSE, weekday)
        assertEquals(50 * 60, normalT1.cbseTargetSec)
        assertTrue(normalT1.languageTargetSec < normalT2.languageTargetSec)

        val floor = StudyCurriculumDefaults.calculateDailyTargets(DayMode.FLOOR, ScheduleTier.TIER_2_PRE_JOB, weekday)
        assertEquals(0, floor.cbseTargetSec)
        assertEquals(120, floor.languageTargetSec)
        assertEquals(120, floor.ankiTargetSec)

        val rest = StudyCurriculumDefaults.calculateDailyTargets(DayMode.REST, ScheduleTier.TIER_2_PRE_JOB, weekday)
        assertEquals(0, rest.cbseTargetSec)
        assertEquals(0, rest.languageTargetSec)
        assertEquals(0, rest.ankiTargetSec)
        assertFalse(rest.ankiNewCardsAllowed)
    }
}

package com.kenji.domain.engine

import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineId
import com.kenji.domain.model.DeadlineWindow
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SubjectId

data class CbseSubjectSeed(
    val id: SubjectId,
    val name: String,
    val practicalBanked: Int,
    val practicalMax: Int,
    val theoryMax: Int,
    val minPassTheory: Int,
    val baselineMay2026Theory: Int,
    val targetTheoryMin: Int,
    val targetTheoryMax: Int
)

data class DeadlineSeed(
    val id: DeadlineId,
    val window: DeadlineWindow,
    val title: String,
    val targetDateIst: IstDate,
    val mandatoryChecklist: List<String>
)

data class DailyTargets(
    val cbseTargetSec: Int,
    val languageTargetSec: Int,
    val ankiTargetSec: Int,
    val ankiNewCardsAllowed: Boolean
)

/**
 * Immutable CBSE 6-subject baseline (198/200 practicals banked), Window 1 & 2 deadlines,
 * and Tier 1/Tier 2 daily target calculator.
 */
object StudyCurriculumDefaults {

    val cbseSubjects: List<CbseSubjectSeed> = listOf(
        CbseSubjectSeed(
            id = SubjectId("041"),
            name = "Mathematics",
            practicalBanked = 19,
            practicalMax = 20,
            theoryMax = 80,
            minPassTheory = 27,
            baselineMay2026Theory = 13,
            targetTheoryMin = 45,
            targetTheoryMax = 55
        ),
        CbseSubjectSeed(
            id = SubjectId("043"),
            name = "Chemistry",
            practicalBanked = 30,
            practicalMax = 30,
            theoryMax = 70,
            minPassTheory = 23,
            baselineMay2026Theory = 8,
            targetTheoryMin = 35,
            targetTheoryMax = 45
        ),
        CbseSubjectSeed(
            id = SubjectId("042"),
            name = "Physics",
            practicalBanked = 30,
            practicalMax = 30,
            theoryMax = 70,
            minPassTheory = 23,
            baselineMay2026Theory = 24,
            targetTheoryMin = 35,
            targetTheoryMax = 45
        ),
        CbseSubjectSeed(
            id = SubjectId("083"),
            name = "Computer Science",
            practicalBanked = 30,
            practicalMax = 30,
            theoryMax = 70,
            minPassTheory = 23,
            baselineMay2026Theory = 45,
            targetTheoryMin = 52,
            targetTheoryMax = 60
        ),
        CbseSubjectSeed(
            id = SubjectId("301"),
            name = "English Core",
            practicalBanked = 20,
            practicalMax = 20,
            theoryMax = 80,
            minPassTheory = 27,
            baselineMay2026Theory = 62,
            targetTheoryMin = 65,
            targetTheoryMax = 72
        ),
        CbseSubjectSeed(
            id = SubjectId("049"),
            name = "Painting",
            practicalBanked = 69,
            practicalMax = 70,
            theoryMax = 30,
            minPassTheory = 10,
            baselineMay2026Theory = 19,
            targetTheoryMin = 20,
            targetTheoryMax = 25
        )
    )

    val deadlines: List<DeadlineSeed> = listOf(
        DeadlineSeed(
            id = DeadlineId("deadline-win1-july-2027-supp"),
            window = DeadlineWindow.JULY_2027_SUPP,
            title = "CBSE July 2027 Supplementary (Chance 3 — Math Only)",
            targetDateIst = IstDate("2027-07-05"),
            mandatoryChecklist = listOf(
                "Check cbse.gov.in for July 2027 Supplementary Private Candidate circular",
                "Verify Mathematics (041) Chance 3 eligibility and fee deadline"
            )
        ),
        DeadlineSeed(
            id = DeadlineId("deadline-win2-2028-private"),
            window = DeadlineWindow.CBSE_2028_PRIVATE,
            title = "CBSE 2028 Private Candidate Form (Essential Repeat — All 6 Theory)",
            targetDateIst = IstDate("2027-10-20"),
            mandatoryChecklist = listOf(
                "Verify all 6 practical marks (198/200) carry forward on 2028 circular",
                "Verify 2027-28 deleted syllabus on cbseacademic.nic.in"
            )
        )
    )

    fun calculateDailyTargets(
        dayMode: DayMode,
        tier: ScheduleTier,
        date: IstDate
    ): DailyTargets = when (dayMode) {
        DayMode.REST -> DailyTargets(
            cbseTargetSec = 0,
            languageTargetSec = 0,
            ankiTargetSec = 0,
            ankiNewCardsAllowed = false
        )
        DayMode.FLOOR -> DailyTargets(
            cbseTargetSec = 0,
            languageTargetSec = 120,
            ankiTargetSec = 120,
            ankiNewCardsAllowed = false
        )
        DayMode.CRUNCH -> DailyTargets(
            cbseTargetSec = 180 * 60,
            languageTargetSec = 22 * 60,
            ankiTargetSec = 22 * 60,
            ankiNewCardsAllowed = true
        )
        DayMode.NORMAL -> when (tier) {
            ScheduleTier.TIER_2_PRE_JOB -> DailyTargets(
                cbseTargetSec = 80 * 60,
                languageTargetSec = if (date.isWeekend()) (95 + 22) * 60 else 140 * 60,
                ankiTargetSec = 22 * 60,
                ankiNewCardsAllowed = true
            )
            ScheduleTier.TIER_1_JOB_CBSE -> DailyTargets(
                cbseTargetSec = 50 * 60,
                languageTargetSec = if (date.isWeekend()) (90 + 22) * 60 else 102 * 60,
                ankiTargetSec = 22 * 60,
                ankiNewCardsAllowed = true
            )
        }
    }
}

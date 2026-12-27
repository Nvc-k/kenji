package com.kenji.domain.engine

import com.kenji.domain.model.ChapterPhaseGroup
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

data class CbseChapterSeed(
    val id: String,
    val subjectId: SubjectId,
    val phaseGroup: ChapterPhaseGroup,
    val attackOrder: Int,
    val title: String,
    val unitWeight: Int,
    val topics: List<String> = emptyList()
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

    val cbseChapters: List<CbseChapterSeed> = listOf(
        // Mathematics (041) — 80m Theory + 20m Internal
        // Phase A: Non-Calculus (45/80 marks total, ordered by ROI for immediate 27/80 pass floor)
        CbseChapterSeed(
            "math_041_01", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 1, "Linear Programming", 5,
            listOf("Graphical formulation & constraints", "Feasible region & corner points", "Bounded / unbounded optimization", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_02", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 2, "Matrices", 10,
            listOf("Types & matrix operations", "Transpose, symmetric & skew-symmetric", "Invertible matrices", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_03", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 3, "Determinants", 10,
            listOf("Properties & minors/cofactors", "Area of triangle", "Adjoint & inverse of matrix", "System of linear equations (AX = B)", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_04", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 4, "Vectors", 14,
            listOf("Magnitude, direction cosines & types", "Addition & section formula", "Scalar (dot) product & projection", "Vector (cross) product", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_05", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 5, "Three-Dimensional Geometry", 14,
            listOf("Direction cosines & direction ratios", "Cartesian & vector equation of a line", "Angle between two lines", "Shortest distance between skew lines", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_06", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 6, "Relations and Functions", 8,
            listOf("Reflexive, symmetric & transitive relations", "Equivalence relations & classes", "One-one (injective) & onto (surjective)", "Bijective functions & composition", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_07", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 7, "Inverse Trigonometric Functions", 8,
            listOf("Domain, range & principal value branch", "Graphs & elementary properties", "Simplification identities", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_08", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 8, "Probability", 8,
            listOf("Conditional probability & multiplication theorem", "Independent events", "Total probability & Bayes' theorem", "Random variables & mean", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        // Phase B: Calculus (35/80 marks total — Unit III)
        CbseChapterSeed(
            "math_041_09", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 9, "Continuity and Differentiability", 35,
            listOf("Continuity at a point & interval", "Chain rule, implicit & parametric derivatives", "Logarithmic & second-order derivatives", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_10", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 10, "Applications of Derivatives", 35,
            listOf("Rate of change of quantities", "Increasing & decreasing functions", "Maxima & minima (first/second derivative)", "Absolute maxima/minima & word problems", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_11", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 11, "Integrals", 35,
            listOf("Substitution & trigonometric identities", "Partial fractions & integration by parts", "Special integrals & definite properties", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_12", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 12, "Application of Integrals", 35,
            listOf("Area under simple curves", "Area bounded by lines, circles & parabolas", "Area bounded by ellipse", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "math_041_13", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 13, "Differential Equations", 35,
            listOf("Order & degree of differential equations", "Variable separable method", "Homogeneous differential equations", "Linear differential equations (IF method)", "PYQs & Exemplar", "Revision 1", "Revision 2")
        ),

        // Chemistry (043) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "chem_043_01", SubjectId("043"), ChapterPhaseGroup.STANDARD, 1, "Solutions", 7,
            listOf("Concentration terms & Henry's law", "Raoult's law & ideal/non-ideal solutions", "Colligative properties & van't Hoff factor", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_02", SubjectId("043"), ChapterPhaseGroup.STANDARD, 2, "Electrochemistry", 9,
            listOf("Galvanic cells & Nernst equation", "Conductance, molar conductivity & Kohlrausch law", "Electrolysis, Faraday's laws & batteries", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_03", SubjectId("043"), ChapterPhaseGroup.STANDARD, 3, "Chemical Kinetics", 7,
            listOf("Rate law, order & molecularity", "Zero & first-order integrated rate equations", "Arrhenius equation & activation energy", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_04", SubjectId("043"), ChapterPhaseGroup.STANDARD, 4, "The d- and f-Block Elements", 7,
            listOf("3d series trends & oxidation states", "K2Cr2O7 & KMnO4 preparation and properties", "Lanthanoid contraction & actinoids", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_05", SubjectId("043"), ChapterPhaseGroup.STANDARD, 5, "Coordination Compounds", 7,
            listOf("Werner's theory & IUPAC nomenclature", "Isomerism in coordination compounds", "VBT & Crystal Field Theory (CFT)", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_06", SubjectId("043"), ChapterPhaseGroup.STANDARD, 6, "Biomolecules", 7,
            listOf("Carbohydrates & glucose/fructose structures", "Proteins, amino acids & denaturation", "Vitamins & nucleic acids (DNA/RNA)", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_07", SubjectId("043"), ChapterPhaseGroup.STANDARD, 7, "Haloalkanes and Haloarenes", 6,
            listOf("C-X bond nature & preparation methods", "SN1 vs SN2 mechanisms & stereochemistry", "Haloarenes reactions & polyhalogen compounds", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_08", SubjectId("043"), ChapterPhaseGroup.STANDARD, 8, "Alcohols, Phenols and Ethers", 6,
            listOf("Preparation & acidity of alcohols/phenols", "Reimer-Tiemann, Kolbe & dehydration reactions", "Williamson synthesis & ether cleavage", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_09", SubjectId("043"), ChapterPhaseGroup.STANDARD, 9, "Aldehydes, Ketones and Carboxylic Acids", 8,
            listOf("Nucleophilic addition & distinguishing tests", "Aldol, Cannizzaro & named reductions", "Carboxylic acid acidity & HVZ reaction", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "chem_043_10", SubjectId("043"), ChapterPhaseGroup.STANDARD, 10, "Amines", 6,
            listOf("Basicity of amines & Gabriel/Hoffmann methods", "Carbylamine, Hinsberg & coupling reactions", "Diazonium salts & synthetic conversions", "PYQs", "Revision 1", "Revision 2")
        ),

        // Physics (042) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "phys_042_01", SubjectId("042"), ChapterPhaseGroup.STANDARD, 1, "Semiconductor Electronics", 7,
            listOf("Intrinsic & extrinsic semiconductors", "p-n junction diode & V-I characteristics", "Half-wave & full-wave rectifiers", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_02", SubjectId("042"), ChapterPhaseGroup.STANDARD, 2, "Dual Nature of Radiation and Matter", 12,
            listOf("Photoelectric effect & Einstein's equation", "Particle nature of light (photons)", "de Broglie matter waves", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_03", SubjectId("042"), ChapterPhaseGroup.STANDARD, 3, "Atoms", 12,
            listOf("Rutherford model & alpha scattering", "Bohr model, radius & energy levels", "Hydrogen line spectra", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_04", SubjectId("042"), ChapterPhaseGroup.STANDARD, 4, "Nuclei", 12,
            listOf("Nuclear size, mass-energy & binding energy", "Nuclear force & stability curve", "Nuclear fission & fusion", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_05", SubjectId("042"), ChapterPhaseGroup.STANDARD, 5, "Electromagnetic Waves", 18,
            listOf("Displacement current & Maxwell's equations", "Transverse nature of EM waves", "Electromagnetic spectrum & uses", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_06", SubjectId("042"), ChapterPhaseGroup.STANDARD, 6, "Ray Optics and Optical Instruments", 18,
            listOf("Spherical mirrors, refraction & TIR", "Lens maker's formula & prism dispersion", "Compound microscope & astronomical telescope", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_07", SubjectId("042"), ChapterPhaseGroup.STANDARD, 7, "Wave Optics", 18,
            listOf("Huygens principle & reflection/refraction", "Young's double-slit interference", "Single-slit diffraction", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_08", SubjectId("042"), ChapterPhaseGroup.STANDARD, 8, "Current Electricity", 16,
            listOf("Drift velocity, Ohm's law & resistivity", "EMF, internal resistance & cell combinations", "Kirchhoff's rules & Wheatstone bridge", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_09", SubjectId("042"), ChapterPhaseGroup.STANDARD, 9, "Electric Charges and Fields", 16,
            listOf("Coulomb's law & electric field lines", "Electric dipole torque & axial/equatorial field", "Gauss's law & its applications", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_10", SubjectId("042"), ChapterPhaseGroup.STANDARD, 10, "Electrostatic Potential and Capacitance", 16,
            listOf("Electrostatic potential & equipotential surfaces", "Parallel-plate capacitor & dielectrics", "Series/parallel combinations & stored energy", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_11", SubjectId("042"), ChapterPhaseGroup.STANDARD, 11, "Moving Charges and Magnetism", 17,
            listOf("Biot-Savart law & Ampere's circuital law", "Lorentz force & force between parallel conductors", "Moving coil galvanometer & ammeter/voltmeter", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_12", SubjectId("042"), ChapterPhaseGroup.STANDARD, 12, "Magnetism and Matter", 17,
            listOf("Bar magnet as equivalent solenoid", "Torque & potential energy in magnetic field", "Diamagnetic, paramagnetic & ferromagnetic materials", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_13", SubjectId("042"), ChapterPhaseGroup.STANDARD, 13, "Electromagnetic Induction", 17,
            listOf("Faraday's laws & Lenz's law", "Motional EMF", "Self-inductance & mutual inductance", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "phys_042_14", SubjectId("042"), ChapterPhaseGroup.STANDARD, 14, "Alternating Current", 17,
            listOf("Peak/RMS values & AC through R, L, C", "LCR series resonance & power factor", "AC generator & transformer", "PYQs", "Revision 1", "Revision 2")
        ),

        // Computer Science (083) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "cs_083_01", SubjectId("083"), ChapterPhaseGroup.STANDARD, 1, "Python Revision & Functions", 40,
            listOf("Strings, lists, tuples & dictionaries", "User-defined functions & parameters", "Scope (LEGB) & mutable/immutable arguments", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "cs_083_02", SubjectId("083"), ChapterPhaseGroup.STANDARD, 2, "Exception & File Handling (Text, Binary, CSV)", 40,
            listOf("try-except-finally & raising exceptions", "Text file read/write & seek/tell", "Binary (pickle) & CSV file operations", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "cs_083_03", SubjectId("083"), ChapterPhaseGroup.STANDARD, 3, "Data Structures: Stack", 40,
            listOf("LIFO concept & list implementation", "Push, pop & peek operations", "Expression evaluation & stack applications", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "cs_083_04", SubjectId("083"), ChapterPhaseGroup.STANDARD, 4, "Database Management & SQL", 20,
            listOf("Relational model, keys & DDL commands", "SELECT, WHERE, ORDER BY & GROUP BY", "Aggregate functions & SQL joins", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "cs_083_05", SubjectId("083"), ChapterPhaseGroup.STANDARD, 5, "Interface Python with SQL", 20,
            listOf("mysql.connector setup & cursor execution", "fetchone, fetchall & parameterized queries", "Commit/rollback CRUD operations", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "cs_083_06", SubjectId("083"), ChapterPhaseGroup.STANDARD, 6, "Computer Networks", 10,
            listOf("Transmission media & network topologies", "Network devices & LAN/WAN/PAN", "HTTP, TCP/IP, DNS & web services", "PYQs", "Revision 1", "Revision 2")
        ),

        // English Core (301) — 80m Theory + 20m Internal
        CbseChapterSeed(
            "eng_301_01", SubjectId("301"), ChapterPhaseGroup.STANDARD, 1, "Section A: Reading Comprehension", 22,
            listOf("Unseen factual & descriptive passages", "Case-based passage with data/visuals", "Inference & vocabulary MCQs", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "eng_301_02", SubjectId("301"), ChapterPhaseGroup.STANDARD, 2, "Section B: Creative Writing Skills", 18,
            listOf("Notice writing & formal/informal invitations", "Job application & letter to the editor", "Article & report writing", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "eng_301_03", SubjectId("301"), ChapterPhaseGroup.STANDARD, 3, "Section C: Flamingo (Prose & Poetry)", 40,
            listOf("Prose chapters: themes & character sketches", "Poems: poetic devices & central ideas", "Extract-based & long-answer questions", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "eng_301_04", SubjectId("301"), ChapterPhaseGroup.STANDARD, 4, "Section C: Vistas (Supplementary)", 40,
            listOf("Core chapter summaries & ironies", "Extract-based & value-based questions", "Character & plot synthesis", "PYQs", "Revision 1", "Revision 2")
        ),

        // Painting (049) — 30m Theory + 70m Practical
        CbseChapterSeed(
            "paint_049_01", SubjectId("049"), ChapterPhaseGroup.STANDARD, 1, "Rajasthani & Pahari Schools of Miniature Painting", 10,
            listOf("Origin, sub-schools & stylistic features", "Key Rajasthani paintings (Bani Thani, Maru Ragini)", "Key Pahari paintings (Krishna with Gopis, Nand Yashoda)", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "paint_049_02", SubjectId("049"), ChapterPhaseGroup.STANDARD, 2, "Mughal & Deccan Schools of Miniature Painting", 10,
            listOf("Mughal emperors' patronage & style", "Key Mughal works (Krishna Lifting Mount Govardhana, Falcon)", "Deccan schools & works (Ragini Pathamsika, Hazrat Nizamuddin)", "PYQs", "Revision 1", "Revision 2")
        ),
        CbseChapterSeed(
            "paint_049_03", SubjectId("049"), ChapterPhaseGroup.STANDARD, 3, "Bengal School & Modern Trends in Indian Art", 10,
            listOf("Indian National Flag & Bengal School revival", "Key Bengal paintings (Journey's End, Shiv and Sati)", "Modern paintings, graphics & sculptures", "PYQs", "Revision 1", "Revision 2")
        )
    )

    private val defaultChapterTopics = listOf(
        "Concepts & NCERT",
        "Solved Examples",
        "PYQs",
        "Revision 1",
        "Revision 2"
    )

    private val chaptersById: Map<String, CbseChapterSeed> by lazy {
        cbseChapters.associateBy { it.id }
    }

    fun topicsForChapter(chapterId: String, title: String = ""): List<String> {
        chaptersById[chapterId]?.topics?.takeIf { it.isNotEmpty() }?.let { return it }
        val normalized = title.trim()
        if (normalized.isNotEmpty()) {
            cbseChapters.firstOrNull { it.title.equals(normalized, ignoreCase = true) }
                ?.topics?.takeIf { it.isNotEmpty() }
                ?.let { return it }
        }
        return defaultChapterTopics
    }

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

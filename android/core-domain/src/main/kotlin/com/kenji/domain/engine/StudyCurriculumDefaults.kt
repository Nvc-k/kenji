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
            listOf(
                "Constraints, objective function & optimization",
                "Graphical solution in two variables",
                "Bounded & unbounded feasible regions, corner points",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_02", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 2, "Matrices", 10,
            listOf(
                "Matrix notation, order & types (zero, identity)",
                "Matrix addition, scalar & matrix multiplication",
                "Non-commutativity & zero-divisor matrices (order 2)",
                "Transpose, symmetric & skew-symmetric matrices",
                "Invertible matrices & uniqueness of inverse",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_03", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 3, "Determinants", 10,
            listOf(
                "Determinant of square matrix (up to 3×3)",
                "Minors, cofactors & area of triangle",
                "Adjoint & inverse of a square matrix",
                "Consistency & number of solutions",
                "Solving linear systems (AX = B) in 2 or 3 variables",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_04", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 4, "Vectors", 14,
            listOf(
                "Magnitude, direction cosines & direction ratios",
                "Types of vectors, position vector & section formula",
                "Scalar (dot) product & projection on a line",
                "Vector (cross) product",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_05", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 5, "Three-Dimensional Geometry", 14,
            listOf(
                "Direction cosines & direction ratios of a line",
                "Cartesian & vector equation of a line",
                "Angle between two lines",
                "Coplanar & skew lines, shortest distance between two lines",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_06", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 6, "Relations and Functions", 8,
            listOf(
                "Reflexive, symmetric & transitive relations",
                "Equivalence relations & classes",
                "One-one (injective) & onto (surjective) functions",
                "Bijective functions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_07", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 7, "Inverse Trigonometric Functions", 8,
            listOf(
                "Definition, domain & range",
                "Principal value branches",
                "Graphs of inverse trig functions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_08", SubjectId("041"), ChapterPhaseGroup.PHASE_A_NON_CALC, 8, "Probability", 8,
            listOf(
                "Conditional probability & multiplication theorem",
                "Independent events",
                "Total probability & Bayes' theorem",
                "Random variables & probability distributions",
                "Mean of a random variable",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        // Phase B: Calculus (35/80 marks total — Unit III)
        CbseChapterSeed(
            "math_041_09", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 9, "Continuity and Differentiability", 35,
            listOf(
                "Continuity & differentiability of functions",
                "Chain rule & composite functions",
                "Inverse trigonometric & implicit differentiation",
                "Exponential & logarithmic differentiation",
                "Parametric differentiation & second-order derivatives",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_10", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 10, "Applications of Derivatives", 35,
            listOf(
                "Rate of change of quantities",
                "Increasing & decreasing functions",
                "Maxima & minima (first & second derivative tests)",
                "Applied optimization problems",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_11", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 11, "Integrals", 35,
            listOf(
                "Integration by substitution, partial fractions & by parts",
                "Standard quadratic & root integrals (dx/(x²±a²), etc.)",
                "Linear-over-quadratic & √(ax²+bx+c) forms",
                "Fundamental Theorem of Calculus",
                "Properties & evaluation of definite integrals",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_12", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 12, "Application of Integrals", 35,
            listOf(
                "Area under simple curves & lines",
                "Area bounded by circles, parabolas & ellipses (standard)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "math_041_13", SubjectId("041"), ChapterPhaseGroup.PHASE_B_CALC, 13, "Differential Equations", 35,
            listOf(
                "Order, degree & general/particular solutions",
                "Variable separable differential equations",
                "Homogeneous differential equations (1st order/degree)",
                "Linear differential equations (dy/dx + Py = Q & dx/dy + Px = Q)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),

        // Chemistry (043) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "chem_043_01", SubjectId("043"), ChapterPhaseGroup.STANDARD, 1, "Solutions", 7,
            listOf(
                "Types of solutions, molarity, molality & mole fraction",
                "Solubility of gases in liquids & Henry's law",
                "Raoult's law, ideal & non-ideal solutions, azeotropes",
                "Colligative properties (RLVP, ΔTb, ΔTf, osmotic pressure)",
                "Abnormal molecular mass & van't Hoff factor",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_02", SubjectId("043"), ChapterPhaseGroup.STANDARD, 2, "Electrochemistry", 9,
            listOf(
                "Galvanic cells, EMF & Nernst equation",
                "Gibbs energy & equilibrium constant from cell potential",
                "Conductance, conductivity & molar conductivity variations",
                "Kohlrausch's law & electrolytic conductance",
                "Electrolysis, Faraday's laws, batteries, fuel cells & corrosion",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_03", SubjectId("043"), ChapterPhaseGroup.STANDARD, 3, "Chemical Kinetics", 7,
            listOf(
                "Average & instantaneous rate, factors affecting rate",
                "Rate law, specific rate constant, order & molecularity",
                "Integrated rate equations & half-life (zero & first order)",
                "Collision theory, activation energy & Arrhenius equation",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_04", SubjectId("043"), ChapterPhaseGroup.STANDARD, 4, "The d- and f-Block Elements", 7,
            listOf(
                "Electronic configuration & general 3d series trends",
                "Atomic/ionic radii, ionization enthalpy & oxidation states",
                "Magnetic properties, colour, catalytic & interstitial behaviour",
                "Preparation & oxidizing properties of K2Cr2O7 and KMnO4",
                "Lanthanoid contraction, actinoids & comparison",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_05", SubjectId("043"), ChapterPhaseGroup.STANDARD, 5, "Coordination Compounds", 7,
            listOf(
                "Werner's theory, ligands & coordination number",
                "IUPAC nomenclature of mononuclear coordination compounds",
                "Structural & stereoisomerism in coordination compounds",
                "Valence Bond Theory (VBT) & magnetic behaviour",
                "Crystal Field Theory (CFT), colour & importance",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_06", SubjectId("043"), ChapterPhaseGroup.STANDARD, 6, "Biomolecules", 7,
            listOf(
                "Carbohydrates: aldoses/ketoses, glucose & fructose structures",
                "Disaccharides (sucrose, lactose, maltose) & polysaccharides",
                "Amino acids, peptide bond & protein structure/denaturation",
                "Enzymes & classification/functions of vitamins",
                "Nucleic acids (DNA & RNA) and biological functions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_07", SubjectId("043"), ChapterPhaseGroup.STANDARD, 7, "Haloalkanes and Haloarenes", 6,
            listOf(
                "Nomenclature, nature of C-X bond & preparation",
                "Physical properties & optical isomerism/stereochemistry",
                "SN1 and SN2 substitution mechanisms & elimination",
                "Nucleophilic & electrophilic substitution in haloarenes",
                "Uses & environmental effects of polyhalogen compounds",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_08", SubjectId("043"), ChapterPhaseGroup.STANDARD, 8, "Alcohols, Phenols and Ethers", 6,
            listOf(
                "Preparation & physical properties of alcohols and phenols",
                "Acidity of alcohols/phenols & esterification",
                "Dehydration mechanism & Lucas test (1°, 2°, 3°)",
                "Electrophilic substitution, Reimer-Tiemann & Kolbe reactions",
                "Williamson ether synthesis & cleavage of C-O bond",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_09", SubjectId("043"), ChapterPhaseGroup.STANDARD, 9, "Aldehydes, Ketones and Carboxylic Acids", 8,
            listOf(
                "Preparation of aldehydes & ketones, nature of carbonyl group",
                "Nucleophilic addition & Tollens'/Fehling's/iodoform tests",
                "Aldol condensation, Cannizzaro, Clemmensen & Wolff-Kishner",
                "Preparation & acidic strength of carboxylic acids",
                "HVZ reaction & synthetic conversions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "chem_043_10", SubjectId("043"), ChapterPhaseGroup.STANDARD, 10, "Amines", 6,
            listOf(
                "Classification, structure & basic character of amines",
                "Gabriel phthalimide & Hoffmann bromamide preparation",
                "Carbylamine test, Hinsberg reagent & acylation",
                "Electrophilic substitution in aniline",
                "Diazonium salts: preparation, Sandmeyer & coupling reactions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),

        // Physics (042) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "phys_042_01", SubjectId("042"), ChapterPhaseGroup.STANDARD, 1, "Semiconductor Electronics", 7,
            listOf(
                "Energy bands in conductors, semiconductors & insulators",
                "Intrinsic & extrinsic (p-type and n-type) semiconductors",
                "p-n junction formation, barrier potential & depletion region",
                "Diode I-V characteristics in forward & reverse bias",
                "Half-wave & full-wave rectifier circuits",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_02", SubjectId("042"), ChapterPhaseGroup.STANDARD, 2, "Dual Nature of Radiation and Matter", 12,
            listOf(
                "Photoelectric effect, Hertz & Lenard's observations",
                "Threshold frequency, stopping potential & intensity/frequency graphs",
                "Einstein's photoelectric equation & particle nature of light",
                "Matter waves, de Broglie wavelength & electron diffraction",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_03", SubjectId("042"), ChapterPhaseGroup.STANDARD, 3, "Atoms", 12,
            listOf(
                "Alpha-particle scattering & Rutherford's nuclear model",
                "Distance of closest approach & impact parameter",
                "Bohr's postulates & quantization of angular momentum",
                "Expressions for radius, velocity & energy of nth orbit",
                "Hydrogen line spectra (Lyman, Balmer, Paschen series)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_04", SubjectId("042"), ChapterPhaseGroup.STANDARD, 4, "Nuclei", 12,
            listOf(
                "Composition, nuclear size & constant nuclear density",
                "Mass-energy relation, mass defect & binding energy per nucleon",
                "Nuclear force & saturation/charge-independence properties",
                "Nuclear fission, chain reaction & nuclear fusion",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_05", SubjectId("042"), ChapterPhaseGroup.STANDARD, 5, "Electromagnetic Waves", 18,
            listOf(
                "Basic idea of displacement current & Ampere-Maxwell law",
                "Transverse nature & speed of electromagnetic waves",
                "Oscillating E & B fields and energy density",
                "Electromagnetic spectrum (radio to gamma rays) & applications",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_06", SubjectId("042"), ChapterPhaseGroup.STANDARD, 6, "Ray Optics and Optical Instruments", 18,
            listOf(
                "Spherical mirrors, mirror formula & magnification",
                "Refraction, Total Internal Reflection (TIR) & optical fibres",
                "Refraction at spherical surfaces & lens maker's formula",
                "Combination of thin lenses & refraction through a prism",
                "Compound microscope & astronomical telescope (ray diagrams)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_07", SubjectId("042"), ChapterPhaseGroup.STANDARD, 7, "Wave Optics", 18,
            listOf(
                "Wavefront & Huygens principle",
                "Proof of laws of reflection & refraction using Huygens",
                "Coherent sources, Young's double-slit interference & fringe width",
                "Diffraction due to a single slit & central maximum width",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_08", SubjectId("042"), ChapterPhaseGroup.STANDARD, 8, "Current Electricity", 16,
            listOf(
                "Drift velocity, mobility & relation with electric current",
                "Ohm's law, V-I characteristics & temperature dependence of ρ",
                "Electrical energy, power & internal resistance/EMF of a cell",
                "Combination of cells in series & parallel",
                "Kirchhoff's rules & balanced Wheatstone bridge",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_09", SubjectId("042"), ChapterPhaseGroup.STANDARD, 9, "Electric Charges and Fields", 16,
            listOf(
                "Conservation, quantization & Coulomb's law (superposition)",
                "Electric field, field lines & electric flux",
                "Electric dipole: axial/equatorial field & torque in uniform E",
                "Gauss's law & field due to wire, plane sheet & spherical shell",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_10", SubjectId("042"), ChapterPhaseGroup.STANDARD, 10, "Electrostatic Potential and Capacitance", 16,
            listOf(
                "Potential due to point charge, dipole & system of charges",
                "Equipotential surfaces & potential energy in external field",
                "Conductors, insulators & dielectric polarization",
                "Parallel-plate capacitor with & without dielectric slab",
                "Series/parallel capacitor combinations & stored energy",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_11", SubjectId("042"), ChapterPhaseGroup.STANDARD, 11, "Moving Charges and Magnetism", 17,
            listOf(
                "Biot-Savart law & magnetic field on axis of circular loop",
                "Ampere's circuital law & straight solenoid",
                "Lorentz force on moving charge & current-carrying conductor",
                "Force between two parallel current-carrying conductors (1 A)",
                "Torque on current loop & moving coil galvanometer conversion",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_12", SubjectId("042"), ChapterPhaseGroup.STANDARD, 12, "Magnetism and Matter", 17,
            listOf(
                "Bar magnet, magnetic field lines & equivalent solenoid",
                "Magnetic dipole moment & torque/PE in uniform magnetic field",
                "Magnetic flux & Gauss's law in magnetism",
                "Diamagnetic, paramagnetic & ferromagnetic substances & Curie's law",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_13", SubjectId("042"), ChapterPhaseGroup.STANDARD, 13, "Electromagnetic Induction", 17,
            listOf(
                "Faraday's laws of electromagnetic induction & induced EMF",
                "Lenz's law & conservation of energy",
                "Motional EMF in a straight conductor",
                "Self-inductance of a solenoid & mutual inductance",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "phys_042_14", SubjectId("042"), ChapterPhaseGroup.STANDARD, 14, "Alternating Current", 17,
            listOf(
                "Peak & RMS values of alternating current and voltage",
                "AC applied to pure R, L, C & phasor diagrams",
                "LCR series circuit, impedance, resonance & quality factor",
                "Power in AC circuits, wattless current & power factor",
                "AC generator & step-up/step-down transformers",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),

        // Computer Science (083) — 70m Theory + 30m Practical
        CbseChapterSeed(
            "cs_083_01", SubjectId("083"), ChapterPhaseGroup.STANDARD, 1, "Python Revision & Functions", 40,
            listOf(
                "Python revision: strings, lists, tuples & dictionaries",
                "User-defined functions, positional, default & keyword arguments",
                "Returning values & flow of execution",
                "Scope of variables (global vs local, LEGB rule)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "cs_083_02", SubjectId("083"), ChapterPhaseGroup.STANDARD, 2, "Exception & File Handling (Text, Binary, CSV)", 40,
            listOf(
                "Exception handling: try, except, else, finally & raise",
                "Text files: modes, read/readline/readlines, write/writelines",
                "File pointer manipulation: seek() & tell()",
                "Binary files: pickle dump() & load() operations",
                "CSV files: csv.reader & csv.writer operations",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "cs_083_03", SubjectId("083"), ChapterPhaseGroup.STANDARD, 3, "Data Structures: Stack", 40,
            listOf(
                "Stack concept & LIFO principle",
                "Implementation of stack using Python lists",
                "Push, pop, peek & underflow/overflow handling",
                "Stack applications & output-based coding problems",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "cs_083_04", SubjectId("083"), ChapterPhaseGroup.STANDARD, 4, "Database Management & SQL", 20,
            listOf(
                "Relational model: relation, tuple, attribute, degree & cardinality",
                "Keys: candidate, primary, alternate & foreign keys",
                "DDL: CREATE, ALTER, DROP & constraints (NOT NULL, UNIQUE, PK)",
                "DML: INSERT, UPDATE, DELETE, SELECT, WHERE, IN, BETWEEN, LIKE",
                "ORDER BY, GROUP BY, HAVING, aggregate functions & joins",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "cs_083_05", SubjectId("083"), ChapterPhaseGroup.STANDARD, 5, "Interface Python with SQL", 20,
            listOf(
                "Connecting Python to MySQL via mysql.connector",
                "Creating cursor & executing SQL queries",
                "Fetching results: fetchone(), fetchall() & rowcount",
                "Parameterized queries (%s) & commit() for INSERT/UPDATE/DELETE",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "cs_083_06", SubjectId("083"), ChapterPhaseGroup.STANDARD, 6, "Computer Networks", 10,
            listOf(
                "Evolution of networking (ARPANET, NSFNET, Internet) & switching",
                "Transmission media (twisted pair, coaxial, fibre, wireless)",
                "Network devices (modem, switch, router, gateway) & topologies",
                "Network types (PAN, LAN, MAN, WAN) & protocols (HTTP, FTP, PPP, SMTP, TCP/IP)",
                "Web services: WWW, HTML, XML, URL, domain names & web hosting",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),

        // English Core (301) — 80m Theory + 20m Internal
        CbseChapterSeed(
            "eng_301_01", SubjectId("301"), ChapterPhaseGroup.STANDARD, 1, "Section A: Reading Comprehension", 22,
            listOf(
                "Unseen factual, descriptive or literary passage",
                "Case-based unseen passage with verbal/visual/statistical inputs",
                "Inference, analysis, interpretation & vocabulary questions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "eng_301_02", SubjectId("301"), ChapterPhaseGroup.STANDARD, 2, "Section B: Creative Writing Skills", 18,
            listOf(
                "Notice writing (format, box, 50 words)",
                "Formal & informal invitations and replies",
                "Letters to the editor & application for a job with bio-data",
                "Article writing & report writing (120–150 words)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "eng_301_03", SubjectId("301"), ChapterPhaseGroup.STANDARD, 3, "Section C: Flamingo (Prose & Poetry)", 40,
            listOf(
                "Prose: The Last Lesson, Lost Spring, Deep Water, The Rattrap",
                "Prose: Indigo, Poets and Pancakes, The Interview, Going Places",
                "Poetry: My Mother at Sixty-Six, Keeping Quiet, A Thing of Beauty",
                "Poetry: A Roadside Stand, Aunt Jennifer's Tigers & poetic devices",
                "Extract-based, short & long-answer synthesis questions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "eng_301_04", SubjectId("301"), ChapterPhaseGroup.STANDARD, 4, "Section C: Vistas (Supplementary)", 40,
            listOf(
                "The Third Level, The Tiger King & Journey to the End of the Earth",
                "The Enemy, On the Face of It & Memories of Childhood",
                "Extract-based, character & value-based long-answer questions",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),

        // Painting (049) — 30m Theory + 70m Practical
        CbseChapterSeed(
            "paint_049_01", SubjectId("049"), ChapterPhaseGroup.STANDARD, 1, "Rajasthani & Pahari Schools of Miniature Painting", 10,
            listOf(
                "Origin, development & sub-schools (Mewar, Bundi, Jodhpur, Bikaner, Kishangarh, Jaipur)",
                "Rajasthani works: Maru Ragini, Chaugan Players, Krishna on Swing, Radha (Bani Thani), Bharat Meets Rama",
                "Pahari sub-schools (Basohli, Kangra) & stylistic features",
                "Pahari works: Krishna with Gopis, Nand Yashoda & Krishna with Kinsmen Going to Vrindavana",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "paint_049_02", SubjectId("049"), ChapterPhaseGroup.STANDARD, 2, "Mughal & Deccan Schools of Miniature Painting", 10,
            listOf(
                "Mughal origin, Akbar/Jahangir/Shah Jahan/Aurangzeb eras & features",
                "Mughal works: Krishna Lifting Mount Govardhana, Falcon on a Bird-Rest, Kabir & Raidas, Marriage Procession of Dara Shukoh",
                "Deccan schools (Ahmednagar, Bijapur, Golconda) & features",
                "Deccan works: Hazrat Nizamuddin Auliya & Amir Khusro, Chand Bibi Playing Polo (Chaugan)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
        ),
        CbseChapterSeed(
            "paint_049_03", SubjectId("049"), ChapterPhaseGroup.STANDARD, 3, "Bengal School & Modern Trends in Indian Art", 10,
            listOf(
                "Evolution of the Indian National Flag (1906, 1921, 1947)",
                "Bengal School contribution & works (Journey's End, Shiv and Sati, Radhika, Meghdoot)",
                "Modern Indian paintings (Rama Vanquishing Pride of Ocean, Mother and Child, Haldi Grinders, Mother Teresa)",
                "Modern graphic prints & sculptures (Children, Devi, Of Walls, Man Woman and Tree, Triumph of Labour, Santhal Family, Cries Un-heard, Ganesha)",
                "PYQs & Exemplar",
                "Revision 1",
                "Revision 2"
            )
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

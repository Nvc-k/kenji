package com.kenji.domain.engine

import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.SubjectId
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StudyCurriculumDefaultsTest {

    @Test
    fun `all 6 CBSE subjects have official chapters with unique IDs and sequential attackOrder`() {
        val chapters = StudyCurriculumDefaults.cbseChapters
        assertEquals(50, chapters.size)
        assertEquals(chapters.size, chapters.map { it.id }.toSet().size)

        for (subject in StudyCurriculumDefaults.cbseSubjects) {
            val subjectChapters = chapters.filter { it.subjectId == subject.id }
            assertTrue(subjectChapters.isNotEmpty(), "Subject ${subject.id.code} must have chapters")
            assertEquals(
                (1..subjectChapters.size).toList(),
                subjectChapters.map { it.attackOrder },
                "Attack orders must be sequential for ${subject.id.code}"
            )
        }
    }

    @Test
    fun `chapter counts and key unit weights match CBSE Class 12 syllabus`() {
        val bySubject = StudyCurriculumDefaults.cbseChapters.groupBy { it.subjectId }

        val math = bySubject.getValue(SubjectId("041"))
        assertEquals(13, math.size)
        assertEquals(8, math.count { it.phaseGroup == ChapterPhaseGroup.PHASE_A_NON_CALC })
        assertEquals(5, math.count { it.phaseGroup == ChapterPhaseGroup.PHASE_B_CALC })

        val chem = bySubject.getValue(SubjectId("043"))
        assertEquals(10, chem.size)
        assertEquals(70, chem.sumOf { it.unitWeight })

        assertEquals(14, bySubject.getValue(SubjectId("042")).size)
        assertEquals(6, bySubject.getValue(SubjectId("083")).size)
        assertEquals(4, bySubject.getValue(SubjectId("301")).size)
        assertEquals(3, bySubject.getValue(SubjectId("049")).size)
        for (chapter in StudyCurriculumDefaults.cbseChapters) {
            assertTrue(chapter.topics.size >= 5, "Chapter ${chapter.id} must have thorough subtopics + PYQs + revisions")
            assertTrue(
                "PYQs & Exemplar" in chapter.topics,
                "Chapter ${chapter.id} must include PYQs & Exemplar"
            )
            assertTrue(
                "Revision 1" in chapter.topics && "Revision 2" in chapter.topics,
                "Chapter ${chapter.id} must include Revision 1 and Revision 2"
            )
            assertEquals(chapter.topics, StudyCurriculumDefaults.topicsForChapter(chapter.id, chapter.title))
        }

        val fallback = StudyCurriculumDefaults.topicsForChapter("custom-id", "Custom Topic")
        assertTrue(fallback.isNotEmpty())
        assertTrue(fallback.any { it.contains("Revision", ignoreCase = true) })
    }
}

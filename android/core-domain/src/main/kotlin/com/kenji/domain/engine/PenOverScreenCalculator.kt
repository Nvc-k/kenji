package com.kenji.domain.engine

import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId

data class StudySessionRecord(
    val date: IstDate,
    val pillar: Pillar,
    val subjectId: SubjectId?,
    val kind: SessionKind,
    val durationSec: Int
) {
    init {
        require(durationSec >= 0) { "durationSec must be non-negative" }
    }
}

data class PenOverScreenSummary(
    val date: IstDate,
    val subjectId: SubjectId,
    val videoSec: Int,
    val solveSec: Int,
    val requiredSolveSec: Int,
    val solveDeficitSec: Int
) {
    val hasDeficit: Boolean get() = solveDeficitSec > 0
}

/**
 * Enforces the 2:1 Pen > Screen rule (20m video -> 40m active solving) per (startDateIst, subjectId).
 */
class PenOverScreenCalculator {

    fun calculateForSubject(
        date: IstDate,
        subjectId: SubjectId,
        sessions: List<StudySessionRecord>
    ): PenOverScreenSummary {
        var videoSec = 0
        var solveSec = 0
        for (session in sessions) {
            if (session.date == date && session.pillar == Pillar.CBSE && session.subjectId == subjectId) {
                when (session.kind) {
                    SessionKind.VIDEO -> videoSec += session.durationSec
                    SessionKind.SOLVE, SessionKind.SOLVE_PEN -> solveSec += session.durationSec
                    else -> Unit
                }
            }
        }
        val requiredSolveSec = videoSec * 2
        val solveDeficitSec = maxOf(0, requiredSolveSec - solveSec)
        return PenOverScreenSummary(
            date = date,
            subjectId = subjectId,
            videoSec = videoSec,
            solveSec = solveSec,
            requiredSolveSec = requiredSolveSec,
            solveDeficitSec = solveDeficitSec
        )
    }

    fun calculateAllSubjects(
        date: IstDate,
        sessions: List<StudySessionRecord>
    ): List<PenOverScreenSummary> {
        val subjectIds = sessions
            .asSequence()
            .filter { it.date == date && it.pillar == Pillar.CBSE && it.subjectId != null }
            .mapNotNull { it.subjectId }
            .distinct()
            .toList()
        return subjectIds.map { calculateForSubject(date, it, sessions) }
    }
}

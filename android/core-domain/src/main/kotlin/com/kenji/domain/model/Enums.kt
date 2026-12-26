package com.kenji.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DayMode {
    NORMAL,
    CRUNCH,
    FLOOR,
    REST
}

@Serializable
enum class LogSource {
    LOG_NOW,
    CUSTOM_TIME
}

@Serializable
enum class StudyPhase {
    BASE_MATH_A,
    BASE_MATH_B,
    BRANCH_A_JULY_SPRINT,
    CBSE_PASSED_5_OF_6,
    BRANCH_B_2028_FLOOR,
    BRANCH_B_SEP_OCT,
    BRANCH_B_NOV_DEC,
    BRANCH_B_JAN_2028,
    BRANCH_B_EXAMS_FEB_MAR_2028;

    fun canTransitionTo(next: StudyPhase): Boolean = when (this) {
        BASE_MATH_A -> next == BASE_MATH_B
        BASE_MATH_B -> next == BRANCH_A_JULY_SPRINT || next == BRANCH_B_2028_FLOOR
        BRANCH_A_JULY_SPRINT -> next in setOf(
            CBSE_PASSED_5_OF_6,
            BRANCH_B_2028_FLOOR,
            BRANCH_B_SEP_OCT
        )
        CBSE_PASSED_5_OF_6 -> next in setOf(
            BRANCH_B_SEP_OCT,
            BRANCH_B_NOV_DEC,
            BRANCH_B_JAN_2028,
            BRANCH_B_EXAMS_FEB_MAR_2028
        )
        BRANCH_B_2028_FLOOR -> next == BRANCH_B_SEP_OCT
        BRANCH_B_SEP_OCT -> next == BRANCH_B_NOV_DEC
        BRANCH_B_NOV_DEC -> next == BRANCH_B_JAN_2028
        BRANCH_B_JAN_2028 -> next == BRANCH_B_EXAMS_FEB_MAR_2028
        BRANCH_B_EXAMS_FEB_MAR_2028 -> false
    }
}

@Serializable
enum class ScheduleTier {
    TIER_2_PRE_JOB,
    TIER_1_JOB_CBSE
}

@Serializable
enum class LanguagePhase {
    KO_P1,
    KO_P2,
    JP_P3;

    fun canTransitionTo(next: LanguagePhase): Boolean = when (this) {
        KO_P1 -> next == KO_P2
        KO_P2 -> next == JP_P3
        JP_P3 -> false
    }
}

@Serializable
enum class Pillar {
    CBSE,
    LANGUAGE,
    OTHER,
    TECH,
    FINANCE
}

@Serializable
enum class SessionKind {
    VIDEO,
    SOLVE,
    SOLVE_PEN,
    SOLVE_NO_PEN,
    MOCK,
    REVIEW,
    CONCEPT,
    ANKI,
    IMMERSION,
    READING,
    OUTPUT,
    CUSTOM,
    OTHER;

    fun isPenSolving(): Boolean = this == SOLVE_PEN || this == SOLVE

    fun isPenVerified(): Boolean = isPenSolving() || this == MOCK
}

@Serializable
enum class AnkiBrakeState {
    NORMAL_CARDS,
    NEW_CARDS_LOCKED
}

@Serializable
enum class ErrorStatus {
    PENDING_RESOLVE,
    MASTERED,
    ARCHIVED_DELETED_SYLLABUS
}

@Serializable
enum class MistakeType {
    CONCEPT,
    CALCULATION,
    PEEKED,
    FORMAT
}

@Serializable
enum class ResolveOutcome {
    SOLVED_CLEAN,
    STILL_STUCK
}

@Serializable
enum class ChapterStatus {
    LOCKED_ORDER,
    NOT_STARTED,
    IN_PROGRESS,
    PRACTICED,
    DELETED_2028
}

@Serializable
enum class ChapterPhaseGroup {
    PHASE_A_NON_CALC,
    PHASE_B_CALC,
    STANDARD
}

@Serializable
enum class DeadlineSeverity {
    NONE,
    HEADS_UP,
    PING,
    RED_ALERT,
    FINAL_CHECK
}

@Serializable
enum class DeadlineWindow {
    JULY_2027_SUPP,
    CBSE_2028_PRIVATE
}

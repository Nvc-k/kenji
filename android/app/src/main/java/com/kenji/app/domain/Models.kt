package com.kenji.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class DayType {
    @SerialName("weekday") WEEKDAY,
    @SerialName("weekend") WEEKEND,
}

@Serializable
enum class ScheduleTier {
    @SerialName("tier_2_open") TIER_2_OPEN,
    @SerialName("tier_1_job") TIER_1_JOB,
}

@Serializable
enum class DayMode {
    @SerialName("normal") NORMAL,
    @SerialName("crunch") CRUNCH,
    @SerialName("floor") FLOOR,
    @SerialName("rest") REST,
}

@Serializable
enum class ActiveLang {
    @SerialName("ko") KO,
    @SerialName("ja") JA,
    @SerialName("both") BOTH,
}

@Serializable
enum class LangCode {
    @SerialName("ko") KO,
    @SerialName("ja") JA,
}

@Serializable
enum class StudyPhase(val label: String, val shortLabel: String, val description: String) {
    @SerialName("phase_1_input")
    PHASE_1_INPUT(
        label = "Phase 1: Input Only",
        shortLabel = "P1 · Input",
        description = "Months 1–5 · Hangul, 500 Words + mined sentences, easy listening/reading",
    ),
    @SerialName("phase_2_speaking")
    PHASE_2_SPEAKING(
        label = "Phase 2: Speaking & Texting",
        shortLabel = "P2 · Speak",
        description = "Months 6–11 · 2m self-talks, casual -요 texting, 1×/wk voice chat",
    ),
    @SerialName("phase_3_ja_maint")
    PHASE_3_JA_MAINT(
        label = "Phase 3: JA + KO Maint",
        shortLabel = "P3 · JA+KO",
        description = "Drop KO Anki, keep KO 2h/wk alive, put 85–90% into Japanese",
    ),
}

@Serializable
enum class ItemStatus {
    @SerialName("pending") PENDING,
    @SerialName("done") DONE,
    @SerialName("partial") PARTIAL,
    @SerialName("missed") MISSED,
    @SerialName("na") NA,
}

@Serializable
enum class SkipReason {
    @SerialName("tired") TIRED,
    @SerialName("cbse_priority") CBSE_PRIORITY,
    @SerialName("job_shift") JOB_SHIFT,
    @SerialName("overwhelmed") OVERWHELMED,
    @SerialName("forgot") FORGOT,
    @SerialName("sick") SICK,
    @SerialName("other") OTHER,
}

@Serializable
enum class Pillar {
    @SerialName("lang") LANG,
    @SerialName("cbse") CBSE,
    @SerialName("tech") TECH,
    @SerialName("job") JOB,
    @SerialName("life") LIFE,
}

@Serializable
enum class CbseSubject {
    @SerialName("math") MATH,
    @SerialName("chem") CHEM,
    @SerialName("phys") PHYS,
    @SerialName("cs") CS,
    @SerialName("eng") ENG,
    @SerialName("paint") PAINT,
}

@Serializable
data class LogItem(
    @SerialName("item_key") val itemKey: String,
    @SerialName("pillar") val pillar: Pillar,
    @SerialName("status") val status: ItemStatus = ItemStatus.PENDING,
    @SerialName("target_min") val targetMin: Int,
    @SerialName("actual_min") val actualMin: Int = 0,
    @SerialName("skip_reason") val skipReason: SkipReason? = null,
    @SerialName("lang") val lang: LangCode? = null,
    @SerialName("new_cards") val newCards: Int? = null,
    @SerialName("deck") val deck: String? = null,
    @SerialName("reviewed") val reviewed: Int? = null,
    @SerialName("correct") val correct: Int? = null,
    @SerialName("logged_at") val loggedAt: String? = null,
    @SerialName("subject") val subject: CbseSubject? = null,
    @SerialName("problems") val problems: Int? = null,
    @SerialName("project") val project: String? = null,
    @SerialName("git_commit") val gitCommit: Boolean? = null,
)

@Serializable
data class ExtraEntry(
    @SerialName("id") val id: String,
    @SerialName("pillar") val pillar: Pillar,
    @SerialName("label") val label: String,
    @SerialName("min") val min: Int,
    @SerialName("lang") val lang: LangCode? = null,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
)

@Serializable
data class DailySummary(
    @SerialName("lang_total_min") val langTotalMin: Int,
    @SerialName("anki_total_min") val ankiTotalMin: Int,
    @SerialName("anki_over_22m") val ankiOver22m: Boolean,
    @SerialName("cbse_total_min") val cbseTotalMin: Int,
    @SerialName("cbse_total_problems") val cbseTotalProblems: Int,
    @SerialName("tech_total_min") val techTotalMin: Int,
)

@Serializable
data class DailyLog(
    val date: String,
    val dayType: DayType,
    val scheduleTier: ScheduleTier,
    val dayMode: DayMode,
    val activeLang: ActiveLang,
    val energy: Int = 3,
    val note: String? = null,
    val version: Int = 1,
    val syncSeq: Long = 0L,
    val items: List<LogItem>,
    val extras: List<ExtraEntry> = emptyList(),
)

data class LanguageHours(
    val koHours: Double,
    val jaHours: Double,
)

@Serializable
data class ErrorEntry(
    @SerialName("id") val id: String,
    @SerialName("kind") val kind: String = "study_mistake",
    @SerialName("category") val category: String,
    @SerialName("title") val title: String,
    @SerialName("detail") val detail: String = "",
    @SerialName("fix_rule") val fixRule: String = "",
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("is_deleted") val isDeleted: Boolean = false,
)

data class SkipReasonCount(
    val reason: SkipReason,
    val count: Int,
)

data class AnalyticsSnapshot(
    val streak: Int,
    val languageHours: LanguageHours,
    val lang7dMin: Int,
    val cbse7dMin: Int,
    val tech7dMin: Int,
    val lang30dMin: Int,
    val cbse30dMin: Int,
    val tech30dMin: Int,
    val totalCbseProblems: Int,
    val cbseProblemsBySubject: Map<CbseSubject, Int>,
    val ankiDailyAvgMin: Double,
    val topSkipReasons: List<SkipReasonCount>,
)

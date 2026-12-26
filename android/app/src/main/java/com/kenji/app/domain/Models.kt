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

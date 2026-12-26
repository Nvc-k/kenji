package com.kenji.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

object RollupEngine {
    private val json = Json {
        encodeDefaults = true
        explicitNulls = false
    }

    private fun ItemStatus.countsTowardMinutes(): Boolean =
        this == ItemStatus.DONE || this == ItemStatus.PARTIAL

    fun computeSummary(items: List<LogItem>, extras: List<ExtraEntry>): DailySummary {
        val activeExtras = extras.filter { !it.isDeleted }

        val langItemsMin = items
            .filter { it.pillar == Pillar.LANG && it.status.countsTowardMinutes() }
            .sumOf { it.actualMin }
        val langExtrasMin = activeExtras
            .filter { it.pillar == Pillar.LANG }
            .sumOf { it.min }

        val ankiTotalMin = items
            .filter { SchedulePresets.isAnkiItem(it.itemKey) && it.status.countsTowardMinutes() }
            .sumOf { it.actualMin }

        val cbseItemsMin = items
            .filter { it.pillar == Pillar.CBSE && it.status.countsTowardMinutes() }
            .sumOf { it.actualMin }
        val cbseExtrasMin = activeExtras
            .filter { it.pillar == Pillar.CBSE }
            .sumOf { it.min }
        val cbseTotalProblems = items
            .filter { it.pillar == Pillar.CBSE && it.status.countsTowardMinutes() }
            .sumOf { it.problems ?: 0 }

        val techItemsMin = items
            .filter { it.pillar == Pillar.TECH && it.status.countsTowardMinutes() }
            .sumOf { it.actualMin }
        val techExtrasMin = activeExtras
            .filter { it.pillar == Pillar.TECH || it.pillar == Pillar.JOB }
            .sumOf { it.min }

        return DailySummary(
            langTotalMin = langItemsMin + langExtrasMin,
            ankiTotalMin = ankiTotalMin,
            ankiOver22m = ankiTotalMin > 22,
            cbseTotalMin = cbseItemsMin + cbseExtrasMin,
            cbseTotalProblems = cbseTotalProblems,
            techTotalMin = techItemsMin + techExtrasMin,
        )
    }

    private fun DailyLog.isQualifyingForStreak(): Boolean {
        val modeValid = dayMode == DayMode.NORMAL || dayMode == DayMode.CRUNCH || dayMode == DayMode.FLOOR
        val hasProgress = items.any { it.status == ItemStatus.DONE || it.status == ItemStatus.PARTIAL }
        return modeValid && hasProgress
    }

    fun computeStreak(logsByDate: Map<String, DailyLog>, todayKey: String): Int {
        val today = LocalDate.parse(todayKey)
        val todayLog = logsByDate[todayKey]

        var streak = 0
        var cursor: LocalDate = when {
            todayLog != null && todayLog.isQualifyingForStreak() -> {
                streak = 1
                today.minusDays(1)
            }
            todayLog != null && todayLog.dayMode == DayMode.REST -> {
                today.minusDays(1)
            }
            else -> {
                today.minusDays(1)
            }
        }

        while (true) {
            val log = logsByDate[cursor.toString()] ?: break
            when {
                log.dayMode == DayMode.REST -> cursor = cursor.minusDays(1)
                log.isQualifyingForStreak() -> {
                    streak++
                    cursor = cursor.minusDays(1)
                }
                else -> break
            }
        }

        return streak
    }

    fun computeLanguageHours(
        logs: List<DailyLog>,
        koBaselineHours: Double = 0.0,
        jaBaselineHours: Double = 0.0,
    ): LanguageHours {
        var koMin = 0
        var jaMin = 0

        for (log in logs) {
            val fallbackLang = if (log.activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO

            for (item in log.items) {
                if (item.pillar == Pillar.LANG && item.status.countsTowardMinutes()) {
                    when (item.lang ?: fallbackLang) {
                        LangCode.KO -> koMin += item.actualMin
                        LangCode.JA -> jaMin += item.actualMin
                    }
                }
            }

            for (extra in log.extras) {
                if (!extra.isDeleted && extra.pillar == Pillar.LANG) {
                    when (extra.lang ?: fallbackLang) {
                        LangCode.KO -> koMin += extra.min
                        LangCode.JA -> jaMin += extra.min
                    }
                }
            }
        }

        return LanguageHours(
            koHours = koBaselineHours + (koMin / 60.0),
            jaHours = jaBaselineHours + (jaMin / 60.0),
        )
    }

    @Serializable
    private data class JsonlExtra(
        val pillar: Pillar,
        val label: String,
        val min: Int,
        val lang: LangCode? = null,
    )

    @Serializable
    private data class JsonlLine(
        val date: String,
        @SerialName("day_type") val dayType: DayType,
        @SerialName("schedule_tier") val scheduleTier: ScheduleTier,
        @SerialName("day_mode") val dayMode: DayMode,
        @SerialName("active_lang") val activeLang: ActiveLang,
        val energy: Int,
        val items: List<LogItem>,
        val extras: List<JsonlExtra>,
        val summary: DailySummary,
        val note: String? = null,
    )

    fun toJsonlLine(log: DailyLog): String {
        val summary = computeSummary(log.items, log.extras)
        val activeExtras = log.extras
            .filter { !it.isDeleted }
            .map { JsonlExtra(pillar = it.pillar, label = it.label, min = it.min, lang = it.lang) }

        val record = JsonlLine(
            date = log.date,
            dayType = log.dayType,
            scheduleTier = log.scheduleTier,
            dayMode = log.dayMode,
            activeLang = log.activeLang,
            energy = log.energy,
            items = log.items,
            extras = activeExtras,
            summary = summary,
            note = log.note,
        )
        return json.encodeToString(record)
    }
}

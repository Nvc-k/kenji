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

    @Serializable
    private data class JsonlErrorRecord(
        val type: String = "error_entry",
        val id: String,
        val kind: String,
        val category: String,
        val title: String,
        val detail: String,
        @SerialName("fix_rule") val fixRule: String,
        @SerialName("created_at") val createdAt: Long,
    )

    fun errorToJsonlLine(entry: ErrorEntry): String {
        return json.encodeToString(
            JsonlErrorRecord(
                id = entry.id,
                kind = entry.kind,
                category = entry.category,
                title = entry.title,
                detail = entry.detail,
                fixRule = entry.fixRule,
                createdAt = entry.createdAt,
            ),
        )
    }

    fun shouldShowComebackBanner(logsByDate: Map<String, DailyLog>, targetDateKey: String): Boolean {
        if (logsByDate.isEmpty()) return false
        val targetDate = runCatching { LocalDate.parse(targetDateKey) }.getOrNull() ?: return false
        val earliestLoggedDate = logsByDate.keys.mapNotNull {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }.minOrNull() ?: return false

        // Only trigger if there's history before this gap (so brand new users don't see it on Day 1)
        if (!earliestLoggedDate.isBefore(targetDate.minusDays(2))) return false

        fun isAbsentOrMissed(date: LocalDate): Boolean {
            val log = logsByDate[date.toString()] ?: return true
            if (log.dayMode == DayMode.REST) return false
            return log.items.none { it.status == ItemStatus.DONE || it.status == ItemStatus.PARTIAL }
        }

        // Case 1: 3+ consecutive absent/missed days immediately before targetDate
        val d1 = targetDate.minusDays(1)
        val d2 = targetDate.minusDays(2)
        val d3 = targetDate.minusDays(3)
        if (isAbsentOrMissed(d1) && isAbsentOrMissed(d2) && isAbsentOrMissed(d3)) {
            return true
        }

        // Case 2: Second day of comeback (d-1 was Day 1 back, preceded by 3+ absent/missed days)
        val d4 = targetDate.minusDays(4)
        if (!isAbsentOrMissed(d1) && isAbsentOrMissed(d2) && isAbsentOrMissed(d3) && isAbsentOrMissed(d4)) {
            return earliestLoggedDate.isBefore(d4)
        }

        return false
    }

    fun computeAnalytics(
        logs: List<DailyLog>,
        todayKey: String,
        koBaselineHours: Double,
        jaBaselineHours: Double,
    ): AnalyticsSnapshot {
        val logsByDate = logs.associateBy { it.date }
        val streak = computeStreak(logsByDate, todayKey)
        val languageHours = computeLanguageHours(logs, koBaselineHours, jaBaselineHours)

        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val cutoff7d = today.minusDays(6)
        val cutoff30d = today.minusDays(29)

        var lang7d = 0
        var cbse7d = 0
        var tech7d = 0
        var lang30d = 0
        var cbse30d = 0
        var tech30d = 0

        var totalProblems = 0
        val subjectProblems = mutableMapOf<CbseSubject, Int>()

        var ankiActiveDays = 0
        var ankiTotalMinSum = 0

        val skipCounts = mutableMapOf<SkipReason, Int>()

        for (log in logs) {
            val summary = computeSummary(log.items, log.extras)
            val date = runCatching { LocalDate.parse(log.date) }.getOrNull()
            if (date != null && !date.isAfter(today)) {
                if (!date.isBefore(cutoff7d)) {
                    lang7d += summary.langTotalMin
                    cbse7d += summary.cbseTotalMin
                    tech7d += summary.techTotalMin
                }
                if (!date.isBefore(cutoff30d)) {
                    lang30d += summary.langTotalMin
                    cbse30d += summary.cbseTotalMin
                    tech30d += summary.techTotalMin
                }
            }

            if (summary.ankiTotalMin > 0) {
                ankiActiveDays++
                ankiTotalMinSum += summary.ankiTotalMin
            }

            for (item in log.items) {
                if (item.pillar == Pillar.CBSE && item.status.countsTowardMinutes()) {
                    val probs = item.problems ?: 0
                    if (probs > 0) {
                        totalProblems += probs
                        val subj = item.subject ?: CbseSubject.MATH
                        subjectProblems[subj] = (subjectProblems[subj] ?: 0) + probs
                    }
                }
                if ((item.status == ItemStatus.MISSED || item.status == ItemStatus.PARTIAL) && item.skipReason != null) {
                    skipCounts[item.skipReason] = (skipCounts[item.skipReason] ?: 0) + 1
                }
            }
        }

        val ankiAvg = if (ankiActiveDays > 0) ankiTotalMinSum.toDouble() / ankiActiveDays else 0.0
        val topSkips = skipCounts.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { SkipReasonCount(it.key, it.value) }

        return AnalyticsSnapshot(
            streak = streak,
            languageHours = languageHours,
            lang7dMin = lang7d,
            cbse7dMin = cbse7d,
            tech7dMin = tech7d,
            lang30dMin = lang30d,
            cbse30dMin = cbse30d,
            tech30dMin = tech30d,
            totalCbseProblems = totalProblems,
            cbseProblemsBySubject = subjectProblems,
            ankiDailyAvgMin = ankiAvg,
            topSkipReasons = topSkips,
        )
    }
}

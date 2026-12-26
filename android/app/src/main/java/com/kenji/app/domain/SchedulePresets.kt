package com.kenji.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object SchedulePresets {
    private val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    val KO_ANKI_DECKS: List<String> = listOf(
        "Korean::어휘::500 Words",
        "Korean Extra",
        "Korean Mine",
    )

    val JA_ANKI_DECKS: List<String> = listOf(
        "Japanese",
        "Japanese Extra",
        "Japanese Mine",
    )

    fun getIstDateKey(instant: Instant = Instant.now()): String {
        return instant.atZone(IST_ZONE).toLocalDate().format(DATE_FORMAT)
    }

    fun getIstTimeNow(instant: Instant = Instant.now()): String {
        return instant.atZone(IST_ZONE).toLocalTime().format(TIME_FORMAT)
    }

    fun ankiDecksFor(activeLang: ActiveLang): List<String> = when (activeLang) {
        ActiveLang.KO -> KO_ANKI_DECKS
        ActiveLang.JA -> JA_ANKI_DECKS
        ActiveLang.BOTH -> KO_ANKI_DECKS + JA_ANKI_DECKS
    }

    fun defaultAnkiDeck(activeLang: ActiveLang): String = when (activeLang) {
        ActiveLang.JA -> "Japanese"
        ActiveLang.KO, ActiveLang.BOTH -> "Korean::어휘::500 Words"
    }

    fun getDayType(dateKey: String): DayType {
        val dow = LocalDate.parse(dateKey, DATE_FORMAT).dayOfWeek
        return if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            DayType.WEEKEND
        } else {
            DayType.WEEKDAY
        }
    }

    fun getPlannedItems(
        dateKey: String,
        tier: ScheduleTier,
        activeLang: ActiveLang,
    ): List<LogItem> {
        val dow = LocalDate.parse(dateKey, DATE_FORMAT).dayOfWeek
        val isWeekend = dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY
        val isMonToFri = !isWeekend
        val isMonToSat = dow != DayOfWeek.SUNDAY
        val isTier1 = tier == ScheduleTier.TIER_1_JOB
        val defaultLang = if (activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO

        val items = mutableListOf<LogItem>()

        // Pillar 1: Languages
        items += LogItem(
            itemKey = "lang_morning_anki",
            pillar = Pillar.LANG,
            targetMin = 12,
            lang = defaultLang,
            newCards = 0,
        )

        items += LogItem(
            itemKey = "lang_deadtime_audio",
            pillar = Pillar.LANG,
            targetMin = when {
                isWeekend && isTier1 -> 50
                isWeekend -> 60
                isTier1 -> 40
                else -> 55
            },
            lang = defaultLang,
        )

        if (isMonToFri) {
            items += LogItem(
                itemKey = "lang_midday_read",
                pillar = Pillar.LANG,
                targetMin = if (isTier1) 15 else 20,
                lang = defaultLang,
            )
            items += LogItem(
                itemKey = "lang_evening_block",
                pillar = Pillar.LANG,
                targetMin = if (isTier1) 25 else 30,
                lang = defaultLang,
            )
        }

        items += LogItem(
            itemKey = "lang_presleep_anki",
            pillar = Pillar.LANG,
            targetMin = 10,
            lang = defaultLang,
            newCards = 0,
        )

        if (isWeekend) {
            items += LogItem(
                itemKey = "lang_weekend_block",
                pillar = Pillar.LANG,
                targetMin = if (isTier1) 90 else 95,
                lang = defaultLang,
            )
        }

        // Pillar 2: CBSE 12th (Mon-Sat)
        if (isMonToSat) {
            items += LogItem(
                itemKey = "cbse_study",
                pillar = Pillar.CBSE,
                targetMin = if (isTier1) 50 else 80,
                subject = CbseSubject.MATH,
                problems = 0,
            )
        }

        // Pillar 3: Tech / Portfolio (Mon-Sat)
        if (isMonToSat) {
            items += LogItem(
                itemKey = "tech_block",
                pillar = Pillar.TECH,
                targetMin = if (isTier1) 35 else 60,
                project = "",
                gitCommit = false,
            )
        }

        return items
    }

    fun labelForItemKey(itemKey: String): String = when (itemKey) {
        "lang_morning_anki" -> "Morning Anki"
        "lang_deadtime_audio" -> "Commute / Audio Replay"
        "lang_midday_read" -> "Reading / Hangul"
        "lang_evening_block" -> "Korean CI Video / Shadowing"
        "lang_presleep_anki" -> "Pre-Sleep Anki"
        "lang_weekend_block" -> "Weekend Block"
        "cbse_study" -> "CBSE Study"
        "tech_block" -> "Tech / Portfolio"
        else -> itemKey
    }

    fun timeSlotForItemKey(itemKey: String): String = when (itemKey) {
        "lang_morning_anki" -> "06:30"
        "cbse_study" -> "07:00"
        "tech_block" -> "08:30"
        "lang_deadtime_audio" -> "12:30"
        "lang_midday_read" -> "14:00"
        "lang_evening_block" -> "19:30"
        "lang_weekend_block" -> "16:00"
        "lang_presleep_anki" -> "22:00"
        else -> ""
    }

    fun isAnkiItem(itemKey: String): Boolean =
        itemKey == "lang_morning_anki" || itemKey == "lang_presleep_anki"
}

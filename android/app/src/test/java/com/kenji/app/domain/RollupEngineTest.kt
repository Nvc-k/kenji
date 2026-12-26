package com.kenji.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RollupEngineTest {

    @Test
    fun `getIstDateKey converts UTC boundary to Asia Kolkata`() {
        // 2026-12-26T18:45:00Z is 2026-12-27T00:15:00+05:30 (IST)
        val instant = Instant.parse("2026-12-26T18:45:00Z")
        assertEquals("2026-12-27", SchedulePresets.getIstDateKey(instant))
    }

    @Test
    fun `getPlannedItems returns 7 blocks on Mon-Fri and 4 on Sunday`() {
        // 2026-12-28 is Monday
        val mondayT2 = SchedulePresets.getPlannedItems("2026-12-28", ScheduleTier.TIER_2_OPEN, ActiveLang.KO)
        assertEquals(7, mondayT2.size)
        assertEquals(55, mondayT2.first { it.itemKey == "lang_deadtime_audio" }.targetMin)
        assertEquals(80, mondayT2.first { it.itemKey == "cbse_study" }.targetMin)
        assertEquals(60, mondayT2.first { it.itemKey == "tech_block" }.targetMin)

        // 2026-12-26 is Saturday (weekend + CBSE + Tech = 6 blocks)
        val saturdayT1 = SchedulePresets.getPlannedItems("2026-12-26", ScheduleTier.TIER_1_JOB, ActiveLang.KO)
        assertEquals(6, saturdayT1.size)
        assertEquals(90, saturdayT1.first { it.itemKey == "lang_weekend_block" }.targetMin)
        assertEquals(50, saturdayT1.first { it.itemKey == "cbse_study" }.targetMin)

        // 2026-12-27 is Sunday (4 lang blocks: morning_anki, deadtime_audio, weekend_block, presleep_anki)
        val sundayT2 = SchedulePresets.getPlannedItems("2026-12-27", ScheduleTier.TIER_2_OPEN, ActiveLang.JA)
        assertEquals(4, sundayT2.size)
        assertEquals(95, sundayT2.first { it.itemKey == "lang_weekend_block" }.targetMin)
        assertEquals(LangCode.JA, sundayT2.first().lang)
    }

    @Test
    fun `computeSummary flags Anki over 22m and sums pillars with extras`() {
        val items = listOf(
            LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, actualMin = 15, lang = LangCode.KO, newCards = 15),
            LogItem("lang_presleep_anki", Pillar.LANG, ItemStatus.DONE, 10, actualMin = 10, lang = LangCode.KO, newCards = 0),
            LogItem("lang_deadtime_audio", Pillar.LANG, ItemStatus.PARTIAL, 55, actualMin = 30, lang = LangCode.KO),
            LogItem("cbse_study", Pillar.CBSE, ItemStatus.DONE, 80, actualMin = 80, subject = CbseSubject.MATH, problems = 18),
            LogItem("tech_block", Pillar.TECH, ItemStatus.MISSED, 60, actualMin = 0, skipReason = SkipReason.TIRED),
        )
        val extras = listOf(
            ExtraEntry("e1", Pillar.LANG, "Immersion clip", 20, lang = LangCode.JA, isDeleted = false),
            ExtraEntry("e2", Pillar.TECH, "Bug fix", 25, isDeleted = false),
            ExtraEntry("e3", Pillar.CBSE, "Deleted", 99, isDeleted = true),
        )

        val summary = RollupEngine.computeSummary(items, extras)
        assertEquals(75, summary.langTotalMin) // 15 + 10 + 30 + 20
        assertEquals(25, summary.ankiTotalMin) // 15 + 10
        assertTrue(summary.ankiOver22m)
        assertEquals(80, summary.cbseTotalMin)
        assertEquals(18, summary.cbseTotalProblems)
        assertEquals(25, summary.techTotalMin)
    }

    @Test
    fun `computeStreak handles normal, floor, rest preservation, and absent break`() {
        fun makeLog(date: String, mode: DayMode, doneCount: Int): DailyLog {
            val items = if (doneCount > 0) {
                listOf(LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, 12))
            } else {
                listOf(LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.MISSED, 12, 0))
            }
            return DailyLog(
                date = date,
                dayType = SchedulePresets.getDayType(date),
                scheduleTier = ScheduleTier.TIER_2_OPEN,
                dayMode = mode,
                activeLang = ActiveLang.KO,
                items = items,
            )
        }

        val logs = mapOf(
            "2026-12-26" to makeLog("2026-12-26", DayMode.FLOOR, 1),
            "2026-12-25" to makeLog("2026-12-25", DayMode.REST, 0),
            "2026-12-24" to makeLog("2026-12-24", DayMode.CRUNCH, 1),
            // 2026-12-23 absent -> breaks here
            "2026-12-22" to makeLog("2026-12-22", DayMode.NORMAL, 1),
        )

        assertEquals(2, RollupEngine.computeStreak(logs, "2026-12-26"))
    }

    @Test
    fun `computeLanguageHours splits ko and ja when activeLang is both and adds baselines`() {
        val log = DailyLog(
            date = "2026-12-26",
            dayType = DayType.WEEKEND,
            scheduleTier = ScheduleTier.TIER_2_OPEN,
            dayMode = DayMode.NORMAL,
            activeLang = ActiveLang.BOTH,
            items = listOf(
                LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, actualMin = 30, lang = LangCode.KO),
                LogItem("lang_weekend_block", Pillar.LANG, ItemStatus.DONE, 95, actualMin = 90, lang = LangCode.JA),
            ),
            extras = listOf(
                ExtraEntry("e1", Pillar.LANG, "Podcast", 30, lang = LangCode.KO),
            ),
        )

        val hours = RollupEngine.computeLanguageHours(listOf(log), koBaselineHours = 10.0, jaBaselineHours = 2.5)
        assertEquals(11.0, hours.koHours, 0.001)
        assertEquals(4.0, hours.jaHours, 0.001)
    }

    @Test
    fun `toJsonlLine produces single line NDJSON with summary`() {
        val log = DailyLog(
            date = "2026-12-26",
            dayType = DayType.WEEKEND,
            scheduleTier = ScheduleTier.TIER_2_OPEN,
            dayMode = DayMode.NORMAL,
            activeLang = ActiveLang.KO,
            energy = 4,
            note = "Clean day",
            items = listOf(
                LogItem(
                    itemKey = "lang_morning_anki",
                    pillar = Pillar.LANG,
                    status = ItemStatus.DONE,
                    targetMin = 12,
                    actualMin = 12,
                    lang = LangCode.KO,
                    newCards = 15,
                    deck = "Korean::어휘::500 Words",
                    reviewed = 45,
                    correct = 42,
                    loggedAt = "07:14",
                ),
            ),
        )
        val line = RollupEngine.toJsonlLine(log)
        assertFalse(line.contains("\n"))
        assertTrue(line.contains("\"date\":\"2026-12-26\""))
        assertTrue(line.contains("\"anki_over_22m\":false"))
        assertTrue(line.contains("\"note\":\"Clean day\""))
        assertTrue(line.contains("\"logged_at\":\"07:14\""))
        assertTrue(line.contains("\"reviewed\":45"))
        assertTrue(line.contains("\"correct\":42"))
    }

    @Test
    fun `shouldShowComebackBanner triggers after 3 consecutive absent days`() {
        fun doneLog(date: String) = DailyLog(
            date = date,
            dayType = SchedulePresets.getDayType(date),
            scheduleTier = ScheduleTier.TIER_2_OPEN,
            dayMode = DayMode.NORMAL,
            activeLang = ActiveLang.KO,
            items = listOf(LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, 12)),
        )

        val logs = mapOf(
            "2026-12-20" to doneLog("2026-12-20"),
            // 2026-12-21, 22, 23 absent (3 days)
        )
        assertTrue(RollupEngine.shouldShowComebackBanner(logs, "2026-12-24"))
        assertFalse(RollupEngine.shouldShowComebackBanner(logs, "2026-12-22"))
    }

    @Test
    fun `computeAnalytics aggregates 7d 30d pillars, cbse problems, anki avg, and skip reasons`() {
        val log1 = DailyLog(
            date = "2026-12-26",
            dayType = DayType.WEEKEND,
            scheduleTier = ScheduleTier.TIER_2_OPEN,
            dayMode = DayMode.NORMAL,
            activeLang = ActiveLang.KO,
            items = listOf(
                LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, actualMin = 12, lang = LangCode.KO),
                LogItem("cbse_study", Pillar.CBSE, ItemStatus.DONE, 80, actualMin = 80, subject = CbseSubject.MATH, problems = 15),
                LogItem("tech_block", Pillar.TECH, ItemStatus.MISSED, 60, actualMin = 0, skipReason = SkipReason.TIRED),
            ),
        )
        val log2 = DailyLog(
            date = "2026-12-25",
            dayType = DayType.WEEKDAY,
            scheduleTier = ScheduleTier.TIER_2_OPEN,
            dayMode = DayMode.CRUNCH,
            activeLang = ActiveLang.KO,
            items = listOf(
                LogItem("lang_morning_anki", Pillar.LANG, ItemStatus.DONE, 12, actualMin = 14, lang = LangCode.KO),
                LogItem("cbse_study", Pillar.CBSE, ItemStatus.PARTIAL, 80, actualMin = 40, subject = CbseSubject.CHEM, problems = 7, skipReason = SkipReason.TIRED),
            ),
        )

        val snap = RollupEngine.computeAnalytics(listOf(log1, log2), "2026-12-26", 0.0, 0.0)
        assertEquals(2, snap.streak)
        assertEquals(26, snap.lang7dMin)
        assertEquals(120, snap.cbse7dMin)
        assertEquals(22, snap.totalCbseProblems)
        assertEquals(15, snap.cbseProblemsBySubject[CbseSubject.MATH])
        assertEquals(7, snap.cbseProblemsBySubject[CbseSubject.CHEM])
        assertEquals(13.0, snap.ankiDailyAvgMin, 0.001)
        assertEquals(SkipReason.TIRED, snap.topSkipReasons.first().reason)
        assertEquals(2, snap.topSkipReasons.first().count)
    }
}

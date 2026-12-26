package com.kenji.app.data.anki

import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.domain.engine.AnkiGuardrailEngine
import com.kenji.domain.engine.AnkiGuardrailState
import com.kenji.domain.engine.DailyAnkiRecord
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import org.junit.Assert.assertEquals
import org.junit.Test

class AnkiAndBackdatingTest {

    @Test
    fun `mergeContentProviderReading computes remaining delta and preserves max(cp, manual)`() {
        val date = IstDate("2027-01-18")
        val initialDeck = AnkiDeckRemaining(
            deckName = "Korean::Core2k",
            learnRemaining = 5,
            reviewRemaining = 30,
            newRemaining = 10
        )

        val firstRead = AnkiContentProviderReader.mergeContentProviderReading(
            existing = null,
            date = date,
            deck = initialDeck,
            estimatedCpDurationSec = 0,
            nowMs = 1000L
        )
        assertEquals(45, firstRead.baselineRemainingCount)
        assertEquals(45, firstRead.latestRemainingCount)
        assertEquals(0, firstRead.reviewCount)

        // Simulate user logging 18m (1080s) manual Anki
        val withManual = firstRead.copy(
            source = "MANUAL",
            manualDurationSec = 1080,
            durationSec = 1080
        )

        // Subsequent ContentProvider read shows 20 cards remaining (25 completed) and cpDuration=0
        val laterDeck = AnkiDeckRemaining(
            deckName = "Korean::Core2k",
            learnRemaining = 0,
            reviewRemaining = 15,
            newRemaining = 5
        )
        val merged = AnkiContentProviderReader.mergeContentProviderReading(
            existing = withManual,
            date = date,
            deck = laterDeck,
            estimatedCpDurationSec = 0,
            nowMs = 2000L
        )

        assertEquals(45, merged.baselineRemainingCount)
        assertEquals(20, merged.latestRemainingCount)
        assertEquals(25, merged.reviewCount)
        // max(cp, manual) preserves 1080s manual duration
        assertEquals(1080, merged.durationSec)
        assertEquals("MERGED", merged.source)
    }

    @Test
    fun `backdated Anki log recalculates Comeback Rule and clears false missed-day lock`() {
        val engine = AnkiGuardrailEngine()
        val today = IstDate("2027-01-18")
        val jan14 = IstDate("2027-01-14")
        val backdatedDay = IstDate("2027-01-16")

        // Before backdating: Jan 14 had activity, then 3 missed days (Jan 15, 16, 17) -> comebackRemainingDays = 2
        val beforeHistory = mapOf(
            jan14 to DailyAnkiRecord(
                date = jan14,
                dayMode = DayMode.NORMAL,
                ankiDurationSec = 600,
                ankiReviews = 20,
                totalStudySec = 600
            )
        )
        val beforeResult = engine.evaluateToday(
            currentState = AnkiGuardrailState(
                brakeState = AnkiBrakeState.NORMAL_CARDS,
                brakeLastEvaluatedDate = null,
                comebackRemainingDays = 0,
                comebackLastDecrementedDate = null
            ),
            todayIst = today,
            todayDurationSec = 0,
            todayReviews = 0,
            historyLookup = { beforeHistory[it] }
        )
        assertEquals(2, beforeResult.state.comebackRemainingDays)

        // User backdates a 600s, 30-review Anki session on Jan 16 in Progress > History
        val afterHistory = beforeHistory + (
            backdatedDay to DailyAnkiRecord(
                date = backdatedDay,
                dayMode = DayMode.NORMAL,
                ankiDurationSec = 600,
                ankiReviews = 30,
                totalStudySec = 600
            )
        )
        val recalculated = engine.recalculateFrom(
            fromDate = backdatedDay,
            todayIst = today,
            initialState = AnkiGuardrailState(
                brakeState = AnkiBrakeState.NORMAL_CARDS,
                brakeLastEvaluatedDate = null,
                comebackRemainingDays = 0,
                comebackLastDecrementedDate = null
            ),
            historyLookup = { afterHistory[it] }
        )

        // Only 1 missed day (Jan 17) before today -> comebackRemainingDays = 0
        assertEquals(0, recalculated.comebackRemainingDays)
        assertEquals(AnkiBrakeState.NORMAL_CARDS, recalculated.brakeState)
    }

    @Test
    fun `AnkiDeckMapper cleans hierarchy names and filters Default and unrelated phase decks`() {
        assertEquals("Korean", AnkiDeckMapper.toDisplayName("Korean::어휘::500 Words"))
        assertEquals("Korean Extra", AnkiDeckMapper.toDisplayName("Korean::Extra"))
        assertEquals("Korean Mine", AnkiDeckMapper.toDisplayName("Korean::Mining"))
        assertEquals("Kaishi 1.5k", AnkiDeckMapper.toDisplayName("Kaishi 1.5k"))

        val rawDecks = listOf(
            AnkiDeckRemaining("Default", 0, 0, 0),
            AnkiDeckRemaining("Korean::어휘::500 Words", 2, 16, 0),
            AnkiDeckRemaining("Korean::Extra", 0, 4, 2),
            AnkiDeckRemaining("Kaishi 1.5k", 1, 10, 5)
        )

        val koDecks = AnkiDeckMapper.filterForPhase(rawDecks, LanguagePhase.KO_P1)
        assertEquals(listOf("Korean::어휘::500 Words", "Korean::Extra"), koDecks.map { it.deckName })
        assertEquals(18, koDecks.first().dueRemaining)

        val jpDecks = AnkiDeckMapper.filterForPhase(rawDecks, LanguagePhase.JP_P3)
        assertEquals(listOf("Kaishi 1.5k"), jpDecks.map { it.deckName })

        // Fallback when only unrelated non-Default decks exist
        val fallbackDecks = AnkiDeckMapper.filterForPhase(
            listOf(AnkiDeckRemaining("Default", 0, 0, 0), AnkiDeckRemaining("CustomDeck", 1, 2, 0)),
            LanguagePhase.KO_P1
        )
        assertEquals(listOf("CustomDeck"), fallbackDecks.map { it.deckName })
    }
}

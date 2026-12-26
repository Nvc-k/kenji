package com.kenji.app.data.anki

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LanguagePhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

enum class AnkiUnavailableReason {
    NOT_INSTALLED,
    PERMISSION_DENIED,
    EMPTY_OR_STALE,
    QUERY_FAILED
}

data class AnkiDeckRemaining(
    val deckName: String,
    val learnRemaining: Int,
    val reviewRemaining: Int,
    val newRemaining: Int
) {
    val dueRemaining: Int get() = learnRemaining + reviewRemaining
    val totalRemaining: Int get() = learnRemaining + reviewRemaining + newRemaining
}

data class AnkiDeckStatus(
    val rawDeckName: String,
    val displayName: String,
    val dueCount: Int,
    val newCount: Int,
    val completedToday: Int
) {
    val totalRemaining: Int get() = dueCount + newCount
}

data class AnkiLiveSummary(
    val decks: List<AnkiDeckStatus>,
    val totalDueCount: Int,
    val totalNewCount: Int,
    val readResult: AnkiReadResult?
)

sealed interface AnkiReadResult {
    data class Success(val decks: List<AnkiDeckRemaining>) : AnkiReadResult
    data class Unavailable(val reason: AnkiUnavailableReason, val message: String) : AnkiReadResult
}

object AnkiDeckMapper {

    fun defaultDeckNameForPhase(phase: LanguagePhase): String = when (phase) {
        LanguagePhase.KO_P1, LanguagePhase.KO_P2 -> "Korean::어휘::500 Words"
        LanguagePhase.JP_P3 -> "Kaishi 1.5k"
    }

    fun toDisplayName(rawDeckName: String): String {
        val trimmed = rawDeckName.trim()
        if (trimmed.isEmpty()) return "Anki"

        val normalized = trimmed.lowercase()
        return when {
            normalized == "korean::어휘::500 words" -> "Korean"
            normalized.startsWith("korean::") && normalized.contains("extra") -> "Korean Extra"
            normalized.startsWith("korean::") && (normalized.contains("mine") || normalized.contains("mining")) -> "Korean Mine"
            normalized == "kaishi 1.5k" || normalized.endsWith("::kaishi 1.5k") -> "Kaishi 1.5k"
            trimmed.contains("::") -> {
                val parts = trimmed.split("::").map { it.trim() }.filter { it.isNotEmpty() }
                when {
                    parts.isEmpty() -> trimmed
                    parts.size == 1 -> parts.first()
                    else -> "${parts.first()} ${parts.last()}".trim()
                }
            }
            else -> trimmed
        }
    }

    fun filterForPhase(
        decks: List<AnkiDeckRemaining>,
        phase: LanguagePhase
    ): List<AnkiDeckRemaining> {
        val nonDefault = decks.filterNot { it.deckName.trim().equals("Default", ignoreCase = true) }
        if (nonDefault.isEmpty()) return emptyList()

        val phaseMatched = when (phase) {
            LanguagePhase.KO_P1, LanguagePhase.KO_P2 -> {
                nonDefault.filter { deck ->
                    val lower = deck.deckName.lowercase()
                    !isJapaneseDeck(lower) && (isKoreanDeck(lower) || nonDefault.none { isKoreanDeck(it.deckName.lowercase()) })
                }
            }
            LanguagePhase.JP_P3 -> {
                nonDefault.filter { deck ->
                    val lower = deck.deckName.lowercase()
                    !isKoreanDeck(lower) && (isJapaneseDeck(lower) || nonDefault.none { isJapaneseDeck(it.deckName.lowercase()) })
                }
            }
        }

        val filtered = phaseMatched.ifEmpty { nonDefault }
        val leafDecks = filtered.filter { deck ->
            val prefix = "${deck.deckName}::"
            filtered.none { other -> other !== deck && other.deckName.startsWith(prefix) }
        }
        return leafDecks
            .ifEmpty { filtered }
            .distinctBy { toDisplayName(it.deckName) }
    }

    private fun isKoreanDeck(lowerName: String): Boolean =
        lowerName.contains("korean") || lowerName.contains("한국") || lowerName.contains("어휘")

    private fun isJapaneseDeck(lowerName: String): Boolean =
        lowerName.contains("kaishi") || lowerName.contains("japanese") || lowerName.contains("nihongo") || lowerName.startsWith("jp::")
}

class AnkiContentProviderReader(private val context: Context) {

    fun isAnkiDroidInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(ANKI_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun hasDatabasePermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, ANKI_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
    }

    suspend fun readDecksRemaining(): AnkiReadResult = withContext(Dispatchers.IO) {
        if (!isAnkiDroidInstalled()) {
            return@withContext AnkiReadResult.Unavailable(
                reason = AnkiUnavailableReason.NOT_INSTALLED,
                message = "AnkiDroid (com.ichi2.anki) is not installed"
            )
        }
        if (!hasDatabasePermission()) {
            return@withContext AnkiReadResult.Unavailable(
                reason = AnkiUnavailableReason.PERMISSION_DENIED,
                message = "AnkiDroid database permission not granted"
            )
        }

        try {
            val uri = Uri.parse(DECKS_URI)
            val projection = arrayOf(COL_DECK_NAME, COL_DECK_COUNT)
            val decks = mutableListOf<AnkiDeckRemaining>()
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(COL_DECK_NAME)
                val countIdx = cursor.getColumnIndex(COL_DECK_COUNT)
                while (cursor.moveToNext()) {
                    val deckName = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                    if (deckName.isBlank()) continue
                    val rawCounts = if (countIdx >= 0) cursor.getString(countIdx).orEmpty() else ""
                    val (learn, rev, newCards) = parseDeckCountsJson(rawCounts)
                    decks += AnkiDeckRemaining(
                        deckName = deckName,
                        learnRemaining = learn,
                        reviewRemaining = rev,
                        newRemaining = newCards
                    )
                }
            } ?: return@withContext AnkiReadResult.Unavailable(
                reason = AnkiUnavailableReason.EMPTY_OR_STALE,
                message = "AnkiDroid ContentProvider returned a null cursor"
            )

            if (decks.isEmpty()) {
                AnkiReadResult.Unavailable(
                    reason = AnkiUnavailableReason.EMPTY_OR_STALE,
                    message = "No decks returned by AnkiDroid"
                )
            } else {
                AnkiReadResult.Success(decks)
            }
        } catch (se: SecurityException) {
            AnkiReadResult.Unavailable(
                reason = AnkiUnavailableReason.PERMISSION_DENIED,
                message = se.message ?: "SecurityException querying AnkiDroid"
            )
        } catch (e: Exception) {
            AnkiReadResult.Unavailable(
                reason = AnkiUnavailableReason.QUERY_FAILED,
                message = e.message ?: "Failed to query AnkiDroid ContentProvider"
            )
        }
    }

    companion object {
        const val ANKI_PACKAGE = "com.ichi2.anki"
        const val ANKI_PERMISSION = "com.ichi2.anki.permission.READ_WRITE_DATABASE"
        private const val DECKS_URI = "content://com.ichi2.anki.flashcards/decks"
        private const val COL_DECK_NAME = "deck_name"
        private const val COL_DECK_COUNT = "deck_count"

        internal fun parseDeckCountsJson(raw: String): Triple<Int, Int, Int> {
            if (raw.isBlank()) return Triple(0, 0, 0)
            return runCatching {
                val arr = Json.parseToJsonElement(raw).jsonArray
                val learn = arr.getOrNull(0)?.jsonPrimitive?.intOrNull?.coerceAtLeast(0) ?: 0
                val rev = arr.getOrNull(1)?.jsonPrimitive?.intOrNull?.coerceAtLeast(0) ?: 0
                val newCards = arr.getOrNull(2)?.jsonPrimitive?.intOrNull?.coerceAtLeast(0) ?: 0
                Triple(learn, rev, newCards)
            }.getOrDefault(Triple(0, 0, 0))
        }

        /**
         * Computes an updated [AnkiDailySnapshotEntity] from a ContentProvider deck reading,
         * preserving baseline_remaining_count, computing completed delta, and applying max(cp, manual).
         */
        fun mergeContentProviderReading(
            existing: AnkiDailySnapshotEntity?,
            date: IstDate,
            deck: AnkiDeckRemaining,
            estimatedCpDurationSec: Int = 0,
            nowMs: Long
        ): AnkiDailySnapshotEntity {
            val remainingNow = deck.totalRemaining
            val baseline = existing?.baselineRemainingCount ?: remainingNow
            val completedDelta = (baseline - remainingNow).coerceAtLeast(0)
            val cpDurationSec = maxOf(existing?.cpDurationSec ?: 0, estimatedCpDurationSec.coerceAtLeast(0))
            val manualDurationSec = existing?.manualDurationSec ?: 0
            val mergedDuration = maxOf(manualDurationSec, cpDurationSec, existing?.durationSec ?: 0)
            val source = when {
                existing == null -> "CONTENT_PROVIDER"
                existing.source == "MANUAL" || manualDurationSec > 0 -> "MERGED"
                else -> existing.source
            }
            return AnkiDailySnapshotEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                date = date.iso,
                deckName = deck.deckName,
                source = source,
                baselineRemainingCount = baseline,
                latestRemainingCount = remainingNow,
                cpDurationSec = cpDurationSec,
                manualDurationSec = manualDurationSec,
                durationSec = mergedDuration,
                newCount = existing?.newCount ?: 0,
                reviewCount = maxOf(existing?.reviewCount ?: 0, completedDelta),
                correctCount = existing?.correctCount ?: 0,
                lapsesCount = existing?.lapsesCount ?: 0,
                updatedAtMs = nowMs
            )
        }
    }
}

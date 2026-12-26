package com.kenji.app.data.anki

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.kenji.app.data.local.entity.AnkiDailySnapshotEntity
import com.kenji.domain.model.IstDate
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
    val totalRemaining: Int get() = learnRemaining + reviewRemaining + newRemaining
}

sealed interface AnkiReadResult {
    data class Success(val decks: List<AnkiDeckRemaining>) : AnkiReadResult
    data class Unavailable(val reason: AnkiUnavailableReason, val message: String) : AnkiReadResult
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

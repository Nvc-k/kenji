package com.kenji.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kenji.app.BuildConfig
import com.kenji.domain.model.IstDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "kenji_v2_prefs")

data class KenjiSettings(
    val apiBaseUrl: String = BuildConfig.DEFAULT_API_URL,
    val syncToken: String = BuildConfig.DEFAULT_API_KEY,
    val lastSyncCursorMs: Long = 0L,
    val timerStartedAtMs: Long? = null,
    val timerKind: String? = null,
    val timerSubjectId: String? = null,
    val timerChapterId: String? = null,
    val timerStartDateIst: String? = null,
    val timerNote: String = "",
    val dismissedBacklogDate: String? = null,
    val dismissedBacklogKeys: Set<String> = emptySet(),
    val activeAnkiDeckName: String = DEFAULT_ANKI_DECK_NAME
) {
    companion object {
        const val DEFAULT_ANKI_DECK_NAME = "Korean::어휘::500 Words"
    }
}

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<KenjiSettings> = context.settingsDataStore.data.map { prefs ->
        KenjiSettings(
            apiBaseUrl = prefs[KEY_API_BASE_URL]?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_API_URL,
            syncToken = prefs[KEY_SYNC_TOKEN]?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_API_KEY,
            lastSyncCursorMs = prefs[KEY_LAST_SYNC_CURSOR_MS] ?: 0L,
            timerStartedAtMs = prefs[KEY_TIMER_STARTED_AT_MS],
            timerKind = prefs[KEY_TIMER_KIND],
            timerSubjectId = prefs[KEY_TIMER_SUBJECT_ID],
            timerChapterId = prefs[KEY_TIMER_CHAPTER_ID],
            timerStartDateIst = prefs[KEY_TIMER_START_DATE_IST],
            timerNote = prefs[KEY_TIMER_NOTE] ?: "",
            dismissedBacklogDate = prefs[KEY_DISMISSED_BACKLOG_DATE],
            dismissedBacklogKeys = prefs[KEY_DISMISSED_BACKLOG_KEYS] ?: emptySet(),
            activeAnkiDeckName = prefs[KEY_ACTIVE_ANKI_DECK_NAME]?.takeIf { it.isNotBlank() }
                ?: KenjiSettings.DEFAULT_ANKI_DECK_NAME
        )
    }

    suspend fun getSnapshot(): KenjiSettings = settingsFlow.first()

    suspend fun updateSyncConfig(apiBaseUrl: String, syncToken: String) {
        context.settingsDataStore.edit { prefs ->
            val cleanUrl = apiBaseUrl.trim().trimEnd('/')
            val cleanToken = syncToken.trim()
            if (cleanUrl.isNotBlank()) prefs[KEY_API_BASE_URL] = cleanUrl else prefs.remove(KEY_API_BASE_URL)
            if (cleanToken.isNotBlank()) prefs[KEY_SYNC_TOKEN] = cleanToken else prefs.remove(KEY_SYNC_TOKEN)
        }
    }

    suspend fun updateLastSyncCursorMs(cursorMs: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC_CURSOR_MS] = cursorMs
        }
    }

    suspend fun saveActiveTimer(
        startedAtMs: Long,
        kind: String,
        subjectId: String?,
        chapterId: String?,
        startDateIst: String,
        note: String = ""
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_TIMER_STARTED_AT_MS] = startedAtMs
            prefs[KEY_TIMER_KIND] = kind
            if (subjectId != null) prefs[KEY_TIMER_SUBJECT_ID] = subjectId else prefs.remove(KEY_TIMER_SUBJECT_ID)
            if (chapterId != null) prefs[KEY_TIMER_CHAPTER_ID] = chapterId else prefs.remove(KEY_TIMER_CHAPTER_ID)
            prefs[KEY_TIMER_START_DATE_IST] = startDateIst
            prefs[KEY_TIMER_NOTE] = note.trim()
        }
    }

    suspend fun clearActiveTimer() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(KEY_TIMER_STARTED_AT_MS)
            prefs.remove(KEY_TIMER_KIND)
            prefs.remove(KEY_TIMER_SUBJECT_ID)
            prefs.remove(KEY_TIMER_CHAPTER_ID)
            prefs.remove(KEY_TIMER_START_DATE_IST)
            prefs.remove(KEY_TIMER_NOTE)
        }
    }

    suspend fun setActiveAnkiDeckName(deckName: String) {
        val trimmed = deckName.trim()
        if (trimmed.isBlank()) return
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_ACTIVE_ANKI_DECK_NAME] = trimmed
        }
    }

    suspend fun dismissBacklogBlock(date: IstDate, blockKey: String) {
        context.settingsDataStore.edit { prefs ->
            val currentDate = prefs[KEY_DISMISSED_BACKLOG_DATE]
            val existing = if (currentDate == date.iso) {
                prefs[KEY_DISMISSED_BACKLOG_KEYS] ?: emptySet()
            } else {
                emptySet()
            }
            prefs[KEY_DISMISSED_BACKLOG_DATE] = date.iso
            prefs[KEY_DISMISSED_BACKLOG_KEYS] = existing + blockKey
        }
    }

    suspend fun clearDismissedBacklogIfStale(today: IstDate) {
        context.settingsDataStore.edit { prefs ->
            val storedDate = prefs[KEY_DISMISSED_BACKLOG_DATE]
            if (storedDate != null && storedDate != today.iso) {
                prefs.remove(KEY_DISMISSED_BACKLOG_DATE)
                prefs.remove(KEY_DISMISSED_BACKLOG_KEYS)
            }
        }
    }

    companion object {
        private val KEY_API_BASE_URL = stringPreferencesKey("api_base_url")
        private val KEY_SYNC_TOKEN = stringPreferencesKey("sync_token")
        private val KEY_LAST_SYNC_CURSOR_MS = longPreferencesKey("last_sync_cursor_ms")
        private val KEY_TIMER_STARTED_AT_MS = longPreferencesKey("timer_started_at_ms")
        private val KEY_TIMER_KIND = stringPreferencesKey("timer_kind")
        private val KEY_TIMER_SUBJECT_ID = stringPreferencesKey("timer_subject_id")
        private val KEY_TIMER_CHAPTER_ID = stringPreferencesKey("timer_chapter_id")
        private val KEY_TIMER_START_DATE_IST = stringPreferencesKey("timer_start_date_ist")
        private val KEY_TIMER_NOTE = stringPreferencesKey("timer_note")
        private val KEY_DISMISSED_BACKLOG_DATE = stringPreferencesKey("dismissed_backlog_date")
        private val KEY_DISMISSED_BACKLOG_KEYS = stringSetPreferencesKey("dismissed_backlog_keys")
        private val KEY_ACTIVE_ANKI_DECK_NAME = stringPreferencesKey("active_anki_deck_name")
    }
}

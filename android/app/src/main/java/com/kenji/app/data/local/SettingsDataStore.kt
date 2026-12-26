package com.kenji.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kenji.app.BuildConfig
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
    val timerStartDateIst: String? = null
)

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<KenjiSettings> = context.settingsDataStore.data.map { prefs ->
        KenjiSettings(
            apiBaseUrl = prefs[KEY_API_BASE_URL]?.takeIf { it.isNotBlank() } ?: BuildConfig.DEFAULT_API_URL,
            syncToken = prefs[KEY_SYNC_TOKEN] ?: BuildConfig.DEFAULT_API_KEY,
            lastSyncCursorMs = prefs[KEY_LAST_SYNC_CURSOR_MS] ?: 0L,
            timerStartedAtMs = prefs[KEY_TIMER_STARTED_AT_MS],
            timerKind = prefs[KEY_TIMER_KIND],
            timerSubjectId = prefs[KEY_TIMER_SUBJECT_ID],
            timerChapterId = prefs[KEY_TIMER_CHAPTER_ID],
            timerStartDateIst = prefs[KEY_TIMER_START_DATE_IST]
        )
    }

    suspend fun getSnapshot(): KenjiSettings = settingsFlow.first()

    suspend fun updateSyncConfig(apiBaseUrl: String, syncToken: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_API_BASE_URL] = apiBaseUrl.trim().trimEnd('/')
            prefs[KEY_SYNC_TOKEN] = syncToken.trim()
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
        startDateIst: String
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_TIMER_STARTED_AT_MS] = startedAtMs
            prefs[KEY_TIMER_KIND] = kind
            if (subjectId != null) prefs[KEY_TIMER_SUBJECT_ID] = subjectId else prefs.remove(KEY_TIMER_SUBJECT_ID)
            if (chapterId != null) prefs[KEY_TIMER_CHAPTER_ID] = chapterId else prefs.remove(KEY_TIMER_CHAPTER_ID)
            prefs[KEY_TIMER_START_DATE_IST] = startDateIst
        }
    }

    suspend fun clearActiveTimer() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(KEY_TIMER_STARTED_AT_MS)
            prefs.remove(KEY_TIMER_KIND)
            prefs.remove(KEY_TIMER_SUBJECT_ID)
            prefs.remove(KEY_TIMER_CHAPTER_ID)
            prefs.remove(KEY_TIMER_START_DATE_IST)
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
    }
}

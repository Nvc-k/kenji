package com.kenji.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.ScheduleTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kenji_settings")

data class AppSettings(
    val apiUrl: String = "",
    val apiKey: String = "",
    val scheduleTier: ScheduleTier = ScheduleTier.TIER_2_OPEN,
    val activeLang: ActiveLang = ActiveLang.KO,
    val koBaselineHours: Double = 0.0,
    val jaBaselineHours: Double = 0.0,
    val syncCursor: Long = 0L,
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val API_URL = stringPreferencesKey("api_url")
        val API_KEY = stringPreferencesKey("api_key")
        val SCHEDULE_TIER = stringPreferencesKey("schedule_tier")
        val ACTIVE_LANG = stringPreferencesKey("active_lang")
        val KO_BASELINE_HOURS = doublePreferencesKey("ko_baseline_hours")
        val JA_BASELINE_HOURS = doublePreferencesKey("ja_baseline_hours")
        val SYNC_CURSOR = longPreferencesKey("sync_cursor")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val tierName = prefs[Keys.SCHEDULE_TIER] ?: ScheduleTier.TIER_2_OPEN.name
        val langName = prefs[Keys.ACTIVE_LANG] ?: ActiveLang.KO.name
        AppSettings(
            apiUrl = prefs[Keys.API_URL] ?: "",
            apiKey = prefs[Keys.API_KEY] ?: "",
            scheduleTier = runCatching { ScheduleTier.valueOf(tierName) }.getOrDefault(ScheduleTier.TIER_2_OPEN),
            activeLang = runCatching { ActiveLang.valueOf(langName) }.getOrDefault(ActiveLang.KO),
            koBaselineHours = prefs[Keys.KO_BASELINE_HOURS] ?: 0.0,
            jaBaselineHours = prefs[Keys.JA_BASELINE_HOURS] ?: 0.0,
            syncCursor = prefs[Keys.SYNC_CURSOR] ?: 0L,
        )
    }

    suspend fun updateSettings(
        apiUrl: String? = null,
        apiKey: String? = null,
        scheduleTier: ScheduleTier? = null,
        activeLang: ActiveLang? = null,
        koBaselineHours: Double? = null,
        jaBaselineHours: Double? = null,
        syncCursor: Long? = null,
    ) {
        context.dataStore.edit { prefs ->
            apiUrl?.let { prefs[Keys.API_URL] = it.trim().trimEnd('/') }
            apiKey?.let { prefs[Keys.API_KEY] = it.trim() }
            scheduleTier?.let { prefs[Keys.SCHEDULE_TIER] = it.name }
            activeLang?.let { prefs[Keys.ACTIVE_LANG] = it.name }
            koBaselineHours?.let { prefs[Keys.KO_BASELINE_HOURS] = it }
            jaBaselineHours?.let { prefs[Keys.JA_BASELINE_HOURS] = it }
            syncCursor?.let { prefs[Keys.SYNC_CURSOR] = it }
        }
    }
}

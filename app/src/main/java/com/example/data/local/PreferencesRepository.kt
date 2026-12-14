package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "hk_studio_prefs")

data class StudioPreferences(
    val languageCode: String = "en", // en, hi, ur
    val defaultResolution: String = ExportResolution.FHD_1080.label,
    val defaultFps: Int = 30,
    val snapToPlayhead: Boolean = true,
    val autosaveEnabled: Boolean = true,
    val localGuestMode: Boolean = false
)

class PreferencesRepository(private val context: Context) {
    private val dataStore = context.applicationContext.studioPrefsDataStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DEFAULT_RES = stringPreferencesKey("default_export_resolution")
        val DEFAULT_FPS = intPreferencesKey("default_export_fps")
        val SNAP_PLAYHEAD = booleanPreferencesKey("snap_to_playhead")
        val AUTOSAVE = booleanPreferencesKey("autosave_enabled")
        val LOCAL_GUEST = booleanPreferencesKey("local_guest_mode")
    }

    val preferencesFlow: Flow<StudioPreferences> = dataStore.data.map { prefs ->
        StudioPreferences(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            defaultResolution = prefs[Keys.DEFAULT_RES] ?: ExportResolution.FHD_1080.label,
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 30,
            snapToPlayhead = prefs[Keys.SNAP_PLAYHEAD] ?: true,
            autosaveEnabled = prefs[Keys.AUTOSAVE] ?: true,
            localGuestMode = prefs[Keys.LOCAL_GUEST] ?: false
        )
    }

    suspend fun setLanguage(code: String) {
        val normalized = if (code in listOf("en", "hi", "ur")) code else "en"
        dataStore.edit { it[Keys.LANGUAGE] = normalized }
    }

    suspend fun setDefaultResolution(res: String) {
        dataStore.edit { it[Keys.DEFAULT_RES] = res }
    }

    suspend fun setDefaultFps(fps: Int) {
        dataStore.edit { it[Keys.DEFAULT_FPS] = fps }
    }

    suspend fun setSnapToPlayhead(enabled: Boolean) {
        dataStore.edit { it[Keys.SNAP_PLAYHEAD] = enabled }
    }

    suspend fun setAutosaveEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTOSAVE] = enabled }
    }

    suspend fun setLocalGuestMode(enabled: Boolean) {
        dataStore.edit { it[Keys.LOCAL_GUEST] = enabled }
    }
}

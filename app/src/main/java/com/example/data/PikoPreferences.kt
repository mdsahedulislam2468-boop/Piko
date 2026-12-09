package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PikoLanguage
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pikoDataStore: DataStore<Preferences> by preferencesDataStore(name = "piko_user_prefs")

class PikoPreferences(private val context: Context) {

    val languageFlow: Flow<PikoLanguage> = context.pikoDataStore.data.map { prefs ->
        PikoLanguage.fromRaw(prefs[KEY_LANGUAGE])
    }

    val themeModeFlow: Flow<ThemeMode> = context.pikoDataStore.data.map { prefs ->
        ThemeMode.fromRaw(prefs[KEY_THEME])
    }

    val remindersEnabledFlow: Flow<Boolean> = context.pikoDataStore.data.map { prefs ->
        prefs[KEY_REMINDERS] ?: true
    }

    val guideCompletedFlow: Flow<Boolean> = context.pikoDataStore.data.map { prefs ->
        prefs[KEY_GUIDE_COMPLETED] ?: false
    }

    suspend fun setLanguage(language: PikoLanguage) {
        context.pikoDataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pikoDataStore.edit { it[KEY_THEME] = mode.name }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.pikoDataStore.edit { it[KEY_REMINDERS] = enabled }
    }

    suspend fun setGuideCompleted(completed: Boolean) {
        context.pikoDataStore.edit { it[KEY_GUIDE_COMPLETED] = completed }
    }

    private companion object {
        val KEY_LANGUAGE = stringPreferencesKey("piko_language")
        val KEY_THEME = stringPreferencesKey("piko_theme_mode")
        val KEY_REMINDERS = booleanPreferencesKey("piko_reminders_enabled")
        val KEY_GUIDE_COMPLETED = booleanPreferencesKey("piko_guide_completed")
    }
}

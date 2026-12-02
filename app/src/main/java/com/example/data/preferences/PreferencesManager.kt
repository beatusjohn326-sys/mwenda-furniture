package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mwendaDataStore: DataStore<Preferences> by preferencesDataStore(name = "mwenda_settings")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
    }

    val selectedLanguage: Flow<AppLanguage> = context.mwendaDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val isDarkMode: Flow<Boolean?> = context.mwendaDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.mwendaDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.mwendaDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}

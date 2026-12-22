package com.masahati.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "masahati_prefs")

/** Theme switching modes (match the reference app). */
object ThemeMode {
    const val MANUAL = "manual"
    const val AUTO = "auto"
    const val POWER = "power"
}

object PrefsKeys {
    val THEME_ID = stringPreferencesKey("theme_id")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val POWER_SAVE = booleanPreferencesKey("power_save")
    val LAST_DARK = stringPreferencesKey("last_dark_theme")
    val LAST_LIGHT = stringPreferencesKey("last_light_theme")
    val SORT = stringPreferencesKey("sort")
    val GROUP = stringPreferencesKey("group")
}

data class AppPrefs(
    val themeId: String = "original",
    val themeMode: String = ThemeMode.MANUAL,
    val powerSave: Boolean = false,
    val lastDarkTheme: String = "original",
    val lastLightTheme: String = "royal",
    val sort: String = "newest",
    val group: String = "none"
)

class PreferencesRepository(private val context: Context) {
    val prefs: Flow<AppPrefs> = context.dataStore.data.map { p ->
        AppPrefs(
            themeId = p[PrefsKeys.THEME_ID] ?: "original",
            themeMode = p[PrefsKeys.THEME_MODE] ?: ThemeMode.MANUAL,
            powerSave = p[PrefsKeys.POWER_SAVE] ?: false,
            lastDarkTheme = p[PrefsKeys.LAST_DARK] ?: "original",
            lastLightTheme = p[PrefsKeys.LAST_LIGHT] ?: "royal",
            sort = p[PrefsKeys.SORT] ?: "newest",
            group = p[PrefsKeys.GROUP] ?: "none"
        )
    }

    suspend fun setTheme(id: String, isDark: Boolean) {
        context.dataStore.edit { p ->
            p[PrefsKeys.THEME_ID] = id
            if (isDark) p[PrefsKeys.LAST_DARK] = id else p[PrefsKeys.LAST_LIGHT] = id
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[PrefsKeys.THEME_MODE] = mode }
    }

    suspend fun setPowerSave(on: Boolean) {
        context.dataStore.edit { it[PrefsKeys.POWER_SAVE] = on }
    }

    suspend fun setSort(sort: String) {
        context.dataStore.edit { it[PrefsKeys.SORT] = sort }
    }

    suspend fun setGroup(group: String) {
        context.dataStore.edit { it[PrefsKeys.GROUP] = group }
    }

    suspend fun resetTheme() {
        context.dataStore.edit {
            it[PrefsKeys.THEME_ID] = "original"
            it[PrefsKeys.THEME_MODE] = ThemeMode.MANUAL
            it[PrefsKeys.POWER_SAVE] = false
            it[PrefsKeys.LAST_DARK] = "original"
            it[PrefsKeys.LAST_LIGHT] = "royal"
        }
    }
}

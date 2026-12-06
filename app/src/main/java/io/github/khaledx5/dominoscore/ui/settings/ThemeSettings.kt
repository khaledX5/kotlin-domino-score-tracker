package io.github.khaledx5.dominoscore.ui.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Light, dark, or whatever the phone uses. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }
}

/** Keeps the theme choice. An interface, so screens and the activity can be tested without DataStore. */
interface ThemeSettingsStore {
    val mode: Flow<ThemeMode>

    suspend fun setMode(mode: ThemeMode)
}

/** Stores the theme by name; an unknown or missing value means the phone decides. */
class DataStoreThemeSettingsStore @Inject constructor(private val dataStore: DataStore<Preferences>) :
    ThemeSettingsStore {

    override val mode: Flow<ThemeMode> = dataStore.data.map { preferences ->
        ThemeMode.entries.firstOrNull { it.name == preferences[THEME_MODE] } ?: ThemeMode.SYSTEM
    }

    override suspend fun setMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}

package io.github.khaledx5.dominoscore.audio

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The winner tunes to pick from in the settings. */
enum class WinnerTune(val track: MusicTrack) {
    /** "الله يا بلادنا الله", the tune the app always had. */
    ALLAH_YA_BILADNA(MusicTrack.WINNER),

    /** "ابني بطل الدنيا كلها". */
    WORLD_CHAMPION(MusicTrack.WINNER_WORLD_CHAMPION),
    ;

    companion object {
        val DEFAULT = ALLAH_YA_BILADNA

        /** A saved name that no tune has any more (or never had) falls back to the default. */
        fun fromName(name: String?): WinnerTune = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/**
 * What the player chose for sound. [gameplayEnabled] is the 😂 laugh button and [cricketsEnabled] the
 * 🦗 crickets button; each has its own switch and only plays when tapped. One switch turns every game
 * event sound on or off; it never touches the tap sounds or the winner tune. [winnerTune] is which
 * winner tune plays when [winnerEnabled] is on.
 */
data class MusicSettings(
    val gameplayEnabled: Boolean = true,
    val winnerEnabled: Boolean = true,
    val volume: Float = DEFAULT_VOLUME,
    val eventSoundsEnabled: Boolean = true,
    val cricketsEnabled: Boolean = true,
    val winnerTune: WinnerTune = WinnerTune.DEFAULT,
) {

    /** Whether the button of this tap sound is switched on. */
    fun allowsTapSound(track: MusicTrack): Boolean = when (track) {
        MusicTrack.CRICKETS -> cricketsEnabled
        else -> gameplayEnabled
    }

    companion object {
        const val DEFAULT_VOLUME = 0.8f
    }
}

interface MusicSettingsStore {
    val settings: Flow<MusicSettings>

    suspend fun setGameplayEnabled(enabled: Boolean)

    suspend fun setWinnerEnabled(enabled: Boolean)

    suspend fun setVolume(volume: Float)

    suspend fun setEventSoundsEnabled(enabled: Boolean)

    suspend fun setCricketsEnabled(enabled: Boolean)

    suspend fun setWinnerTune(tune: WinnerTune)
}

/** Keeps the music settings on the device with DataStore, so they survive restarts and updates. */
class DataStoreMusicSettingsStore @Inject constructor(private val dataStore: DataStore<Preferences>) :
    MusicSettingsStore {

    override val settings: Flow<MusicSettings> = dataStore.data.map { preferences ->
        MusicSettings(
            gameplayEnabled = preferences[GAMEPLAY_ENABLED] ?: true,
            winnerEnabled = preferences[WINNER_ENABLED] ?: true,
            volume = preferences[VOLUME] ?: MusicSettings.DEFAULT_VOLUME,
            eventSoundsEnabled = preferences[EVENT_SOUNDS_ENABLED] ?: true,
            cricketsEnabled = preferences[CRICKETS_ENABLED] ?: true,
            winnerTune = WinnerTune.fromName(preferences[WINNER_TUNE]),
        )
    }

    override suspend fun setGameplayEnabled(enabled: Boolean) {
        dataStore.edit { it[GAMEPLAY_ENABLED] = enabled }
    }

    override suspend fun setWinnerEnabled(enabled: Boolean) {
        dataStore.edit { it[WINNER_ENABLED] = enabled }
    }

    override suspend fun setVolume(volume: Float) {
        dataStore.edit { it[VOLUME] = volume.coerceIn(0f, 1f) }
    }

    override suspend fun setEventSoundsEnabled(enabled: Boolean) {
        dataStore.edit { it[EVENT_SOUNDS_ENABLED] = enabled }
    }

    override suspend fun setCricketsEnabled(enabled: Boolean) {
        dataStore.edit { it[CRICKETS_ENABLED] = enabled }
    }

    override suspend fun setWinnerTune(tune: WinnerTune) {
        dataStore.edit { it[WINNER_TUNE] = tune.name }
    }

    private companion object {
        val GAMEPLAY_ENABLED = booleanPreferencesKey("music_gameplay_enabled")
        val WINNER_ENABLED = booleanPreferencesKey("music_winner_enabled")
        val VOLUME = floatPreferencesKey("music_volume")
        val EVENT_SOUNDS_ENABLED = booleanPreferencesKey("sound_events_enabled")
        val CRICKETS_ENABLED = booleanPreferencesKey("sound_crickets_enabled")
        val WINNER_TUNE = stringPreferencesKey("music_winner_tune")
    }
}

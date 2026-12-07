package io.github.khaledx5.dominoscore.audio

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class GameplayMusicState {
    STOPPED,
    PLAYING,
}

/** Milliseconds since boot, behind an interface so the event cooldown can be tested on the JVM. */
fun interface ElapsedTime {
    fun millis(): Long
}

/**
 * Plays the app's sounds. Each plays once, like a doorbell, and a finished one releases its player.
 * Only one sound plays at a time, by priority: the winner tune, then game event sounds, then the
 * laugh. Missing or unreadable files simply mean no sound. Call from the main thread.
 */
@Singleton
class GameAudioManager @Inject constructor(
    private val playerFactory: MusicPlayerFactory,
    private val audioFocus: AudioFocus,
    private val elapsedTime: ElapsedTime,
) {
    private val _gameplayState = MutableStateFlow(GameplayMusicState.STOPPED)
    val gameplayState: StateFlow<GameplayMusicState> = _gameplayState.asStateFlow()

    private var gameplayPlayer: MusicPlayer? = null
    private var gameplayTrack: MusicTrack? = null
    private var eventPlayer: MusicPlayer? = null
    private var winnerPlayer: MusicPlayer? = null
    private var lastEventStartedAt: Long? = null
    private var volume = FULL_VOLUME

    /**
     * Plays a tap sound (the laugh, or the crickets) once from the start. It is a tap, so it cuts off
     * whatever is playing, including the other tap sound.
     */
    fun playGameplayMusic(track: MusicTrack = MusicTrack.GAMEPLAY) {
        require(track in TAP_SOUNDS) { "$track is not a tap sound" }
        stopAllMusic()
        val player = start(track, onCompletion = ::stopGameplayMusic) ?: return
        gameplayPlayer = player
        gameplayTrack = track
        _gameplayState.value = GameplayMusicState.PLAYING
    }

    /** Stops [track] if it is the tap sound playing now; the other tap sound keeps playing. */
    fun stopTapSound(track: MusicTrack) {
        if (gameplayTrack == track) stopGameplayMusic()
    }

    fun stopGameplayMusic() {
        gameplayPlayer?.release()
        gameplayPlayer = null
        gameplayTrack = null
        _gameplayState.value = GameplayMusicState.STOPPED
        abandonFocusIfSilent()
    }

    /**
     * Plays a game event sound once. The winner tune is never interrupted, and an event within
     * [EVENT_COOLDOWN_MS] of the last one is dropped, so rapid taps never stack sounds. Otherwise it
     * replaces an older event sound or the laugh.
     */
    fun playEventSound(track: MusicTrack) {
        require(track.isEventSound) { "$track is not a game event sound" }
        if (winnerPlayer != null) return
        val now = elapsedTime.millis()
        if (lastEventStartedAt?.let { now - it < EVENT_COOLDOWN_MS } == true) return
        stopAllMusic()
        eventPlayer = start(track, onCompletion = ::stopEventSound) ?: return
        lastEventStartedAt = now
    }

    fun stopEventSound() {
        eventPlayer?.release()
        eventPlayer = null
        abandonFocusIfSilent()
    }

    /** Stops everything else first, so nothing ever overlaps the winner tune. */
    fun playWinnerMusic(tune: WinnerTune = WinnerTune.DEFAULT) {
        stopAllMusic()
        winnerPlayer = start(tune.track, onCompletion = ::stopWinnerMusic)
    }

    fun stopAllMusic() {
        stopGameplayMusic()
        stopEventSound()
        stopWinnerMusic()
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(SILENT, FULL_VOLUME)
        applyVolume(volume)
    }

    fun release() = stopAllMusic()

    /** Loads and starts [track], or returns null when the file is missing or focus is refused. */
    private fun start(track: MusicTrack, onCompletion: () -> Unit): MusicPlayer? {
        val player = playerFactory.create(track, onCompletion) ?: return null
        if (!audioFocus.request(::onFocusChange)) {
            player.release()
            return null
        }
        player.setVolume(volume)
        player.start()
        return player
    }

    private fun stopWinnerMusic() {
        winnerPlayer?.release()
        winnerPlayer = null
        abandonFocusIfSilent()
    }

    private fun abandonFocusIfSilent() {
        if (gameplayPlayer == null && eventPlayer == null && winnerPlayer == null) audioFocus.abandon()
    }

    private fun applyVolume(value: Float) {
        gameplayPlayer?.setVolume(value)
        eventPlayer?.setVolume(value)
        winnerPlayer?.setVolume(value)
    }

    /** A short sound is not worth resuming: a call or another app simply ends it. */
    private fun onFocusChange(change: FocusChange) {
        when (change) {
            FocusChange.LOST, FocusChange.LOST_TRANSIENTLY -> stopAllMusic()
            FocusChange.DUCK -> applyVolume(volume * DUCK_FACTOR)
            FocusChange.GAINED -> applyVolume(volume)
        }
    }

    companion object {
        /** A second event this soon after the last one is dropped. */
        const val EVENT_COOLDOWN_MS = 1_500L
        private const val SILENT = 0f
        private const val FULL_VOLUME = 1f
        private const val DUCK_FACTOR = 0.2f
        private val TAP_SOUNDS = setOf(MusicTrack.GAMEPLAY, MusicTrack.CRICKETS)
    }
}

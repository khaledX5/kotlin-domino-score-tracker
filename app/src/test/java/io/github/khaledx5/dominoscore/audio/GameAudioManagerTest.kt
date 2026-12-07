package io.github.khaledx5.dominoscore.audio

import io.github.khaledx5.dominoscore.audio.GameplayMusicState.PLAYING
import io.github.khaledx5.dominoscore.audio.GameplayMusicState.STOPPED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameAudioManagerTest {

    private class FakePlayer(val track: MusicTrack, val onCompletion: () -> Unit) : MusicPlayer {
        var playing = false
        var released = false
        var lastVolume = -1f
        var starts = 0

        override fun start() {
            playing = true
            starts++
        }

        override fun setVolume(volume: Float) {
            lastVolume = volume
        }

        override fun release() {
            playing = false
            released = true
        }
    }

    private class FakeFocus : AudioFocus {
        var granted = true
        var held = false
        var listener: ((FocusChange) -> Unit)? = null

        override fun request(onChange: (FocusChange) -> Unit): Boolean {
            listener = onChange
            held = granted
            return granted
        }

        override fun abandon() {
            held = false
        }
    }

    private val created = mutableListOf<FakePlayer>()
    private var filesMissing = false
    private val focus = FakeFocus()
    private val audio = GameAudioManager(
        playerFactory = { track, onCompletion ->
            if (filesMissing) null else FakePlayer(track, onCompletion).also { created += it }
        },
        audioFocus = focus,
        elapsedTime = { now },
    )
    private var now = 10_000L

    private fun gameplay() = created.last { it.track == MusicTrack.GAMEPLAY }

    private fun winner() = created.last { it.track == MusicTrack.WINNER }

    @Test
    fun gameplayMusicIsStoppedUntilAsked() {
        assertEquals(STOPPED, audio.gameplayState.value)
        assertTrue(created.isEmpty())
    }

    @Test
    fun theGameplayTunePlaysOnceAndReleasesItselfWhenItEnds() {
        audio.playGameplayMusic()
        val tune = gameplay()
        assertEquals(PLAYING, audio.gameplayState.value)

        tune.onCompletion()

        assertTrue(tune.released)
        assertEquals(STOPPED, audio.gameplayState.value)
        assertFalse(focus.held)
    }

    @Test
    fun tappingAgainStartsTheTuneOverLikeADoorbell() {
        audio.playGameplayMusic()
        val first = gameplay()

        audio.playGameplayMusic()

        assertTrue(first.released)
        assertEquals(2, created.size)
        assertTrue(gameplay().playing)
        assertEquals(PLAYING, audio.gameplayState.value)
    }

    @Test
    fun stoppingReleasesThePlayer() {
        audio.playGameplayMusic()
        val player = gameplay()

        audio.stopGameplayMusic()

        assertEquals(STOPPED, audio.gameplayState.value)
        assertTrue(player.released)
        assertFalse(focus.held)
    }

    @Test
    fun winnerMusicStopsTheGameplayMusicFirst() {
        audio.playGameplayMusic()
        val gameplay = gameplay()

        audio.playWinnerMusic()

        assertTrue(gameplay.released)
        assertEquals(STOPPED, audio.gameplayState.value)
        assertTrue(winner().playing)
    }

    @Test
    fun winnerMusicReleasesItselfWhenItEnds() {
        audio.playWinnerMusic()
        val winner = winner()

        winner.onCompletion()

        assertTrue(winner.released)
        assertFalse(focus.held)
    }

    @Test
    fun missingFilesMeanNoMusicAndNoCrash() {
        filesMissing = true

        audio.playGameplayMusic()
        audio.playWinnerMusic()

        assertEquals(STOPPED, audio.gameplayState.value)
        assertFalse(focus.held)
    }

    @Test
    fun deniedFocusMeansNoMusic() {
        focus.granted = false

        audio.playGameplayMusic()

        assertEquals(STOPPED, audio.gameplayState.value)
        assertTrue(gameplay().released)
    }

    @Test
    fun aCallEndsTheTune() {
        audio.playGameplayMusic()
        val tune = gameplay()

        focus.listener!!(FocusChange.LOST_TRANSIENTLY)

        assertTrue(tune.released)
        assertEquals(STOPPED, audio.gameplayState.value)
    }

    @Test
    fun anotherAppTakingOverEndsTheWinnerTuneToo() {
        audio.playWinnerMusic()
        val tune = winner()

        focus.listener!!(FocusChange.LOST)

        assertTrue(tune.released)
        assertFalse(focus.held)
    }

    @Test
    fun duckingLowersTheVolumeUntilFocusReturns() {
        audio.setVolume(0.5f)
        audio.playGameplayMusic()

        focus.listener!!(FocusChange.DUCK)
        assertEquals(0.1f, gameplay().lastVolume, 0.001f)

        focus.listener!!(FocusChange.GAINED)
        assertEquals(0.5f, gameplay().lastVolume, 0.001f)
    }

    @Test
    fun volumeIsClampedAndAppliedToThePlayingTrack() {
        audio.playGameplayMusic()

        audio.setVolume(3f)

        assertEquals(1f, gameplay().lastVolume, 0.001f)
    }

    @Test
    fun releaseStopsEverything() {
        audio.playWinnerMusic()

        audio.release()

        assertTrue(winner().released)
        assertEquals(STOPPED, audio.gameplayState.value)
    }

    private fun event() = created.last { it.track.isEventSound }

    @Test
    fun anEventSoundPlaysOnceAndReleasesItselfWhenItEnds() {
        audio.playEventSound(MusicTrack.EVENT_EQUAL_SCORES)

        assertTrue(event().playing)
        event().onCompletion()

        assertTrue(event().released)
        assertFalse(focus.held)
    }

    @Test
    fun anEventSoundCutsTheLaugh() {
        audio.playGameplayMusic()

        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)

        assertTrue(gameplay().released)
        assertTrue(event().playing)
        assertEquals(STOPPED, audio.gameplayState.value)
    }

    @Test
    fun aLaughTapCutsAnEventSound() {
        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)

        audio.playGameplayMusic()

        assertTrue(event().released)
        assertTrue(gameplay().playing)
    }

    @Test
    fun theWinnerTuneIsNeverInterruptedByAnEvent() {
        audio.playWinnerMusic()

        audio.playEventSound(MusicTrack.EVENT_FINAL_STRETCH)

        assertTrue(winner().playing)
        assertTrue(created.none { it.track.isEventSound })
    }

    @Test
    fun theWorldChampionTuneIsAWinnerTuneToo() {
        audio.playWinnerMusic(WinnerTune.WORLD_CHAMPION)

        audio.playEventSound(MusicTrack.EVENT_FINAL_STRETCH)

        assertEquals(listOf(MusicTrack.WINNER_WORLD_CHAMPION), created.map { it.track })
        assertTrue(created.single().playing)
    }

    @Test
    fun theWinnerTuneStopsAnEventSound() {
        audio.playEventSound(MusicTrack.EVENT_FINAL_STRETCH)

        audio.playWinnerMusic()

        assertTrue(event().released)
        assertTrue(winner().playing)
    }

    @Test
    fun aSecondEventWithinTheCooldownIsDropped() {
        audio.playEventSound(MusicTrack.EVENT_EQUAL_SCORES)
        now += GameAudioManager.EVENT_COOLDOWN_MS - 1

        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)

        assertEquals(listOf(MusicTrack.EVENT_EQUAL_SCORES), created.filter { it.track.isEventSound }.map { it.track })
        assertTrue(event().playing)
    }

    @Test
    fun aLaterEventReplacesOneStillPlayingWithoutOverlap() {
        audio.playEventSound(MusicTrack.EVENT_EQUAL_SCORES)
        val first = event()
        now += GameAudioManager.EVENT_COOLDOWN_MS

        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)

        assertTrue(first.released)
        assertEquals(MusicTrack.EVENT_LARGE_PENALTY, event().track)
        assertEquals(1, created.count { it.playing })
    }

    @Test
    fun aMissingEventFileIsSilentAndStartsNoCooldown() {
        filesMissing = true
        audio.playEventSound(MusicTrack.EVENT_EQUAL_SCORES)
        filesMissing = false

        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)

        assertTrue(event().playing)
    }

    @Test
    fun losingFocusOrGoingToTheBackgroundStopsAnEventSound() {
        audio.playEventSound(MusicTrack.EVENT_EQUAL_SCORES)
        focus.listener!!(FocusChange.LOST_TRANSIENTLY)
        assertTrue(event().released)

        now += GameAudioManager.EVENT_COOLDOWN_MS
        audio.playEventSound(MusicTrack.EVENT_LARGE_PENALTY)
        audio.stopAllMusic()
        assertTrue(event().released)
    }

    @Test
    fun onlyEventTracksCanBePlayedAsEvents() {
        assertThrows(IllegalArgumentException::class.java) { audio.playEventSound(MusicTrack.WINNER) }
    }

    @Test
    fun theCricketsCutOffTheLaughAndPlayOnceLikeIt() {
        audio.playGameplayMusic()
        val laugh = gameplay()

        audio.playGameplayMusic(MusicTrack.CRICKETS)
        val crickets = created.last { it.track == MusicTrack.CRICKETS }

        assertTrue(laugh.released)
        assertTrue(crickets.playing)
        assertEquals(PLAYING, audio.gameplayState.value)
        crickets.onCompletion()
        assertEquals(STOPPED, audio.gameplayState.value)
    }

    @Test(expected = IllegalArgumentException::class)
    fun theWinnerTuneIsNotATapSound() {
        audio.playGameplayMusic(MusicTrack.WINNER)
    }
}

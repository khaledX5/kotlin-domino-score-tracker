package io.github.khaledx5.dominoscore.audio

import io.github.khaledx5.dominoscore.domain.testing.FakeGameRepository
import io.github.khaledx5.dominoscore.domain.usecase.EndRoundUseCase
import io.github.khaledx5.dominoscore.domain.usecase.ObserveActiveGameUseCase
import io.github.khaledx5.dominoscore.domain.usecase.StartGameUseCase
import io.github.khaledx5.dominoscore.testing.FakeMusicSettingsStore
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import io.github.khaledx5.dominoscore.testing.RecordingAudio
import io.github.khaledx5.dominoscore.testing.testClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MusicControllerTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val audio = RecordingAudio()
    private val store = FakeMusicSettingsStore()
    private val games = FakeGameRepository()
    private val scope = TestScope(mainDispatcherRule.dispatcher)
    private val controller = MusicController(audio.manager, store, ObserveActiveGameUseCase(games), scope)
    private val startGame = StartGameUseCase(games, testClock)

    @Test
    fun everyTapOfTheMusicButtonPlaysTheTuneOnce() {
        controller.playGameplayMusic()
        controller.playGameplayMusic()

        assertEquals(listOf(MusicTrack.GAMEPLAY, MusicTrack.GAMEPLAY), audio.started)
        assertEquals(GameplayMusicState.PLAYING, controller.gameplayState.value)
    }

    @Test
    fun theCricketsButtonPlaysTheCricketsOnce() {
        controller.playGameplayMusic(MusicTrack.CRICKETS)

        assertEquals(listOf(MusicTrack.CRICKETS), audio.started)
    }

    @Test
    fun disabledGameplayMusicIgnoresTheButton() = runTest {
        store.setGameplayEnabled(false)

        controller.playGameplayMusic()

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun disablingGameplayMusicStopsItAtOnce() = runTest {
        controller.playGameplayMusic()

        store.setGameplayEnabled(false)

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun disabledCricketsIgnoreTheirButton() = runTest {
        store.setCricketsEnabled(false)

        controller.playGameplayMusic(MusicTrack.CRICKETS)

        assertEquals(emptyList<MusicTrack>(), audio.started)
    }

    @Test
    fun eachTapSoundFollowsItsOwnSwitch() = runTest {
        store.setGameplayEnabled(false)
        controller.playGameplayMusic(MusicTrack.CRICKETS)

        store.setGameplayEnabled(true)
        store.setCricketsEnabled(false)
        controller.playGameplayMusic()

        assertEquals(listOf(MusicTrack.CRICKETS, MusicTrack.GAMEPLAY), audio.started)
    }

    @Test
    fun disablingTheCricketsStopsThemAtOnce() = runTest {
        controller.playGameplayMusic(MusicTrack.CRICKETS)

        store.setCricketsEnabled(false)

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun disablingTheCricketsLeavesTheLaughPlaying() = runTest {
        controller.playGameplayMusic()

        store.setCricketsEnabled(false)

        assertEquals(GameplayMusicState.PLAYING, controller.gameplayState.value)
    }

    @Test
    fun goingToTheBackgroundStopsTheMusic() {
        controller.playGameplayMusic()

        controller.onAppBackground()

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun theWinnerTunePlaysOnlyWhenEnabled() = runTest {
        controller.celebrateWinner()
        assertEquals(listOf(MusicTrack.WINNER), audio.started)

        store.setWinnerEnabled(false)
        controller.celebrateWinner()
        assertEquals(listOf(MusicTrack.WINNER), audio.started)
    }

    @Test
    fun theWinnerGetsTheTunePickedInTheSettings() = runTest {
        store.setWinnerTune(WinnerTune.WORLD_CHAMPION)

        controller.celebrateWinner()

        assertEquals(listOf(MusicTrack.WINNER_WORLD_CHAMPION), audio.started)
    }

    @Test
    fun noWinnerTuneAtAllWhenTheWinnerMusicIsOff() = runTest {
        store.setWinnerTune(WinnerTune.WORLD_CHAMPION)
        store.setWinnerEnabled(false)

        controller.celebrateWinner()

        assertEquals(emptyList<MusicTrack>(), audio.started)
    }

    @Test
    fun celebratingStopsTheGameplayMusic() {
        controller.playGameplayMusic()

        controller.celebrateWinner()

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun theSavedVolumeIsApplied() = runTest {
        store.setVolume(0.3f)
        controller.playGameplayMusic()

        assertEquals(0.3f, audio.volume, 0.001f)
    }

    @Test
    fun replacingTheGameStopsItsMusic() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        controller.playGameplayMusic()

        startGame(targetScore = 100, playerNames = listOf("Ali", "Sara"), replaceActiveGame = true)

        assertEquals(GameplayMusicState.STOPPED, controller.gameplayState.value)
    }

    @Test
    fun theMusicKeepsPlayingWhileTheSameGameChanges() = runTest {
        startGame(targetScore = 100, playerNames = listOf("Omar", "Mona"))
        controller.playGameplayMusic()

        EndRoundUseCase(games, testClock)()

        assertEquals(GameplayMusicState.PLAYING, controller.gameplayState.value)
    }
}

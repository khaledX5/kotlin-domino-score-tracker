package io.github.khaledx5.dominoscore.ui.settings

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.khaledx5.dominoscore.audio.MusicSettings
import io.github.khaledx5.dominoscore.audio.WinnerTune
import io.github.khaledx5.dominoscore.ui.theme.DominoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MusicOptionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val laughChanges = mutableListOf<Boolean>()
    private val cricketsChanges = mutableListOf<Boolean>()
    private val tunePicks = mutableListOf<WinnerTune>()

    private fun show(settings: MusicSettings) {
        composeRule.setContent {
            DominoTheme {
                MusicOptions(
                    settings = settings,
                    onGameplayMusicChange = { laughChanges += it },
                    onWinnerMusicChange = {},
                    onCricketsChange = { cricketsChanges += it },
                    onWinnerTuneChange = { tunePicks += it },
                    onVolumeChange = {},
                )
            }
        }
    }

    @Test
    fun theCricketsSwitchTurnsOnlyTheCricketsOff() {
        show(MusicSettings())

        composeRule.onNodeWithText("Crickets button").assertIsOn().performClick()

        assertEquals(listOf(false), cricketsChanges)
        assertEquals(emptyList<Boolean>(), laughChanges)
    }

    @Test
    fun theSavedWinnerTuneIsSelectedAndTheOtherOneCanBePicked() {
        show(MusicSettings(winnerTune = WinnerTune.ALLAH_YA_BILADNA))

        composeRule.onNodeWithText("Allah ya biladna Allah").assertIsSelected()
        composeRule.onNodeWithText("My son, the world champion").assertIsNotSelected().performClick()

        assertEquals(listOf(WinnerTune.WORLD_CHAMPION), tunePicks)
    }

    @Test
    fun noTuneToPickWhenTheWinnerMusicIsOff() {
        show(MusicSettings(winnerEnabled = false))

        composeRule.onNodeWithText("Allah ya biladna Allah").assertDoesNotExist()
        composeRule.onNodeWithText("My son, the world champion").assertDoesNotExist()
    }

    @Test
    fun theCricketsSwitchTurnsThemBackOn() {
        show(MusicSettings(cricketsEnabled = false))

        composeRule.onNodeWithText("Crickets button").assertIsOff().performClick()

        assertEquals(listOf(true), cricketsChanges)
    }
}

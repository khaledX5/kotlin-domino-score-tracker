package io.github.khaledx5.dominoscore.ui.settings

import io.github.khaledx5.dominoscore.audio.MusicSettings
import io.github.khaledx5.dominoscore.audio.WinnerTune
import io.github.khaledx5.dominoscore.testing.FakeMusicSettingsStore
import io.github.khaledx5.dominoscore.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    private val themeStore = object : ThemeSettingsStore {
        val saved = MutableStateFlow(ThemeMode.SYSTEM)
        override val mode: Flow<ThemeMode> = saved

        override suspend fun setMode(mode: ThemeMode) {
            saved.value = mode
        }
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class RecordingLanguageSettings(var stored: AppLanguage) : LanguageSettings {
        val changes = mutableListOf<AppLanguage>()

        override fun current(): AppLanguage = stored

        override fun change(language: AppLanguage) {
            changes += language
            stored = language
        }
    }

    @Test
    fun startsWithTheStoredLanguage() {
        val viewModel =
            SettingsViewModel(RecordingLanguageSettings(AppLanguage.ARABIC), FakeMusicSettingsStore(), themeStore)

        assertEquals(AppLanguage.ARABIC, viewModel.language.value)
    }

    @Test
    fun selectingALanguageAppliesIt() {
        val settings = RecordingLanguageSettings(AppLanguage.SYSTEM)
        val viewModel = SettingsViewModel(settings, FakeMusicSettingsStore(), themeStore)

        viewModel.selectLanguage(AppLanguage.ARABIC)

        assertEquals(AppLanguage.ARABIC, viewModel.language.value)
        assertEquals(listOf(AppLanguage.ARABIC), settings.changes)
    }

    @Test
    fun selectingTheCurrentLanguageDoesNotRecreateTheScreen() {
        val settings = RecordingLanguageSettings(AppLanguage.ENGLISH)
        val viewModel = SettingsViewModel(settings, FakeMusicSettingsStore(), themeStore)

        viewModel.selectLanguage(AppLanguage.ENGLISH)

        assertEquals(emptyList<AppLanguage>(), settings.changes)
    }

    @Test
    fun musicChangesAreSaved() = runTest {
        val store = FakeMusicSettingsStore()
        val viewModel = SettingsViewModel(RecordingLanguageSettings(AppLanguage.SYSTEM), store, themeStore)

        viewModel.setGameplayMusicEnabled(false)
        viewModel.setWinnerMusicEnabled(false)
        viewModel.setMusicVolume(0.4f)
        viewModel.setCricketsEnabled(false)
        viewModel.selectWinnerTune(WinnerTune.WORLD_CHAMPION)

        assertEquals(
            MusicSettings(
                gameplayEnabled = false,
                winnerEnabled = false,
                volume = 0.4f,
                cricketsEnabled = false,
                winnerTune = WinnerTune.WORLD_CHAMPION,
            ),
            store.settings.value,
        )
    }

    @Test
    fun pickingAThemeSavesIt() = runTest {
        val viewModel =
            SettingsViewModel(RecordingLanguageSettings(AppLanguage.SYSTEM), FakeMusicSettingsStore(), themeStore)

        viewModel.selectTheme(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, themeStore.saved.value)
    }
}

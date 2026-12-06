package io.github.khaledx5.dominoscore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.khaledx5.dominoscore.ui.settings.AppCompatLanguageSettings
import io.github.khaledx5.dominoscore.ui.settings.DataStoreThemeSettingsStore
import io.github.khaledx5.dominoscore.ui.settings.LanguageSettings
import io.github.khaledx5.dominoscore.ui.settings.ThemeSettingsStore

@Module
@InstallIn(SingletonComponent::class)
interface SettingsModule {
    @Binds
    fun bindLanguageSettings(implementation: AppCompatLanguageSettings): LanguageSettings

    @Binds
    fun bindThemeSettingsStore(implementation: DataStoreThemeSettingsStore): ThemeSettingsStore
}

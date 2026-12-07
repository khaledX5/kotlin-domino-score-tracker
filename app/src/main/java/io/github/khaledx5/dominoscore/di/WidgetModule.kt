package io.github.khaledx5.dominoscore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.khaledx5.dominoscore.widget.GlanceHomeWidgets
import io.github.khaledx5.dominoscore.widget.HomeWidgets

@Module
@InstallIn(SingletonComponent::class)
interface WidgetModule {
    @Binds
    fun bindHomeWidgets(implementation: GlanceHomeWidgets): HomeWidgets
}

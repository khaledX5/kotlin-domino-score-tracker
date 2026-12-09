package io.github.khaledx5.dominoscore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.khaledx5.dominoscore.widget.GlanceHomeWidgets
import io.github.khaledx5.dominoscore.widget.GlanceWidgetPinning
import io.github.khaledx5.dominoscore.widget.HomeWidgets
import io.github.khaledx5.dominoscore.widget.WidgetPinning

@Module
@InstallIn(SingletonComponent::class)
interface WidgetModule {
    @Binds
    fun bindHomeWidgets(implementation: GlanceHomeWidgets): HomeWidgets

    @Binds
    fun bindWidgetPinning(implementation: GlanceWidgetPinning): WidgetPinning
}

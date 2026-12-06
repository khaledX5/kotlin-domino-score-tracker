package io.github.khaledx5.dominoscore.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.khaledx5.dominoscore.credits.AssetCreditsSource
import io.github.khaledx5.dominoscore.credits.CreditsSource

/** The special thanks list: a small bundled asset, read each time the screen opens. */
@Module
@InstallIn(SingletonComponent::class)
object CreditsModule {

    @Provides
    fun provideCreditsSource(@ApplicationContext context: Context): CreditsSource = AssetCreditsSource(context)
}

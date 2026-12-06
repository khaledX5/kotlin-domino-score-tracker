package io.github.khaledx5.dominoscore.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.khaledx5.dominoscore.review.DataStoreReviewPromptStore
import io.github.khaledx5.dominoscore.review.PlayReviewLauncher
import io.github.khaledx5.dominoscore.review.ReviewLauncher
import io.github.khaledx5.dominoscore.review.ReviewPromptStore

@Module
@InstallIn(SingletonComponent::class)
interface ReviewModule {
    @Binds
    fun bindReviewPromptStore(implementation: DataStoreReviewPromptStore): ReviewPromptStore

    @Binds
    fun bindReviewLauncher(implementation: PlayReviewLauncher): ReviewLauncher
}

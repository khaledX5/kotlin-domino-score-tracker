package io.github.khaledx5.dominoscore.review

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Remembers when the app last asked for a review, so it survives restarts and updates. */
interface ReviewPromptStore {
    suspend fun lastAskedAt(): Instant?

    suspend fun markAsked(at: Instant)
}

class DataStoreReviewPromptStore @Inject constructor(private val dataStore: DataStore<Preferences>) :
    ReviewPromptStore {

    override suspend fun lastAskedAt(): Instant? = dataStore.data.first()[LAST_ASKED_AT]?.let(Instant::ofEpochMilli)

    override suspend fun markAsked(at: Instant) {
        dataStore.edit { it[LAST_ASKED_AT] = at.toEpochMilli() }
    }

    private companion object {
        val LAST_ASKED_AT = longPreferencesKey("review_last_asked_at")
    }
}

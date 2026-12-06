package io.github.khaledx5.dominoscore.review

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** One write per test: on a Windows machine DataStore cannot replace its file a second time. */
class DataStoreReviewPromptStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val testScope = TestScope(UnconfinedTestDispatcher())

    private val store = DataStoreReviewPromptStore(
        PreferenceDataStoreFactory.create(scope = testScope.backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        },
    )

    @Test
    fun neverAskedAtFirst() = testScope.runTest {
        assertNull(store.lastAskedAt())
    }

    @Test
    fun remembersWhenItAsked() = testScope.runTest {
        val asked = Instant.parse("2026-12-07T20:00:00Z")

        store.markAsked(asked)

        assertEquals(asked, store.lastAskedAt())
    }
}

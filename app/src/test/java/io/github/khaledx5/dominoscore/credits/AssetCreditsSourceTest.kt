package io.github.khaledx5.dominoscore.credits

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AssetCreditsSourceTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theCreditsArePackagedInTheAppAssets() = runTest {
        val source = AssetCreditsSource(context, ioDispatcher = StandardTestDispatcher(testScheduler))

        assertEquals(3, source.load().size)
    }

    @Test
    fun aMissingFileMeansAnEmptyListNotACrash() = runTest {
        val source = AssetCreditsSource(
            context,
            fileName = "missing.json",
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        assertEquals(emptyList<Contributor>(), source.load())
    }
}

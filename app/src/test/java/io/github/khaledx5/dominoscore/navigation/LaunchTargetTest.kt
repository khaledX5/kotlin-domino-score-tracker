package io.github.khaledx5.dominoscore.navigation

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.khaledx5.dominoscore.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LaunchTargetTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `every target comes back from its own intent`() {
        LaunchTarget.entries.forEach { target ->
            assertEquals(target, LaunchTarget.from(LaunchTarget.intent(context, target)))
        }
    }

    @Test
    fun `the plain widget tap opens no particular screen`() {
        assertNull(LaunchTarget.from(LaunchTarget.intent(context, null)))
    }

    @Test
    fun `each target has its own action so the widget buttons keep separate pending intents`() {
        val actions = (LaunchTarget.entries + null).map { LaunchTarget.intent(context, it).action }

        assertEquals(actions.size, actions.toSet().size)
    }

    @Test
    fun `brings back the running app instead of opening a second one`() {
        val intent = LaunchTarget.intent(context, LaunchTarget.GAME)

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        val flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        assertTrue(intent.flags and flags == flags)
    }

    @Test
    fun `ignores the launcher and unknown actions`() {
        assertNull(LaunchTarget.from(null))
        assertNull(LaunchTarget.from(Intent(Intent.ACTION_MAIN)))
        assertNull(LaunchTarget.from(Intent("io.github.khaledx5.dominoscore.action.OPEN_SETTINGS")))
        assertNull(LaunchTarget.from(Intent("GAME")))
        assertNotEquals(LaunchTarget.GAME, LaunchTarget.from(Intent("io.github.khaledx5.dominoscore.action.OPEN_game")))
    }
}

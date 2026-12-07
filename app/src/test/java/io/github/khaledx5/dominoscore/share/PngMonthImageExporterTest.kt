package io.github.khaledx5.dominoscore.share

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PngMonthImageExporterTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val exporter = PngMonthImageExporter(context)

    private fun card(rtl: Boolean, players: Int) = MonthCard(
        brand = "DOMINO SCORE TRACKER",
        month = "December 2026",
        subtitle = "Games with 3 players · 9 games",
        kingLabel = "👑 King of the month",
        kingName = "Sara",
        koozLabel = "🪣 KOOZ of the month",
        koozName = "A very long name that must be shortened to fit",
        rows = List(players) { index ->
            MonthCardRow("#${index + 1}", "Player $index", "🏆 ${9 - index}", "9 games · Win rate 50%", index == 0)
        },
        moreLine = if (players >
            MonthCardRenderer.MAX_ROWS
        ) {
            "+${players - MonthCardRenderer.MAX_ROWS} more players"
        } else {
            null
        },
        footer = "Keep score of every domino game",
        storeLine = "Get it on Google Play",
        rtl = rtl,
    )

    @Test
    fun writesAFourByFivePngTheShareSheetCanRead() = runTest {
        val file = exporter.export(card(rtl = false, players = 3))

        assertTrue(file.exists())
        assertEquals(PngResultImageExporter.SHARE_FOLDER, file.parentFile?.name)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        assertEquals(MonthCardRenderer.WIDTH, bounds.outWidth)
        assertEquals(MonthCardRenderer.HEIGHT, bounds.outHeight)
    }

    @Test
    fun aMirroredCardWithMoreRowsThanFitStillRenders() = runTest {
        val file = exporter.export(card(rtl = true, players = 9))

        assertTrue(file.length() > 0)
        assertEquals("domino-month.png", file.name)
    }
}

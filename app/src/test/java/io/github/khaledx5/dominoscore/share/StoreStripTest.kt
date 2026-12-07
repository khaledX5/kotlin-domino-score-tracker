package io.github.khaledx5.dominoscore.share

import android.graphics.Bitmap
import android.graphics.Typeface
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoreStripTest {

    private val renderer = MonthCardRenderer(Typeface.DEFAULT, Typeface.DEFAULT_BOLD)

    private fun card(rtl: Boolean) = MonthCard(
        brand = "DOMINO SCORE TRACKER",
        month = "December 2026",
        subtitle = "Games with 2 players",
        kingLabel = "King",
        kingName = "Sara",
        koozLabel = "KOOZ",
        koozName = "Ali",
        rows = List(6) { MonthCardRow("#${it + 1}", "Player $it", "3", "3 games", it == 0) },
        moreLine = "+2 more players",
        footer = "Keep score of every domino game",
        storeLine = "Get it on Google Play",
        rtl = rtl,
    )

    /** Reads the QR code back from the drawn image, the way a phone camera would. */
    private fun decode(bitmap: Bitmap): String {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }

    @Test
    fun theQrCodeOnTheImageOpensTheGooglePlayPage() {
        assertEquals(StoreLink.URL, decode(renderer.render(card(rtl = false))))
    }

    @Test
    fun theQrCodeStillReadsOnAMirroredArabicImage() {
        assertEquals(StoreLink.URL, decode(renderer.render(card(rtl = true))))
    }

    @Test
    fun theWinnerImageWithFourPlayersAlsoCarriesAReadableQrCode() {
        val card = ResultCard(
            brand = "DOMINO SCORE TRACKER",
            trophy = "🏆",
            winnerLine = "Sara wins!",
            scoreLine = "160 pts",
            rows = List(4) { ResultCardRow("#${it + 1}", "Player $it", "${160 - it * 30}", null, null) },
            footer = "Dec 7, 2026 · Target 151",
            storeLine = "Get it on Google Play",
            rtl = true,
        )

        assertEquals(StoreLink.URL, decode(ResultCardRenderer(Typeface.DEFAULT, Typeface.DEFAULT_BOLD).render(card)))
    }
}

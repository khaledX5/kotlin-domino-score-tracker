package io.github.khaledx5.dominoscore.share

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import io.github.khaledx5.dominoscore.ui.theme.MidnightTeal

/** Where a shared image sends people: the app's own Google Play page. */
object StoreLink {
    const val URL = "https://play.google.com/store/apps/details?id=io.github.khaledx5.dominoscore"

    /** The QR code of [URL], made on the phone once; nothing is fetched. */
    val qr: BitMatrix by lazy {
        val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
        QRCodeWriter().encode(URL, BarcodeFormat.QR_CODE, 0, 0, hints)
    }
}

/**
 * The bottom line of every shared image: a QR code on a white tile (dark on light, so every
 * scanner reads it) with "Get it on Google Play" and the image's own footer beside it. The group
 * is centered; in Arabic the text comes first from the right.
 */
internal class StoreStrip(private val regular: Typeface, private val bold: Typeface) {

    fun draw(canvas: Canvas, imageWidth: Int, imageHeight: Int, storeLine: String, footer: String, rtl: Boolean) {
        val linePaint = text(bold, STORE_SIZE, WHITE)
        val footerPaint = text(regular, FOOTER_SIZE, MUTED)
        val maxText = imageWidth - SIDE_MARGIN * 2 - TILE - GAP
        val store = TextUtils.ellipsize(storeLine, linePaint, maxText, TextUtils.TruncateAt.END).toString()
        val foot = TextUtils.ellipsize(footer, footerPaint, maxText, TextUtils.TruncateAt.END).toString()
        val textWidth = maxOf(linePaint.measureText(store), footerPaint.measureText(foot))
        val groupLeft = (imageWidth - (TILE + GAP + textWidth)) / 2
        val top = imageHeight - BOTTOM_MARGIN - TILE
        val tileLeft = if (rtl) groupLeft else groupLeft + textWidth + GAP
        val textLeft = if (rtl) groupLeft + TILE + GAP else groupLeft
        drawQr(canvas, RectF(tileLeft, top, tileLeft + TILE, top + TILE))
        val (align, x) = if (rtl) Paint.Align.RIGHT to textLeft + textWidth else Paint.Align.LEFT to textLeft
        linePaint.textAlign = align
        footerPaint.textAlign = align
        canvas.drawText(store, x, top + TILE / 2 - 6f, linePaint)
        canvas.drawText(foot, x, top + TILE / 2 + FOOTER_SIZE + 8f, footerPaint)
    }

    private fun drawQr(canvas: Canvas, tile: RectF) {
        canvas.drawRoundRect(tile, TILE_RADIUS, TILE_RADIUS, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WHITE })
        val matrix = StoreLink.qr
        val module = (tile.width() - TILE_PADDING * 2) / matrix.width
        val dark = Paint().apply { color = NAVY }
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (!matrix[x, y]) continue
                val left = tile.left + TILE_PADDING + x * module
                val top = tile.top + TILE_PADDING + y * module
                canvas.drawRect(left, top, left + module, top + module, dark)
            }
        }
    }

    private fun text(face: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = size
        this.color = color
    }

    companion object {
        /** Height the strip takes from the bottom of the image, for the content above to stop before. */
        const val HEIGHT = 200f

        private const val TILE = 128f
        private const val TILE_PADDING = 10f
        private const val TILE_RADIUS = 14f
        private const val GAP = 28f
        private const val SIDE_MARGIN = 72f
        private const val BOTTOM_MARGIN = 52f
        private const val STORE_SIZE = 34f
        private const val FOOTER_SIZE = 28f
        private val NAVY = MidnightTeal.MidnightNavy.toArgb()
        private val MUTED = MidnightTeal.MutedGray.toArgb()
        private val WHITE = MidnightTeal.White.toArgb()
    }
}

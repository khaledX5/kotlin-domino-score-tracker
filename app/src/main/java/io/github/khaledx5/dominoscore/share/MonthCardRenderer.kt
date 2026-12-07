package io.github.khaledx5.dominoscore.share

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import io.github.khaledx5.dominoscore.ui.theme.MidnightTeal

/**
 * Draws the month image (1080 x 1350, like the result image): the month, the table size, King and
 * KOOZ of the month side by side, then the month leaderboard. Plain Canvas, so it runs off the main thread.
 */
class MonthCardRenderer(private val regular: Typeface, private val bold: Typeface) {

    fun render(card: MonthCard): Bitmap {
        val bitmap = createBitmap(WIDTH, HEIGHT)
        val canvas = Canvas(bitmap)
        canvas.drawColor(NAVY)
        center(canvas, card.brand, y = 110f, paint = text(bold, BRAND_SIZE, MINT).apply { letterSpacing = 0.08f })
        center(canvas, card.month, y = 215f, paint = text(bold, MONTH_SIZE, WHITE))
        center(canvas, card.subtitle, y = 278f, paint = text(regular, SUBTITLE_SIZE, MUTED))
        drawTitles(canvas, card)
        drawLeaderboard(canvas, card)
        center(canvas, card.footer, y = HEIGHT - MARGIN, paint = text(regular, FOOTER_SIZE, MUTED))
        return bitmap
    }

    /** King on the start side, KOOZ on the end side, each on its own tinted half. */
    private fun drawTitles(canvas: Canvas, card: MonthCard) {
        val half = (WIDTH - MARGIN * 2 - GAP) / 2
        val first = RectF(MARGIN, TITLES_TOP, MARGIN + half, TITLES_TOP + TITLES_HEIGHT)
        val second = RectF(first.right + GAP, TITLES_TOP, WIDTH - MARGIN, TITLES_TOP + TITLES_HEIGHT)
        val (king, kooz) = if (card.rtl) second to first else first to second
        drawTitle(canvas, king, card.kingLabel, card.kingName, GOLD, GOLD_WASH)
        drawTitle(canvas, kooz, card.koozLabel, card.koozName, CORAL, CORAL_WASH)
    }

    private fun drawTitle(canvas: Canvas, box: RectF, label: String, name: String, accent: Int, wash: Int) {
        canvas.drawRoundRect(box, RADIUS, RADIUS, fill(wash))
        canvas.drawRoundRect(box, RADIUS, RADIUS, stroke(accent))
        drawIn(canvas, label, box, y = box.top + 72f, paint = text(bold, LABEL_SIZE, accent))
        drawIn(canvas, name, box, y = box.top + 150f, paint = text(bold, TITLE_NAME_SIZE, WHITE))
    }

    private fun drawLeaderboard(canvas: Canvas, card: MonthCard) {
        val rows = card.rows.take(MAX_ROWS)
        val bottomLimit = HEIGHT - MARGIN - FOOTER_SPACE - if (card.moreLine != null) MORE_SPACE else 0f
        val panel = RectF(MARGIN, LEADERBOARD_TOP, WIDTH - MARGIN, bottomLimit)
        val rowHeight = minOf(MAX_ROW_HEIGHT, (panel.height() - PANEL_PADDING * 2) / rows.size.coerceAtLeast(1))
        panel.bottom = panel.top + PANEL_PADDING * 2 + rowHeight * rows.size
        canvas.drawRoundRect(panel, RADIUS, RADIUS, fill(SLATE))
        rows.forEachIndexed { index, row ->
            val top = panel.top + PANEL_PADDING + index * rowHeight
            drawRow(
                canvas,
                row,
                RectF(panel.left + PANEL_PADDING, top, panel.right - PANEL_PADDING, top + rowHeight),
                card.rtl,
            )
        }
        card.moreLine?.let { center(canvas, it, y = panel.bottom + 56f, paint = text(regular, SUBTITLE_SIZE, MUTED)) }
    }

    private fun drawRow(canvas: Canvas, row: MonthCardRow, bounds: RectF, rtl: Boolean) {
        val inner = RectF(bounds.left, bounds.top + ROW_GAP / 2, bounds.right, bounds.bottom - ROW_GAP / 2)
        if (row.isFirst) {
            canvas.drawRoundRect(inner, ROW_RADIUS, ROW_RADIUS, fill(GOLD_WASH))
            canvas.drawRoundRect(inner, ROW_RADIUS, ROW_RADIUS, stroke(GOLD))
        }
        val start = if (rtl) inner.right - ROW_PADDING else inner.left + ROW_PADDING
        val end = if (rtl) inner.left + ROW_PADDING else inner.right - ROW_PADDING
        val towardEnd = if (rtl) -1f else 1f
        val markPaint = text(bold, MARK_SIZE, MUTED).apply { textAlign = align(start = true, rtl) }
        canvas.drawText(row.mark, start, inner.centerY() + MARK_SIZE / 3, markPaint)
        val winsPaint = text(bold, WINS_SIZE, WHITE).apply { textAlign = align(start = false, rtl) }
        canvas.drawText(row.wins, end, inner.centerY() + WINS_SIZE / 3, winsPaint)

        val textStart = start + towardEnd * MARK_COLUMN
        val width = inner.width() - ROW_PADDING * 2 - MARK_COLUMN - WINS_COLUMN
        val namePaint = text(bold, NAME_SIZE, WHITE).apply { textAlign = align(start = true, rtl) }
        val detailsPaint = text(regular, DETAILS_SIZE, MUTED).apply { textAlign = align(start = true, rtl) }
        canvas.drawText(fit(row.name, namePaint, width), textStart, inner.centerY() - 4f, namePaint)
        canvas.drawText(
            fit(row.details, detailsPaint, width),
            textStart,
            inner.centerY() + DETAILS_SIZE + 4f,
            detailsPaint,
        )
    }

    private fun center(canvas: Canvas, value: String, y: Float, paint: TextPaint) {
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(fit(value, paint, WIDTH - MARGIN * 2), WIDTH / 2f, y, paint)
    }

    private fun drawIn(canvas: Canvas, value: String, box: RectF, y: Float, paint: TextPaint) {
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(fit(value, paint, box.width() - ROW_PADDING * 2), box.centerX(), y, paint)
    }

    private fun fit(value: String, paint: TextPaint, width: Float): String =
        TextUtils.ellipsize(value, paint, width, TextUtils.TruncateAt.END).toString()

    /** Canvas aligns by screen side, so "start" means right in a mirrored (RTL) card. */
    private fun align(start: Boolean, rtl: Boolean): Paint.Align =
        if (start == rtl) Paint.Align.RIGHT else Paint.Align.LEFT

    private fun text(face: Typeface, size: Float, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        textSize = size
        this.color = color
    }

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun stroke(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    companion object {
        const val WIDTH = ResultCardRenderer.WIDTH
        const val HEIGHT = ResultCardRenderer.HEIGHT

        /** Rows on the image; the rest is summed up in one line, so the image never gets cut. */
        const val MAX_ROWS = 6

        private const val MARGIN = 72f
        private const val GAP = 24f
        private const val RADIUS = 36f
        private const val TITLES_TOP = 330f
        private const val TITLES_HEIGHT = 200f
        private const val LEADERBOARD_TOP = 570f
        private const val PANEL_PADDING = 22f
        private const val MAX_ROW_HEIGHT = 118f
        private const val ROW_GAP = 10f
        private const val ROW_RADIUS = 26f
        private const val ROW_PADDING = 26f
        private const val MARK_COLUMN = 86f
        private const val WINS_COLUMN = 150f
        private const val FOOTER_SPACE = 64f
        private const val MORE_SPACE = 70f
        private const val BRAND_SIZE = 34f
        private const val MONTH_SIZE = 70f
        private const val SUBTITLE_SIZE = 34f
        private const val LABEL_SIZE = 34f
        private const val TITLE_NAME_SIZE = 58f
        private const val MARK_SIZE = 46f
        private const val NAME_SIZE = 42f
        private const val DETAILS_SIZE = 28f
        private const val WINS_SIZE = 46f
        private const val FOOTER_SIZE = 30f

        private val NAVY = MidnightTeal.MidnightNavy.toArgb()
        private val SLATE = MidnightTeal.DeepSlate.toArgb()
        private val MINT = MidnightTeal.SoftMint.toArgb()
        private val GOLD = MidnightTeal.WarmGold.toArgb()
        private val CORAL = MidnightTeal.Coral.toArgb()
        private val MUTED = MidnightTeal.MutedGray.toArgb()
        private val WHITE = MidnightTeal.White.toArgb()
        private val GOLD_WASH = MidnightTeal.WarmGold.copy(alpha = 0.18f).toArgb()
        private val CORAL_WASH = MidnightTeal.Coral.copy(alpha = 0.18f).toArgb()
    }
}

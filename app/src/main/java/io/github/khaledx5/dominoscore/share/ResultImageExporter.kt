package io.github.khaledx5.dominoscore.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.khaledx5.dominoscore.R
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns a [ResultCard] into an image file that can be handed to the share sheet. */
fun interface ResultImageExporter {
    suspend fun export(card: ResultCard): File
}

/** Renders the card and writes it as a PNG the share sheet can read (see [writeSharedPng]). */
class PngResultImageExporter @Inject constructor(@ApplicationContext private val context: Context) :
    ResultImageExporter {

    override suspend fun export(card: ResultCard): File = withContext(Dispatchers.IO) {
        val (regular, bold) = shareFonts(context, card.rtl)
        writeSharedPng(context, ResultCardRenderer(regular, bold).render(card), FILE_NAME)
    }

    companion object {
        /** Must match the cache-path in res/xml/shared_files.xml. */
        const val SHARE_FOLDER = "shared"
        private const val FILE_NAME = "domino-result.png"
    }
}

/** Cairo for Arabic, Inter otherwise, the same fonts as the screens: (regular, bold). */
internal fun shareFonts(context: Context, rtl: Boolean): Pair<Typeface, Typeface> {
    val base = ResourcesCompat.getFont(context, if (rtl) R.font.cairo else R.font.inter) ?: Typeface.DEFAULT
    return base to ResultCardRenderer.boldOf(base)
}

/**
 * Writes [bitmap] as PNG into the app cache, under the folder the FileProvider exposes, and
 * recycles it. One file per kind of image is reused, so shared images never pile up; nothing goes
 * to shared storage, so no storage permission is needed.
 */
internal fun writeSharedPng(context: Context, bitmap: Bitmap, fileName: String): File {
    val folder = File(context.cacheDir, PngResultImageExporter.SHARE_FOLDER).apply { mkdirs() }
    val file = File(folder, fileName)
    try {
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    } finally {
        bitmap.recycle()
    }
    return file
}

private const val PNG_QUALITY = 100

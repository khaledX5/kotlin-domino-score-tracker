package io.github.khaledx5.dominoscore.share

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns a [MonthCard] into an image file that can be handed to the share sheet. */
fun interface MonthImageExporter {
    suspend fun export(card: MonthCard): File
}

class PngMonthImageExporter @Inject constructor(@ApplicationContext private val context: Context) : MonthImageExporter {

    override suspend fun export(card: MonthCard): File = withContext(Dispatchers.IO) {
        val (regular, bold) = shareFonts(context, card.rtl)
        writeSharedPng(context, MonthCardRenderer(regular, bold).render(card), FILE_NAME)
    }

    private companion object {
        const val FILE_NAME = "domino-month.png"
    }
}

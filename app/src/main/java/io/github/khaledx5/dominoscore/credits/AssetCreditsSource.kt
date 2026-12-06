package io.github.khaledx5.dominoscore.credits

import android.content.Context
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads the contributors shipped in assets, off the main thread. A missing or broken file is logged
 * and gives an empty list: the screen then shows only its closing line instead of crashing.
 */
class AssetCreditsSource(
    private val context: Context,
    private val fileName: String = FILE_NAME,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CreditsSource {

    override suspend fun load(): List<Contributor> = withContext(ioDispatcher) {
        val content = try {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (error: IOException) {
            Log.w(TAG, "Credits $fileName could not be read", error)
            return@withContext emptyList()
        }
        val parsed = CreditsParser.parse(content)
        parsed.problems.forEach { Log.w(TAG, it) }
        parsed.contributors
    }

    companion object {
        const val FILE_NAME = "credits.json"
        private const val TAG = "Credits"
    }
}

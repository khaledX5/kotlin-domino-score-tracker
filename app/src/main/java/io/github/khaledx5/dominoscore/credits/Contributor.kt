package io.github.khaledx5.dominoscore.credits

import androidx.compose.runtime.Immutable

/**
 * One person thanked on the special thanks screen. The Arabic name and both roles are optional:
 * a missing Arabic value falls back to English, and a missing role shows the name alone.
 */
@Immutable
data class Contributor(
    val nameEn: String,
    val nameAr: String? = null,
    val roleEn: String? = null,
    val roleAr: String? = null,
) {
    fun name(arabic: Boolean): String = if (arabic) nameAr ?: nameEn else nameEn

    fun role(arabic: Boolean): String? = if (arabic) roleAr ?: roleEn else roleEn
}

/** Where the list of contributors comes from; the app reads it from a bundled asset. */
fun interface CreditsSource {
    suspend fun load(): List<Contributor>
}

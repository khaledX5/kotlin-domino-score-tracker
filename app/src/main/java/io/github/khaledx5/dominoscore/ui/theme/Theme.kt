package io.github.khaledx5.dominoscore.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Midnight Teal on Material 3. Teal is the primary action color; text on it is navy, because
 * white on this teal is below the 4.5:1 contrast minimum.
 */
private val MidnightTealColorScheme = lightColorScheme(
    primary = MidnightTeal.ElectricTeal,
    onPrimary = MidnightTeal.MidnightNavy,
    primaryContainer = MidnightTeal.SoftMint,
    onPrimaryContainer = MidnightTeal.MidnightNavy,
    secondary = MidnightTeal.DeepSlate,
    onSecondary = MidnightTeal.White,
    secondaryContainer = MidnightTeal.DeepSlate,
    onSecondaryContainer = MidnightTeal.White,
    tertiary = MidnightTeal.WarmGold,
    onTertiary = MidnightTeal.MidnightNavy,
    background = MidnightTeal.OffWhite,
    onBackground = MidnightTeal.MidnightNavy,
    surface = MidnightTeal.White,
    onSurface = MidnightTeal.MidnightNavy,
    surfaceVariant = MidnightTeal.OffWhite,
    onSurfaceVariant = MidnightTeal.MutedGray,
    surfaceContainerLow = MidnightTeal.White,
    surfaceContainer = MidnightTeal.White,
    surfaceContainerHigh = MidnightTeal.White,
    surfaceContainerHighest = MidnightTeal.OffWhite,
    inverseSurface = MidnightTeal.MidnightNavy,
    inverseOnSurface = MidnightTeal.OffWhite,
    inversePrimary = MidnightTeal.SoftMint,
    outline = OutlineGray,
    outlineVariant = OutlineGray,
    error = MidnightTeal.Coral,
    onError = MidnightTeal.MidnightNavy,
)

/**
 * Midnight Teal at night: navy background, slate cards, off-white text, the same teal, gold and coral.
 * Text on teal stays navy, as in the light theme.
 */
private val MidnightTealDarkColorScheme = darkColorScheme(
    primary = MidnightTeal.ElectricTeal,
    onPrimary = MidnightTeal.MidnightNavy,
    primaryContainer = DarkTealWash,
    onPrimaryContainer = MidnightTeal.SoftMint,
    secondary = MidnightTeal.OffWhite,
    onSecondary = MidnightTeal.MidnightNavy,
    secondaryContainer = RaisedSlate,
    onSecondaryContainer = MidnightTeal.OffWhite,
    tertiary = MidnightTeal.WarmGold,
    onTertiary = MidnightTeal.MidnightNavy,
    background = MidnightTeal.MidnightNavy,
    onBackground = MidnightTeal.OffWhite,
    surface = MidnightTeal.DeepSlate,
    onSurface = MidnightTeal.OffWhite,
    surfaceVariant = MidnightTeal.DeepSlate,
    onSurfaceVariant = MidnightTeal.MutedGray,
    surfaceContainerLowest = MidnightTeal.MidnightNavy,
    surfaceContainerLow = MidnightTeal.DeepSlate,
    surfaceContainer = MidnightTeal.DeepSlate,
    surfaceContainerHigh = MidnightTeal.DeepSlate,
    surfaceContainerHighest = RaisedSlate,
    inverseSurface = MidnightTeal.OffWhite,
    inverseOnSurface = MidnightTeal.MidnightNavy,
    inversePrimary = MidnightTeal.DeepSlate,
    outline = DarkOutlineGray,
    outlineVariant = DarkOutlineGray,
    error = MidnightTeal.Coral,
    onError = MidnightTeal.MidnightNavy,
)

private val LocalGameColors = staticCompositionLocalOf { MidnightTealGameColors }

/** Light like a score sheet by day, Midnight Teal dark at night; [darkTheme] follows the phone unless told. */
@Composable
fun DominoTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // The app language decides the font: Cairo for Arabic, Inter for everything else.
    val isArabic = LocalConfiguration.current.locales[0].language == ARABIC
    val gameColors = if (darkTheme) MidnightTealDarkGameColors else MidnightTealGameColors
    CompositionLocalProvider(LocalGameColors provides gameColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) MidnightTealDarkColorScheme else MidnightTealColorScheme,
            shapes = DominoShapes,
            typography = if (isArabic) ArabicTypography else EnglishTypography,
            content = content,
        )
    }
}

private const val ARABIC = "ar"

object DominoThemeExtras {
    val gameColors: GameColors
        @Composable get() = LocalGameColors.current
}

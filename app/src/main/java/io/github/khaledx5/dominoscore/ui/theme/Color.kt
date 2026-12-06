package io.github.khaledx5.dominoscore.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * The Midnight Teal palette: the only raw colors in the app. Screens never use these directly;
 * they read the Material color scheme or [GameColors], which are built from them below.
 */
internal object MidnightTeal {
    val MidnightNavy = Color(0xFF101B2D)
    val DeepSlate = Color(0xFF1C2B40)
    val ElectricTeal = Color(0xFF14B8A6)
    val SoftMint = Color(0xFF99F6E4)
    val WarmGold = Color(0xFFF4B942)
    val Coral = Color(0xFFF07866)
    val OffWhite = Color(0xFFF5F7FA)
    val MutedGray = Color(0xFF94A3B8)
    val White = Color(0xFFFFFFFF)
}

/**
 * Extra colors that only mark players (dots, avatars), so a table of four has enough to choose
 * from. They never color the interface itself, which stays Midnight Teal. No purple, by brand rule.
 */
internal object PlayerOnlyColors {
    val SkyBlue = Color(0xFF38BDF8)
    val Lime = Color(0xFF84CC16)
    val Orange = Color(0xFFF97316)
    val Pink = Color(0xFFEC4899)
}

/** A wash of a palette color on [base] (white by default), for badge and highlight backgrounds. */
private fun Color.tint(strength: Float, base: Color = MidnightTeal.White): Color =
    copy(alpha = strength).compositeOver(base)

private const val CONTAINER_TINT = 0.16f
private const val DARK_CONTAINER_TINT = 0.24f
private const val OUTLINE_TINT = 0.35f
private const val RAISED_SLATE_TINT = 0.06f

internal val OutlineGray = MidnightTeal.MutedGray.tint(OUTLINE_TINT)

/** Dark theme: the same gray, washed on navy instead of white. */
internal val DarkOutlineGray = MidnightTeal.MutedGray.tint(OUTLINE_TINT, MidnightTeal.MidnightNavy)

/**
 * Dark theme: teal washed on slate, for primary containers. It must differ from the slate surface,
 * or Material would pick the container's mint text for everything drawn on a card.
 */
internal val DarkTealWash = MidnightTeal.ElectricTeal.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate)

/** Dark theme: slate one step lighter, for the highest containers and fields. */
internal val RaisedSlate = MidnightTeal.OffWhite.tint(RAISED_SLATE_TINT, MidnightTeal.DeepSlate)

/** Colors with a game meaning that Material's scheme has no slot for. */
@Immutable
data class GameColors(
    val brand: Color,
    val onBrand: Color,
    val add: Color,
    val addContainer: Color,
    val penalty: Color,
    val penaltyContainer: Color,
    val qualified: Color,
    val qualifiedContainer: Color,
    val king: Color,
    val kingContainer: Color,
    val kooz: Color,
    val koozContainer: Color,
    val players: List<Color>,
)

internal val MidnightTealGameColors = GameColors(
    brand = MidnightTeal.MidnightNavy,
    onBrand = MidnightTeal.White,
    add = MidnightTeal.ElectricTeal,
    addContainer = MidnightTeal.ElectricTeal.tint(CONTAINER_TINT),
    penalty = MidnightTeal.Coral,
    penaltyContainer = MidnightTeal.Coral.tint(CONTAINER_TINT),
    qualified = MidnightTeal.WarmGold,
    qualifiedContainer = MidnightTeal.WarmGold.tint(CONTAINER_TINT),
    king = MidnightTeal.WarmGold,
    kingContainer = MidnightTeal.WarmGold.tint(CONTAINER_TINT),
    kooz = MidnightTeal.Coral,
    koozContainer = MidnightTeal.Coral.tint(CONTAINER_TINT),
    players = listOf(
        MidnightTeal.ElectricTeal,
        MidnightTeal.Coral,
        MidnightTeal.WarmGold,
        MidnightTeal.DeepSlate,
        PlayerOnlyColors.SkyBlue,
        PlayerOnlyColors.Lime,
        PlayerOnlyColors.Orange,
        PlayerOnlyColors.Pink,
    ),
)

/**
 * The dark theme's game colors. Badges are washed on slate, the cards they sit on. The brand tile
 * turns teal, because a navy tile would vanish on the navy background, and slate (player color 4)
 * becomes off-white for the same reason. The order stays, so a saved color index means the same seat color.
 */
internal val MidnightTealDarkGameColors = GameColors(
    brand = MidnightTeal.ElectricTeal,
    onBrand = MidnightTeal.MidnightNavy,
    add = MidnightTeal.ElectricTeal,
    addContainer = MidnightTeal.ElectricTeal.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate),
    penalty = MidnightTeal.Coral,
    penaltyContainer = MidnightTeal.Coral.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate),
    qualified = MidnightTeal.WarmGold,
    qualifiedContainer = MidnightTeal.WarmGold.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate),
    king = MidnightTeal.WarmGold,
    kingContainer = MidnightTeal.WarmGold.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate),
    kooz = MidnightTeal.Coral,
    koozContainer = MidnightTeal.Coral.tint(DARK_CONTAINER_TINT, MidnightTeal.DeepSlate),
    players = MidnightTealGameColors.players.map { if (it == MidnightTeal.DeepSlate) MidnightTeal.OffWhite else it },
)

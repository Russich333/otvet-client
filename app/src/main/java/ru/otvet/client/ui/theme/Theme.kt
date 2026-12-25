package ru.otvet.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

val BgDark = Color(0xFF12161A)
val CardDark = Color(0xFF1C2127)
val CardBorder = Color(0xFF272E36)
val SurfaceElevated = Color(0xFF242B33)
val ComposerBg = Color(0xFF171C22)
val NavBarBg = Color(0xFF161B20)
val DividerDark = Color(0xFF2A313A)
val TextPrimary = Color(0xFFE9EDF2)
val TextSecondary = Color(0xFF8B949E)
val AccentBlue = Color(0xFF1E6EEB)
val AccentBlueBright = Color(0xFF4A9EFF)
val SubscribeBlue = Color(0xFF1D3B63)
val AccentOrange = Color(0xFFFFA000)
val TagPurple = Color(0xFFC084FC)
val UpvoteGreen = Color(0xFF4BB34B)
val DownvoteRed = Color(0xFFE64646)
val BestAnswerGold = Color(0xFFF5A623)
val RankPillBg = Color(0xFF4E7277)
val KarmaRainbowColors = listOf(
    Color(0xFFA855F7),
    Color(0xFF38BDF8),
    Color(0xFF22C55E),
    Color(0xFFEAB308)
)

private val OtvetDarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    secondary = TagPurple,
    background = BgDark,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = DividerDark,
    error = DownvoteRed
)

@Composable
fun OtvetTheme(
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val currentDensity = LocalDensity.current
    val adjustedDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.85f, 1.35f)
    )
    CompositionLocalProvider(LocalDensity provides adjustedDensity) {
        MaterialTheme(
            colorScheme = OtvetDarkColorScheme,
            content = content
        )
    }
}

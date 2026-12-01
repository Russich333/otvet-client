package ru.otvet.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF19191A)
val CardDark = Color(0xFF232324)
val SurfaceElevated = Color(0xFF2C2C2E)
val DividerDark = Color(0xFF333336)
val TextPrimary = Color(0xFFE1E3E6)
val TextSecondary = Color(0xFF909499)
val AccentBlue = Color(0xFF529EF4)
val AccentOrange = Color(0xFFFFA000)
val TagPurple = Color(0xFFC084FC)
val UpvoteGreen = Color(0xFF4BB34B)
val DownvoteRed = Color(0xFFE64646)
val BestAnswerGold = Color(0xFFF5A623)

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
fun OtvetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OtvetDarkColorScheme,
        content = content
    )
}

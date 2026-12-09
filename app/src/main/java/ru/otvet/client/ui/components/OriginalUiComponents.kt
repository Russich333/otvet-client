package ru.otvet.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.ui.theme.*
import kotlin.math.abs

private val SpaceFallbackPalette = listOf(
    Color(0xFFA8D8FF),
    Color(0xFF3BF0C2),
    Color(0xFF3CB5FF),
    Color(0xFFFF55C8),
    Color(0xFF5CECC6),
    Color(0xFF63C5FF),
    Color(0xFFFFC857),
    Color(0xFFC084FC)
)

@Composable
fun OtvetBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rayColor = AccentOrange
                val stroke = 2.4.dp.toPx()
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.42f, size.height * 0.06f),
                    end = Offset(size.width * 0.45f, size.height * 0.22f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.14f, size.height * 0.16f),
                    end = Offset(size.width * 0.27f, size.height * 0.29f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.04f, size.height * 0.44f),
                    end = Offset(size.width * 0.19f, size.height * 0.46f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0077FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "@",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "ответы",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp
        )
    }
}

@Composable
fun SpaceIcon(
    space: SpaceItem?,
    size: Dp = 20.dp,
    cornerRadius: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val iconUrl = space?.resolvedIconUrl()
    val parsedColor = remember(space?.id, space?.color, space?.bgColor, space?.backgroundColor) {
        parseSpaceColor(space)
    }
    val shape = RoundedCornerShape(cornerRadius)
    val monogram = remember(space?.title) {
        space?.title?.trim()?.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
    }

    if (iconUrl != null) {
        SubcomposeAsyncImage(
            model = iconUrl,
            contentDescription = space?.title,
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(parsedColor.copy(alpha = 0.2f)),
            contentScale = ContentScale.Crop,
            loading = {
                SpaceIconFallback(
                    monogram = monogram,
                    bgColor = parsedColor,
                    size = size,
                    shape = shape
                )
            },
            error = {
                SpaceIconFallback(
                    monogram = monogram,
                    bgColor = parsedColor,
                    size = size,
                    shape = shape
                )
            }
        )
    } else {
        SpaceIconFallback(
            monogram = monogram,
            bgColor = parsedColor,
            size = size,
            shape = shape,
            modifier = modifier
        )
    }
}

@Composable
private fun SpaceIconFallback(
    monogram: String,
    bgColor: Color,
    size: Dp,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            color = Color(0xFF0E141B),
            fontSize = (size.value * 0.52f).coerceIn(9f, 22f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private fun parseSpaceColor(space: SpaceItem?): Color {
    val hex = space?.resolvedColorHex()
    if (!hex.isNullOrBlank()) {
        try {
            val normalized = if (hex.startsWith("#")) hex else "#$hex"
            return Color(android.graphics.Color.parseColor(normalized))
        } catch (_: Exception) {
        }
    }
    val idx = abs((space?.id ?: 0) + (space?.title?.hashCode() ?: 0)) % SpaceFallbackPalette.size
    return SpaceFallbackPalette[idx]
}

@Composable
fun RankPill(
    rankTitle: String,
    level: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(RankPillBg)
            .padding(start = 3.dp, end = 12.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A84FF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (level <= 1) Icons.Rounded.School else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFD6F3FF),
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = rankTitle,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun KarmaPill(
    score: Int,
    modifier: Modifier = Modifier
) {
    val rainbowBrush = remember {
        Brush.horizontalGradient(colors = KarmaRainbowColors)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(CardDark)
            .border(width = 1.5.dp, brush = rainbowBrush, shape = RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Карма: $score",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ShowMoreTopBanner(
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isLoading) { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1A283A),
        border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = AccentBlueBright,
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = AccentBlueBright,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isLoading) "Обновление ленты..." else "Показать ещё",
                color = AccentBlueBright,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

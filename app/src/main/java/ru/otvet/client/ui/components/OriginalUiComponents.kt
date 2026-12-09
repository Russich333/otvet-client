package ru.otvet.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import ru.otvet.client.data.model.MentionInfo
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.model.UploadedImageResult
import ru.otvet.client.data.parser.ParsedContent
import ru.otvet.client.data.parser.RichSegment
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
fun RichContentText(
    parsed: ParsedContent,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    fontSize: TextUnit = 14.sp,
    lineHeight: TextUnit = 20.sp,
    maxLines: Int = Int.MAX_VALUE,
    onMentionClick: ((MentionInfo) -> Unit)? = null
) {
    val hasMentions = remember(parsed.segments) {
        parsed.segments.any { it is RichSegment.Mention }
    }

    if (!hasMentions && parsed.segments.isEmpty()) {
        Text(
            text = parsed.text,
            color = color,
            fontSize = fontSize,
            lineHeight = lineHeight,
            maxLines = maxLines,
            overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    val inlineContentMap = remember(parsed.segments) {
        val map = mutableMapOf<String, InlineTextContent>()
        parsed.segments.forEachIndexed { idx, seg ->
            if (seg is RichSegment.Mention) {
                val key = "mention_$idx"
                val label = seg.mention.label()
                val widthSp = ((label.length * 8.2f) + 28f).coerceIn(64f, 220f).sp
                map[key] = InlineTextContent(
                    placeholder = Placeholder(
                        width = widthSp,
                        height = 22.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.Center
                    )
                ) {
                    MentionInlineBadge(
                        mention = seg.mention,
                        onClick = { onMentionClick?.invoke(seg.mention) }
                    )
                }
            }
        }
        map
    }

    val annotated = remember(parsed.segments, color, fontSize) {
        buildAnnotatedString {
            parsed.segments.forEachIndexed { idx, seg ->
                when (seg) {
                    is RichSegment.Text -> {
                        val style = SpanStyle(
                            color = if (seg.code) Color(0xFF93C5FD) else color,
                            fontWeight = if (seg.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (seg.italic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (seg.strike) TextDecoration.LineThrough else TextDecoration.None,
                            fontFamily = if (seg.code) FontFamily.Monospace else FontFamily.Default,
                            background = if (seg.code) Color(0xFF232B35) else Color.Unspecified
                        )
                        withStyle(style) {
                            append(seg.text)
                        }
                    }
                    is RichSegment.Mention -> {
                        appendInlineContent("mention_$idx", "@${seg.mention.label()}")
                    }
                }
            }
        }
    }

    Text(
        text = annotated,
        inlineContent = inlineContentMap,
        color = color,
        fontSize = fontSize,
        lineHeight = lineHeight,
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun MentionInlineBadge(
    mention: MentionInfo,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF1A293D))
            .clickable { onClick() }
            .padding(start = 2.dp, end = 7.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (mention.avatarUrl != null) {
            AsyncImage(
                model = mention.avatarUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(AccentBlue),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mention.label().firstOrNull()?.uppercaseChar()?.toString() ?: "@",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = mention.label(),
            color = AccentBlueBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FormattingToolbar(
    onWrapFormat: (prefix: String, suffix: String) -> Unit,
    onPrefixLine: (prefix: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ComposerBg)
            .border(0.75.dp, CardBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FormatChip("B", FontWeight.ExtraBold) { onWrapFormat("**", "**") }
        FormatChip("I", FontWeight.Normal, italic = true) { onWrapFormat("*", "*") }
        FormatChip("S", FontWeight.Normal, strike = true) { onWrapFormat("~~", "~~") }
        FormatChip("</>", FontWeight.Medium) { onWrapFormat("`", "`") }
        FormatChip("❝ Цитата", FontWeight.Normal) { onPrefixLine("❝ ") }
        FormatChip("• Список", FontWeight.Normal) { onPrefixLine("• ") }
    }
}

@Composable
private fun FormatChip(
    label: String,
    weight: FontWeight,
    italic: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = SurfaceElevated,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (strike) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun PendingAttachmentsRow(
    images: List<UploadedImageResult>,
    videoUrl: String,
    isUploading: Boolean,
    onRemoveImage: (UploadedImageResult) -> Unit,
    onRemoveVideo: () -> Unit
) {
    if (images.isEmpty() && videoUrl.isBlank() && !isUploading) return
    Column(modifier = Modifier.fillMaxWidth()) {
        if (isUploading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                CircularProgressIndicator(
                    color = AccentBlueBright,
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Загрузка изображения...", color = TextSecondary, fontSize = 12.sp)
            }
        }
        if (images.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(images, key = { "${it.id}_${it.url}" }) { img ->
                    Box(modifier = Modifier.size(72.dp)) {
                        AsyncImage(
                            model = img.resolvedUrl(),
                            contentDescription = "Фото",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceElevated),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .clickable { onRemoveImage(img) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Удалить",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
        if (videoUrl.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ComposerBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = AccentBlueBright, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = videoUrl,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Убрать видео",
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onRemoveVideo() }
                )
            }
        }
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
                imageVector = if (level <= 2) Icons.Rounded.School else Icons.Rounded.AutoAwesome,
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

package ru.otvet.client.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.withLink
import coil.imageLoader
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
            modifier = Modifier
                .width(34.dp)
                .height(32.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rayColor = AccentOrange
                val stroke = 2.6.dp.toPx()
                // 3 crisp sun rays above top-left of the blue @ circle
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.44f, size.height * 0.08f),
                    end = Offset(size.width * 0.49f, size.height * 0.24f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.16f, size.height * 0.19f),
                    end = Offset(size.width * 0.29f, size.height * 0.32f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = rayColor,
                    start = Offset(size.width * 0.04f, size.height * 0.47f),
                    end = Offset(size.width * 0.20f, size.height * 0.50f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 1.dp, bottom = 1.dp)
                    .size(23.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0077FF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "@",
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.offset(y = (-1).dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "ответы",
            color = TextPrimary,
            fontSize = 20.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            modifier = Modifier.offset(y = 1.dp)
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

    val urlRegex = remember { Regex("""https?://[^\s<>)\]]+""") }
    val linkStyles = remember {
        TextLinkStyles(
            style = SpanStyle(
                color = AccentBlueBright,
                textDecoration = TextDecoration.Underline
            )
        )
    }

    val annotated = remember(parsed.segments, color, fontSize) {
        buildAnnotatedString {
            parsed.segments.forEachIndexed { idx, seg ->
                when (seg) {
                    is RichSegment.Text -> {
                        val baseStyle = SpanStyle(
                            color = if (seg.code) Color(0xFF93C5FD) else color,
                            fontWeight = if (seg.bold) FontWeight.Bold else FontWeight.Normal,
                            fontStyle = if (seg.italic) FontStyle.Italic else FontStyle.Normal,
                            textDecoration = if (seg.strike) TextDecoration.LineThrough else TextDecoration.None,
                            fontFamily = if (seg.code) FontFamily.Monospace else FontFamily.Default,
                            background = if (seg.code) Color(0xFF232B35) else Color.Unspecified
                        )
                        if (seg.code || !seg.text.contains("http")) {
                            withStyle(baseStyle) {
                                append(seg.text)
                            }
                        } else {
                            var cursor = 0
                            for (match in urlRegex.findAll(seg.text)) {
                                if (match.range.first > cursor) {
                                    withStyle(baseStyle) {
                                        append(seg.text.substring(cursor, match.range.first))
                                    }
                                }
                                val rawUrl = match.value.trimEnd('.', ',', ';', '!', '?')
                                val trailing = match.value.substring(rawUrl.length)
                                withLink(LinkAnnotation.Url(url = rawUrl, styles = linkStyles)) {
                                    append(rawUrl)
                                }
                                if (trailing.isNotEmpty()) {
                                    withStyle(baseStyle) {
                                        append(trailing)
                                    }
                                }
                                cursor = match.range.last + 1
                            }
                            if (cursor < seg.text.length) {
                                withStyle(baseStyle) {
                                    append(seg.text.substring(cursor))
                                }
                            }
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


@Composable
fun FullScreenImageViewer(
    images: List<String>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (images.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val safeStart = initialIndex.coerceIn(0, images.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { images.size })
    var isSaving by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF507090C))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                var scale by remember(page) { mutableFloatStateOf(1f) }
                var offsetX by remember(page) { mutableFloatStateOf(0f) }
                var offsetY by remember(page) { mutableFloatStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.5f
                                    }
                                },
                                onTap = {
                                    if (scale <= 1.05f) onDismiss()
                                }
                            )
                        }
                        .pointerInput(page) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                scale = nextScale
                                if (nextScale > 1.02f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = images[page],
                        contentDescription = "Фото ${page + 1}",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                        contentScale = ContentScale.Fit,
                        loading = {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AccentBlueBright)
                            }
                        }
                    )
                }
            }

            // Top bar overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Закрыть",
                        tint = Color.White
                    )
                }
                Text(
                    text = if (images.size > 1) "${pagerState.currentPage + 1} из ${images.size}" else "Фото",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val currentUrl = images[pagerState.currentPage]
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, currentUrl)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Поделиться",
                        tint = Color.White
                    )
                }
                IconButton(
                    enabled = !isSaving,
                    onClick = {
                        val currentUrl = images[pagerState.currentPage]
                        isSaving = true
                        scope.launch {
                            val ok = saveImageToGallery(context, currentUrl)
                            isSaving = false
                            Toast.makeText(
                                context,
                                if (ok) "Сохранено в галерею" else "Не удалось сохранить фото",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Сохранить",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

private suspend fun saveImageToGallery(context: Context, imageUrl: String): Boolean {
    return withContext(Dispatchers.IO) {
        try {
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                ?: return@withContext false

            val filename = "otvet_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Otvet")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            } ?: return@withContext false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}


@Composable
fun QuestionCardSkeleton(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeletonPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )
    val placeholderColor = SurfaceElevated.copy(alpha = alpha)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(0.75.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(placeholderColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(placeholderColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.28f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(placeholderColor)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholderColor)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholderColor)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(placeholderColor)
                )
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(placeholderColor)
                )
            }
        }
    }
}

@Composable
fun FeedSkeletonList(count: Int = 5) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 6.dp)
    ) {
        repeat(count) {
            QuestionCardSkeleton()
        }
    }
}

@Composable
fun ScrollToTopFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = SurfaceElevated,
            border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.55f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable { onClick() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Наверх",
                    tint = AccentBlueBright,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun ErrorRetryState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Повторить", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}


@Composable
fun FollowListDialog(
    initialShowSubscribers: Boolean,
    users: List<ru.otvet.client.data.model.AuthorItem>,
    isLoading: Boolean,
    errorMessage: String?,
    onSwitchTab: (Boolean) -> Unit,
    onUserClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showSubscribers by remember { mutableStateOf(initialShowSubscribers) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardDark,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 480.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(true to "Подписчики", false to "Подписки").forEach { (isSubs, label) ->
                            val active = showSubscribers == isSubs
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) AccentBlue.copy(alpha = 0.22f) else SurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (showSubscribers != isSubs) {
                                            showSubscribers = isSubs
                                            onSwitchTab(isSubs)
                                        }
                                    }
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) AccentBlueBright else TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = TextSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AccentBlueBright)
                        }
                    }
                    users.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = errorMessage ?: "Список пуст",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    else -> {
                        androidx.compose.foundation.lazy.LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(users.size) { idx ->
                                val u = users[idx]
                                val uname = u.effectiveUsername()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SurfaceElevated.copy(alpha = 0.6f))
                                        .clickable(enabled = uname.isNotBlank() && uname != "anonymous") {
                                            onDismiss()
                                            onUserClick(uname)
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val av = u.resolvedAvatarUrl()
                                    if (av != null) {
                                        AsyncImage(
                                            model = av,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(BgDark),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(BgDark),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = u.displayName(),
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (uname.isNotBlank()) {
                                            Text(
                                                text = "@$uname",
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

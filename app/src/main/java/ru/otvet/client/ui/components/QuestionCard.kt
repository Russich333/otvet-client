package ru.otvet.client.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.AuthorItem
import ru.otvet.client.data.model.MentionInfo
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.model.TopicItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.theme.*

@Composable
fun QuestionCard(
    topic: TopicItem,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    resolvedSpace: SpaceItem? = topic.spaces?.firstOrNull(),
    showSubscribeButton: Boolean = false,
    onClick: () -> Unit,
    onAuthorClick: ((AuthorItem) -> Unit)? = null,
    onMentionClick: ((MentionInfo) -> Unit)? = null,
    onSpaceClick: ((SpaceItem) -> Unit)? = null,
    onTagClick: ((String) -> Unit)? = null,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onBookmark: () -> Unit,
    onBlockAuthor: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val parsed = remember(topic.content) { ContentParser.parse(topic.content) }
    var menuExpanded by remember { mutableStateOf(false) }
    var viewingPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var subscribedLocal by remember(topic.id) { mutableStateOf(false) }

    val myReact = topic.myReaction()
    val upScale by animateFloatAsState(
        targetValue = if (myReact == 1) 1.22f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "upScale"
    )
    val downScale by animateFloatAsState(
        targetValue = if (myReact == 2 || myReact == -1) 1.22f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "downScale"
    )
    val bookmarkScale by animateFloatAsState(
        targetValue = if (topic.isSaved()) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "bookmarkScale"
    )
    val bookmarkColor by animateColorAsState(
        targetValue = if (topic.isSaved()) AccentBlueBright else TextSecondary,
        label = "bookmarkColor"
    )

    val canOpenAuthor = topic.author != null &&
        topic.author.effectiveUsername().isNotBlank() &&
        topic.author.effectiveUsername() != "anonymous" &&
        onAuthorClick != null

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(0.75.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val avatarUrl = topic.author?.resolvedAvatarUrl()
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canOpenAuthor) {
                            topic.author?.let { onAuthorClick?.invoke(it) }
                        }
                ) {
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = "Аватар",
                            modifier = Modifier
                                .fillMaxSize()
                                .background(SurfaceElevated),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0A66C2)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color(0xFF0D141C),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = topic.author?.displayName() ?: "anonymous",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable(enabled = canOpenAuthor) {
                                    topic.author?.let { onAuthorClick?.invoke(it) }
                                }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ContentParser.formatRelativeTime(topic.createdAt),
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        if (topic.isEdited()) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Изменено",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    val displaySpace = resolvedSpace ?: topic.spaces?.firstOrNull()
                    if (displaySpace != null && displaySpace.title.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = onSpaceClick != null) {
                                    onSpaceClick?.invoke(displaySpace)
                                }
                        ) {
                            SpaceIcon(
                                space = displaySpace,
                                size = 16.dp,
                                cornerRadius = 4.dp
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = displaySpace.title,
                                color = TextPrimary.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (showSubscribeButton) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (subscribedLocal) SurfaceElevated else SubscribeBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { subscribedLocal = !subscribedLocal }
                    ) {
                        Text(
                            text = if (subscribedLocal) "Вы подписаны" else "Подписаться",
                            color = if (subscribedLocal) TextSecondary else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Меню",
                            tint = TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SurfaceElevated
                    ) {
                        if (canOpenAuthor) {
                            DropdownMenuItem(
                                text = { Text("Открыть профиль", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = AccentBlueBright, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuExpanded = false
                                    topic.author?.let { onAuthorClick?.invoke(it) }
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Копировать текст", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                val fullCopy = buildString {
                                    append(ContentParser.decodeHtmlEntities(topic.title))
                                    if (parsed.text.isNotBlank()) {
                                        append("\n\n")
                                        append(parsed.text)
                                    }
                                }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Вопрос", fullCopy))
                                Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Открыть в браузере", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                val url = "https://otvet.mail.ru/question/${topic.id}"
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Поделиться ссылкой", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "https://otvet.mail.ru/question/${topic.id}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }
                        )
                        if (onBlockAuthor != null && topic.author != null) {
                            DropdownMenuItem(
                                text = { Text("Заблокировать автора", color = DownvoteRed) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = DownvoteRed, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuExpanded = false
                                    onBlockAuthor()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = ContentParser.decodeHtmlEntities(topic.title),
                color = TextPrimary,
                fontSize = if (isCompact) 16.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (isCompact) 21.sp else 26.sp,
                textAlign = if (isCompact) TextAlign.Start else TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isCompact) 0.dp else 4.dp)
            )

            if (!isCompact && parsed.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                RichContentText(
                    parsed = parsed,
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = if (showSubscribeButton) Int.MAX_VALUE else 5,
                    onMentionClick = onMentionClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            viewingPhotoIndex?.let { idx ->
                FullScreenImageViewer(
                    images = parsed.images,
                    initialIndex = idx,
                    onDismiss = { viewingPhotoIndex = null }
                )
            }

            if (!isCompact && parsed.images.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(parsed.images) { index, imageUrl ->
                        Box(
                            modifier = Modifier
                                .height(190.dp)
                                .widthIn(min = 130.dp, max = 280.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceElevated)
                                .clickable { viewingPhotoIndex = index }
                        ) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Вложение",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            if (parsed.images.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}/${parsed.images.size}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val tags = topic.tags.orEmpty().map { it.label() }.filter { it.isNotBlank() }
            if (tags.isNotEmpty() || topic.topicType == 2) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (topic.topicType == 2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = TagPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "мнения",
                                color = TagPurple,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    tags.take(3).forEach { tag ->
                        Text(
                            text = "#$tag",
                            color = if (onTagClick != null) AccentBlueBright.copy(alpha = 0.85f) else TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = onTagClick != null) {
                                    onTagClick?.invoke(tag)
                                }
                                .padding(horizontal = 2.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpvote()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropUp,
                        contentDescription = "Лайк",
                        tint = if (myReact == 1) UpvoteGreen else TextSecondary,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(upScale)
                    )
                }
                Text(
                    text = topic.score().toString(),
                    color = when (myReact) {
                        1 -> UpvoteGreen
                        2, -1 -> DownvoteRed
                        else -> TextPrimary
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDownvote()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Дизлайк",
                        tint = if (myReact == 2 || myReact == -1) DownvoteRed else TextSecondary,
                        modifier = Modifier
                            .size(26.dp)
                            .scale(downScale)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClick() }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Ответы",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = topic.repliesCount.toString(),
                        color = TextPrimary.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, "${ContentParser.decodeHtmlEntities(topic.title)}\nhttps://otvet.mail.ru/question/${topic.id}")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onBookmark()
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = if (topic.isSaved()) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "В закладки",
                        tint = bookmarkColor,
                        modifier = Modifier
                            .size(21.dp)
                            .scale(bookmarkScale)
                    )
                }
            }
        }
    }
}

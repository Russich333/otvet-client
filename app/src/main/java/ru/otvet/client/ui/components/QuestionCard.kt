package ru.otvet.client.ui.components

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.TopicItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.theme.*

@Composable
fun QuestionCard(
    topic: TopicItem,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onBookmark: () -> Unit
) {
    val context = LocalContext.current
    val parsed = remember(topic.content) { ContentParser.parse(topic.content) }
    var menuExpanded by remember { mutableStateOf(false) }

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
        targetValue = if (topic.isSaved()) AccentBlue else TextSecondary,
        label = "bookmarkColor"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = topic.author?.resolvedAvatarUrl(),
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(SurfaceElevated),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = topic.author?.displayName() ?: "Аноним",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ContentParser.formatRelativeTime(topic.createdAt),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    val spaceTitle = topic.spaces?.firstOrNull()?.title
                    if (!spaceTitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = spaceTitle,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                        DropdownMenuItem(
                            text = { Text("Поделиться ссылкой", color = TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "https://otvet.mail.ru/question/${topic.id}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = topic.title,
                color = TextPrimary,
                fontSize = if (isCompact) 16.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (isCompact) 21.sp else 25.sp,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isCompact && parsed.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = parsed.text,
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isCompact && parsed.images.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(parsed.images) { imageUrl ->
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = "Вложение",
                            modifier = Modifier
                                .height(180.dp)
                                .widthIn(min = 120.dp, max = 260.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SurfaceElevated),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            val tags = topic.tags.orEmpty().map { it.label() }.filter { it.isNotBlank() }
            if (tags.isNotEmpty() || topic.topicType == 2) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (topic.topicType == 2) {
                        Text(
                            text = "мнения",
                            color = TagPurple,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    tags.take(3).forEach { tag ->
                        Text(
                            text = "#$tag",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onUpvote,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropUp,
                        contentDescription = "Лайк",
                        tint = if (myReact == 1) UpvoteGreen else TextSecondary,
                        modifier = Modifier
                            .size(28.dp)
                            .scale(upScale)
                    )
                }
                Text(
                    text = topic.score().toString(),
                    color = when (myReact) {
                        1 -> UpvoteGreen
                        2, -1 -> DownvoteRed
                        else -> TextSecondary
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(
                    onClick = onDownvote,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Дизлайк",
                        tint = if (myReact == 2 || myReact == -1) DownvoteRed else TextSecondary,
                        modifier = Modifier
                            .size(28.dp)
                            .scale(downScale)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onClick() }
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
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            putExtra(Intent.EXTRA_TEXT, "${topic.title}\nhttps://otvet.mail.ru/question/${topic.id}")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        tint = TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier.size(32.dp)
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

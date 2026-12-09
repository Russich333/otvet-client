package ru.otvet.client.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.ReplyItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailScreen(
    topicId: Long,
    viewModel: OtvetViewModel,
    onBack: () -> Unit
) {
    var answerText by remember { mutableStateOf("") }

    LaunchedEffect(topicId) {
        viewModel.openQuestion(topicId)
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                title = { Text("Вопрос", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.toggleAnswersSort() }) {
                        Text(
                            text = if (viewModel.answersOrderAsc) "Старые ↑" else "Новые ↓",
                            color = AccentBlue,
                            fontSize = 13.sp
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardDark)
                    .imePadding()
            ) {
                AnimatedVisibility(
                    visible = viewModel.replyTargetId != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ответ пользователю ${viewModel.replyTargetAuthor ?: ""}",
                            color = AccentBlue,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Отмена",
                            tint = TextSecondary,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    viewModel.replyTargetId = null
                                    viewModel.replyTargetAuthor = null
                                }
                        )
                    }
                }
                HorizontalDivider(color = DividerDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = answerText,
                        onValueChange = { answerText = it },
                        placeholder = { Text("Написать ответ...", color = TextSecondary, fontSize = 14.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = DividerDark,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = BgDark,
                            unfocusedContainerColor = BgDark
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            viewModel.sendAnswer(answerText) {
                                answerText = ""
                            }
                        },
                        enabled = answerText.isNotBlank()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Отправить",
                            tint = if (answerText.isNotBlank()) AccentBlue else TextSecondary
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (viewModel.isLoadingQuestion && viewModel.currentQuestion == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentBlue)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                viewModel.currentQuestion?.let { q ->
                    item {
                        QuestionCard(
                            topic = q,
                            isCompact = false,
                            onClick = {},
                            onUpvote = { viewModel.reactToTopic(q, 1) },
                            onDownvote = { viewModel.reactToTopic(q, 2) },
                            onBookmark = { viewModel.toggleBookmark(q) }
                        )
                    }
                }

                item {
                    Text(
                        text = "Ответы (${viewModel.currentAnswers.size})",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }

                if (viewModel.currentAnswers.isEmpty() && !viewModel.isLoadingQuestion) {
                    item {
                        Text(
                            text = "Пока нет ответов. Будь первым!",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    items(viewModel.currentAnswers, key = { it.id }) { reply ->
                        ReplyTreeNode(
                            reply = reply,
                            depth = 0,
                            modifier = Modifier.animateItem(),
                            onUpvote = { viewModel.reactToReply(it, 1) },
                            onDownvote = { viewModel.reactToReply(it, 2) },
                            onMarkBest = { viewModel.markBestAnswer(it) },
                            onReplyClick = { target ->
                                viewModel.replyTargetId = target.id
                                viewModel.replyTargetAuthor = target.author?.displayName()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyTreeNode(
    reply: ReplyItem,
    depth: Int,
    modifier: Modifier = Modifier,
    onUpvote: (ReplyItem) -> Unit,
    onDownvote: (ReplyItem) -> Unit,
    onMarkBest: (ReplyItem) -> Unit,
    onReplyClick: (ReplyItem) -> Unit
) {
    val parsed = remember(reply.content) { ContentParser.parse(reply.content) }
    val indentDp = (depth.coerceAtMost(4) * 16).dp
    var expanded by remember { mutableStateOf(true) }
    val children = reply.nestedReplies()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp + indentDp, end = 10.dp, top = 4.dp, bottom = 4.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (reply.isMarkedBest()) Color(0xFF2B2618) else CardDark
            )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = reply.author?.resolvedAvatarUrl(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = reply.author?.displayName() ?: "Аноним",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = ContentParser.formatRelativeTime(reply.createdAt),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (reply.isMarkedBest()) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Лучший ответ",
                            tint = BestAnswerGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (parsed.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = parsed.text,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = TextAlign.Start
                    )
                }

                if (parsed.images.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    parsed.images.forEach { img ->
                        AsyncImage(
                            model = img,
                            contentDescription = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val myReact = reply.myReaction()
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropUp,
                        contentDescription = "Лайк",
                        tint = if (myReact == 1) UpvoteGreen else TextSecondary,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onUpvote(reply) }
                    )
                    Text(
                        text = reply.score().toString(),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Дизлайк",
                        tint = if (myReact == 2 || myReact == -1) DownvoteRed else TextSecondary,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onDownvote(reply) }
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = "Ответить",
                        color = AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { onReplyClick(reply) }
                    )

                    if (children.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (expanded) "Свернуть (${children.size})" else "Ветка (${children.size})",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { expanded = !expanded }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (!reply.isMarkedBest() && depth == 0) {
                        Text(
                            text = "Лучший ответ",
                            color = BestAnswerGold,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable { onMarkBest(reply) }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = expanded && children.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column {
                children.forEach { child ->
                    ReplyTreeNode(
                        reply = child,
                        depth = depth + 1,
                        onUpvote = onUpvote,
                        onDownvote = onDownvote,
                        onMarkBest = onMarkBest,
                        onReplyClick = onReplyClick
                    )
                }
            }
        }
    }
}

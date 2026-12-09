package ru.otvet.client.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.ReplyItem
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.AnswerSortMode
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailScreen(
    topicId: Long,
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenSpace: (SpaceItem) -> Unit
) {
    var inlineAnswerText by remember { mutableStateOf("") }
    var threadReplyText by remember { mutableStateOf("") }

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
                    IconButton(onClick = { viewModel.openQuestion(topicId) }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Обновить",
                            tint = TextSecondary
                        )
                    }
                }
            )
        },
        bottomBar = {
            // Sticky bar appears when replying to a specific answer in the thread
            AnimatedVisibility(
                visible = viewModel.replyTargetId != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardDark)
                        .imePadding()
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
                            color = AccentBlueBright,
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
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = threadReplyText,
                            onValueChange = { threadReplyText = it },
                            placeholder = { Text("Написать ответ в ветку...", color = TextSecondary, fontSize = 14.sp) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AccentBlue,
                                unfocusedBorderColor = CardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = BgDark,
                                unfocusedContainerColor = BgDark
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                viewModel.sendAnswer(threadReplyText) {
                                    threadReplyText = ""
                                }
                            },
                            enabled = threadReplyText.isNotBlank()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Отправить",
                                tint = if (threadReplyText.isNotBlank()) AccentBlueBright else TextSecondary
                            )
                        }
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
                CircularProgressIndicator(color = AccentBlueBright)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // Island 1: Question card matching screenshots 2 & 4
                viewModel.currentQuestion?.let { q ->
                    item(key = "question_island") {
                        QuestionCard(
                            topic = q,
                            isCompact = false,
                            resolvedSpace = viewModel.resolveSpace(q.spaces?.firstOrNull()),
                            showSubscribeButton = true,
                            onClick = {},
                            onSpaceClick = { sp -> onOpenSpace(sp) },
                            onUpvote = { viewModel.reactToTopic(q, 1) },
                            onDownvote = { viewModel.reactToTopic(q, 2) },
                            onBookmark = { viewModel.toggleBookmark(q) },
                            onBlockAuthor = { viewModel.blockAuthor(q.author) }
                        )
                    }
                }

                // Island 2: Inline answer composer matching screenshots 2 & 4
                item(key = "inline_composer") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(0.75.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            OutlinedTextField(
                                value = inlineAnswerText,
                                onValueChange = { inlineAnswerText = it },
                                placeholder = {
                                    Text(
                                        text = "Хотите ответить? Поделитесь мнением",
                                        color = TextSecondary,
                                        fontSize = 14.sp
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp),
                                maxLines = 6,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AccentBlue.copy(alpha = 0.6f),
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedContainerColor = ComposerBg,
                                    unfocusedContainerColor = ComposerBg
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = TextSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    tint = TextSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = "Aa",
                                    color = TextSecondary.copy(alpha = 0.7f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Button(
                                    onClick = {
                                        viewModel.replyTargetId = null
                                        viewModel.replyTargetAuthor = null
                                        viewModel.sendAnswer(inlineAnswerText) {
                                            inlineAnswerText = ""
                                        }
                                    },
                                    enabled = inlineAnswerText.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AccentBlue,
                                        disabledContainerColor = AccentBlue.copy(alpha = 0.45f),
                                        contentColor = Color.White,
                                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                                    )
                                ) {
                                    Text("Отправить", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Sort chips matching screenshot 4 ("По дате ↓" / "По рейтингу")
                item(key = "answers_sort_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isDateActive = viewModel.answerSortMode != AnswerSortMode.RATING
                        val dateArrow = if (viewModel.answerSortMode == AnswerSortMode.DATE_ASC) "↑" else "↓"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDateActive) SurfaceElevated else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val next = if (viewModel.answerSortMode == AnswerSortMode.DATE_DESC) {
                                        AnswerSortMode.DATE_ASC
                                    } else {
                                        AnswerSortMode.DATE_DESC
                                    }
                                    viewModel.setAnswerSort(next)
                                }
                        ) {
                            Text(
                                text = "По дате $dateArrow",
                                color = if (isDateActive) TextPrimary else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }

                        val isRatingActive = viewModel.answerSortMode == AnswerSortMode.RATING
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isRatingActive) SurfaceElevated else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setAnswerSort(AnswerSortMode.RATING) }
                        ) {
                            Text(
                                text = "По рейтингу",
                                color = if (isRatingActive) TextPrimary else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Text(
                            text = "${viewModel.currentAnswers.size}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                if (viewModel.currentAnswers.isEmpty() && !viewModel.isLoadingQuestion) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Пока нет ответов. Будь первым!",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    items(viewModel.currentAnswers, key = { it.id }) { reply ->
                        ReplyTreeNode(
                            reply = reply,
                            depth = 0,
                            topicId = topicId,
                            viewModel = viewModel,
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
    topicId: Long,
    viewModel: OtvetViewModel,
    modifier: Modifier = Modifier,
    onUpvote: (ReplyItem) -> Unit,
    onDownvote: (ReplyItem) -> Unit,
    onMarkBest: (ReplyItem) -> Unit,
    onReplyClick: (ReplyItem) -> Unit
) {
    val context = LocalContext.current
    val parsed = remember(reply.content) { ContentParser.parse(reply.content) }
    val indentDp = (depth.coerceAtMost(4) * 14).dp
    var expanded by remember { mutableStateOf(true) }
    var menuExpanded by remember { mutableStateOf(false) }

    val isAuthorBlocked = viewModel.isAuthorBlocked(reply.author)
    var revealedBlocked by remember(reply.id, isAuthorBlocked) { mutableStateOf(false) }
    val children = reply.nestedReplies()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp + indentDp, end = 10.dp, top = 4.dp, bottom = 4.dp)
    ) {
        if (isAuthorBlocked && !revealedBlocked) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF171C22)),
                border = BorderStroke(0.75.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ответ скрыт (автор в ЧС)",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = reply.author?.displayName() ?: "Заблокированный пользователь",
                            color = TextSecondary.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { revealedBlocked = true },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text("Показать", color = AccentBlueBright, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (reply.isMarkedBest()) Color(0xFF262319) else CardDark
                ),
                border = BorderStroke(
                    0.75.dp,
                    if (reply.isMarkedBest()) BestAnswerGold.copy(alpha = 0.55f) else CardBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (isAuthorBlocked) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(DownvoteRed.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Пользователь в ЧС",
                                color = DownvoteRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Скрыть",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable { revealedBlocked = false }
                                    .padding(horizontal = 6.dp)
                            )
                            Text(
                                text = "Разблокировать",
                                color = AccentBlueBright,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clickable { viewModel.unblockAuthor(reply.author) }
                                    .padding(start = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Reply header matching screenshot 4
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = reply.author?.resolvedAvatarUrl(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SurfaceElevated),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = reply.author?.displayName() ?: "anonymous",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = ContentParser.formatRelativeTime(reply.createdAt),
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                if (reply.isMarkedBest()) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Лучший ответ",
                                        tint = BestAnswerGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = reply.author?.rankTitle() ?: "Участник",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "https://otvet.mail.ru/question/$topicId")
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

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Меню ответа",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = SurfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Ответить", color = TextPrimary) },
                                    onClick = {
                                        menuExpanded = false
                                        onReplyClick(reply)
                                    }
                                )
                                if (!reply.isMarkedBest() && depth == 0) {
                                    DropdownMenuItem(
                                        text = { Text("Лучший ответ", color = BestAnswerGold) },
                                        onClick = {
                                            menuExpanded = false
                                            onMarkBest(reply)
                                        }
                                    )
                                }
                                if (reply.author != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isAuthorBlocked) "Разблокировать автора" else "Заблокировать автора",
                                                color = if (isAuthorBlocked) AccentBlueBright else DownvoteRed
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            if (isAuthorBlocked) {
                                                viewModel.unblockAuthor(reply.author)
                                            } else {
                                                viewModel.blockAuthor(reply.author)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (parsed.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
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
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                            color = when (myReact) {
                                1 -> UpvoteGreen
                                2, -1 -> DownvoteRed
                                else -> TextSecondary
                            },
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
                            color = AccentBlueBright,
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
                        topicId = topicId,
                        viewModel = viewModel,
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

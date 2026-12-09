package ru.otvet.client.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.AuthorItem
import ru.otvet.client.data.model.MentionInfo
import ru.otvet.client.data.model.ReplyItem
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.*
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.AnswerSortMode
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailScreen(
    topicId: Long,
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    val context = LocalContext.current
    var inlineAnswerField by remember { mutableStateOf(TextFieldValue("")) }
    var threadReplyField by remember { mutableStateOf(TextFieldValue("")) }
    var showFormattingBar by remember { mutableStateOf(false) }
    var showVideoDialog by remember { mutableStateOf(false) }
    var videoUrlDraft by remember { mutableStateOf("") }
    val threadFocusRequester = remember { FocusRequester() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.uploadImageFromUri(context, uri)
        }
    }

    LaunchedEffect(topicId) {
        viewModel.openQuestion(topicId)
    }

    LaunchedEffect(viewModel.replyTargetId) {
        if (viewModel.replyTargetId != null) {
            try {
                threadFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    fun applyWrapFormat(current: TextFieldValue, prefix: String, suffix: String): TextFieldValue {
        val text = current.text
        val start = current.selection.min.coerceIn(0, text.length)
        val end = current.selection.max.coerceIn(0, text.length)
        return if (start < end) {
            val selected = text.substring(start, end)
            val newText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
            TextFieldValue(
                text = newText,
                selection = TextRange(start + prefix.length, end + prefix.length)
            )
        } else {
            val newText = text.substring(0, start) + prefix + suffix + text.substring(end)
            TextFieldValue(
                text = newText,
                selection = TextRange(start + prefix.length)
            )
        }
    }

    fun applyPrefixLine(current: TextFieldValue, prefix: String): TextFieldValue {
        val text = current.text
        val cursor = current.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val newText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        return TextFieldValue(
            text = newText,
            selection = TextRange(cursor + prefix.length)
        )
    }

    if (showVideoDialog) {
        AlertDialog(
            onDismissRequest = { showVideoDialog = false },
            containerColor = CardDark,
            title = { Text("Прикрепить видео", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = videoUrlDraft,
                    onValueChange = { videoUrlDraft = it },
                    placeholder = { Text("Ссылка на VK Видео / YouTube / RuTube", color = TextSecondary, fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentBlue,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = BgDark,
                        unfocusedContainerColor = BgDark
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.pendingVideoUrl = videoUrlDraft.trim()
                        showVideoDialog = false
                    }
                ) {
                    Text("Добавить", color = AccentBlueBright, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVideoDialog = false }) {
                    Text("Отмена", color = TextSecondary)
                }
            }
        )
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
            AnimatedVisibility(
                visible = viewModel.replyTargetId != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = CardDark,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = AccentBlue.copy(alpha = 0.55f), thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF172230))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = null,
                                tint = AccentBlueBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ответ для ",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                            viewModel.replyTargetMention?.let { mention ->
                                MentionInlineBadge(mention = mention, onClick = {})
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { viewModel.clearReplyTarget() },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Отмена",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = threadReplyField,
                                onValueChange = { threadReplyField = it },
                                placeholder = {
                                    Text(
                                        text = "Написать ответ в ветку...",
                                        color = TextSecondary,
                                        fontSize = 14.sp
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(threadFocusRequester),
                                shape = RoundedCornerShape(14.dp),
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
                            Surface(
                                shape = CircleShape,
                                color = if (threadReplyField.text.isNotBlank()) AccentBlue else SurfaceElevated,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = threadReplyField.text.isNotBlank()) {
                                        viewModel.sendAnswer(threadReplyField.text, isThreadComposer = true) {
                                            threadReplyField = TextFieldValue("")
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Отправить",
                                        tint = if (threadReplyField.text.isNotBlank()) Color.White else TextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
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
                viewModel.currentQuestion?.let { q ->
                    item(key = "question_island") {
                        QuestionCard(
                            topic = q,
                            isCompact = false,
                            resolvedSpace = viewModel.resolveSpace(q.spaces?.firstOrNull()),
                            showSubscribeButton = true,
                            onClick = {},
                            onAuthorClick = { a -> onOpenUserProfile(a.effectiveUsername()) },
                            onMentionClick = { m -> onOpenUserProfile(m.label()) },
                            onSpaceClick = { sp -> onOpenSpace(sp) },
                            onUpvote = { viewModel.reactToTopic(q, 1) },
                            onDownvote = { viewModel.reactToTopic(q, 2) },
                            onBookmark = { viewModel.toggleBookmark(q) },
                            onBlockAuthor = { viewModel.blockAuthor(q.author) }
                        )
                    }
                }

                // Inline composer
                item(key = "inline_composer") {
                    val canSendMain = inlineAnswerField.text.isNotBlank() ||
                        viewModel.pendingImages.isNotEmpty() ||
                        viewModel.pendingVideoUrl.isNotBlank()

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
                                value = inlineAnswerField,
                                onValueChange = { inlineAnswerField = it },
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
                                maxLines = 8,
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

                            AnimatedVisibility(visible = showFormattingBar) {
                                Column {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FormattingToolbar(
                                        onWrapFormat = { pre, suf ->
                                            inlineAnswerField = applyWrapFormat(inlineAnswerField, pre, suf)
                                        },
                                        onPrefixLine = { pre ->
                                            inlineAnswerField = applyPrefixLine(inlineAnswerField, pre)
                                        }
                                    )
                                }
                            }

                            PendingAttachmentsRow(
                                images = viewModel.pendingImages,
                                videoUrl = viewModel.pendingVideoUrl,
                                isUploading = viewModel.isUploadingImage,
                                onRemoveImage = { viewModel.removePendingImage(it) },
                                onRemoveVideo = { viewModel.pendingVideoUrl = "" }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = "Прикрепить фото",
                                        tint = if (viewModel.pendingImages.isNotEmpty()) AccentBlueBright else TextSecondary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                IconButton(
                                    onClick = {
                                        videoUrlDraft = viewModel.pendingVideoUrl
                                        showVideoDialog = true
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = "Добавить видео",
                                        tint = if (viewModel.pendingVideoUrl.isNotBlank()) AccentBlueBright else TextSecondary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (showFormattingBar) AccentBlue.copy(alpha = 0.22f) else Color.Transparent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showFormattingBar = !showFormattingBar }
                                ) {
                                    Text(
                                        text = "Aa",
                                        color = if (showFormattingBar) AccentBlueBright else TextSecondary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                Button(
                                    onClick = {
                                        viewModel.sendAnswer(inlineAnswerField.text, isThreadComposer = false) {
                                            inlineAnswerField = TextFieldValue("")
                                            showFormattingBar = false
                                        }
                                    },
                                    enabled = canSendMain && !viewModel.isUploadingImage,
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

                // Sort chips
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
                        ReplyThreadRoot(
                            rootReply = reply,
                            topicId = topicId,
                            viewModel = viewModel,
                            modifier = Modifier.animateItem(),
                            onUpvote = { viewModel.reactToReply(it, 1) },
                            onDownvote = { viewModel.reactToReply(it, 2) },
                            onMarkBest = { viewModel.markBestAnswer(it) },
                            onReplyClick = { target -> viewModel.setReplyTarget(target, rootThreadId = reply.id) },
                            onAuthorClick = { a -> onOpenUserProfile(a.effectiveUsername()) },
                            onMentionClick = { m -> onOpenUserProfile(m.label()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplyThreadRoot(
    rootReply: ReplyItem,
    topicId: Long,
    viewModel: OtvetViewModel,
    modifier: Modifier = Modifier,
    onUpvote: (ReplyItem) -> Unit,
    onDownvote: (ReplyItem) -> Unit,
    onMarkBest: (ReplyItem) -> Unit,
    onReplyClick: (ReplyItem) -> Unit,
    onAuthorClick: (AuthorItem) -> Unit,
    onMentionClick: (MentionInfo) -> Unit
) {
    var branchExpanded by remember(rootReply.id) { mutableStateOf(true) }
    val inlineChildren = rootReply.nestedReplies()
    val apiChildren = viewModel.loadedChildReplies[rootReply.id]
    val children = apiChildren ?: inlineChildren
    val isBranchLoading = viewModel.loadingBranchIds[rootReply.id] == true
    val totalChildCount = maxOf(children.size, rootReply.replyToReplyCount)

    // Build lookup map of replies in this thread so child replies can show "в ответ @ник"
    val threadAuthorsById = remember(rootReply, children) {
        buildMap {
            put(rootReply.id, rootReply.author)
            children.forEach { c -> put(c.id, c.author) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        // Root answer card
        SingleReplyCard(
            reply = rootReply,
            isChild = false,
            replyingToAuthor = null,
            isSelectedTarget = viewModel.replyTargetId == rootReply.id,
            topicId = topicId,
            viewModel = viewModel,
            totalChildCount = totalChildCount,
            loadedChildCount = children.size,
            branchExpanded = branchExpanded,
            isBranchLoading = isBranchLoading,
            onToggleBranch = {
                if (children.isEmpty()) {
                    branchExpanded = true
                    viewModel.loadChildReplies(topicId, rootReply.id)
                } else {
                    branchExpanded = !branchExpanded
                }
            },
            onUpvote = { onUpvote(rootReply) },
            onDownvote = { onDownvote(rootReply) },
            onMarkBest = { onMarkBest(rootReply) },
            onReplyClick = { onReplyClick(rootReply) },
            onAuthorClick = onAuthorClick,
            onMentionClick = onMentionClick
        )

        // Nested branch container with vertical thread rail
        AnimatedVisibility(
            visible = branchExpanded && children.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val railColor = AccentBlue.copy(alpha = 0.35f)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, top = 4.dp)
                    .drawBehind {
                        drawLine(
                            color = railColor,
                            start = Offset(2.dp.toPx(), 0f),
                            end = Offset(2.dp.toPx(), size.height - 8.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                children.forEach { child ->
                    val parentAuthor = (child.replyTo ?: child.replyToId ?: child.parentId)
                        ?.takeIf { it != rootReply.id }
                        ?.let { threadAuthorsById[it] }
                    val childSubCount = child.replyToReplyCount
                    val childLoadedSub = viewModel.loadedChildReplies[child.id].orEmpty()
                    val isChildLoading = viewModel.loadingBranchIds[child.id] == true

                    SingleReplyCard(
                        reply = child,
                        isChild = true,
                        replyingToAuthor = parentAuthor,
                        isSelectedTarget = viewModel.replyTargetId == child.id,
                        topicId = topicId,
                        viewModel = viewModel,
                        totalChildCount = maxOf(childSubCount, childLoadedSub.size),
                        loadedChildCount = childLoadedSub.size,
                        branchExpanded = childLoadedSub.isNotEmpty(),
                        isBranchLoading = isChildLoading,
                        onToggleBranch = {
                            if (childLoadedSub.isEmpty()) {
                                viewModel.loadChildReplies(topicId, child.id)
                            } else {
                                viewModel.loadedChildReplies.remove(child.id)
                            }
                        },
                        onUpvote = { onUpvote(child) },
                        onDownvote = { onDownvote(child) },
                        onMarkBest = {},
                        onReplyClick = { onReplyClick(child) },
                        onAuthorClick = onAuthorClick,
                        onMentionClick = onMentionClick
                    )

                    // Sub-replies loaded for this child (flattened at level 1 so screen width stays readable!)
                    childLoadedSub.forEach { subChild ->
                        SingleReplyCard(
                            reply = subChild,
                            isChild = true,
                            replyingToAuthor = child.author,
                            isSelectedTarget = viewModel.replyTargetId == subChild.id,
                            topicId = topicId,
                            viewModel = viewModel,
                            totalChildCount = 0,
                            loadedChildCount = 0,
                            branchExpanded = false,
                            isBranchLoading = false,
                            onToggleBranch = {},
                            onUpvote = { onUpvote(subChild) },
                            onDownvote = { onDownvote(subChild) },
                            onMarkBest = {},
                            onReplyClick = { onReplyClick(subChild) },
                            onAuthorClick = onAuthorClick,
                            onMentionClick = onMentionClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleReplyCard(
    reply: ReplyItem,
    isChild: Boolean,
    replyingToAuthor: AuthorItem?,
    isSelectedTarget: Boolean,
    topicId: Long,
    viewModel: OtvetViewModel,
    totalChildCount: Int,
    loadedChildCount: Int,
    branchExpanded: Boolean,
    isBranchLoading: Boolean,
    onToggleBranch: () -> Unit,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onMarkBest: () -> Unit,
    onReplyClick: () -> Unit,
    onAuthorClick: (AuthorItem) -> Unit,
    onMentionClick: (MentionInfo) -> Unit
) {
    val context = LocalContext.current
    val parsed = remember(reply.content) { ContentParser.parse(reply.content) }
    var menuExpanded by remember { mutableStateOf(false) }

    val isAuthorBlocked = viewModel.isAuthorBlocked(reply.author)
    var revealedBlocked by remember(reply.id, isAuthorBlocked) { mutableStateOf(false) }

    val canOpenAuthor = reply.author != null &&
        reply.author.effectiveUsername().isNotBlank() &&
        reply.author.effectiveUsername() != "anonymous"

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
        return
    }

    val containerColor = when {
        isSelectedTarget -> Color(0xFF1B293B)
        reply.isMarkedBest() -> Color(0xFF262319)
        isChild -> Color(0xFF181D24)
        else -> CardDark
    }
    val borderColor = when {
        isSelectedTarget -> AccentBlue
        reply.isMarkedBest() -> BestAnswerGold.copy(alpha = 0.55f)
        else -> CardBorder
    }

    Card(
        shape = RoundedCornerShape(if (isChild) 14.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelectedTarget) 1.2.dp else 0.75.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(if (isChild) 12.dp else 14.dp)) {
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                val avatarSize = if (isChild) 28.dp else 34.dp
                AsyncImage(
                    model = reply.author?.resolvedAvatarUrl(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(SurfaceElevated)
                        .clickable(enabled = canOpenAuthor) {
                            reply.author?.let { onAuthorClick(it) }
                        },
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = reply.author?.displayName() ?: "anonymous",
                            color = TextPrimary,
                            fontSize = if (isChild) 12.5.sp else 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable(enabled = canOpenAuthor) {
                                    reply.author?.let { onAuthorClick(it) }
                                }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ContentParser.formatRelativeTime(reply.createdAt),
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        if (reply.isEdited()) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Изменено",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = reply.author?.rankTitle() ?: "Новичок",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                        if (replyingToAuthor != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = AccentBlueBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = replyingToAuthor.displayName(),
                                color = AccentBlueBright,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    onAuthorClick(replyingToAuthor)
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Меню ответа",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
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
                                    reply.author?.let { onAuthorClick(it) }
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Ответить", color = TextPrimary) },
                            onClick = {
                                menuExpanded = false
                                onReplyClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Поделиться", color = TextPrimary) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Share, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, "https://otvet.mail.ru/question/$topicId")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }
                        )
                        if (!reply.isMarkedBest() && !isChild) {
                            DropdownMenuItem(
                                text = { Text("Лучший ответ", color = BestAnswerGold) },
                                onClick = {
                                    menuExpanded = false
                                    onMarkBest()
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

            if (parsed.text.isNotBlank() || parsed.segments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(7.dp))
                RichContentText(
                    parsed = parsed,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    onMentionClick = onMentionClick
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

            Spacer(modifier = Modifier.height(9.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                val myReact = reply.myReaction()
                Icon(
                    imageVector = Icons.Rounded.ArrowDropUp,
                    contentDescription = "Лайк",
                    tint = if (myReact == 1) UpvoteGreen else TextSecondary,
                    modifier = Modifier
                        .size(23.dp)
                        .clickable { onUpvote() }
                )
                Text(
                    text = reply.score().toString(),
                    color = when (myReact) {
                        1 -> UpvoteGreen
                        2, -1 -> DownvoteRed
                        else -> TextSecondary
                    },
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 3.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Дизлайк",
                    tint = if (myReact == 2 || myReact == -1) DownvoteRed else TextSecondary,
                    modifier = Modifier
                        .size(23.dp)
                        .clickable { onDownvote() }
                )

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelectedTarget) AccentBlue.copy(alpha = 0.22f) else SurfaceElevated.copy(alpha = 0.65f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onReplyClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = AccentBlueBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Ответить",
                            color = AccentBlueBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (totalChildCount > 0) {
                    Spacer(modifier = Modifier.width(10.dp))
                    if (isBranchLoading) {
                        CircularProgressIndicator(
                            color = AccentBlueBright,
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1A283A),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleBranch() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (branchExpanded && loadedChildCount > 0) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = AccentBlueBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = when {
                                        loadedChildCount == 0 -> "Ответы ($totalChildCount)"
                                        branchExpanded -> "Свернуть ($loadedChildCount)"
                                        else -> "Развернуть ($loadedChildCount)"
                                    },
                                    color = AccentBlueBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

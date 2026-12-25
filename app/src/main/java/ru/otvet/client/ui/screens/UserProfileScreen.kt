package ru.otvet.client.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.AuthorItem
import ru.otvet.client.data.model.MentionInfo
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.FollowListDialog
import ru.otvet.client.ui.components.KarmaPill
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.components.RankPill
import ru.otvet.client.ui.components.RichContentText
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    username: String,
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenQuestion: (Long) -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSearchTag: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showFollowDialog by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(username) {
        if (viewModel.viewingUserProfile?.username?.equals(username, ignoreCase = true) != true) {
            viewModel.loadForeignProfile(username)
        }
    }

    val prof = viewModel.viewingUserProfile
    val asAuthor = remember(prof) {
        prof?.let {
            AuthorItem(
                id = it.id,
                nick = it.nick,
                username = it.username,
                avatar = it.avatar,
                level = it.level
            )
        }
    }
    val isBlocked = viewModel.isAuthorBlocked(asAuthor)

    val tabs = listOf(
        "Посты (${viewModel.viewingUserCounts?.topicsCount ?: viewModel.viewingUserTopics.size})",
        "Ответы (${viewModel.viewingUserCounts?.repliesCount ?: viewModel.viewingUserReplies.size})",
        "Общение (${viewModel.viewingUserInteractions.size})"
    )

    showFollowDialog?.let { initSubs ->
        val uid = prof?.id ?: 0L
        FollowListDialog(
            initialShowSubscribers = initSubs,
            users = viewModel.followListUsers,
            isLoading = viewModel.isLoadingFollowList,
            errorMessage = viewModel.followListError,
            onSwitchTab = { isSubs -> viewModel.loadFollowList(uid, isSubs) },
            onUserClick = { uname -> onOpenUserProfile(uname) },
            onDismiss = { showFollowDialog = null }
        )
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = prof?.username ?: username,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.loadForeignProfile(username) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = TextSecondary)
                    }
                    if (asAuthor != null) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Меню", tint = TextPrimary)
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = SurfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isBlocked) "Разблокировать" else "Заблокировать пользователя",
                                            color = if (isBlocked) AccentBlueBright else DownvoteRed
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        if (isBlocked) {
                                            viewModel.unblockAuthor(asAuthor)
                                        } else {
                                            viewModel.blockAuthor(asAuthor)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = viewModel.isLoadingViewingUser,
            onRefresh = { viewModel.loadForeignProfile(username) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item(key = "user_header_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = null
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Cover banner from API (e.g. CoverProfile-14.svg)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(Color(0xFF0B66C3))
                        ) {
                            val bannerUrl = prof?.resolvedBannerUrl()
                            if (bannerUrl != null) {
                                AsyncImage(
                                    model = bannerUrl,
                                    contentDescription = "Обложка",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val avatarUrl = prof?.resolvedAvatarUrl()
                                if (avatarUrl != null) {
                                    AsyncImage(
                                        model = avatarUrl,
                                        contentDescription = "Аватар",
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, CardDark, CircleShape)
                                            .background(SurfaceElevated),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                if (prof != null && prof.id > 0) {
                                    Button(
                                        onClick = { viewModel.toggleForeignUserSubscription() },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (viewModel.viewingUserSubscribed) SurfaceElevated else AccentBlue
                                        )
                                    ) {
                                        Text(
                                            text = if (viewModel.viewingUserSubscribed) "Вы подписаны" else "Подписаться",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            val uname = prof?.username ?: username
                            Text(
                                text = uname,
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val nick = prof?.nick?.trim().orEmpty()
                            if (nick.isNotBlank() && !nick.equals(uname, ignoreCase = true)) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = nick,
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RankPill(
                                    rankTitle = prof?.rankTitle() ?: "Участник",
                                    level = prof?.level ?: 1
                                )
                                KarmaPill(score = viewModel.viewingUserKarma?.totalScore ?: 0)
                            }

                            val bio = prof?.bio?.trim().orEmpty()
                            if (bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = bio,
                                    color = TextPrimary.copy(alpha = 0.92f),
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${prof?.subscribers ?: 0} подписчиков",
                                    color = AccentBlueBright,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = (prof?.id ?: 0L) > 0L) {
                                            val uid = prof?.id ?: 0L
                                            viewModel.loadFollowList(uid, showSubscribers = true)
                                            showFollowDialog = true
                                        }
                                        .padding(vertical = 2.dp)
                                )
                                Text(
                                    text = "Подписки",
                                    color = AccentBlueBright,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(enabled = (prof?.id ?: 0L) > 0L) {
                                            val uid = prof?.id ?: 0L
                                            viewModel.loadFollowList(uid, showSubscribers = false)
                                            showFollowDialog = false
                                        }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "user_tabs_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val selected = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SurfaceElevated else Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = idx }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) TextPrimary else TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            if (viewModel.isLoadingViewingUser && viewModel.viewingUserTopics.isEmpty() && viewModel.viewingUserReplies.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AccentBlueBright)
                    }
                }
            } else if (selectedTab == 0) {
                if (viewModel.viewingUserTopics.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("У пользователя пока нет вопросов", color = TextSecondary, fontSize = 14.sp)
                        }
                    }
                } else {
                    items(viewModel.viewingUserTopics, key = { it.id }) { topic ->
                        QuestionCard(
                            topic = topic,
                            isCompact = viewModel.isCompactMode,
                            resolvedSpace = viewModel.resolveSpace(topic.spaces?.firstOrNull()),
                            modifier = Modifier.animateItem(),
                            onClick = { onOpenQuestion(topic.id) },
                            onAuthorClick = { a -> onOpenUserProfile(a.effectiveUsername()) },
                            onMentionClick = { m -> onOpenUserProfile(m.label()) },
                            onSpaceClick = { sp -> onOpenSpace(sp) },
                            onTagClick = onSearchTag,
                            onUpvote = { viewModel.reactToTopic(topic, 1) },
                            onDownvote = { viewModel.reactToTopic(topic, 2) },
                            onBookmark = { viewModel.toggleBookmark(topic) },
                            onBlockAuthor = { viewModel.blockAuthor(topic.author) }
                        )
                    }
                }
            } else if (selectedTab == 1) {
                if (viewModel.viewingUserReplies.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("У пользователя пока нет ответов", color = TextSecondary, fontSize = 14.sp)
                        }
                    }
                } else {
                    items(viewModel.viewingUserReplies, key = { it.id }) { rep ->
                        val parsed = remember(rep.content) { ContentParser.parse(rep.content) }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenQuestion(rep.topicId) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            border = null
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "На вопрос: ${ContentParser.decodeHtmlEntities(rep.topicTitle)}",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                RichContentText(
                                    parsed = parsed,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 5,
                                    onMentionClick = { m: MentionInfo -> onOpenUserProfile(m.label()) }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ContentParser.formatRelativeTime(rep.createdAt),
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            } else {
                if (viewModel.isLoadingInteractions && viewModel.viewingUserInteractions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = AccentBlueBright)
                        }
                    }
                } else if (viewModel.viewingUserInteractions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Общих вопросов и переписок пока не найдено",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    items(viewModel.viewingUserInteractions, key = { it.id }) { entry ->
                        val badgeText = when {
                            entry.isMine && entry.source == "local" -> "Вы ответили"
                            !entry.isMine && entry.source == "notification" -> "Вам ответил(а)"
                            entry.isMine -> "Ваш ответ в общем вопросе"
                            else -> "Ответ в общем вопросе"
                        }
                        val badgeColor = if (entry.isMine) AccentBlueBright else TagPurple
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenQuestion(entry.topicId) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            border = null
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            color = badgeColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    if (entry.timestampMs > 0L) {
                                        val iso = remember(entry.timestampMs) {
                                            java.time.Instant.ofEpochMilli(entry.timestampMs).toString()
                                        }
                                        Text(
                                            text = ContentParser.formatRelativeTime(iso),
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                if (entry.topicTitle.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = entry.topicTitle,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = entry.text,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    maxLines = 5,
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

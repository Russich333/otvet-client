package ru.otvet.client.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Refresh
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import coil.imageLoader
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.KarmaPill
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.components.FollowListDialog
import ru.otvet.client.ui.components.RankPill
import ru.otvet.client.ui.components.VkIdWebLoginScreen
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSearchTag: (String) -> Unit
) {
    val context = LocalContext.current
    var showCookieAuth by remember { mutableStateOf(false) }
    var showVkWebLogin by remember { mutableStateOf(false) }
    var showFollowDialog by remember { mutableStateOf<Boolean?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (viewModel.isLoggedIn) {
            viewModel.refreshProfile()
        }
    }

    if (showVkWebLogin) {
        VkIdWebLoginScreen(
            onSuccess = { uid, uname, avatar, nick ->
                showVkWebLogin = false
                viewModel.onWebAuthCompleted(uid, uname, avatar, nick)
            },
            onCancel = { showVkWebLogin = false }
        )
        return
    }

    if (showCookieAuth) {
        CookieAuthScreen(
            onAuthDetected = { uid, uname, avatar, nick ->
                showCookieAuth = false
                viewModel.onWebAuthCompleted(uid, uname, avatar, nick)
            },
            onCancel = { showCookieAuth = false }
        )
        return
    }

    val profile = viewModel.userProfile
    val hasAuthHeader = remember(viewModel.sessionValid, viewModel.isLoggedIn) {
        SessionManager.getAuthorization().isNotBlank() || SessionManager.getCookie().isNotBlank()
    }
    val tabs = listOf(
        "Вопросы (${viewModel.profileCounts?.topicsCount ?: viewModel.myTopics.size})",
        "Ответы (${viewModel.profileCounts?.repliesCount ?: viewModel.myReplies.size})",
        "Закладки (${viewModel.myBookmarks.size})"
    )

    showFollowDialog?.let { initSubs ->
        val myUid = viewModel.userProfile?.id?.takeIf { it > 0L } ?: SessionManager.getUserId()
        FollowListDialog(
            initialShowSubscribers = initSubs,
            users = viewModel.followListUsers,
            isLoading = viewModel.isLoadingFollowList,
            errorMessage = viewModel.followListError,
            onSwitchTab = { isSubs -> viewModel.loadFollowList(myUid, isSubs) },
            onUserClick = { uname -> onOpenUserProfile(uname) },
            onDismiss = { showFollowDialog = null }
        )
    }

    PullToRefreshBox(
        isRefreshing = viewModel.isLoadingProfileContent,
        onRefresh = { viewModel.refreshProfile() },
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(0.75.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val avatarUrl = profile?.resolvedAvatarUrl() ?: SessionManager.getAvatarUrl().ifBlank { null }
                        if (avatarUrl != null) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Аватар",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceElevated),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(64.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName()
                                    ?: SessionManager.getNick().ifBlank { null }
                                    ?: if (viewModel.isLoggedIn) "Пользователь Ответов" else "Гость",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val uname = profile?.username ?: SessionManager.getUsername()
                            if (uname.isNotBlank()) {
                                Text(
                                    text = "@$uname",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (viewModel.isLoggedIn) {
                            IconButton(onClick = { viewModel.refreshProfile() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Обновить профиль",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    // Original Rank & Rainbow Karma pills (photo 3)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RankPill(
                            rankTitle = profile?.rankTitle() ?: "Ученик",
                            level = profile?.level ?: SessionManager.getLevel()
                        )
                        KarmaPill(score = viewModel.karma?.totalScore ?: 0)
                    }

                    val bio = profile?.bio?.trim().orEmpty()
                    if (bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = bio,
                            color = TextPrimary.copy(alpha = 0.9f),
                            fontSize = 13.sp
                        )
                    }

                    if (viewModel.isLoggedIn) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceElevated)
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn(
                                value = (viewModel.profileCounts?.topicsCount ?: viewModel.myTopics.size).toString(),
                                label = "Вопросов"
                            )
                            StatColumn(
                                value = (viewModel.profileCounts?.repliesCount ?: viewModel.myReplies.size).toString(),
                                label = "Ответов"
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val myUid = viewModel.userProfile?.id?.takeIf { it > 0L } ?: SessionManager.getUserId()
                                        viewModel.loadFollowList(myUid, showSubscribers = false)
                                        showFollowDialog = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                StatColumn(
                                    value = viewModel.subscriptionsCount.toString(),
                                    label = "Подписок"
                                )
                            }
                            StatColumn(
                                value = (viewModel.karma?.totalScore ?: 0).toString(),
                                label = "Карма"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (viewModel.isLoggedIn && !viewModel.sessionValid) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DownvoteRed.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, DownvoteRed.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Text(
                                text = "Сессия устарела (401/403). Нажми «Обновить Cookie» и вставь свежий cURL (bash) из DevTools с otvet.mail.ru.",
                                color = DownvoteRed,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (viewModel.isLoggedIn) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showVkWebLogin = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                            ) {
                                Text(
                                    text = if (SessionManager.isWebViewAuthEnabled()) {
                                        "Обновить вход через VK ID (Авто)"
                                    } else {
                                        "Перейти на авто-вход VK ID"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showCookieAuth = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text("Вставить cURL", color = AccentBlueBright, fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        SessionManager.clearSession()
                                        viewModel.userProfile = null
                                        viewModel.karma = null
                                        viewModel.myTopics.clear()
                                        viewModel.myReplies.clear()
                                        viewModel.myBookmarks.clear()
                                        viewModel.refreshProfile()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text("Выйти", color = DownvoteRed, fontSize = 13.sp)
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showVkWebLogin = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                            ) {
                                Text("Войти через VK ID (Автообновление)", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { showCookieAuth = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Text("Войти вручную по Cookie / cURL", color = AccentBlueBright, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Settings & Blacklist island
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(0.75.dp, CardBorder)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Компактная лента", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Скрывать описания и фото в ленте", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = viewModel.isCompactMode,
                            onCheckedChange = { viewModel.toggleCompactMode() }
                        )
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Размер шрифта", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Масштаб текста в ленте и ответах", color = TextSecondary, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.92f to "S", 1.0f to "M", 1.12f to "L").forEach { (scale, label) ->
                                val selected = kotlin.math.abs(viewModel.fontScaleMultiplier - scale) < 0.03f
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) AccentBlue else SurfaceElevated,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.setFontScale(scale) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            color = if (selected) androidx.compose.ui.graphics.Color.White else TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                context.imageLoader.memoryCache?.clear()
                                context.imageLoader.diskCache?.clear()
                                Toast.makeText(context, "Кэш изображений очищен", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            tint = AccentBlueBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Очистить кэш фото", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Освободить память от загруженных картинок", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBlacklist() }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = DownvoteRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Чёрный список (${viewModel.blockedUsers.size})",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Скрытие вопросов, спойлер ответов, экспорт/импорт",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                }
            }
        }

        if (viewModel.isLoggedIn) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = BgDark,
                    contentColor = AccentBlueBright,
                    edgePadding = 12.dp,
                    divider = { HorizontalDivider(color = CardBorder) }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    color = if (selectedTab == index) AccentBlueBright else TextSecondary,
                                    fontWeight = if (selectedTab == index) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp
                                )
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (viewModel.isLoadingProfileContent) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AccentBlueBright)
                    }
                }
            } else {
                when (selectedTab) {
                    0 -> {
                        if (viewModel.myTopics.isEmpty()) {
                            item { EmptyProfileHint("У вас пока нет вопросов") }
                        } else {
                            itemsIndexed(viewModel.myTopics, key = { _, item -> item.id }) { index, topic ->
                        if (index >= viewModel.myTopics.size - 3 && viewModel.hasMoreMyTopics && !viewModel.isLoadingMoreMyTopics) {
                            LaunchedEffect(index, viewModel.myTopics.size) {
                                viewModel.loadMoreMyTopics()
                            }
                        }
                                QuestionCard(
                                    topic = topic,
                                    isCompact = viewModel.isCompactMode,
                                    resolvedSpace = viewModel.resolveSpace(topic.spaces?.firstOrNull()),
                                    modifier = Modifier.animateItem(),
                                    onClick = { onOpenQuestion(topic.id) },
                                    onSpaceClick = { sp -> onOpenSpace(sp) },
                                    onTagClick = onSearchTag,
                                    onUpvote = { viewModel.reactToTopic(topic, 1) },
                                    onDownvote = { viewModel.reactToTopic(topic, 2) },
                                    onBookmark = { viewModel.toggleBookmark(topic) }
                                )
                            }
                        }
                    }
                    1 -> {
                        if (viewModel.myReplies.isEmpty()) {
                            item { EmptyProfileHint("У вас пока нет ответов") }
                        } else {
                            itemsIndexed(viewModel.myReplies, key = { _, item -> item.id }) { index, rep ->
                        if (index >= viewModel.myReplies.size - 3 && viewModel.hasMoreMyReplies && !viewModel.isLoadingMoreMyReplies) {
                            LaunchedEffect(index, viewModel.myReplies.size) {
                                viewModel.loadMoreMyReplies()
                            }
                        }
                                val parsed = remember(rep.content) { ContentParser.parse(rep.content) }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenQuestion(rep.topicId) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardDark),
                                    border = BorderStroke(0.75.dp, CardBorder)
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
                                        Text(
                                            text = parsed.text.ifBlank { "[Вложение]" },
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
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
                    }
                    2 -> {
                        if (viewModel.myBookmarks.isEmpty()) {
                            item { EmptyProfileHint("Закладок пока нет") }
                        } else {
                            items(viewModel.myBookmarks, key = { it.id }) { topic ->
                                QuestionCard(
                                    topic = topic,
                                    isCompact = viewModel.isCompactMode,
                                    resolvedSpace = viewModel.resolveSpace(topic.spaces?.firstOrNull()),
                                    modifier = Modifier.animateItem(),
                                    onClick = { onOpenQuestion(topic.id) },
                                    onSpaceClick = { sp -> onOpenSpace(sp) },
                                    onTagClick = onSearchTag,
                                    onUpvote = { viewModel.reactToTopic(topic, 1) },
                                    onDownvote = { viewModel.reactToTopic(topic, 2) },
                                    onBookmark = { viewModel.toggleBookmark(topic) },
                                    onBlockAuthor = { viewModel.blockAuthor(topic.author) }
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

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyProfileHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
private fun CookieAuthScreen(
    onAuthDetected: (Long, String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var cookieInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf(SessionManager.getUsername()) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (text.isNotBlank()) {
                cookieInput = text
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(16.dp)
    ) {
        Text(
            text = "Вход по Cookie / cURL",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "В DevTools на otvet.mail.ru нажми ПКМ по любому POST/GET запросу к /api/ (например, notifications или answers) → Копировать как cURL (bash) и вставь сюда. Это подхватит и Cookie, и Authorization токен.",
            color = TextSecondary,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = usernameInput,
            onValueChange = { usernameInput = it },
            label = { Text("Username (например, garlic_3502)", color = TextSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = { filePicker.launch(arrayOf("text/plain", "*/*")) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.5f))
        ) {
            Text(
                text = if (cookieInput.isBlank()) "Выбрать файл cookie.txt" else "Файл загружен (${cookieInput.length} симв.)",
                color = AccentBlueBright
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = cookieInput,
            onValueChange = { cookieInput = it },
            label = { Text("Или вставь строку Cookie / cURL", color = TextSecondary) },
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = CardBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = CardDark,
                unfocusedContainerColor = CardDark
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text("Отмена", color = TextSecondary)
            }
            Button(
                onClick = {
                    SessionManager.saveManualSession(cookieInput, usernameInput)
                    onAuthDetected(0L, usernameInput.removePrefix("@").trim(), "", "")
                },
                enabled = cookieInput.isNotBlank(),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Войти", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

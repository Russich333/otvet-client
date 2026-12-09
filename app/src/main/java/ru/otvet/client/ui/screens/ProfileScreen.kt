package ru.otvet.client.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import org.json.JSONObject
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun ProfileScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit
) {
    var showWebViewAuth by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (viewModel.isLoggedIn) {
            viewModel.refreshProfile()
        }
    }

    if (showWebViewAuth) {
        VkIdAuthWebView(
            onAuthDetected = { uid, uname, avatar, nick ->
                showWebViewAuth = false
                viewModel.onWebAuthCompleted(uid, uname, avatar, nick)
            },
            onCancel = { showWebViewAuth = false }
        )
        return
    }

    val profile = viewModel.userProfile
    val tabs = listOf(
        "Вопросы (${viewModel.profileCounts?.topicsCount ?: viewModel.myTopics.size})",
        "Ответы (${viewModel.profileCounts?.repliesCount ?: viewModel.myReplies.size})",
        "Закладки (${viewModel.myBookmarks.size})"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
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
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AccentBlue.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = profile?.rankTitle() ?: "Уровень ${SessionManager.getLevel()}",
                                        color = AccentBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                viewModel.karma?.let { k ->
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Карма: ${k.totalScore}",
                                        color = UpvoteGreen,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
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
                                .clip(RoundedCornerShape(10.dp))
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
                            StatColumn(
                                value = viewModel.subscriptionsCount.toString(),
                                label = "Подписок"
                            )
                            StatColumn(
                                value = (viewModel.karma?.totalScore ?: 0).toString(),
                                label = "Карма"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (viewModel.isLoggedIn) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showWebViewAuth = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Обновить VK ID", color = AccentBlue, fontSize = 13.sp)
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
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Выйти", color = DownvoteRed, fontSize = 13.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = { showWebViewAuth = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                        ) {
                            Text("Войти через VK ID", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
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
            }
        }

        if (viewModel.isLoggedIn) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = BgDark,
                    contentColor = AccentBlue,
                    edgePadding = 12.dp,
                    divider = { HorizontalDivider(color = DividerDark) }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    color = if (selectedTab == index) AccentBlue else TextSecondary,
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
                        CircularProgressIndicator(color = AccentBlue)
                    }
                }
            } else {
                when (selectedTab) {
                    0 -> {
                        if (viewModel.myTopics.isEmpty()) {
                            item { EmptyProfileHint("У вас пока нет вопросов") }
                        } else {
                            items(viewModel.myTopics, key = { it.id }) { topic ->
                                QuestionCard(
                                    topic = topic,
                                    isCompact = viewModel.isCompactMode,
                                    modifier = Modifier.animateItem(),
                                    onClick = { onOpenQuestion(topic.id) },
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
                            items(viewModel.myReplies, key = { it.id }) { rep ->
                                val parsed = remember(rep.content) { ContentParser.parse(rep.content) }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenQuestion(rep.topicId) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardDark)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "На вопрос: ${rep.topicTitle}",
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
                                    modifier = Modifier.animateItem(),
                                    onClick = { onOpenQuestion(topic.id) },
                                    onUpvote = { viewModel.reactToTopic(topic, 1) },
                                    onDownvote = { viewModel.reactToTopic(topic, 2) },
                                    onBookmark = { viewModel.toggleBookmark(topic) }
                                )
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VkIdAuthWebView(
    onAuthDetected: (Long, String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun extractUserFromWebView(wv: WebView?, forceClose: Boolean) {
        SessionManager.syncCookiesFromWebView()
        if (wv == null) {
            if (forceClose) onAuthDetected(0L, "", "", "")
            return
        }
        val js = '(function(){try{var dump=JSON.stringify(localStorage)+" "+document.documentElement.innerHTML;var uMatch=dump.match(/"username"\\s*:\\s*"([a-zA-Z0-9_.-]+)"/);var idMatch=dump.match(/"user_id"\\s*:\\s*(\\d{5,})/)||dump.match(/"id"\\s*:\\s*(\\d{6,})/);var nickMatch=dump.match(/"nick"\\s*:\\s*"([^"]+)"/);var avMatch=dump.match(/"avatar"\\s*:\\s*"([^"]+)"/);return JSON.stringify({username:uMatch?uMatch[1]:"",id:idMatch?Number(idMatch[1]):0,nick:nickMatch?nickMatch[1]:"",avatar:avMatch?avMatch[1]:""});}catch(e){return "{}";}})();'

        wv.evaluateJavascript(js) { rawJson ->
            try {
                val cleaned = rawJson
                    ?.removeSurrounding("\"")
                    ?.replace("\\\"", "\"")
                    ?.replace("\\\\", "\\")
                    ?: "{}"
                val obj = JSONObject(cleaned)
                val uid = obj.optLong("id", 0L)
                val uname = obj.optString("username", "")
                val nick = obj.optString("nick", "")
                val avatar = obj.optString("avatar", "")

                if (uid > 0 || uname.isNotBlank() || forceClose) {
                    onAuthDetected(uid, uname, avatar, nick)
                }
            } catch (_: Exception) {
                if (forceClose) onAuthDetected(0L, "", "", "")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Вход через VK ID",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancel) {
                Text("Отмена", color = TextSecondary)
            }
            Button(
                onClick = { extractUserFromWebView(webViewRef, forceClose = true) },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Готово")
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    webViewRef = this
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            SessionManager.syncCookiesFromWebView()
                            if (url != null && url.startsWith("https://otvet.mail.ru")) {
                                extractUserFromWebView(view, forceClose = false)
                            }
                        }
                    }
                    loadUrl("https://otvet.mail.ru/")
                }
            }
        )
    }
}

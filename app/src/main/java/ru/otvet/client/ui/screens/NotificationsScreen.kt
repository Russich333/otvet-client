package ru.otvet.client.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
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
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.ui.components.ErrorRetryState
import ru.otvet.client.ui.components.FeedSkeletonList
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenQuestion: (Long) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("all") }

    LaunchedEffect(Unit) {
        viewModel.loadNotifications()
    }

    val filteredNotifications = remember(viewModel.notifications.toList(), selectedFilter) {
        when (selectedFilter) {
            "unread" -> viewModel.notifications.filter { !it.isRead }
            "replies" -> viewModel.notifications.filter {
                val t = it.type.lowercase()
                t.contains("reply") || t.contains("answer") || t.contains("mention")
            }
            else -> viewModel.notifications.toList()
        }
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
                        text = if (viewModel.unreadCount > 0) "Уведомления (${viewModel.unreadCount})" else "Уведомления",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (viewModel.notifications.isNotEmpty() || viewModel.unreadCount > 0) {
                        IconButton(onClick = { viewModel.markAllNotificationsRead() }) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Прочитать все",
                                tint = AccentBlueBright
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.loadNotifications() }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Обновить",
                            tint = TextPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        when {
            viewModel.isLoadingNotifications && viewModel.notifications.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    FeedSkeletonList(count = 5)
                }
            }
            viewModel.notificationsError != null && viewModel.notifications.isEmpty() -> {
                ErrorRetryState(
                    message = viewModel.notificationsError ?: "Ошибка загрузки",
                    onRetry = { viewModel.loadNotifications() },
                    modifier = Modifier.padding(padding)
                )
            }
            viewModel.notifications.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Уведомлений пока нет", color = TextSecondary, fontSize = 15.sp)
                    }
                }
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = viewModel.isLoadingNotifications,
                    onRefresh = { viewModel.loadNotifications() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "notif_filter_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val unreadLocal = viewModel.notifications.count { !it.isRead }
                            val filters = listOf(
                                "all" to "Все",
                                "unread" to if (unreadLocal > 0) "Новые ($unreadLocal)" else "Новые",
                                "replies" to "Ответы"
                            )
                            filters.forEach { (key, label) ->
                                val active = selectedFilter == key
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) AccentBlue.copy(alpha = 0.22f) else CardDark,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedFilter = key }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) AccentBlueBright else TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (filteredNotifications.isEmpty()) {
                        item(key = "notif_filter_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "В этой категории уведомлений нет",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    itemsIndexed(filteredNotifications, key = { _, item -> item.id }) { index, notif ->
                        val prevGroup = filteredNotifications.getOrNull(index - 1)?.groupLabel
                        if (notif.groupLabel != prevGroup) {
                            Text(
                                text = notif.groupLabel,
                                color = TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                        val canOpenActor = notif.actorUsername.isNotBlank() && notif.actorUsername != "anonymous"
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = notif.topicId != null) {
                                    notif.topicId?.let { onOpenQuestion(it) }
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (!notif.isRead) Color(0xFF1F2833) else CardDark
                            ),
                            border = BorderStroke(
                                0.75.dp,
                                if (!notif.isRead) AccentBlue.copy(alpha = 0.5f) else CardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = canOpenActor) {
                                            onOpenUserProfile(notif.actorUsername)
                                        }
                                ) {
                                    if (notif.actorAvatar != null) {
                                        AsyncImage(
                                            model = notif.actorAvatar,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(SurfaceElevated),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(SurfaceElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Notifications,
                                                contentDescription = null,
                                                tint = AccentBlueBright,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!notif.isRead) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(AccentBlueBright)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        val actorTitle = if (notif.extraActorsCount > 0) {
                                            "${notif.actorName} и ещё ${notif.extraActorsCount}"
                                        } else {
                                            notif.actorName
                                        }
                                        Text(
                                            text = actorTitle,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clickable(enabled = canOpenActor) {
                                                    onOpenUserProfile(notif.actorUsername)
                                                }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = notif.typeLabel,
                                            color = AccentBlueBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        if (!notif.createdAt.isNullOrBlank()) {
                                            Text(
                                                text = ContentParser.formatRelativeTime(notif.createdAt),
                                                color = TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(5.dp))

                                    Text(
                                        text = notif.title,
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (notif.body.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = notif.body,
                                            color = TextSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 3,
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

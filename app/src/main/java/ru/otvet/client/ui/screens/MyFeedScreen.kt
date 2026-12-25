package ru.otvet.client.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.ui.components.ErrorRetryState
import ru.otvet.client.ui.components.FeedSkeletonList
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.components.ScrollToTopFab
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.MyFeedTab
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFeedScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSearchTag: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }

    LaunchedEffect(Unit) {
        if (viewModel.myFeedItems.isEmpty() && !viewModel.isLoadingMyFeed) {
            viewModel.loadMyFeed(reset = true)
        }
    }

    LaunchedEffect(viewModel.scrollToTopTrigger) {
        if (viewModel.scrollToTopTrigger > 0 && listState.firstVisibleItemIndex > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val visibleItems = viewModel.myFeedItems.filterNot { viewModel.isAuthorBlocked(it.author) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MyFeedTab.entries.forEach { tab ->
                val selected = viewModel.myFeedTab == tab
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) SurfaceElevated else CardDark,
                    border = BorderStroke(0.75.dp, if (selected) AccentBlue.copy(alpha = 0.6f) else CardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.selectMyFeedTab(tab) }
                ) {
                    Text(
                        text = tab.title,
                        color = if (selected) TextPrimary else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        when {
            viewModel.isLoadingMyFeed && visibleItems.isEmpty() -> {
                FeedSkeletonList(count = 5)
            }
            viewModel.myFeedError != null && visibleItems.isEmpty() -> {
                ErrorRetryState(
                    message = viewModel.myFeedError ?: "Ошибка загрузки",
                    onRetry = { viewModel.loadMyFeed(reset = true) }
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = viewModel.isLoadingMyFeed,
                    onRefresh = { viewModel.loadMyFeed(reset = true) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)
                    ) {
                        if (visibleItems.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (!viewModel.isLoggedIn) {
                                            "Войдите в профиль, чтобы видеть персональную ленту"
                                        } else {
                                            "В вашей ленте пока пусто"
                                        },
                                        color = TextSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(visibleItems, key = { _, item -> item.id }) { index, topic ->
                                if (index >= visibleItems.size - 4 && !viewModel.isLoadingMoreMyFeed) {
                                    LaunchedEffect(index) {
                                        viewModel.loadMyFeed(reset = false)
                                    }
                                }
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

                        if (viewModel.isLoadingMoreMyFeed) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = AccentBlueBright,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }

                    ScrollToTopFab(
                        visible = showScrollTop,
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                    )
                }
            }
        }
    }
}

package ru.otvet.client.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.components.ShowMoreTopBanner
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.FeedMode
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun FeedScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var rankMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val ranks = listOf(
        0 to "Все ранги",
        1 to "Новички",
        2 to "Ученики",
        3 to "Знатоки",
        5 to "Мастера"
    )

    val visibleItems = viewModel.feedItems.filterNot { viewModel.isAuthorBlocked(it.author) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    border = BorderStroke(0.75.dp, CardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { modeMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.feedMode.title,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = modeMenuExpanded,
                    onDismissRequest = { modeMenuExpanded = false },
                    containerColor = SurfaceElevated
                ) {
                    FeedMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.title, color = TextPrimary) },
                            onClick = {
                                modeMenuExpanded = false
                                viewModel.setFeedFilter(mode)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box {
                val currentRankName = ranks.firstOrNull { it.first == viewModel.selectedRank }?.second ?: "Все ранги"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardDark,
                    border = BorderStroke(0.75.dp, CardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { rankMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentRankName,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = rankMenuExpanded,
                    onDismissRequest = { rankMenuExpanded = false },
                    containerColor = SurfaceElevated
                ) {
                    ranks.forEach { (rankId, label) ->
                        DropdownMenuItem(
                            text = { Text(label, color = TextPrimary) },
                            onClick = {
                                rankMenuExpanded = false
                                viewModel.setFeedFilter(viewModel.feedMode, rankId)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (viewModel.isCompactMode) AccentBlue.copy(alpha = 0.25f) else CardDark,
                border = BorderStroke(0.75.dp, if (viewModel.isCompactMode) AccentBlue else CardBorder),
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { viewModel.toggleCompactMode() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (viewModel.isCompactMode) Icons.Rounded.ViewHeadline else Icons.Rounded.ViewAgenda,
                        contentDescription = "Компактный режим",
                        tint = if (viewModel.isCompactMode) AccentBlueBright else TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        if (viewModel.isLoadingFeed && visibleItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentBlueBright)
            }
        } else if (viewModel.feedError != null && visibleItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(viewModel.feedError ?: "Ошибка", color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.loadFeed(reset = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Text("Повторить")
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item(key = "show_more_top") {
                    ShowMoreTopBanner(
                        isLoading = viewModel.isLoadingFeed,
                        onClick = {
                            viewModel.loadFeed(reset = true)
                            scope.launch { listState.animateScrollToItem(0) }
                        }
                    )
                }

                itemsIndexed(visibleItems, key = { _, item -> item.id }) { index, topic ->
                    if (index >= visibleItems.size - 4 && !viewModel.isLoadingMore) {
                        LaunchedEffect(index) {
                            viewModel.loadFeed(reset = false)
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
                        onUpvote = { viewModel.reactToTopic(topic, 1) },
                        onDownvote = { viewModel.reactToTopic(topic, 2) },
                        onBookmark = { viewModel.toggleBookmark(topic) },
                        onBlockAuthor = { viewModel.blockAuthor(topic.author) }
                    )
                }

                if (viewModel.isLoadingMore) {
                    item(key = "loading_more_bottom") {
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
        }
    }
}

package ru.otvet.client.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.ui.components.FeedSkeletonList
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.components.ScrollToTopFab
import ru.otvet.client.ui.components.SpaceIcon
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun SpacesScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSearchTag: (String) -> Unit
) {
    val activeSpace = viewModel.selectedSpace

    if (activeSpace != null) {
        BackHandler {
            viewModel.closeSpace()
        }
        SpaceFeedDetail(
            space = activeSpace,
            viewModel = viewModel,
            onBack = { viewModel.closeSpace() },
            onOpenQuestion = onOpenQuestion,
            onOpenUserProfile = onOpenUserProfile,
            onSearchTag = onSearchTag
        )
        return
    }

    var filterText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (viewModel.spaces.isEmpty()) {
            viewModel.loadSpaces()
        }
    }

    val filteredSpaces = remember(viewModel.spaces.toList(), filterText) {
        val q = filterText.trim().lowercase()
        if (q.isEmpty()) {
            viewModel.spaces.toList()
        } else {
            viewModel.spaces.filter {
                it.title.lowercase().contains(q) || (it.description?.lowercase()?.contains(q) == true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        OutlinedTextField(
            value = filterText,
            onValueChange = { filterText = it },
            placeholder = { Text("Найти пространство...", color = TextSecondary, fontSize = 14.sp) },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                if (filterText.isNotBlank()) {
                    IconButton(onClick = { filterText = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = TextSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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

        if (viewModel.isLoadingSpaces && viewModel.spaces.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentBlueBright)
            }
        } else if (filteredSpaces.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Пространства не найдены", color = TextSecondary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = { viewModel.loadSpaces() }) {
                        Text("Обновить список", color = AccentBlueBright)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSpaces, key = { it.id }) { space ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.openSpace(space) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(0.75.dp, CardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpaceIcon(
                                space = space,
                                size = 44.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = space.title,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val desc = space.description?.trim().orEmpty()
                                if (desc.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = desc,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpaceFeedDetail(
    space: SpaceItem,
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenQuestion: (Long) -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onSearchTag: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val visibleItems = viewModel.spaceFeedItems.filterNot { viewModel.isAuthorBlocked(it.author) }
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }

    LaunchedEffect(viewModel.scrollToTopTrigger) {
        if (viewModel.scrollToTopTrigger > 0 && listState.firstVisibleItemIndex > 0) {
            listState.animateScrollToItem(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Surface(
            color = CardDark,
            border = BorderStroke(0.75.dp, CardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Ко всем пространствам",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                SpaceIcon(space = space, size = 34.dp, cornerRadius = 9.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = space.title,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val desc = space.description?.trim().orEmpty()
                    if (desc.isNotBlank()) {
                        Text(
                            text = desc,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (viewModel.isLoadingSpaceFeed && visibleItems.isEmpty()) {
            FeedSkeletonList(count = 4)
        } else {
            PullToRefreshBox(
                isRefreshing = viewModel.isLoadingSpaceFeed,
                onRefresh = { viewModel.loadSpaceFeed(reset = true) },
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 20.dp)
                ) {
                    if (visibleItems.isEmpty() && !viewModel.isLoadingSpaceFeed) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = viewModel.spaceFeedError ?: "В этом пространстве пока нет вопросов",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        itemsIndexed(visibleItems, key = { _, item -> item.id }) { index, topic ->
                            if (index >= visibleItems.size - 4 && !viewModel.isLoadingMoreSpaceFeed) {
                                LaunchedEffect(index) {
                                    viewModel.loadSpaceFeed(reset = false)
                                }
                            }
                            QuestionCard(
                                topic = topic,
                                isCompact = viewModel.isCompactMode,
                                resolvedSpace = viewModel.resolveSpace(topic.spaces?.firstOrNull()) ?: space,
                                modifier = Modifier.animateItem(),
                                onClick = { onOpenQuestion(topic.id) },
                                onAuthorClick = { a -> onOpenUserProfile(a.effectiveUsername()) },
                                onMentionClick = { m -> onOpenUserProfile(m.label()) },
                                onSpaceClick = { sp -> viewModel.openSpace(sp) },
                                onTagClick = onSearchTag,
                                onUpvote = { viewModel.reactToTopic(topic, 1) },
                                onDownvote = { viewModel.reactToTopic(topic, 2) },
                                onBookmark = { viewModel.toggleBookmark(topic) },
                                onBlockAuthor = { viewModel.blockAuthor(topic.author) }
                            )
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

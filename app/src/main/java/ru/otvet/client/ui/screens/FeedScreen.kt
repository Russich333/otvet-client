package ru.otvet.client.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.FeedMode
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun FeedScreen(
    viewModel: OtvetViewModel,
    onOpenQuestion: (Long) -> Unit
) {
    var modeMenuExpanded by remember { mutableStateOf(false) }
    var rankMenuExpanded by remember { mutableStateOf(false) }

    val ranks = listOf(
        0 to "Все ранги",
        1 to "Новички",
        2 to "Знатоки",
        3 to "Мастера"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        // Filter bar like original site (Новое v | Все ранги v | Compact button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode selector
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardDark)
                        .clickable { modeMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = viewModel.feedMode.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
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

            // Rank selector
            Box {
                val currentRankName = ranks.firstOrNull { it.first == viewModel.selectedRank }?.second ?: "Все ранги"
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardDark)
                        .clickable { rankMenuExpanded = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentRankName,
                        color = TextPrimary,
                        fontSize = 14.sp,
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

            // Refresh button
            IconButton(
                onClick = { viewModel.loadFeed(reset = true) },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardDark)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Обновить",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Compact mode toggle
            IconButton(
                onClick = { viewModel.toggleCompactMode() },
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (viewModel.isCompactMode) AccentBlue.copy(alpha = 0.25f) else CardDark)
            ) {
                Icon(
                    imageVector = if (viewModel.isCompactMode) Icons.Rounded.ViewHeadline else Icons.Rounded.ViewAgenda,
                    contentDescription = "Компактный режим",
                    tint = if (viewModel.isCompactMode) AccentBlue else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (viewModel.isLoadingFeed && viewModel.feedItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AccentBlue)
            }
        } else if (viewModel.feedError != null && viewModel.feedItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(viewModel.feedError ?: "Ошибка", color = TextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = { viewModel.loadFeed(reset = true) }) {
                        Text("Повторить")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(viewModel.feedItems, key = { _, item -> item.id }) { index, topic ->
                    if (index >= viewModel.feedItems.size - 4 && !viewModel.isLoadingMore) {
                        LaunchedEffect(index) {
                            viewModel.loadFeed(reset = false)
                        }
                    }
                    QuestionCard(
                        topic = topic,
                        isCompact = viewModel.isCompactMode,
                        onClick = { onOpenQuestion(topic.id) },
                        onUpvote = { viewModel.reactToTopic(topic, 1) },
                        onDownvote = { viewModel.reactToTopic(topic, 2) },
                        onBookmark = { viewModel.toggleBookmark(topic) }
                    )
                }
                if (viewModel.isLoadingMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = AccentBlue,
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

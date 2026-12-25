package ru.otvet.client.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.otvet.client.data.model.SpaceItem
import ru.otvet.client.ui.components.FeedSkeletonList
import ru.otvet.client.ui.components.QuestionCard
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: OtvetViewModel,
    onBack: () -> Unit,
    onOpenQuestion: (Long) -> Unit,
    onOpenSpace: (SpaceItem) -> Unit,
    onOpenUserProfile: (String) -> Unit
) {
    var query by remember { mutableStateOf(viewModel.searchQuery) }
    val focusRequester = remember { FocusRequester() }
    val visibleResults = viewModel.searchResults.filterNot { viewModel.isAuthorBlocked(it.author) }

    LaunchedEffect(viewModel.searchQuery) {
        if (viewModel.searchQuery != query) {
            query = viewModel.searchQuery
        }
    }

    LaunchedEffect(Unit) {
        if (query.isBlank()) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
            }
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
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Поиск вопросов...", color = TextSecondary, fontSize = 14.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (query.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            query = ""
                                            viewModel.search("")
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Очистить",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.search(query) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = "Найти", tint = AccentBlueBright)
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = CardBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = CardDark,
                            unfocusedContainerColor = CardDark
                        )
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Sort chips when query exists
            if (query.isNotBlank() || viewModel.hasSearched) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sortOptions = listOf("date" to "По дате", "relevance" to "По релевантности")
                    sortOptions.forEach { (key, label) ->
                        val selected = viewModel.searchSort == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) SurfaceElevated else CardDark,
                            border = BorderStroke(0.75.dp, if (selected) AccentBlue.copy(alpha = 0.6f) else CardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.search(query, sortOverride = key)
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) TextPrimary else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (viewModel.hasSearched && !viewModel.isSearching) {
                        Text(
                            text = "Найдено: ${visibleResults.size}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Search history when idle
            if (!viewModel.isSearching && visibleResults.isEmpty() && !viewModel.hasSearched && viewModel.searchHistory.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Недавние запросы",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Очистить",
                            color = AccentBlueBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { viewModel.clearSearchHistory() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(viewModel.searchHistory, key = { it }) { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CardDark,
                                border = BorderStroke(0.75.dp, CardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        query = item
                                        viewModel.search(item)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = item, color = TextPrimary, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Удалить",
                                        tint = TextSecondary,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clickable { viewModel.removeSearchHistoryItem(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when {
                viewModel.isSearching -> {
                    FeedSkeletonList(count = 4)
                }
                viewModel.hasSearched && visibleResults.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Ничего не найдено по запросу «${query.trim()}»",
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        items(visibleResults, key = { it.id }) { topic ->
                            QuestionCard(
                                topic = topic,
                                isCompact = viewModel.isCompactMode,
                                resolvedSpace = viewModel.resolveSpace(topic.spaces?.firstOrNull()),
                                modifier = Modifier.animateItem(),
                                onClick = { onOpenQuestion(topic.id) },
                                onAuthorClick = { a -> onOpenUserProfile(a.effectiveUsername()) },
                                onMentionClick = { m -> onOpenUserProfile(m.label()) },
                                onSpaceClick = { sp -> onOpenSpace(sp) },
                                onTagClick = { tag ->
                                    query = tag
                                    viewModel.search(tag)
                                },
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

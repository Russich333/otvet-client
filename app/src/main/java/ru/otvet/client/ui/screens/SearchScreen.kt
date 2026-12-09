package ru.otvet.client.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ru.otvet.client.data.model.SpaceItem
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
    val visibleResults = viewModel.searchResults.filterNot { viewModel.isAuthorBlocked(it.author) }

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
                        placeholder = { Text("Поиск вопросов...", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.search(query) }),
                        trailingIcon = {
                            IconButton(onClick = { viewModel.search(query) }) {
                                Icon(Icons.Rounded.Search, contentDescription = "Найти", tint = AccentBlueBright)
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
        if (viewModel.isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AccentBlueBright)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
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

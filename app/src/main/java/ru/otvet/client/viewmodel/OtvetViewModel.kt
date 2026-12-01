package ru.otvet.client.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.otvet.client.data.model.*
import ru.otvet.client.data.network.ApiClient
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.data.parser.ContentParser

enum class FeedMode(val title: String) {
    NEW("Новое"),
    RECOMMENDATIONS("Рекомендации")
}

class OtvetViewModel : ViewModel() {

    // Feed state
    val feedItems = mutableStateListOf<TopicItem>()
    var isLoadingFeed by mutableStateOf(false)
    var isLoadingMore by mutableStateOf(false)
    var feedError by mutableStateOf<String?>(null)
    var feedMode by mutableStateOf(FeedMode.NEW)
    var selectedRank by mutableIntStateOf(0) // 0 = Все ранги
    var isCompactMode by mutableStateOf(SessionManager.isCompactMode())
    var unreadCount by mutableIntStateOf(0)

    // Question detail state
    var currentQuestion by mutableStateOf<TopicItem?>(null)
    val currentAnswers = mutableStateListOf<ReplyItem>()
    var isLoadingQuestion by mutableStateOf(false)
    var answersOrderAsc by mutableStateOf(true)
    var replyTargetId by mutableStateOf<Long?>(null)
    var replyTargetAuthor by mutableStateOf<String?>(null)
    var actionMessage by mutableStateOf<String?>(null)

    // Search state
    val searchResults = mutableStateListOf<TopicItem>()
    var isSearching by mutableStateOf(false)
    var searchQuery by mutableStateOf("")

    // Create question state
    val spaces = mutableStateListOf<SpaceItem>()
    var isPublishing by mutableStateOf(false)

    // Profile & Auth state
    var isLoggedIn by mutableStateOf(SessionManager.isLoggedIn())
    var karma by mutableStateOf<KarmaResult?>(null)

    init {
        loadFeed(reset = true)
        loadSpaces()
        refreshMeta()
    }

    fun refreshMeta() {
        isLoggedIn = SessionManager.isLoggedIn()
        viewModelScope.launch {
            try {
                unreadCount = ApiClient.api.getUnreadNotifications().result ?: 0
            } catch (_: Exception) {
            }
            val uid = SessionManager.getUserId()
            if (uid > 0) {
                try {
                    karma = ApiClient.api.getKarma(uid).result
                } catch (_: Exception) {
                }
            }
        }
    }

    fun toggleCompactMode() {
        isCompactMode = !isCompactMode
        SessionManager.setCompactMode(isCompactMode)
    }

    fun setFeedFilter(mode: FeedMode, rank: Int = selectedRank) {
        feedMode = mode
        selectedRank = rank
        loadFeed(reset = true)
    }

    fun loadFeed(reset: Boolean = false) {
        if (reset) {
            if (isLoadingFeed) return
            isLoadingFeed = true
            feedError = null
        } else {
            if (isLoadingMore || isLoadingFeed) return
            isLoadingMore = true
        }

        viewModelScope.launch {
            try {
                val response = when (feedMode) {
                    FeedMode.NEW -> {
                        val lastId = if (reset) 0L else (feedItems.lastOrNull()?.id ?: 0L)
                        val dir = if (lastId == 0L) 0 else 1
                        ApiClient.api.getNewFeed(
                            limit = 20,
                            pos = lastId,
                            dir = dir,
                            rank = selectedRank
                        )
                    }
                    FeedMode.RECOMMENDATIONS -> {
                        ApiClient.api.getRecommendations()
                    }
                }
                val newItems = response.result?.feed.orEmpty()
                if (reset) {
                    feedItems.clear()
                    feedItems.addAll(newItems)
                } else {
                    val existingIds = feedItems.map { it.id }.toSet()
                    feedItems.addAll(newItems.filter { it.id !in existingIds })
                }
            } catch (e: Exception) {
                feedError = "Ошибка загрузки: ${e.localizedMessage ?: "проверьте соединение"}"
            } finally {
                isLoadingFeed = false
                isLoadingMore = false
            }
        }
    }

    fun openQuestion(topicId: Long) {
        isLoadingQuestion = true
        replyTargetId = null
        replyTargetAuthor = null
        viewModelScope.launch {
            try {
                val qResp = ApiClient.api.getQuestion(topicId)
                currentQuestion = qResp.result ?: feedItems.firstOrNull { it.id == topicId }
                val aResp = ApiClient.api.getAnswers(
                    id = topicId,
                    orderBy = if (answersOrderAsc) "asc" else "desc"
                )
                currentAnswers.clear()
                currentAnswers.addAll(aResp.result?.replies.orEmpty())
            } catch (e: Exception) {
                actionMessage = "Не удалось загрузить вопрос: ${e.localizedMessage}"
            } finally {
                isLoadingQuestion = false
            }
        }
    }

    fun toggleAnswersSort() {
        answersOrderAsc = !answersOrderAsc
        currentQuestion?.id?.let { openQuestion(it) }
    }

    fun reactToTopic(topic: TopicItem, reactionType: Int) {
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.reactToTopic(
                    topicId = topic.id,
                    reactionType = reactionType,
                    body = ReactionRequest(
                        reactionType = reactionType,
                        entityID = topic.id,
                        reactionSource = "topics"
                    )
                )
                val updated = topic.copy(
                    userReaction = resp.result?.userReaction ?: reactionType,
                    reactionCounter = resp.result?.reactionCounter ?: topic.reactionCounter
                )
                replaceTopicInLists(updated)
            } catch (e: Exception) {
                actionMessage = if (!isLoggedIn) "Войдите через VK ID, чтобы оценивать" else "Ошибка оценки"
            }
        }
    }

    fun toggleBookmark(topic: TopicItem) {
        val newValue = !topic.isSaved()
        viewModelScope.launch {
            try {
                ApiClient.api.toggleBookmark(BookmarkRequest(entityId = topic.id, value = newValue))
                val updated = topic.copy(isBookmarked = newValue, bookmarked = newValue)
                replaceTopicInLists(updated)
                actionMessage = if (newValue) "Добавлено в закладки" else "Убрано из закладок"
            } catch (_: Exception) {
                actionMessage = if (!isLoggedIn) "Войдите через VK ID для закладок" else "Ошибка закладки"
            }
        }
    }

    fun reactToReply(reply: ReplyItem, reactionType: Int) {
        viewModelScope.launch {
            try {
                ApiClient.api.reactToReply(
                    replyId = reply.id,
                    reactionType = reactionType,
                    body = ReactionRequest(
                        reactionType = reactionType,
                        entityID = reply.id,
                        reactionSource = "reply"
                    )
                )
                currentQuestion?.id?.let { openQuestion(it) }
            } catch (_: Exception) {
                actionMessage = if (!isLoggedIn) "Войдите через VK ID, чтобы оценивать" else "Ошибка оценки ответа"
            }
        }
    }

    fun markBestAnswer(reply: ReplyItem) {
        val qId = currentQuestion?.id ?: return
        viewModelScope.launch {
            try {
                ApiClient.api.markBestAnswer(
                    replyId = reply.id,
                    body = BestAnswerRequest(replyId = reply.id, topicId = qId)
                )
                actionMessage = "Отмечен как лучший ответ"
                openQuestion(qId)
            } catch (_: Exception) {
                actionMessage = "Выбрать лучший ответ может только автор вопроса"
            }
        }
    }

    fun sendAnswer(text: String, onSuccess: () -> Unit) {
        val qId = currentQuestion?.id ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                val req = PostAnswerRequest(
                    content = ContentParser.buildTipTapDoc(text),
                    topicId = qId,
                    parentId = replyTargetId
                )
                val resp = ApiClient.api.postAnswer(req)
                val authorId = resp.result?.author?.id ?: 0L
                if (authorId > 0) SessionManager.saveUserId(authorId)
                replyTargetId = null
                replyTargetAuthor = null
                onSuccess()
                openQuestion(qId)
                actionMessage = "Ответ опубликован"
            } catch (_: Exception) {
                actionMessage = if (!isLoggedIn) "Войдите через VK ID, чтобы отвечать" else "Ошибка отправки ответа"
            }
        }
    }

    fun search(query: String) {
        searchQuery = query
        if (query.isBlank()) {
            searchResults.clear()
            return
        }
        isSearching = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.searchTopics(text = query.trim())
                searchResults.clear()
                searchResults.addAll(resp.result?.feed.orEmpty())
            } catch (e: Exception) {
                actionMessage = "Ошибка поиска: ${e.localizedMessage}"
            } finally {
                isSearching = false
            }
        }
    }

    fun loadSpaces() {
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getSpaces()
                spaces.clear()
                spaces.addAll(resp.result.orEmpty())
            } catch (_: Exception) {
            }
        }
    }

    fun createQuestion(
        title: String,
        body: String,
        spaceId: Int,
        tagsRaw: String,
        onPublished: (Long) -> Unit
    ) {
        if (title.isBlank() || isPublishing) return
        isPublishing = true
        viewModelScope.launch {
            try {
                val tagList = tagsRaw.split(",", " ", "#")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { CreateQuestionTag(id = 0, name = it, title = it) }
                    .ifEmpty { listOf(CreateQuestionTag(id = 1883, name = "other", title = "другое")) }

                val req = CreateQuestionRequest(
                    content = ContentParser.buildTipTapDoc(body),
                    tags = tagList,
                    title = title.trim(),
                    authorId = SessionManager.getUserId(),
                    spaces = listOf(CreateQuestionSpace(id = spaceId, isPrime = true)),
                    groupId = spaceId
                )
                val resp = ApiClient.api.createQuestion(req)
                val created = resp.result
                if (created != null && created.id > 0) {
                    created.author?.id?.let { if (it > 0) SessionManager.saveUserId(it) }
                    actionMessage = "Вопрос опубликован!"
                    loadFeed(reset = true)
                    onPublished(created.id)
                } else {
                    actionMessage = "Не удалось создать вопрос (проверьте авторизацию)"
                }
            } catch (_: Exception) {
                actionMessage = if (!isLoggedIn) "Войдите через VK ID, чтобы задать вопрос" else "Ошибка публикации вопроса"
            } finally {
                isPublishing = false
            }
        }
    }

    private fun replaceTopicInLists(updated: TopicItem) {
        val idx = feedItems.indexOfFirst { it.id == updated.id }
        if (idx >= 0) feedItems[idx] = updated
        val sIdx = searchResults.indexOfFirst { it.id == updated.id }
        if (sIdx >= 0) searchResults[sIdx] = updated
        if (currentQuestion?.id == updated.id) currentQuestion = updated
    }
}

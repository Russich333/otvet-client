package ru.otvet.client.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ru.otvet.client.data.model.*
import ru.otvet.client.data.network.ApiClient
import ru.otvet.client.data.network.BlockedUser
import ru.otvet.client.data.network.BlocklistManager
import ru.otvet.client.data.network.InteractionEntry
import ru.otvet.client.data.network.InteractionLogManager
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.data.parser.ContentParser
import ru.otvet.client.data.parser.NotificationParser

enum class FeedMode(val title: String) {
    NEW("Новое"),
    RECOMMENDATIONS("Популярное")
}

enum class MyFeedTab(val title: String, val emoji: String) {
    ALL("Все", "☕"),
    SPACES("Пространства", "💡"),
    USERS("Пользователи", "🦸")
}

enum class AnswerSortMode {
    DATE_DESC,
    DATE_ASC,
    RATING
}

class OtvetViewModel : ViewModel() {

    // Main feed
    val feedItems = mutableStateListOf<TopicItem>()
    var isLoadingFeed by mutableStateOf(false)
    var isLoadingMore by mutableStateOf(false)
    var feedError by mutableStateOf<String?>(null)
    var feedMode by mutableStateOf(FeedMode.NEW)
    var selectedRank by mutableIntStateOf(0)
    var isCompactMode by mutableStateOf(SessionManager.isCompactMode())
    var fontScaleMultiplier by mutableFloatStateOf(SessionManager.getFontScale())
    var scrollToTopTrigger by mutableIntStateOf(0)
    var isSendingAnswer by mutableStateOf(false)
    var isExpandingAllBranches by mutableStateOf(false)
    val expandingBranchRootIds = mutableStateMapOf<Long, Boolean>()

    // My feed (tab 2)
    val myFeedItems = mutableStateListOf<TopicItem>()
    var isLoadingMyFeed by mutableStateOf(false)
    var isLoadingMoreMyFeed by mutableStateOf(false)
    var myFeedError by mutableStateOf<String?>(null)
    var myFeedTab by mutableStateOf(MyFeedTab.ALL)

    // Spaces & space feed (tab 4)
    val spaces = mutableStateListOf<SpaceItem>()
    var isLoadingSpaces by mutableStateOf(false)
    var selectedSpace by mutableStateOf<SpaceItem?>(null)
    val spaceFeedItems = mutableStateListOf<TopicItem>()
    var isLoadingSpaceFeed by mutableStateOf(false)
    var isLoadingMoreSpaceFeed by mutableStateOf(false)
    var spaceFeedError by mutableStateOf<String?>(null)

    // Notifications
    var unreadCount by mutableIntStateOf(0)
    val notifications = mutableStateListOf<NotificationItem>()
    var isLoadingNotifications by mutableStateOf(false)
    var notificationsError by mutableStateOf<String?>(null)

    // Client-side Blocklist
    val blockedUsers = mutableStateListOf<BlockedUser>()

    // Question detail & threaded replies
    var currentQuestion by mutableStateOf<TopicItem?>(null)
    val currentAnswers = mutableStateListOf<ReplyItem>()
    val loadedChildReplies = mutableStateMapOf<Long, List<ReplyItem>>()
    val loadingBranchIds = mutableStateMapOf<Long, Boolean>()
    var isLoadingQuestion by mutableStateOf(false)
    var answerSortMode by mutableStateOf(AnswerSortMode.DATE_DESC)
    var replyTargetId by mutableStateOf<Long?>(null)
    var replyRootId by mutableStateOf<Long?>(null)
    var replyTargetMention by mutableStateOf<MentionInfo?>(null)
    var actionMessage by mutableStateOf<String?>(null)

    // Rich composer attachments
    val pendingImages = mutableStateListOf<UploadedImageResult>()
    var isUploadingImage by mutableStateOf(false)
    var pendingVideoUrl by mutableStateOf("")

    // Foreign User Profile
    var viewingUserProfile by mutableStateOf<UserProfile?>(null)
    var viewingUserKarma by mutableStateOf<KarmaResult?>(null)
    var viewingUserCounts by mutableStateOf<ProfileCountResult?>(null)
    var viewingUserSubscribed by mutableStateOf(false)
    val viewingUserTopics = mutableStateListOf<TopicItem>()
    val viewingUserReplies = mutableStateListOf<UserProfileReply>()
    val viewingUserInteractions = mutableStateListOf<InteractionEntry>()
    var isLoadingInteractions by mutableStateOf(false)
    val followListUsers = mutableStateListOf<AuthorItem>()
    var isLoadingFollowList by mutableStateOf(false)
    var followListError by mutableStateOf<String?>(null)
    var isLoadingViewingUser by mutableStateOf(false)
    var viewingUserError by mutableStateOf<String?>(null)

    // Search
    val searchResults = mutableStateListOf<TopicItem>()
    val searchHistory = mutableStateListOf<String>()
    var isSearching by mutableStateOf(false)
    var hasSearched by mutableStateOf(false)
    var searchQuery by mutableStateOf("")
    var searchSort by mutableStateOf("date")

    // Create question
    var isPublishing by mutableStateOf(false)

    // Own Profile
    var isLoggedIn by mutableStateOf(SessionManager.isLoggedIn())
    var sessionValid by mutableStateOf(SessionManager.hasValidAuthTokens())
    var silentRefreshTrigger by mutableIntStateOf(0)
    private var pendingRetryAction: (() -> Unit)? = null
    var userProfile by mutableStateOf<UserProfile?>(null)
    var karma by mutableStateOf<KarmaResult?>(null)
    var profileCounts by mutableStateOf<ProfileCountResult?>(null)
    var subscriptionsCount by mutableIntStateOf(0)

    val myTopics = mutableStateListOf<TopicItem>()
    val myReplies = mutableStateListOf<UserProfileReply>()
    val myBookmarks = mutableStateListOf<TopicItem>()
    var isLoadingProfileContent by mutableStateOf(false)
    var isLoadingMoreMyTopics by mutableStateOf(false)
    var isLoadingMoreMyReplies by mutableStateOf(false)
    var hasMoreMyTopics by mutableStateOf(true)
    var hasMoreMyReplies by mutableStateOf(true)
    private var recommendationsScrollSession: String = java.util.UUID.randomUUID().toString()

    init {
        blockedUsers.addAll(BlocklistManager.getAll())
        searchHistory.addAll(SessionManager.getSearchHistory())
        loadFeed(reset = true)
        loadMyFeed(reset = true)
        loadSpaces()
        refreshProfile()
    }

    fun resolveSpace(space: SpaceItem?): SpaceItem? {
        if (space == null) return null
        val full = spaces.firstOrNull { it.id == space.id }
            ?: spaces.firstOrNull { it.title.equals(space.title, ignoreCase = true) }
        return full ?: space
    }

    fun isAuthorBlocked(author: AuthorItem?): Boolean {
        return BlocklistManager.matches(blockedUsers, author)
    }

    fun blockAuthor(author: AuthorItem?) {
        if (author == null) return
        val updated = BlocklistManager.block(author)
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = "Пользователь ${author.displayName()} добавлен в ЧС"
    }

    fun blockManual(identifier: String) {
        if (identifier.isBlank()) return
        val updated = BlocklistManager.blockManual(identifier)
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = "Добавлено в ЧС: $identifier"
    }

    fun unblockUser(user: BlockedUser) {
        val updated = BlocklistManager.unblock(user)
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = "Пользователь ${user.displayLabel()} разблокирован"
    }

    fun unblockAuthor(author: AuthorItem?) {
        if (author == null) return
        val updated = BlocklistManager.unblockAuthor(author)
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = "Пользователь ${author.displayName()} разблокирован"
    }

    fun clearBlocklist() {
        val updated = BlocklistManager.clearAll()
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = "Чёрный список очищен"
    }

    fun exportBlocklistJson(): String = BlocklistManager.exportJson()

    fun importBlocklistText(raw: String) {
        val (added, updated) = BlocklistManager.importFromText(raw)
        blockedUsers.clear()
        blockedUsers.addAll(updated)
        actionMessage = if (added > 0) {
            "Импортировано пользователей: $added (всего ${updated.size})"
        } else {
            "Новых записей для импорта не найдено"
        }
    }


    fun triggerSilentSessionRefresh(retryAction: (() -> Unit)? = null) {
        if (!SessionManager.isWebViewAuthEnabled()) return
        if (silentRefreshTrigger > 0) return
        if (retryAction != null) {
            pendingRetryAction = retryAction
        }
        silentRefreshTrigger = (System.currentTimeMillis() % 100000L).toInt().coerceAtLeast(1)
    }

    fun onSilentRefreshFinished(success: Boolean) {
        silentRefreshTrigger = 0
        val retry = pendingRetryAction
        pendingRetryAction = null
        if (success) {
            sessionValid = true
            isLoggedIn = true
            retry?.invoke()
        } else {
            sessionValid = false
            actionMessage = "Сессия VK ID истекла — обновите вход в Профиле"
        }
    }

    fun onWebAuthCompleted(detectedUserId: Long, detectedUsername: String, detectedAvatar: String, detectedNick: String) {
        SessionManager.saveUserInfo(
            userId = detectedUserId,
            username = detectedUsername,
            nick = detectedNick,
            avatarUrl = detectedAvatar
        )
        isLoggedIn = true
        sessionValid = SessionManager.hasValidAuthTokens()
        refreshProfile()
        loadFeed(reset = true)
        loadMyFeed(reset = true)
    }

    fun refreshProfile() {
        isLoggedIn = SessionManager.isLoggedIn()
        sessionValid = SessionManager.hasValidAuthTokens()

        val cachedId = SessionManager.getUserId()
        val cachedUsername = SessionManager.getUsername()
        if (cachedId > 0 || cachedUsername.isNotBlank()) {
            if (userProfile == null) {
                userProfile = UserProfile(
                    id = cachedId,
                    username = cachedUsername,
                    nick = SessionManager.getNick().ifBlank { null },
                    avatar = SessionManager.getAvatarUrl().ifBlank { null },
                    level = SessionManager.getLevel()
                )
            }
        }

        viewModelScope.launch {
            // Check real session validity via /api/auth/me
            try {
                val meResp = ApiClient.api.getAuthMe()
                if (meResp.isSuccessful) {
                    sessionValid = true
                    val obj = meResp.body()?.takeIf { it.isJsonObject }?.asJsonObject
                    val resObj = obj?.getAsJsonObject("result") ?: obj
                    val meId = resObj?.get("id")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
                    val meUser = resObj?.get("username")?.takeIf { it.isJsonPrimitive }?.asString
                    val meNick = resObj?.get("nick")?.takeIf { it.isJsonPrimitive }?.asString
                    val meAvatar = resObj?.get("avatar")?.takeIf { it.isJsonPrimitive }?.asString
                    val meLevel = resObj?.get("level")?.takeIf { it.isJsonPrimitive }?.asInt
                    if (meId > 0 || !meUser.isNullOrBlank()) {
                        SessionManager.saveUserInfo(
                            userId = meId,
                            username = meUser,
                            nick = meNick,
                            avatarUrl = meAvatar,
                            level = meLevel
                        )
                    }
                } else if (meResp.code() == 401 || meResp.code() == 403) {
                    if (SessionManager.isWebViewAuthEnabled() && silentRefreshTrigger == 0) {
                        triggerSilentSessionRefresh { refreshProfile() }
                    } else {
                        sessionValid = false
                    }
                }
            } catch (_: Exception) {
            }

            try {
                unreadCount = ApiClient.api.getUnreadNotifications().result ?: 0
            } catch (_: Exception) {
            }

            val uname = SessionManager.getUsername()
            if (uname.isNotBlank()) {
                try {
                    val prof = ApiClient.api.getUserProfile(uname)
                    userProfile = prof
                    SessionManager.saveUserInfo(
                        userId = prof.id,
                        username = prof.username,
                        nick = prof.nick,
                        avatarUrl = prof.resolvedAvatarUrl(),
                        level = prof.level
                    )
                } catch (_: Exception) {
                }
            }

            val uid = userProfile?.id?.takeIf { it > 0 } ?: SessionManager.getUserId()
            if (uid > 0) {
                try {
                    karma = ApiClient.api.getKarma(uid).result
                } catch (_: Exception) {
                }
                try {
                    profileCounts = ApiClient.api.getProfileContentCount(uid).result
                } catch (_: Exception) {
                }
                try {
                    subscriptionsCount = ApiClient.api.getSubscriptionsCount(uid).total
                } catch (_: Exception) {
                }
                loadProfileTabs(uid)
            }
        }
    }

    fun loadProfileTabs(userId: Long = userProfile?.id ?: SessionManager.getUserId()) {
        if (userId <= 0) return
        isLoadingProfileContent = true
        viewModelScope.launch {
            hasMoreMyTopics = true
            hasMoreMyReplies = true
            try {
                val topicsResp = ApiClient.api.getUserTopics(userId, limit = 20, pos = 0, dir = 0)
                val fetchedTopics = topicsResp.result?.feed.orEmpty()
                myTopics.clear()
                myTopics.addAll(fetchedTopics)
                hasMoreMyTopics = fetchedTopics.size >= 20
            } catch (_: Exception) {
            }
            try {
                val repliesResp = ApiClient.api.getUserReplies(userId, limit = 20, pos = 0, dir = 0)
                val fetchedReplies = repliesResp.result?.replies.orEmpty()
                myReplies.clear()
                myReplies.addAll(fetchedReplies)
                hasMoreMyReplies = fetchedReplies.size >= 20
            } catch (_: Exception) {
            }
            try {
                val bmResp = ApiClient.api.getBookmarks(limit = 50, pos = 0, dir = 0)
                myBookmarks.clear()
                myBookmarks.addAll(bmResp.result?.bookmarks.orEmpty().mapNotNull { it.entity })
            } catch (_: Exception) {
            }
            isLoadingProfileContent = false
        }
    }

    fun loadMoreMyTopics() {
        val uid = userProfile?.id?.takeIf { it > 0L } ?: SessionManager.getUserId()
        if (uid <= 0L || isLoadingMoreMyTopics || !hasMoreMyTopics) return
        val lastId = myTopics.lastOrNull()?.id ?: return
        isLoadingMoreMyTopics = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getUserTopics(userId = uid, limit = 20, pos = lastId, dir = 1)
                val fetched = resp.result?.feed.orEmpty()
                val existing = myTopics.map { it.id }.toSet()
                val unique = fetched.filter { it.id !in existing }
                myTopics.addAll(unique)
                hasMoreMyTopics = unique.isNotEmpty() && fetched.size >= 20
            } catch (_: Exception) {
            } finally {
                isLoadingMoreMyTopics = false
            }
        }
    }

    fun loadMoreMyReplies() {
        val uid = userProfile?.id?.takeIf { it > 0L } ?: SessionManager.getUserId()
        if (uid <= 0L || isLoadingMoreMyReplies || !hasMoreMyReplies) return
        val lastId = myReplies.lastOrNull()?.id ?: return
        isLoadingMoreMyReplies = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getUserReplies(userId = uid, limit = 20, pos = lastId, dir = 1)
                val fetched = resp.result?.replies.orEmpty()
                val existing = myReplies.map { it.id }.toSet()
                val unique = fetched.filter { it.id !in existing }
                myReplies.addAll(unique)
                hasMoreMyReplies = unique.isNotEmpty() && fetched.size >= 20
            } catch (_: Exception) {
            } finally {
                isLoadingMoreMyReplies = false
            }
        }
    }

    fun loadForeignProfile(username: String, fallbackNick: String = "", fallbackAvatar: String = "", fallbackId: Long = 0L) {
        val cleanUname = username.trim().removePrefix("@")
        if (cleanUname.isBlank()) return

        isLoadingViewingUser = true
        viewingUserError = null
        viewingUserKarma = null
        viewingUserCounts = null
        viewingUserSubscribed = false
        viewingUserTopics.clear()
        viewingUserReplies.clear()
        viewingUserInteractions.clear()
        viewingUserInteractions.addAll(InteractionLogManager.getForUser(fallbackId, cleanUname))
        viewingUserProfile = UserProfile(
            id = fallbackId,
            username = cleanUname,
            nick = fallbackNick.ifBlank { null },
            avatar = fallbackAvatar.ifBlank { null }
        )

        viewModelScope.launch {
            try {
                val prof = ApiClient.api.getUserProfile(cleanUname)
                viewingUserProfile = prof
                val uid = prof.id
                if (uid > 0) {
                    launch {
                        loadUserInteractions(uid, prof.username.orEmpty().ifBlank { cleanUname }, prof.nick.orEmpty())
                    }
                    launch {
                        try {
                            viewingUserKarma = ApiClient.api.getKarma(uid).result
                        } catch (_: Exception) {
                        }
                    }
                    launch {
                        try {
                            viewingUserCounts = ApiClient.api.getProfileContentCount(uid).result
                        } catch (_: Exception) {
                        }
                    }
                    launch {
                        try {
                            viewingUserSubscribed = ApiClient.api.isUserSubscribed(uid).result == true
                        } catch (_: Exception) {
                        }
                    }
                    launch {
                        try {
                            val t = ApiClient.api.getUserTopics(uid).result?.feed.orEmpty()
                            viewingUserTopics.clear()
                            viewingUserTopics.addAll(t)
                        } catch (_: Exception) {
                        }
                    }
                    launch {
                        try {
                            val r = ApiClient.api.getUserReplies(uid).result?.replies.orEmpty()
                            viewingUserReplies.clear()
                            viewingUserReplies.addAll(r)
                        } catch (_: Exception) {
                        }
                    }
                }
            } catch (e: Exception) {
                viewingUserError = "Не удалось загрузить профиль: ${e.localizedMessage ?: "ошибка"}"
            } finally {
                isLoadingViewingUser = false
            }
        }
    }

    fun toggleForeignUserSubscription() {
        val prof = viewingUserProfile ?: return
        if (prof.id <= 0) return
        val targetState = !viewingUserSubscribed
        viewModelScope.launch {
            try {
                val resp = if (targetState) {
                    ApiClient.api.subscribeUser(prof.id)
                } else {
                    ApiClient.api.unsubscribeUser(prof.id)
                }
                if (resp.isSuccessful) {
                    viewingUserSubscribed = targetState
                    val delta = if (targetState) 1 else -1
                    viewingUserProfile = prof.copy(subscribers = (prof.subscribers + delta).coerceAtLeast(0))
                    actionMessage = if (targetState) "Вы подписались на ${prof.displayName()}" else "Подписка отменена"
                } else if (resp.code() == 401 || resp.code() == 403) {
                    actionMessage = "Сессия истекла (${resp.code()}): вставь свежий cURL в Профиле"
                } else {
                    actionMessage = "Ошибка подписки (${resp.code()})"
                }
            } catch (_: Exception) {
                actionMessage = "Ошибка подписки"
            }
        }
    }



    fun loadFollowList(userId: Long, showSubscribers: Boolean) {
        if (userId <= 0L) {
            followListUsers.clear()
            followListError = "Не удалось определить ID пользователя"
            return
        }
        isLoadingFollowList = true
        followListError = null
        followListUsers.clear()
        viewModelScope.launch {
            try {
                val resp = if (showSubscribers) {
                    ApiClient.api.getUserSubscribers(userId = userId, limit = 50, offset = 0)
                } else {
                    ApiClient.api.getUserSubscriptions(userId = userId, limit = 50, offset = 0)
                }
                if (resp.isSuccessful) {
                    val parsed = parseFollowUsers(resp.body())
                    followListUsers.addAll(parsed)
                    if (parsed.isEmpty()) {
                        followListError = if (showSubscribers) "Подписчиков пока нет" else "Подписок пока нет"
                    }
                } else {
                    followListError = "Список недоступен или скрыт (код ${resp.code()})"
                }
            } catch (e: Exception) {
                followListError = ContentParser.friendlyError(e)
            } finally {
                isLoadingFollowList = false
            }
        }
    }

    private fun parseFollowUsers(root: com.google.gson.JsonElement?): List<AuthorItem> {
        if (root == null || root.isJsonNull) return emptyList()
        val array = when {
            root.isJsonArray -> root.asJsonArray
            root.isJsonObject -> {
                val obj = root.asJsonObject
                val res = obj.get("result")
                when {
                    res != null && res.isJsonArray -> res.asJsonArray
                    res != null && res.isJsonObject -> {
                        val rObj = res.asJsonObject
                        rObj.getAsJsonArray("users")
                            ?: rObj.getAsJsonArray("subscribers")
                            ?: rObj.getAsJsonArray("subscriptions")
                            ?: rObj.getAsJsonArray("items")
                            ?: rObj.getAsJsonArray("list")
                    }
                    else -> obj.getAsJsonArray("users") ?: obj.getAsJsonArray("items")
                }
            }
            else -> null
        } ?: return emptyList()

        val out = mutableListOf<AuthorItem>()
        for (el in array) {
            if (!el.isJsonObject) continue
            val o = el.asJsonObject
            val uObj = o.getAsJsonObject("user") ?: o.getAsJsonObject("author") ?: o
            val id = uObj.get("id")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
            val uname = uObj.get("username")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            val nick = uObj.get("nick")?.takeIf { it.isJsonPrimitive }?.asString
            val avatar = uObj.get("avatar")?.takeIf { it.isJsonPrimitive }?.asString
            val level = uObj.get("level")?.takeIf { it.isJsonPrimitive }?.asInt ?: 1
            if (id > 0L || uname.isNotBlank() || !nick.isNullOrBlank()) {
                out.add(AuthorItem(id = id, username = uname, nick = nick, avatar = avatar, level = level))
            }
        }
        return out
    }

    fun loadUserInteractions(otherUserId: Long, otherUsername: String, otherNick: String = "") {
        val cleanUname = otherUsername.trim().removePrefix("@")
        isLoadingInteractions = true
        viewModelScope.launch {
            try {
                val merged = mutableListOf<InteractionEntry>()
                merged.addAll(InteractionLogManager.getForUser(otherUserId, cleanUname))

                val myId = userProfile?.id?.takeIf { it > 0L } ?: SessionManager.getUserId()
                if (myId > 0L && otherUserId > 0L && myId != otherUserId) {
                    val myTopicsList = if (myTopics.isNotEmpty()) myTopics.toList() else {
                        try { ApiClient.api.getUserTopics(myId).result?.feed.orEmpty() } catch (_: Exception) { emptyList() }
                    }
                    val myRepliesList = if (myReplies.isNotEmpty()) myReplies.toList() else {
                        try { ApiClient.api.getUserReplies(myId).result?.replies.orEmpty() } catch (_: Exception) { emptyList() }
                    }
                    val otherTopicsList = if (viewingUserTopics.isNotEmpty()) viewingUserTopics.toList() else {
                        try { ApiClient.api.getUserTopics(otherUserId).result?.feed.orEmpty() } catch (_: Exception) { emptyList() }
                    }
                    val otherRepliesList = if (viewingUserReplies.isNotEmpty()) viewingUserReplies.toList() else {
                        try { ApiClient.api.getUserReplies(otherUserId).result?.replies.orEmpty() } catch (_: Exception) { emptyList() }
                    }

                    val myTopicIds = buildSet {
                        myTopicsList.forEach { add(it.id) }
                        myRepliesList.forEach { add(it.topicId) }
                    }
                    val otherTopicIds = buildSet {
                        otherTopicsList.forEach { add(it.id) }
                        otherRepliesList.forEach { add(it.topicId) }
                    }
                    val sharedIds = myTopicIds.intersect(otherTopicIds)

                    if (sharedIds.isNotEmpty()) {
                        val titlesById = mutableMapOf<Long, String>()
                        myTopicsList.forEach { titlesById[it.id] = ContentParser.decodeHtmlEntities(it.title) }
                        otherTopicsList.forEach { titlesById[it.id] = ContentParser.decodeHtmlEntities(it.title) }
                        myRepliesList.forEach { if (it.topicTitle.isNotBlank()) titlesById[it.topicId] = ContentParser.decodeHtmlEntities(it.topicTitle) }
                        otherRepliesList.forEach { if (it.topicTitle.isNotBlank()) titlesById[it.topicId] = ContentParser.decodeHtmlEntities(it.topicTitle) }

                        fun parseTs(iso: String?): Long {
                            if (iso.isNullOrBlank()) return 0L
                            return try {
                                java.time.OffsetDateTime.parse(iso).toInstant().toEpochMilli()
                            } catch (_: Exception) {
                                0L
                            }
                        }

                        myRepliesList.filter { it.topicId in sharedIds }.forEach { rep ->
                            val txt = ContentParser.parse(rep.content).text.trim()
                            merged.add(
                                InteractionEntry(
                                    id = "shared_my_rep_${rep.id}",
                                    otherUserId = otherUserId,
                                    otherUsername = cleanUname,
                                    otherNick = otherNick,
                                    topicId = rep.topicId,
                                    topicTitle = titlesById[rep.topicId] ?: "Вопрос #${rep.topicId}",
                                    text = txt.ifBlank { "Ваш ответ в общем вопросе" },
                                    isMine = true,
                                    timestampMs = parseTs(rep.createdAt),
                                    source = "shared_topic"
                                )
                            )
                        }

                        otherRepliesList.filter { it.topicId in sharedIds }.forEach { rep ->
                            val txt = ContentParser.parse(rep.content).text.trim()
                            merged.add(
                                InteractionEntry(
                                    id = "shared_other_rep_${rep.id}",
                                    otherUserId = otherUserId,
                                    otherUsername = cleanUname,
                                    otherNick = otherNick,
                                    topicId = rep.topicId,
                                    topicTitle = titlesById[rep.topicId] ?: "Вопрос #${rep.topicId}",
                                    text = txt.ifBlank { "Ответ собеседника в общем вопросе" },
                                    isMine = false,
                                    timestampMs = parseTs(rep.createdAt),
                                    source = "shared_topic"
                                )
                            )
                        }
                    }
                }

                val seen = mutableSetOf<String>()
                val deduped = merged
                    .sortedByDescending { it.timestampMs }
                    .filter { entry ->
                        val k = "${entry.topicId}_${entry.isMine}_${entry.text.trim().take(50)}"
                        seen.add(k)
                    }

                viewingUserInteractions.clear()
                viewingUserInteractions.addAll(deduped)
            } finally {
                isLoadingInteractions = false
            }
        }
    }

    fun loadNotifications() {
        if (isLoadingNotifications) return
        isLoadingNotifications = true
        notificationsError = null
        viewModelScope.launch {
            try {
                if (!SessionManager.hasValidAuthTokens()) {
                    notificationsError = "Нет активной сессии. Открой Профиль → Обновить Cookie и вставь свежий cURL из браузера."
                    isLoadingNotifications = false
                    return@launch
                }

                unreadCount = try {
                    ApiClient.api.getUnreadNotifications().result ?: unreadCount
                } catch (_: Exception) {
                    unreadCount
                }

                // Try without `before` first (initial load in web client), fallback to `before=999999999`
                var resp = ApiClient.api.getNotifications(limit = 30, before = null)
                if (!resp.isSuccessful && resp.code() == 404) {
                    resp = ApiClient.api.getNotifications(limit = 30, before = 999999999L)
                }

                if (resp.isSuccessful) {
                    sessionValid = true
                    val parsed = NotificationParser.parseList(resp.body())
                    notifications.clear()
                    notifications.addAll(parsed)
                    parsed.forEach { n ->
                        val t = n.type.lowercase()
                        if ((t.contains("reply") || t.contains("answer") || t.contains("mention")) &&
                            n.topicId != null && n.topicId > 0L && n.actorUsername.isNotBlank()
                        ) {
                            InteractionLogManager.record(
                                InteractionEntry(
                                    id = "notif_${n.id}",
                                    otherUserId = 0L,
                                    otherUsername = n.actorUsername,
                                    otherNick = n.actorName,
                                    topicId = n.topicId,
                                    topicTitle = n.title,
                                    text = n.body.ifBlank { n.title },
                                    isMine = false,
                                    timestampMs = System.currentTimeMillis(),
                                    source = "notification"
                                )
                            )
                        }
                    }
                } else if (resp.code() == 401 || resp.code() == 403) {
                    if (SessionManager.isWebViewAuthEnabled() && silentRefreshTrigger == 0) {
                        triggerSilentSessionRefresh { loadNotifications() }
                    } else {
                        sessionValid = false
                        notificationsError = "Сессия устарела (код ${resp.code()}). Зайди в Профиль и нажми «Войти через VK ID»."
                    }
                } else {
                    notificationsError = "Сервер вернул код ${resp.code()}"
                }
            } catch (e: Exception) {
                notificationsError = ContentParser.friendlyError(e)
            } finally {
                isLoadingNotifications = false
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            try {
                ApiClient.api.markNotificationsRead()
                unreadCount = 0
                val updated = notifications.map { it.copy(isRead = true) }
                notifications.clear()
                notifications.addAll(updated)
                actionMessage = "Уведомления отмечены прочитанными"
            } catch (_: Exception) {
                unreadCount = 0
            }
        }
    }

    fun toggleCompactMode() {
        isCompactMode = !isCompactMode
        SessionManager.setCompactMode(isCompactMode)
    }

    fun setFontScale(scale: Float) {
        fontScaleMultiplier = scale.coerceIn(0.9f, 1.2f)
        SessionManager.setFontScale(fontScaleMultiplier)
    }

    fun triggerScrollToTop() {
        scrollToTopTrigger++
    }

    fun removeSearchHistoryItem(query: String) {
        val updated = SessionManager.removeSearchHistory(query)
        searchHistory.clear()
        searchHistory.addAll(updated)
    }

    fun clearSearchHistory() {
        SessionManager.clearSearchHistory()
        searchHistory.clear()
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
                feedError = ContentParser.friendlyError(e)
            } finally {
                isLoadingFeed = false
                isLoadingMore = false
            }
        }
    }

    fun selectMyFeedTab(tab: MyFeedTab) {
        if (myFeedTab == tab && myFeedItems.isNotEmpty()) return
        myFeedTab = tab
        loadMyFeed(reset = true)
    }

    fun loadMyFeed(reset: Boolean = false) {
        if (reset) {
            if (isLoadingMyFeed) return
            isLoadingMyFeed = true
            myFeedError = null
        } else {
            if (isLoadingMoreMyFeed || isLoadingMyFeed) return
            isLoadingMoreMyFeed = true
        }

        viewModelScope.launch {
            try {
                val lastId = if (reset) 0L else (myFeedItems.lastOrNull()?.id ?: 0L)
                val dir = if (lastId == 0L) 0 else 1
                val response = when (myFeedTab) {
                    MyFeedTab.ALL -> ApiClient.api.getSubscriptionsFeed(
                        limit = 20,
                        pos = lastId,
                        dir = dir,
                        storage = "subscriptions"
                    )
                    MyFeedTab.SPACES -> try {
                        ApiClient.api.getSubscriptionsFeed(
                            limit = 20,
                            pos = lastId,
                            dir = dir,
                            storage = "subscriptions_spaces"
                        )
                    } catch (_: Exception) {
                        ApiClient.api.getSubscriptionsFeed(
                            limit = 20,
                            pos = lastId,
                            dir = dir,
                            storage = "subscriptions"
                        )
                    }
                    MyFeedTab.USERS -> try {
                        ApiClient.api.getSubscriptionsFeed(
                            limit = 20,
                            pos = lastId,
                            dir = dir,
                            storage = "subscriptions_users"
                        )
                    } catch (_: Exception) {
                        ApiClient.api.getSubscriptionsFeed(
                            limit = 20,
                            pos = lastId,
                            dir = dir,
                            storage = "subscriptions"
                        )
                    }
                }
                val newItems = response.result?.feed.orEmpty()
                if (reset) {
                    myFeedItems.clear()
                    myFeedItems.addAll(newItems)
                } else {
                    val existingIds = myFeedItems.map { it.id }.toSet()
                    myFeedItems.addAll(newItems.filter { it.id !in existingIds })
                }
            } catch (e: Exception) {
                myFeedError = ContentParser.friendlyError(e)
            } finally {
                isLoadingMyFeed = false
                isLoadingMoreMyFeed = false
            }
        }
    }

    fun loadSpaces() {
        if (isLoadingSpaces) return
        isLoadingSpaces = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getSpaces()
                spaces.clear()
                spaces.addAll(resp.result.orEmpty())
            } catch (_: Exception) {
            } finally {
                isLoadingSpaces = false
            }
        }
    }

    fun openSpace(space: SpaceItem) {
        val resolved = resolveSpace(space) ?: space
        selectedSpace = resolved
        spaceFeedItems.clear()
        loadSpaceFeed(reset = true)
    }

    fun closeSpace() {
        selectedSpace = null
        spaceFeedItems.clear()
        spaceFeedError = null
    }

    fun loadSpaceFeed(reset: Boolean = false) {
        val space = selectedSpace ?: return
        if (reset) {
            if (isLoadingSpaceFeed) return
            isLoadingSpaceFeed = true
            spaceFeedError = null
        } else {
            if (isLoadingMoreSpaceFeed || isLoadingSpaceFeed) return
            isLoadingMoreSpaceFeed = true
        }

        viewModelScope.launch {
            try {
                val slug = space.resolvedPath()
                val lastId = if (reset) 0L else (spaceFeedItems.lastOrNull()?.id ?: 0L)
                val dir = if (lastId == 0L) 0 else 1
                var items = try {
                    ApiClient.api.getSpaceFeed(
                        limit = 20,
                        pos = lastId,
                        dir = dir,
                        storage = "space-$slug-posts",
                        space = slug
                    ).result?.feed.orEmpty()
                } catch (_: Exception) {
                    emptyList()
                }

                if (items.isEmpty() && reset) {
                    items = try {
                        ApiClient.api.getSpaceFeed(
                            limit = 20,
                            pos = 0L,
                            dir = 0,
                            storage = "space-${space.id}-posts",
                            space = space.id.toString()
                        ).result?.feed.orEmpty()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                if (items.isEmpty() && reset && space.title.isNotBlank()) {
                    items = try {
                        ApiClient.api.searchTopics(text = space.title, limit = 20).result?.feed.orEmpty()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                if (reset) {
                    spaceFeedItems.clear()
                    spaceFeedItems.addAll(items)
                } else {
                    val existingIds = spaceFeedItems.map { it.id }.toSet()
                    spaceFeedItems.addAll(items.filter { it.id !in existingIds })
                }
            } catch (e: Exception) {
                spaceFeedError = ContentParser.friendlyError(e)
            } finally {
                isLoadingSpaceFeed = false
                isLoadingMoreSpaceFeed = false
            }
        }
    }

    fun openQuestion(topicId: Long) {
        isLoadingQuestion = true
        replyTargetId = null
        replyRootId = null
        replyTargetMention = null
        loadedChildReplies.clear()
        loadingBranchIds.clear()
        viewModelScope.launch {
            try {
                val qResp = ApiClient.api.getQuestion(topicId)
                currentQuestion = qResp.result
                    ?: feedItems.firstOrNull { it.id == topicId }
                    ?: myFeedItems.firstOrNull { it.id == topicId }
                    ?: spaceFeedItems.firstOrNull { it.id == topicId }
                    ?: viewingUserTopics.firstOrNull { it.id == topicId }
                val orderParam = if (answerSortMode == AnswerSortMode.DATE_ASC) "asc" else "desc"
                val aResp = ApiClient.api.getAnswers(
                    id = topicId,
                    orderBy = orderParam
                )
                val rawReplies = aResp.result?.replies.orEmpty()
                val sorted = if (answerSortMode == AnswerSortMode.RATING) {
                    rawReplies.sortedWith(compareByDescending<ReplyItem> { it.isMarkedBest() }.thenByDescending { it.score() })
                } else {
                    rawReplies
                }
                currentAnswers.clear()
                currentAnswers.addAll(sorted)
            } catch (e: Exception) {
                actionMessage = ContentParser.friendlyError(e)
            } finally {
                isLoadingQuestion = false
            }
        }
    }



    fun expandSingleBranch(topicId: Long, rootReplyId: Long) {
        if (expandingBranchRootIds[rootReplyId] == true) return
        expandingBranchRootIds[rootReplyId] = true
        viewModelScope.launch {
            try {
                val queue = ArrayDeque<Long>()
                val visited = mutableSetOf<Long>()
                queue.add(rootReplyId)
                while (queue.isNotEmpty() && visited.size < 35) {
                    val parentId = queue.removeFirst()
                    if (!visited.add(parentId)) continue
                    val existing = loadedChildReplies[parentId]
                    val list = if (existing != null) {
                        existing
                    } else {
                        try {
                            val resp = ApiClient.api.getChildReplies(
                                topicId = topicId,
                                replyId = parentId,
                                limit = 50
                            )
                            val fetched = resp.result?.replies.orEmpty()
                            loadedChildReplies[parentId] = fetched
                            fetched
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                    list.forEach { child ->
                        if (child.replyToReplyCount > 0 || child.nestedReplies().isNotEmpty()) {
                            queue.add(child.id)
                        }
                    }
                }
            } finally {
                expandingBranchRootIds[rootReplyId] = false
            }
        }
    }

    fun pollUnreadCount() {
        if (!SessionManager.hasValidAuthTokens()) return
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getUnreadNotifications()
                resp.result?.let { count ->
                    unreadCount = count
                    sessionValid = true
                }
            } catch (_: Exception) {
            }
        }
    }

    fun markNotificationReadLocal(notificationId: String) {
        val idx = notifications.indexOfFirst { it.id == notificationId }
        if (idx >= 0 && !notifications[idx].isRead) {
            notifications[idx] = notifications[idx].copy(isRead = true)
            if (unreadCount > 0) unreadCount--
        }
    }

    fun expandAllBranches(topicId: Long) {
        if (isExpandingAllBranches) return
        isExpandingAllBranches = true
        viewModelScope.launch {
            try {
                val queue = ArrayDeque<Long>()
                val visited = mutableSetOf<Long>()
                currentAnswers.forEach { r ->
                    if (r.replyToReplyCount > 0 && loadedChildReplies[r.id] == null) {
                        queue.add(r.id)
                    }
                }
                while (queue.isNotEmpty() && visited.size < 40) {
                    val parentId = queue.removeFirst()
                    if (!visited.add(parentId)) continue
                    try {
                        val resp = ApiClient.api.getChildReplies(
                            topicId = topicId,
                            replyId = parentId,
                            limit = 50
                        )
                        val list = resp.result?.replies.orEmpty()
                        loadedChildReplies[parentId] = list
                        list.forEach { child ->
                            if (child.replyToReplyCount > 0 && loadedChildReplies[child.id] == null) {
                                queue.add(child.id)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                actionMessage = "Все ветки ответов развёрнуты"
            } finally {
                isExpandingAllBranches = false
            }
        }
    }

    fun loadChildReplies(topicId: Long, parentReplyId: Long) {
        if (loadingBranchIds[parentReplyId] == true) return
        loadingBranchIds[parentReplyId] = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.getChildReplies(
                    topicId = topicId,
                    replyId = parentReplyId,
                    limit = 50
                )
                val list = resp.result?.replies.orEmpty()
                loadedChildReplies[parentReplyId] = list
            } catch (e: Exception) {
                actionMessage = "Не удалось загрузить ветку: ${e.localizedMessage}"
            } finally {
                loadingBranchIds[parentReplyId] = false
            }
        }
    }

    fun setAnswerSort(mode: AnswerSortMode) {
        answerSortMode = mode
        if (mode == AnswerSortMode.RATING) {
            val sorted = currentAnswers.sortedWith(
                compareByDescending<ReplyItem> { it.isMarkedBest() }.thenByDescending { it.score() }
            )
            currentAnswers.clear()
            currentAnswers.addAll(sorted)
        } else {
            currentQuestion?.id?.let { openQuestion(it) }
        }
    }

    fun setReplyTarget(reply: ReplyItem, rootThreadId: Long = reply.id) {
        replyTargetId = reply.id
        replyRootId = rootThreadId
        val author = reply.author
        replyTargetMention = if (author != null) {
            MentionInfo(
                userId = author.id,
                username = author.effectiveUsername(),
                nick = author.displayName(),
                avatarUrl = author.resolvedAvatarUrl()
            )
        } else {
            null
        }
    }

    fun clearReplyTarget() {
        replyTargetId = null
        replyRootId = null
        replyTargetMention = null
    }

    fun uploadImageFromUri(context: Context, uri: Uri) {
        if (isUploadingImage) return
        isUploadingImage = true
        viewModelScope.launch {
            try {
                val uploadResult = withContext(Dispatchers.IO) {
                    val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                    val fileName = queryFileName(context, uri) ?: "upload_${System.currentTimeMillis()}.jpg"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Не удалось прочитать файл")
                    val reqBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
                    val part = MultipartBody.Part.createFormData("file", fileName, reqBody)
                    ApiClient.api.uploadImage(part)
                }
                if (uploadResult.isSuccessful) {
                    val uploaded = uploadResult.body()?.result
                    if (uploaded != null && !uploaded.url.isNullOrBlank()) {
                        pendingImages.add(uploaded)
                        actionMessage = "Фото прикреплено"
                    } else {
                        actionMessage = "Сервер не вернул ссылку на фото"
                    }
                } else {
                    actionMessage = "Ошибка загрузки фото (${uploadResult.code()})"
                }
            } catch (e: Exception) {
                actionMessage = "Ошибка фото: ${e.localizedMessage ?: "сбой"}"
            } finally {
                isUploadingImage = false
            }
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun removePendingImage(img: UploadedImageResult) {
        pendingImages.remove(img)
    }

    fun clearAttachments() {
        pendingImages.clear()
        pendingVideoUrl = ""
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
            } catch (_: Exception) {
                actionMessage = "Обновите cURL в Профиле, чтобы оценивать"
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
                loadProfileTabs()
            } catch (_: Exception) {
                actionMessage = "Обновите cURL в Профиле для закладок"
            }
        }
    }

    fun reactToReply(reply: ReplyItem, reactionType: Int) {
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.reactToReply(
                    replyId = reply.id,
                    reactionType = reactionType,
                    body = ReactionRequest(
                        reactionType = reactionType,
                        entityID = reply.id,
                        reactionSource = "reply"
                    )
                )
                val newUserReact = resp.result?.userReaction ?: if (reply.myReaction() == reactionType) 0 else reactionType
                val newCounters = resp.result?.reactionCounter ?: buildUpdatedCounters(reply.reactionCounter, reply.myReaction(), reactionType)
                updateReplyInPlace(reply.id) { item ->
                    item.copy(
                        userReaction = newUserReact,
                        reactionCounter = newCounters
                    )
                }
            } catch (_: Exception) {
                actionMessage = "Обновите вход в Профиле, чтобы оценивать ответы"
            }
        }
    }

    private fun buildUpdatedCounters(
        current: List<ReactionCounter>?,
        oldReaction: Int,
        clickedType: Int
    ): List<ReactionCounter> {
        var up = current?.firstOrNull { it.type == 1 }?.count ?: 0
        var down = current?.firstOrNull { it.type == 2 || it.type == -1 }?.count ?: 0
        if (oldReaction == 1) up = (up - 1).coerceAtLeast(0)
        if (oldReaction == 2 || oldReaction == -1) down = (down - 1).coerceAtLeast(0)
        val toggledOff = oldReaction == clickedType
        if (!toggledOff) {
            if (clickedType == 1) up++
            if (clickedType == 2 || clickedType == -1) down++
        }
        return listOf(
            ReactionCounter(count = up, type = 1, mine = !toggledOff && clickedType == 1),
            ReactionCounter(count = down, type = 2, mine = !toggledOff && (clickedType == 2 || clickedType == -1))
        )
    }

    private fun updateReplyInPlace(replyId: Long, transform: (ReplyItem) -> ReplyItem) {
        fun mapRecursive(list: List<ReplyItem>): List<ReplyItem> {
            return list.map { r ->
                val mapped = if (r.id == replyId) transform(r) else r
                mapped.copy(
                    replies = mapped.replies?.let { mapRecursive(it) },
                    children = mapped.children?.let { mapRecursive(it) },
                    subReplies = mapped.subReplies?.let { mapRecursive(it) }
                )
            }
        }
        val updatedRoots = mapRecursive(currentAnswers.toList())
        currentAnswers.clear()
        currentAnswers.addAll(updatedRoots)
        val keys = loadedChildReplies.keys.toList()
        for (k in keys) {
            loadedChildReplies[k]?.let { list ->
                loadedChildReplies[k] = mapRecursive(list)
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

    fun sendAnswer(text: String, isThreadComposer: Boolean, onSuccess: () -> Unit) {
        val qId = currentQuestion?.id ?: return
        if (isSendingAnswer) return
        val hasAttachments = !isThreadComposer && (pendingImages.isNotEmpty() || pendingVideoUrl.isNotBlank())
        if (text.isBlank() && !hasAttachments) return

        isSendingAnswer = true
        viewModelScope.launch {
            try {
                val cleanText = text.trim()
                val imagesToSend = if (isThreadComposer) emptyList() else pendingImages.toList()
                val videoToSend = if (isThreadComposer) "" else pendingVideoUrl

                // Do NOT inject unverified TipTap "mention" nodes into content:
                // Otvet backend rejects malformed mention nodes with [V-004000] "content must contain text".
                // Threading and new_reply_reply notifications are handled natively by reply_to.
                val doc = ContentParser.buildTipTapDoc(
                    rawText = cleanText,
                    mention = null,
                    uploadedImages = imagesToSend,
                    videoUrl = videoToSend
                )
                val targetId = if (isThreadComposer) replyTargetId else null
                val rootId = if (isThreadComposer) (replyRootId ?: replyTargetId) else null

                val req = PostAnswerRequest(
                    content = doc,
                    mentions = emptyList(),
                    topicId = qId,
                    parentId = null,
                    replyTo = targetId
                )
                val response = ApiClient.api.postAnswer(
                    itemSourceId = qId.toString(),
                    body = req
                )
                if (response.isSuccessful) {
                    sessionValid = true
                    val createdReply = response.body()?.result
                    createdReply?.author?.let { auth ->
                        SessionManager.saveUserInfo(
                            userId = auth.id,
                            username = auth.username,
                            nick = auth.nick,
                            avatarUrl = auth.resolvedAvatarUrl(),
                            level = auth.level
                        )
                    }
                    val targetToReload = targetId
                    val rootToReload = rootId
                    if (isThreadComposer) {
                        replyTargetMention?.let { m ->
                            InteractionLogManager.record(
                                InteractionEntry(
                                    id = "local_reply_${qId}_${System.currentTimeMillis()}",
                                    otherUserId = m.userId,
                                    otherUsername = m.username.ifBlank { m.label() },
                                    otherNick = m.nick,
                                    topicId = qId,
                                    topicTitle = ContentParser.decodeHtmlEntities(currentQuestion?.title.orEmpty()),
                                    text = cleanText,
                                    isMine = true,
                                    timestampMs = System.currentTimeMillis(),
                                    source = "local"
                                )
                            )
                        }
                        clearReplyTarget()
                    } else {
                        clearAttachments()
                        SessionManager.clearAnswerDraft(qId)
                    }
                    currentQuestion?.let { q ->
                        replaceTopicInLists(q.copy(repliesCount = q.repliesCount + 1))
                    }
                    onSuccess()
                    openQuestion(qId)
                    if (rootToReload != null) {
                        loadChildReplies(qId, rootToReload)
                    }
                    if (targetToReload != null && targetToReload != rootToReload) {
                        loadChildReplies(qId, targetToReload)
                    }
                    refreshProfile()
                    actionMessage = "Ответ опубликован"
                } else if (response.code() == 401 || response.code() == 403) {
                    if (SessionManager.isWebViewAuthEnabled() && silentRefreshTrigger == 0) {
                        actionMessage = "Обновляю сессию VK ID..."
                        isSendingAnswer = false
                        triggerSilentSessionRefresh { sendAnswer(text, isThreadComposer, onSuccess) }
                        return@launch
                    } else {
                        sessionValid = false
                        actionMessage = "Сессия истекла (${response.code()}): обновите вход через VK ID в Профиле"
                    }
                } else {
                    val errBody = response.errorBody()?.string()?.take(140).orEmpty()
                    actionMessage = "Ошибка (${response.code()}): ${errBody.ifBlank { "не удалось отправить" }}"
                }
            } catch (e: Exception) {
                actionMessage = ContentParser.friendlyError(e)
            } finally {
                isSendingAnswer = false
            }
        }
    }

    fun search(query: String, sortOverride: String? = null) {
        val clean = query.trim()
        searchQuery = query
        if (sortOverride != null) {
            searchSort = sortOverride
        }
        if (clean.isBlank()) {
            searchResults.clear()
            hasSearched = false
            return
        }
        val updatedHist = SessionManager.addSearchHistory(clean)
        searchHistory.clear()
        searchHistory.addAll(updatedHist)
        isSearching = true
        hasSearched = true
        viewModelScope.launch {
            try {
                val resp = ApiClient.api.searchTopics(text = clean, sort = searchSort)
                searchResults.clear()
                searchResults.addAll(resp.result?.feed.orEmpty())
            } catch (e: Exception) {
                actionMessage = "Ошибка поиска: ${ContentParser.friendlyError(e)}"
            } finally {
                isSearching = false
            }
        }
    }

    fun createQuestion(
        title: String,
        body: String,
        spaceId: Int,
        tagsRaw: String,
        topicType: Int = 2,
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
                    content = ContentParser.buildTipTapDoc(
                        rawText = body,
                        uploadedImages = pendingImages.toList(),
                        videoUrl = pendingVideoUrl
                    ),
                    tags = tagList,
                    title = title.trim(),
                    topicType = topicType,
                    authorId = userProfile?.id ?: SessionManager.getUserId(),
                    spaces = listOf(CreateQuestionSpace(id = spaceId, isPrime = true)),
                    groupId = spaceId
                )
                val response = ApiClient.api.createQuestion(req)
                if (response.isSuccessful) {
                    sessionValid = true
                    val created = response.body()?.result
                    if (created != null && created.id > 0) {
                        created.author?.let { auth ->
                            SessionManager.saveUserInfo(
                                userId = auth.id,
                                username = auth.username,
                                nick = auth.nick,
                                avatarUrl = auth.resolvedAvatarUrl()
                            )
                        }
                        clearAttachments()
                        SessionManager.clearQuestionDraft()
                        actionMessage = "Вопрос опубликован!"
                        loadFeed(reset = true)
                        refreshProfile()
                        onPublished(created.id)
                    } else {
                        actionMessage = "Сервер не вернул ID вопроса"
                    }
                } else if (response.code() == 401 || response.code() == 403) {
                    sessionValid = false
                    actionMessage = "Сессия истекла (${response.code()}): вставь свежий cURL в Профиле"
                } else {
                    val errBody = response.errorBody()?.string()?.take(140).orEmpty()
                    actionMessage = "Ошибка (${response.code()}): ${errBody.ifBlank { "не удалось создать" }}"
                }
            } catch (e: Exception) {
                actionMessage = "Ошибка публикации: ${e.localizedMessage}"
            } finally {
                isPublishing = false
            }
        }
    }

    private fun replaceTopicInLists(updated: TopicItem) {
        val idx = feedItems.indexOfFirst { it.id == updated.id }
        if (idx >= 0) feedItems[idx] = updated
        val mIdx = myFeedItems.indexOfFirst { it.id == updated.id }
        if (mIdx >= 0) myFeedItems[mIdx] = updated
        val spIdx = spaceFeedItems.indexOfFirst { it.id == updated.id }
        if (spIdx >= 0) spaceFeedItems[spIdx] = updated
        val vIdx = viewingUserTopics.indexOfFirst { it.id == updated.id }
        if (vIdx >= 0) viewingUserTopics[vIdx] = updated
        val sIdx = searchResults.indexOfFirst { it.id == updated.id }
        if (sIdx >= 0) searchResults[sIdx] = updated
        if (currentQuestion?.id == updated.id) currentQuestion = updated
    }
}

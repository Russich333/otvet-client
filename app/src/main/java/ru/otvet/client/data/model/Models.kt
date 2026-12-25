package ru.otvet.client.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class FeedResponse(
    val result: FeedResult? = null
)

data class FeedResult(
    val feed: List<TopicItem>? = null
)

data class QuestionResponse(
    val result: TopicItem? = null
)

data class AnswersResponse(
    val result: AnswersResult? = null
)

data class AnswersResult(
    val replies: List<ReplyItem>? = null,
    @SerializedName("root_count") val rootCount: Int? = null,
    @SerializedName("sub_count") val subCount: Int? = null,
    val params: AnswersParams? = null
)

data class AnswersParams(
    val last: Long? = null,
    val count: Int? = null
)

data class SingleAnswerResponse(
    val result: ReplyItem? = null
)

data class SpacesResponse(
    val result: List<SpaceItem>? = null
)

data class UnreadResponse(
    val result: Int? = null
)

data class SubscribedResponse(
    val result: Boolean? = null
)

data class ImageUploadResponse(
    val result: UploadedImageResult? = null
)

data class UploadedImageResult(
    val id: Long = 0,
    val url: String? = null,
    val size: String? = null,
    val dimensions: ImageDimensions? = null
) {
    fun resolvedUrl(): String? = resolveMediaUrl(url)
}

data class ImageDimensions(
    val width: Int = 0,
    val height: Int = 0
)

data class KarmaResponse(
    val result: KarmaResult? = null
)

data class KarmaResult(
    @SerializedName("user_id") val userId: Long = 0,
    @SerializedName("total_score") val totalScore: Int = 0,
    val score: KarmaBreakdown? = null
)

data class KarmaBreakdown(
    val history: Int = 0,
    val knowledge: Int = 0,
    val discussion: Int = 0
)

data class UserProfile(
    val id: Long = 0,
    val username: String? = null,
    val nick: String? = null,
    val avatar: String? = null,
    val bio: String? = null,
    val banner: String? = null,
    val level: Int = 1,
    val subscribers: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null
) {
    fun displayName(): String {
        val n = nick?.trim().orEmpty()
        if (n.isNotEmpty()) return n
        val u = username?.trim().orEmpty()
        if (u.isNotEmpty()) return u
        return "user_$id"
    }

    fun rankTitle(): String = levelToRankTitle(level)

    fun resolvedAvatarUrl(): String? = resolveMediaUrl(avatar)

    fun resolvedBannerUrl(): String? = resolveMediaUrl(banner)
}

data class ProfileCountResponse(
    val result: ProfileCountResult? = null
)

data class ProfileCountResult(
    @SerializedName("user_id") val userId: Long = 0,
    @SerializedName("topics_count") val topicsCount: Int = 0,
    @SerializedName("replies_count") val repliesCount: Int = 0
)

data class SubscriptionCountResponse(
    val total: Int = 0
)

data class ProfileRepliesResponse(
    val result: ProfileRepliesResult? = null
)

data class ProfileRepliesResult(
    val replies: List<UserProfileReply>? = null
)

data class UserProfileReply(
    val id: Long = 0,
    @SerializedName("topic_id") val topicId: Long = 0,
    @SerializedName("topic_title") val topicTitle: String = "",
    val content: JsonElement? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    val spaces: List<SpaceItem>? = null
)

data class BookmarksResponse(
    val result: BookmarksResult? = null
)

data class BookmarksResult(
    val bookmarks: List<BookmarkEntry>? = null
)

data class BookmarkEntry(
    val id: Long = 0,
    @SerializedName("entity_type") val entityType: Int = 0,
    val entity: TopicItem? = null
)

data class ReactionResponse(
    val result: ReactionResult? = null
)

data class ReactionResult(
    @SerializedName("user_reaction") val userReaction: Int? = null,
    @SerializedName("reaction_counter") val reactionCounter: List<ReactionCounter>? = null
)

data class SimpleOkResponse(
    val result: JsonElement? = null
)

data class TopicItem(
    val id: Long = 0,
    val title: String = "",
    val content: JsonElement? = null,
    val author: AuthorItem? = null,
    @SerializedName("replies_count") val repliesCount: Int = 0,
    @SerializedName("replies_view_count") val repliesViewCount: Int = 0,
    @SerializedName("reaction_counter") val reactionCounter: List<ReactionCounter>? = null,
    @SerializedName("user_reaction") val userReaction: Int? = null,
    val tags: List<TagItem>? = null,
    val spaces: List<SpaceItem>? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("update_at") val updateAt: String? = null,
    @SerializedName("topic_type") val topicType: Int? = null,
    @SerializedName("is_bookmarked") val isBookmarked: Boolean? = null,
    val bookmarked: Boolean? = null
) {
    fun score(): Int {
        val counters = reactionCounter ?: return 0
        val up = counters.firstOrNull { it.type == 1 }?.count ?: 0
        val down = counters.firstOrNull { it.type == 2 || it.type == -1 }?.count ?: 0
        return up - down
    }

    fun myReaction(): Int {
        if (userReaction != null && userReaction != 0) return userReaction
        val mine = reactionCounter?.firstOrNull { it.mine == true }
        return mine?.type ?: 0
    }

    fun isSaved(): Boolean = (isBookmarked == true) || (bookmarked == true)

    fun isEdited(): Boolean {
        val upd = updatedAt ?: updateAt
        return !upd.isNullOrBlank() && upd != createdAt
    }
}

data class ReplyItem(
    val id: Long = 0,
    val content: JsonElement? = null,
    val author: AuthorItem? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("update_at") val updateAt: String? = null,
    @SerializedName("reaction_counter") val reactionCounter: List<ReactionCounter>? = null,
    @SerializedName("user_reaction") val userReaction: Int? = null,
    @SerializedName("is_best") val isBest: Boolean? = null,
    @SerializedName("best_answer") val bestAnswer: Boolean? = null,
    @SerializedName("parent_id") val parentId: Long? = null,
    @SerializedName("reply_to") val replyTo: Long? = null,
    @SerializedName("reply_to_id") val replyToId: Long? = null,
    @SerializedName("replyToReplyCount") val replyToReplyCount: Int = 0,
    val replies: List<ReplyItem>? = null,
    val children: List<ReplyItem>? = null,
    @SerializedName("sub_replies") val subReplies: List<ReplyItem>? = null
) {
    fun nestedReplies(): List<ReplyItem> {
        return replies ?: children ?: subReplies ?: emptyList()
    }

    fun isEdited(): Boolean {
        val upd = updatedAt ?: updateAt
        return !upd.isNullOrBlank() && upd != createdAt
    }

    fun isMarkedBest(): Boolean = (isBest == true) || (bestAnswer == true)

    fun score(): Int {
        val counters = reactionCounter ?: return 0
        val up = counters.firstOrNull { it.type == 1 }?.count ?: 0
        val down = counters.firstOrNull { it.type == 2 || it.type == -1 }?.count ?: 0
        return up - down
    }

    fun myReaction(): Int {
        if (userReaction != null && userReaction != 0) return userReaction
        val mine = reactionCounter?.firstOrNull { it.mine == true }
        return mine?.type ?: 0
    }
}

data class AuthorItem(
    val id: Long = 0,
    val nick: String? = null,
    val username: String? = null,
    val avatar: String? = null,
    val level: Int = 1,
    val rank: String? = null
) {
    fun displayName(): String {
        val n = nick?.trim().orEmpty()
        if (n.isNotEmpty()) return n
        val u = username?.trim().orEmpty()
        if (u.isNotEmpty()) return u
        return "anonymous"
    }

    fun effectiveUsername(): String {
        val u = username?.trim().orEmpty()
        if (u.isNotEmpty()) return u
        return if (id > 0) "user_$id" else ""
    }

    fun rankTitle(): String {
        val custom = rank?.trim().orEmpty()
        if (custom.isNotEmpty()) return custom
        return levelToRankTitle(level)
    }

    fun resolvedAvatarUrl(): String? = resolveMediaUrl(avatar)
}

data class MentionInfo(
    val userId: Long = 0,
    val username: String = "",
    val nick: String = "",
    val avatarUrl: String? = null
) {
    fun label(): String = username.ifBlank { nick }.ifBlank { "user_$userId" }
}

data class ReactionCounter(
    @SerializedName("Count") val count: Int = 0,
    @SerializedName("Type") val type: Int = 0,
    @SerializedName("Mine") val mine: Boolean? = false
)

data class TagItem(
    val id: Long = 0,
    val name: String? = null,
    val title: String? = null,
    val titleLang: String? = null
) {
    fun label(): String = (title?.takeIf { it.isNotBlank() } ?: name.orEmpty()).trim()
}

data class SpaceItem(
    val id: Int = 0,
    val title: String = "",
    val description: String? = null,
    val path: String? = null,
    val slug: String? = null,
    val alias: String? = null,
    val icon: JsonElement? = null,
    @SerializedName("icon_url") val iconUrl: String? = null,
    val image: JsonElement? = null,
    val avatar: JsonElement? = null,
    val logo: JsonElement? = null,
    val picture: JsonElement? = null,
    val color: String? = null,
    @SerializedName("bg_color") val bgColor: String? = null,
    @SerializedName("background_color") val backgroundColor: String? = null,
    @SerializedName("subscribers_count") val subscribersCount: Int? = null,
    @SerializedName("topics_count") val topicsCount: Int? = null
) {
    fun resolvedPath(): String {
        return listOf(path, slug, alias)
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()
            ?.removePrefix("/")
            ?: id.toString()
    }

    fun resolvedIconUrl(): String? {
        val fromPrimitive = iconUrl?.takeIf { it.isNotBlank() }
        if (fromPrimitive != null) return resolveMediaUrl(fromPrimitive)
        val candidates = listOf(icon, avatar, image, logo, picture)
        for (el in candidates) {
            val extracted = extractUrlFromJsonElement(el)
            if (!extracted.isNullOrBlank()) return resolveMediaUrl(extracted)
        }
        return null
    }

    fun resolvedColorHex(): String? {
        return listOf(color, bgColor, backgroundColor)
            .firstOrNull { !it.isNullOrBlank() }
            ?.trim()
    }
}

data class NotificationItem(
    val id: String,
    val groupLabel: String,
    val title: String,
    val body: String,
    val actorName: String,
    val actorUsername: String,
    val actorAvatar: String?,
    val extraActorsCount: Int,
    val topicId: Long?,
    val createdAt: String?,
    val isRead: Boolean,
    val typeLabel: String,
    val type: String = ""
)

data class BookmarkRequest(
    @SerializedName("entity_id") val entityId: Long,
    val value: Boolean
)

data class ReactionRequest(
    val reactionType: Int,
    val entityID: Long,
    val reactionSource: String
)

data class PostAnswerRequest(
    val version: Int = 0,
    @SerializedName("visible_to") val visibleTo: Int = 0,
    val content: Map<String, Any>,
    val mentions: List<Long> = emptyList(),
    @SerializedName("topic_id") val topicId: Long,
    @SerializedName("parent_id") val parentId: Long? = null,
    @SerializedName("reply_to") val replyTo: Long? = null
)

data class CreateQuestionTag(
    val id: Long = 0,
    val name: String,
    val title: String,
    val titleLang: String = ""
)

data class CreateQuestionSpace(
    val id: Int,
    @SerializedName("is_prime") val isPrime: Boolean = true
)

data class CreateQuestionRequest(
    val content: Map<String, Any>,
    val tags: List<CreateQuestionTag>,
    val version: Int = 0,
    @SerializedName("visible_to") val visibleTo: Int = 0,
    val title: String,
    @SerializedName("topic_type") val topicType: Int = 2,
    @SerializedName("author_id") val authorId: Long,
    val spaces: List<CreateQuestionSpace>,
    @SerializedName("group_id") val groupId: Int = 1
)

data class BestAnswerRequest(
    @SerializedName("reply_id") val replyId: Long,
    @SerializedName("topic_id") val topicId: Long
)

fun levelToRankTitle(level: Int): String = when (level) {
    0, 1 -> "Новичок"
    2 -> "Ученик"
    3 -> "Знаток"
    4 -> "Профи"
    5 -> "Мастер"
    6 -> "Гуру"
    7 -> "Мыслитель"
    8 -> "Мудрец"
    9 -> "Оракул"
    10 -> "Гений"
    66 -> "Тролль"
    else -> "Уровень $level"
}

fun extractUrlFromJsonElement(el: JsonElement?): String? {
    if (el == null || el.isJsonNull) return null
    if (el.isJsonPrimitive) {
        return el.asString.trim().takeIf { it.isNotEmpty() }
    }
    if (el.isJsonObject) {
        val obj = el.asJsonObject
        val keys = listOf("url", "src", "dark", "light", "icon", "default", "mobile", "path", "image", "svg", "id")
        for (k in keys) {
            val child = obj.get(k)
            val found = extractUrlFromJsonElement(child)
            if (!found.isNullOrBlank()) return found
        }
    }
    return null
}

fun resolveMediaUrl(rawValue: String?): String? {
    val raw = rawValue?.trim().orEmpty()
    if (raw.isEmpty()) return null
    return when {
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.startsWith("//") -> "https:$raw"
        raw.startsWith("/") -> "https://otvet.mail.ru$raw"
        else -> "https://otvet.mail.ru/api/pictures/images/$raw"
    }
}

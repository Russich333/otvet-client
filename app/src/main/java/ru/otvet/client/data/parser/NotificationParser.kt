package ru.otvet.client.data.parser

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import ru.otvet.client.data.model.NotificationItem
import ru.otvet.client.data.model.resolveMediaUrl

object NotificationParser {

    fun parseList(root: JsonElement?): List<NotificationItem> {
        if (root == null || root.isJsonNull || !root.isJsonObject) return emptyList()
        val obj = root.asJsonObject
        val res = obj.getObj("result") ?: obj
        val out = mutableListOf<NotificationItem>()

        val buckets = listOf(
            "today" to "Сегодня",
            "day" to "За день",
            "yesterday" to "Вчера",
            "week" to "За неделю",
            "month" to "За месяц",
            "earlier" to "Ранее",
            "notifications" to "Уведомления",
            "items" to "Уведомления"
        )

        var foundAnyBucket = false
        for ((key, groupTitle) in buckets) {
            val arr = res.getArr(key)
            if (arr != null) {
                foundAnyBucket = true
                for ((idx, el) in arr.withIndex()) {
                    if (el.isJsonObject) {
                        parseSingle(el.asJsonObject, "${key}_$idx", groupTitle)?.let { out.add(it) }
                    }
                }
            }
        }

        if (!foundAnyBucket && root.isJsonObject) {
            val directRes = obj.get("result")
            if (directRes != null && directRes.isJsonArray) {
                for ((idx, el) in directRes.asJsonArray.withIndex()) {
                    if (el.isJsonObject) {
                        parseSingle(el.asJsonObject, "notif_$idx", "Уведомления")?.let { out.add(it) }
                    }
                }
            }
        }

        return out
    }

    private fun parseSingle(obj: JsonObject, fallbackId: String, groupLabel: String): NotificationItem? {
        val id = obj.getLong("id")?.toString() ?: obj.getStr("id") ?: fallbackId

        val authorsArr = obj.getArr("authors")
        val firstAuthor = authorsArr?.firstOrNull { it.isJsonObject }?.asJsonObject
            ?: obj.getObj("author")
            ?: obj.getObj("user")

        val totalAuthors = authorsArr?.size() ?: if (firstAuthor != null) 1 else 0
        val extraCount = (totalAuthors - 1).coerceAtLeast(0)

        val nick = firstAuthor?.getStr("nick").orEmpty()
        val username = firstAuthor?.getStr("username").orEmpty()
        val actorName = when {
            nick.isNotBlank() -> nick
            username.isNotBlank() -> username
            else -> "Ответы Mail"
        }
        val actorAvatar = resolveMediaUrl(firstAuthor?.getStr("avatar"))

        val rawType = (obj.getStr("type") ?: "").lowercase()
        val typeLabel = when (rawType) {
            "new_topic_reply" -> if (extraCount > 0) "ответили на вопрос" else "ответил(а) на вопрос"
            "new_reply_reply" -> "ответил(а) на ваш комментарий"
            "new_reply_mention" -> "упомянул(а) вас"
            "pin_best_reply" -> "отметил(а) лучший ответ"
            "reply_removed" -> "модерация"
            else -> when {
                rawType.contains("best") -> "лучший ответ"
                rawType.contains("mention") -> "упоминание"
                rawType.contains("reply") -> "новый ответ"
                rawType.contains("react") || rawType.contains("like") -> "оценка"
                else -> "уведомление"
            }
        }

        val pageUri = obj.getStr("page_uri") ?: obj.getStr("url") ?: obj.getStr("link")
        val rootType = (obj.getStr("root_type") ?: "").lowercase()
        val topicId = extractTopicIdFromUrl(pageUri)
            ?: (if (rootType == "topic") obj.getLong("root_id") else null)
            ?: obj.getLong("topic_id")
            ?: obj.getLong("question_id")

        val title = ContentParser.decodeHtmlEntities(obj.getStr("title") ?: typeLabel)
        val body = ContentParser.decodeHtmlEntities(obj.getStr("body") ?: obj.getStr("text") ?: "")
        val createdAt = obj.getStr("created_at") ?: obj.getStr("createdAt")
        val isRead = obj.getBool("is_read") ?: obj.getBool("read") ?: false

        return NotificationItem(
            id = id,
            groupLabel = groupLabel,
            title = title,
            body = body,
            actorName = actorName,
            actorUsername = username,
            actorAvatar = actorAvatar,
            extraActorsCount = extraCount,
            topicId = topicId?.takeIf { it > 0 },
            createdAt = createdAt,
            isRead = isRead,
            typeLabel = typeLabel,
            type = rawType
        )
    }

    private fun extractTopicIdFromUrl(url: String?): Long? {
        if (url.isNullOrBlank()) return null
        val match = Regex("""/question/(\d+)""").find(url) ?: Regex("""topic_id=(\d+)""").find(url)
        return match?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private fun JsonObject.getObj(key: String): JsonObject? {
        val el = get(key) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    private fun JsonObject.getArr(key: String): JsonArray? {
        val el = get(key) ?: return null
        return if (el.isJsonArray) el.asJsonArray else null
    }

    private fun JsonObject.getStr(key: String): String? {
        val el = get(key) ?: return null
        return if (el.isJsonPrimitive && !el.isJsonNull) el.asString.takeIf { it.isNotBlank() } else null
    }

    private fun JsonObject.getLong(key: String): Long? {
        val el = get(key) ?: return null
        if (!el.isJsonPrimitive || el.isJsonNull) return null
        return try {
            el.asLong
        } catch (_: Exception) {
            el.asString.toLongOrNull()
        }
    }

    private fun JsonObject.getBool(key: String): Boolean? {
        val el = get(key) ?: return null
        if (!el.isJsonPrimitive || el.isJsonNull) return null
        return try {
            el.asBoolean
        } catch (_: Exception) {
            null
        }
    }
}

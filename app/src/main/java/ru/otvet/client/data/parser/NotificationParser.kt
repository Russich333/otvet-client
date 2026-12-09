package ru.otvet.client.data.parser

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import ru.otvet.client.data.model.NotificationItem
import ru.otvet.client.data.model.resolveMediaUrl

object NotificationParser {

    fun parseList(root: JsonElement?): List<NotificationItem> {
        if (root == null || root.isJsonNull) return emptyList()
        val array = extractArray(root) ?: return emptyList()
        val out = mutableListOf<NotificationItem>()
        for ((idx, el) in array.withIndex()) {
            if (!el.isJsonObject) continue
            parseSingle(el.asJsonObject, idx)?.let { out.add(it) }
        }
        return out
    }

    private fun extractArray(root: JsonElement): JsonArray? {
        if (root.isJsonArray) return root.asJsonArray
        if (!root.isJsonObject) return null
        val obj = root.asJsonObject
        val directKeys = listOf("notifications", "items", "list", "data", "feed")
        for (k in directKeys) {
            val child = obj.get(k)
            if (child != null && child.isJsonArray) return child.asJsonArray
        }
        val res = obj.get("result")
        if (res != null && !res.isJsonNull) {
            if (res.isJsonArray) return res.asJsonArray
            if (res.isJsonObject) {
                val resObj = res.asJsonObject
                for (k in directKeys) {
                    val child = resObj.get(k)
                    if (child != null && child.isJsonArray) return child.asJsonArray
                }
            }
        }
        return null
    }

    private fun parseSingle(obj: JsonObject, index: Int): NotificationItem? {
        val payload = obj.getObj("payload") ?: obj.getObj("data") ?: obj.getObj("meta") ?: obj
        val id = obj.getStr("id") ?: obj.getLong("id")?.toString() ?: "notif_$index"

        val actorObj = obj.getObj("author")
            ?: obj.getObj("user")
            ?: obj.getObj("sender")
            ?: obj.getObj("actor")
            ?: payload.getObj("author")
            ?: payload.getObj("user")
            ?: payload.getObj("sender")

        val actorName = actorObj?.getStr("nick")
            ?: actorObj?.getStr("username")
            ?: actorObj?.getStr("name")
            ?: obj.getStr("actor_name")
            ?: obj.getStr("author_name")
            ?: "Ответы Mail"

        val actorAvatar = resolveMediaUrl(
            actorObj?.getStr("avatar")
                ?: actorObj?.getStr("avatar_url")
                ?: obj.getStr("avatar")
                ?: payload.getStr("avatar")
        )

        val rawType = (obj.getStr("type") ?: obj.getStr("event") ?: obj.getStr("kind") ?: payload.getStr("type") ?: "").lowercase()
        val typeLabel = when {
            rawType.contains("best") -> "Лучший ответ"
            rawType.contains("reply") || rawType.contains("answer") || rawType.contains("comment") -> "Новый ответ"
            rawType.contains("react") || rawType.contains("like") || rawType.contains("vote") -> "Оценка"
            rawType.contains("mention") -> "Упоминание"
            rawType.contains("subscrib") || rawType.contains("follow") -> "Подписка"
            rawType.contains("karma") || rawType.contains("level") || rawType.contains("rank") -> "Уровень и карма"
            else -> "Уведомление"
        }

        val topicObj = obj.getObj("topic") ?: obj.getObj("question") ?: payload.getObj("topic") ?: payload.getObj("question")
        val entityObj = obj.getObj("entity") ?: payload.getObj("entity")

        val topicId = obj.getLong("topic_id")
            ?: obj.getLong("question_id")
            ?: payload.getLong("topic_id")
            ?: payload.getLong("question_id")
            ?: topicObj?.getLong("id")
            ?: entityObj?.getLong("topic_id")
            ?: entityObj?.getLong("id")
            ?: extractTopicIdFromUrl(obj.getStr("url") ?: obj.getStr("link") ?: payload.getStr("url") ?: payload.getStr("link"))

        val title = topicObj?.getStr("title")
            ?: entityObj?.getStr("title")
            ?: obj.getStr("title")
            ?: obj.getStr("topic_title")
            ?: payload.getStr("topic_title")
            ?: payload.getStr("title")
            ?: typeLabel

        val rawBodyElement = obj.get("content") ?: payload.get("content") ?: obj.getObj("reply")?.get("content")
        val bodyFromTipTap = if (rawBodyElement != null && rawBodyElement.isJsonObject) {
            ContentParser.parse(rawBodyElement).text
        } else {
            ""
        }
        val body = bodyFromTipTap.ifBlank {
            obj.getStr("text")
                ?: obj.getStr("message")
                ?: obj.getStr("body")
                ?: payload.getStr("text")
                ?: payload.getStr("message")
                ?: payload.getStr("body")
                ?: ""
        }

        val createdAt = obj.getStr("created_at")
            ?: obj.getStr("createdAt")
            ?: obj.getStr("date")
            ?: payload.getStr("created_at")

        val isRead = obj.getBool("is_read")
            ?: obj.getBool("read")
            ?: obj.getBool("viewed")
            ?: false

        return NotificationItem(
            id = id,
            title = title,
            body = body,
            actorName = actorName,
            actorAvatar = actorAvatar,
            topicId = topicId?.takeIf { it > 0 },
            createdAt = createdAt,
            isRead = isRead,
            typeLabel = typeLabel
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

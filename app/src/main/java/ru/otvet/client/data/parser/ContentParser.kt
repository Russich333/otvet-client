package ru.otvet.client.data.parser

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import ru.otvet.client.data.model.MentionInfo
import ru.otvet.client.data.model.UploadedImageResult
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface RichSegment {
    data class Text(
        val text: String,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val strike: Boolean = false,
        val code: Boolean = false
    ) : RichSegment

    data class Mention(
        val mention: MentionInfo
    ) : RichSegment
}

data class ParsedContent(
    val text: String,
    val segments: List<RichSegment>,
    val images: List<String>,
    val videos: List<String>
)

object ContentParser {


    fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var s = input
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
        s = Regex("""&#(\d+);""").replace(s) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) {
                try {
                    String(Character.toChars(code))
                } catch (_: Exception) {
                    m.value
                }
            } else {
                m.value
            }
        }
        s = Regex("""&#[xX]([0-9a-fA-F]+);""").replace(s) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) {
                try {
                    String(Character.toChars(code))
                } catch (_: Exception) {
                    m.value
                }
            } else {
                m.value
            }
        }
        return s.replace("&amp;", "&")
    }

    fun parse(content: JsonElement?): ParsedContent {
        if (content == null || content.isJsonNull) {
            return ParsedContent("", emptyList(), emptyList(), emptyList())
        }
        val textBuilder = StringBuilder()
        val segments = mutableListOf<RichSegment>()
        val images = mutableListOf<String>()
        val videos = mutableListOf<String>()
        traverse(content, textBuilder, segments, images, videos, isQuote = false)
        val cleaned = textBuilder.toString().trim().replace(Regex("""\n{3,}"""), "\n\n")
        return ParsedContent(cleaned, segments, images, videos)
    }

    private fun traverse(
        node: JsonElement,
        textOut: StringBuilder,
        segmentsOut: MutableList<RichSegment>,
        imagesOut: MutableList<String>,
        videosOut: MutableList<String>,
        isQuote: Boolean
    ) {
        if (node.isJsonArray) {
            for (el in node.asJsonArray) {
                traverse(el, textOut, segmentsOut, imagesOut, videosOut, isQuote)
            }
            return
        }
        if (!node.isJsonObject) return

        val obj = node.asJsonObject
        val type = obj.get("type")?.takeIf { !it.isJsonNull }?.asString ?: ""

        when (type) {
            "text" -> {
                val t = decodeHtmlEntities(obj.get("text")?.takeIf { !it.isJsonNull }?.asString.orEmpty())
                if (t.isNotEmpty()) {
                    textOut.append(t)
                    val marks = extractMarks(obj)
                    segmentsOut.add(
                        RichSegment.Text(
                            text = t,
                            bold = "bold" in marks,
                            italic = "italic" in marks || isQuote,
                            strike = "strike" in marks,
                            code = "code" in marks
                        )
                    )
                }
            }
            "hardBreak" -> {
                textOut.append("\n")
                segmentsOut.add(RichSegment.Text("\n"))
            }
            "mention", "userMention" -> {
                val attrs = obj.getAsJsonObject("attrs")
                val id = attrs?.getLongSafe("id") ?: attrs?.getLongSafe("userId") ?: attrs?.getLongSafe("user_id") ?: 0L
                val uname = attrs?.getStrSafe("username")
                    ?: attrs?.getStrSafe("name")
                    ?: attrs?.getStrSafe("label")
                    ?: obj.getStrSafe("text")?.removePrefix("@")
                    ?: ""
                val nick = attrs?.getStrSafe("nick") ?: attrs?.getStrSafe("displayName") ?: uname
                val avatar = resolveImageUrlOrNull(
                    attrs?.getStrSafe("avatar")
                        ?: attrs?.getStrSafe("avatarUrl")
                        ?: attrs?.getStrSafe("avatar_url")
                )
                val info = MentionInfo(
                    userId = id,
                    username = uname.removePrefix("@"),
                    nick = nick,
                    avatarUrl = avatar
                )
                val label = "@${info.label()}"
                textOut.append(label)
                segmentsOut.add(RichSegment.Mention(info))
            }
            "imageGallery" -> {
                val gallery = obj.getAsJsonObject("attrs")?.getAsJsonArray("gallery")
                if (gallery != null) {
                    for (imgEl in gallery) {
                        val imgObj = if (imgEl.isJsonObject) imgEl.asJsonObject else null
                        val src = imgObj?.getStrSafe("src") ?: imgObj?.getStrSafe("url")
                        if (!src.isNullOrBlank()) {
                            imagesOut.add(resolveImageUrl(src))
                        }
                    }
                }
            }
            "image" -> {
                val attrs = obj.getAsJsonObject("attrs")
                val src = attrs?.getStrSafe("src") ?: attrs?.getStrSafe("url")
                if (!src.isNullOrBlank()) {
                    imagesOut.add(resolveImageUrl(src))
                }
            }
            "videoEmbed" -> {
                val attrs = obj.getAsJsonObject("attrs")
                val info = attrs?.getAsJsonObject("oEmbedInfo")
                val title = decodeHtmlEntities(info?.getStrSafe("title") ?: attrs?.getStrSafe("src") ?: attrs?.getStrSafe("url") ?: "Видео")
                val url = attrs?.getStrSafe("src") ?: attrs?.getStrSafe("url") ?: info?.getStrSafe("url") ?: ""
                if (url.isNotBlank()) videosOut.add(url)
                if (textOut.isNotEmpty() && !textOut.endsWith("\n")) {
                    textOut.append("\n")
                    segmentsOut.add(RichSegment.Text("\n"))
                }
                val label = "[Видео: $title]"
                textOut.append(label)
                segmentsOut.add(RichSegment.Text(label, italic = true))
            }
            "blockquote" -> {
                val children = obj.get("content")
                if (children != null && !children.isJsonNull) {
                    textOut.append("❝ ")
                    segmentsOut.add(RichSegment.Text("❝ ", bold = true))
                    traverse(children, textOut, segmentsOut, imagesOut, videosOut, isQuote = true)
                }
            }
            else -> {
                val children = obj.get("content")
                if (children != null && !children.isJsonNull) {
                    traverse(children, textOut, segmentsOut, imagesOut, videosOut, isQuote)
                    if ((type == "paragraph" || type == "listItem") && textOut.isNotEmpty() && !textOut.endsWith("\n")) {
                        textOut.append("\n")
                        segmentsOut.add(RichSegment.Text("\n"))
                    }
                }
            }
        }
    }

    private fun extractMarks(obj: JsonObject): Set<String> {
        val arr = obj.getAsJsonArray("marks") ?: return emptySet()
        val set = mutableSetOf<String>()
        for (m in arr) {
            if (m.isJsonObject) {
                val t = m.asJsonObject.getStrSafe("type")
                if (!t.isNullOrBlank()) set.add(t)
            }
        }
        return set
    }

    private fun JsonObject.getStrSafe(key: String): String? {
        val el = get(key) ?: return null
        return if (el.isJsonPrimitive && !el.isJsonNull) el.asString.takeIf { it.isNotBlank() } else null
    }

    private fun JsonObject.getLongSafe(key: String): Long? {
        val el = get(key) ?: return null
        if (!el.isJsonPrimitive || el.isJsonNull) return null
        return try {
            el.asLong
        } catch (_: Exception) {
            el.asString.toLongOrNull()
        }
    }

    fun resolveImageUrlOrNull(src: String?): String? {
        if (src.isNullOrBlank()) return null
        return resolveImageUrl(src)
    }

    fun resolveImageUrl(src: String): String {
        val trimmed = src.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "https://otvet.mail.ru$trimmed"
            else -> "https://otvet.mail.ru/api/pictures/images/$trimmed"
        }
    }

    fun buildTipTapDoc(
        rawText: String,
        mention: MentionInfo? = null,
        uploadedImages: List<UploadedImageResult> = emptyList(),
        videoUrl: String? = null
    ): Map<String, Any> {
        val docContent = mutableListOf<Map<String, Any>>()
        val lines = rawText.split("\n")
        var mentionInserted = false

        fun makeMentionNode(m: MentionInfo): Map<String, Any> {
            val attrs = mutableMapOf<String, Any>(
                "id" to m.userId,
                "label" to m.label(),
                "username" to m.username.ifBlank { m.label() },
                "nick" to m.nick.ifBlank { m.label() }
            )
            if (!m.avatarUrl.isNullOrBlank()) {
                attrs["avatar"] = m.avatarUrl
            }
            return mapOf(
                "type" to "mention",
                "attrs" to attrs
            )
        }

        for ((idx, line) in lines.withIndex()) {
            val inlineNodes = mutableListOf<Map<String, Any>>()
            if (idx == 0 && mention != null && (mention.userId > 0 || mention.username.isNotBlank())) {
                // Ensure paragraph begins with a text node so server validation (V-004000) always sees text content
                inlineNodes.add(mapOf("type" to "text", "text" to " "))
                inlineNodes.add(makeMentionNode(mention))
                inlineNodes.add(mapOf("type" to "text", "text" to ", "))
                mentionInserted = true
            }

            if (line.isNotBlank()) {
                inlineNodes.addAll(parseInlineMarkdownNodes(line))
            }

            if (inlineNodes.isNotEmpty()) {
                docContent.add(
                    mapOf(
                        "type" to "paragraph",
                        "content" to inlineNodes,
                        "attrs" to mapOf("version" to "0.0.150")
                    )
                )
            }
        }

        if (!mentionInserted && mention != null && (mention.userId > 0 || mention.username.isNotBlank())) {
            docContent.add(
                0,
                mapOf(
                    "type" to "paragraph",
                    "content" to listOf(
                        mapOf("type" to "text", "text" to " "),
                        makeMentionNode(mention),
                        mapOf("type" to "text", "text" to " ")
                    ),
                    "attrs" to mapOf("version" to "0.0.150")
                )
            )
        }

        if (uploadedImages.isNotEmpty()) {
            val galleryItems = uploadedImages.mapNotNull { img ->
                val resolved = img.resolvedUrl() ?: return@mapNotNull null
                mapOf(
                    "src" to resolved,
                    "alt" to "",
                    "width" to (img.dimensions?.width?.takeIf { it > 0 } ?: 800),
                    "height" to (img.dimensions?.height?.takeIf { it > 0 } ?: 600)
                )
            }
            if (galleryItems.isNotEmpty()) {
                docContent.add(
                    mapOf(
                        "type" to "imageGallery",
                        "attrs" to mapOf(
                            "gallery" to galleryItems,
                            "version" to "0.0.150"
                        )
                    )
                )
            }
        }

        val cleanVideo = videoUrl?.trim().orEmpty()
        if (cleanVideo.isNotBlank()) {
            docContent.add(
                mapOf(
                    "type" to "paragraph",
                    "content" to listOf(
                        mapOf(
                            "type" to "text",
                            "text" to cleanVideo,
                            "marks" to listOf(
                                mapOf(
                                    "type" to "link",
                                    "attrs" to mapOf("href" to cleanVideo, "target" to "_blank")
                                )
                            )
                        )
                    ),
                    "attrs" to mapOf("version" to "0.0.150")
                )
            )
        }

        if (docContent.isEmpty()) {
            docContent.add(
                mapOf(
                    "type" to "paragraph",
                    "content" to listOf(mapOf("type" to "text", "text" to " ")),
                    "attrs" to mapOf("version" to "0.0.150")
                )
            )
        }

        return mapOf(
            "type" to "doc",
            "content" to docContent
        )
    }

    private fun parseInlineMarkdownNodes(line: String): List<Map<String, Any>> {
        val tokenRegex = Regex("""(\*\*[^*]+\*\*|\*[^*]+\*|~~[^~]+~~|`[^`]+`)""")
        val nodes = mutableListOf<Map<String, Any>>()
        var lastIdx = 0
        for (match in tokenRegex.findAll(line)) {
            if (match.range.first > lastIdx) {
                nodes.add(mapOf("type" to "text", "text" to line.substring(lastIdx, match.range.first)))
            }
            val token = match.value
            val (inner, markType) = when {
                token.startsWith("**") && token.endsWith("**") -> token.drop(2).dropLast(2) to "bold"
                token.startsWith("~~") && token.endsWith("~~") -> token.drop(2).dropLast(2) to "strike"
                token.startsWith("`") && token.endsWith("`") -> token.drop(1).dropLast(1) to "code"
                token.startsWith("*") && token.endsWith("*") -> token.drop(1).dropLast(1) to "italic"
                else -> token to null
            }
            if (markType != null && inner.isNotEmpty()) {
                nodes.add(
                    mapOf(
                        "type" to "text",
                        "text" to inner,
                        "marks" to listOf(mapOf("type" to markType))
                    )
                )
            } else {
                nodes.add(mapOf("type" to "text", "text" to token))
            }
            lastIdx = match.range.last + 1
        }
        if (lastIdx < line.length) {
            nodes.add(mapOf("type" to "text", "text" to line.substring(lastIdx)))
        }
        return nodes
    }

    fun formatRelativeTime(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "только что"
        return try {
            val parsed = try {
                OffsetDateTime.parse(isoDate, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant()
            } catch (_: Exception) {
                Instant.parse(isoDate)
            }
            val now = Instant.now()
            val seconds = Duration.between(parsed, now).seconds.coerceAtLeast(0L)
            when {
                seconds < 60 -> "только что"
                seconds < 3600 -> "${seconds / 60} мин"
                seconds < 86400 -> "${seconds / 3600} ч"
                seconds < 86400 * 7 -> "${seconds / 86400} дн"
                else -> {
                    val zone = ZoneId.systemDefault()
                    val dt = parsed.atZone(zone)
                    val curYear = ZonedDateTime.now(zone).year
                    if (dt.year == curYear) {
                        dt.format(DateTimeFormatter.ofPattern("d MMM", Locale("ru")))
                    } else {
                        dt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale("ru")))
                    }
                }
            }
        } catch (_: Exception) {
            isoDate.take(10)
        }
    }

    fun friendlyError(e: Throwable): String {
        val msg = (e.localizedMessage ?: e.message ?: "").lowercase()
        return when {
            msg.contains("unable to resolve host") || msg.contains("no address") ->
                "Нет подключения к интернету"
            msg.contains("timeout") ->
                "Сервер не ответил вовремя (таймаут)"
            msg.contains("connection closed") || msg.contains("eof") || msg.contains("reset") ->
                "Соединение разорвано (проверьте VPN или сеть)"
            msg.contains("ssl") || msg.contains("handshake") ->
                "Ошибка защищённого соединения (SSL)"
            else -> e.localizedMessage ?: "Ошибка сети"
        }
    }
}

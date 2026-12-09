package ru.otvet.client.data.parser

import com.google.gson.JsonElement
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

data class ParsedContent(
    val text: String,
    val images: List<String>
)

object ContentParser {

    fun parse(content: JsonElement?): ParsedContent {
        if (content == null || content.isJsonNull) {
            return ParsedContent("", emptyList())
        }
        val textBuilder = StringBuilder()
        val images = mutableListOf<String>()
        traverse(content, textBuilder, images)
        val cleaned = textBuilder.toString().trim().replace(Regex("\n{3,}"), "\n\n")
        return ParsedContent(cleaned, images)
    }

    private fun traverse(node: JsonElement, textOut: StringBuilder, imagesOut: MutableList<String>) {
        if (node.isJsonArray) {
            for (el in node.asJsonArray) {
                traverse(el, textOut, imagesOut)
            }
            return
        }
        if (!node.isJsonObject) return

        val obj = node.asJsonObject
        val type = obj.get("type")?.takeIf { !it.isJsonNull }?.asString ?: ""

        when (type) {
            "text" -> {
                val t = obj.get("text")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                textOut.append(t)
            }
            "hardBreak" -> {
                textOut.append("\n")
            }
            "imageGallery" -> {
                val gallery = obj.getAsJsonObject("attrs")?.getAsJsonArray("gallery")
                if (gallery != null) {
                    for (imgEl in gallery) {
                        val src = imgEl.asJsonObject?.get("src")?.takeIf { !it.isJsonNull }?.asString
                        if (!src.isNullOrBlank()) {
                            imagesOut.add(resolveImageUrl(src))
                        }
                    }
                }
            }
            "image" -> {
                val src = obj.getAsJsonObject("attrs")?.get("src")?.takeIf { !it.isJsonNull }?.asString
                if (!src.isNullOrBlank()) {
                    imagesOut.add(resolveImageUrl(src))
                }
            }
            "videoEmbed" -> {
                val info = obj.getAsJsonObject("attrs")?.getAsJsonObject("oEmbedInfo")
                val title = info?.get("title")?.takeIf { !it.isJsonNull }?.asString
                if (!title.isNullOrBlank()) {
                    if (textOut.isNotEmpty()) textOut.append("\n")
                    textOut.append("[Видео: $title]")
                }
            }
            else -> {
                val children = obj.get("content")
                if (children != null && !children.isJsonNull) {
                    traverse(children, textOut, imagesOut)
                    if (type == "paragraph" && textOut.isNotEmpty() && !textOut.endsWith("\n")) {
                        textOut.append("\n")
                    }
                }
            }
        }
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

    fun buildTipTapDoc(plainText: String): Map<String, Any> {
        val lines = plainText.split("\n").filter { it.isNotBlank() }
        val paragraphs = if (lines.isEmpty()) {
            listOf(
                mapOf(
                    "type" to "paragraph",
                    "attrs" to mapOf("version" to "0.0.150")
                )
            )
        } else {
            lines.map { line ->
                mapOf(
                    "type" to "paragraph",
                    "content" to listOf(
                        mapOf("type" to "text", "text" to line)
                    ),
                    "attrs" to mapOf("version" to "0.0.150")
                )
            }
        }
        return mapOf(
            "type" to "doc",
            "content" to paragraphs
        )
    }

    fun formatRelativeTime(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "только что"
        return try {
            val parsed = OffsetDateTime.parse(isoDate, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant()
            val diff = Duration.between(parsed, Instant.now())
            val seconds = diff.seconds
            when {
                seconds < 60 -> "только что"
                seconds < 3600 -> "${seconds / 60}мин"
                seconds < 86400 -> "${seconds / 3600}ч"
                seconds < 86400 * 7 -> "${seconds / 86400}дн"
                else -> isoDate.take(10)
            }
        } catch (_: Exception) {
            isoDate.take(10)
        }
    }
}

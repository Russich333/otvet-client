package ru.otvet.client.data.network

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import ru.otvet.client.data.model.AuthorItem

data class BlockedUser(
    val id: Long = 0L,
    val username: String = "",
    val nick: String = "",
    val blockedAt: Long = System.currentTimeMillis()
) {
    fun displayLabel(): String {
        val n = nick.trim()
        val u = username.trim()
        return when {
            n.isNotEmpty() && u.isNotEmpty() && !n.equals(u, ignoreCase = true) -> "$n (@$u)"
            u.isNotEmpty() -> "@$u"
            n.isNotEmpty() -> n
            id > 0 -> "user_$id"
            else -> "Неизвестный"
        }
    }
}

object BlocklistManager {
    private const val PREFS_NAME = "otvet_blocklist_prefs"
    private const val KEY_LIST = "blocked_users_json"

    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private val prettyGson = GsonBuilder().setPrettyPrinting().create()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getAll(): List<BlockedUser> {
        if (!::prefs.isInitialized) return emptyList()
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<BlockedUser>>() {}.type
            gson.fromJson<List<BlockedUser>>(raw, type).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAll(list: List<BlockedUser>) {
        if (!::prefs.isInitialized) return
        prefs.edit().putString(KEY_LIST, gson.toJson(list)).apply()
    }

    fun matches(list: List<BlockedUser>, author: AuthorItem?): Boolean {
        if (author == null || list.isEmpty()) return false
        val id = author.id
        val unameNorm = author.username?.trim()?.removePrefix("@")?.lowercase().orEmpty()
        val nickNorm = author.nick?.trim()?.lowercase().orEmpty()

        return list.any { b ->
            val bUname = b.username.trim().removePrefix("@").lowercase()
            val bNick = b.nick.trim().lowercase()
            when {
                id > 0 && b.id > 0 && id == b.id -> true
                unameNorm.isNotEmpty() && bUname.isNotEmpty() && unameNorm == bUname -> true
                b.id == 0L && bUname.isEmpty() && bNick.isNotEmpty() &&
                    (bNick == nickNorm || bNick == unameNorm) -> true
                else -> false
            }
        }
    }

    fun block(author: AuthorItem): List<BlockedUser> {
        val current = getAll().toMutableList()
        val cleanUname = author.username?.trim()?.removePrefix("@").orEmpty()
        val cleanNick = author.nick?.trim().orEmpty()
        val exists = current.any { b ->
            (author.id > 0 && b.id == author.id) ||
                (cleanUname.isNotEmpty() && b.username.equals(cleanUname, ignoreCase = true)) ||
                (author.id == 0L && cleanUname.isEmpty() && cleanNick.isNotEmpty() && b.nick.equals(cleanNick, ignoreCase = true))
        }
        if (!exists) {
            current.add(
                0,
                BlockedUser(
                    id = author.id,
                    username = cleanUname,
                    nick = cleanNick.ifBlank { author.displayName() },
                    blockedAt = System.currentTimeMillis()
                )
            )
            saveAll(current)
        }
        return current
    }

    fun blockManual(identifier: String): List<BlockedUser> {
        val clean = identifier.trim().removePrefix("@")
        if (clean.isEmpty()) return getAll()
        val asId = clean.toLongOrNull()
        val author = if (asId != null && asId > 0) {
            AuthorItem(id = asId, username = "", nick = "user_$asId")
        } else {
            AuthorItem(id = 0L, username = clean, nick = clean)
        }
        return block(author)
    }

    fun unblock(user: BlockedUser): List<BlockedUser> {
        val updated = getAll().filterNot { b ->
            (user.id > 0 && b.id == user.id) ||
                (user.username.isNotBlank() && b.username.equals(user.username, ignoreCase = true)) ||
                (b.id == user.id && b.username == user.username && b.nick == user.nick)
        }
        saveAll(updated)
        return updated
    }

    fun unblockAuthor(author: AuthorItem): List<BlockedUser> {
        val cleanUname = author.username?.trim()?.removePrefix("@").orEmpty()
        val cleanNick = author.nick?.trim().orEmpty()
        val updated = getAll().filterNot { b ->
            (author.id > 0 && b.id == author.id) ||
                (cleanUname.isNotEmpty() && b.username.equals(cleanUname, ignoreCase = true)) ||
                (b.id == 0L && b.username.isBlank() && cleanNick.isNotEmpty() && b.nick.equals(cleanNick, ignoreCase = true))
        }
        saveAll(updated)
        return updated
    }

    fun clearAll(): List<BlockedUser> {
        saveAll(emptyList())
        return emptyList()
    }

    fun exportJson(): String {
        val payload = mapOf(
            "version" to 1,
            "exported_at" to System.currentTimeMillis(),
            "blocked_users" to getAll()
        )
        return prettyGson.toJson(payload)
    }

    fun importFromText(raw: String): Pair<Int, List<BlockedUser>> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return 0 to getAll()

        val parsed = mutableListOf<BlockedUser>()
        var jsonHandled = false
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            try {
                val root = JsonParser.parseString(trimmed)
                val arr = when {
                    root.isJsonArray -> root.asJsonArray
                    root.isJsonObject -> {
                        val obj = root.asJsonObject
                        obj.getAsJsonArray("blocked_users")
                            ?: obj.getAsJsonArray("users")
                            ?: obj.getAsJsonArray("items")
                    }
                    else -> null
                }
                if (arr != null) {
                    jsonHandled = true
                    for (el in arr) {
                        when {
                            el.isJsonPrimitive -> {
                                val s = el.asString.trim().removePrefix("@")
                                if (s.isNotEmpty()) {
                                    val asId = s.toLongOrNull() ?: 0L
                                    parsed.add(
                                        BlockedUser(
                                            id = asId,
                                            username = if (asId > 0) "" else s,
                                            nick = if (asId > 0) "user_$asId" else s
                                        )
                                    )
                                }
                            }
                            el.isJsonObject -> {
                                val o = el.asJsonObject
                                val id = o.get("id")?.takeIf { !it.isJsonNull }?.asLong ?: 0L
                                val uname = o.get("username")?.takeIf { !it.isJsonNull }?.asString?.trim()?.removePrefix("@").orEmpty()
                                val nick = o.get("nick")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                                val ts = o.get("blockedAt")?.takeIf { !it.isJsonNull }?.asLong
                                    ?: o.get("blocked_at")?.takeIf { !it.isJsonNull }?.asLong
                                    ?: System.currentTimeMillis()
                                if (id > 0 || uname.isNotEmpty() || nick.isNotEmpty()) {
                                    parsed.add(BlockedUser(id = id, username = uname, nick = nick, blockedAt = ts))
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        if (!jsonHandled) {
            trimmed.split("\n", "\r", ",", ";")
                .map { it.trim().removePrefix("@") }
                .filter { it.isNotEmpty() }
                .forEach { token ->
                    val asId = token.toLongOrNull() ?: 0L
                    parsed.add(
                        BlockedUser(
                            id = asId,
                            username = if (asId > 0) "" else token,
                            nick = if (asId > 0) "user_$asId" else token
                        )
                    )
                }
        }

        val current = getAll().toMutableList()
        var added = 0
        for (item in parsed) {
            val dup = current.any { b ->
                (item.id > 0 && b.id == item.id) ||
                    (item.username.isNotBlank() && b.username.equals(item.username, ignoreCase = true)) ||
                    (item.id == 0L && item.username.isBlank() && item.nick.isNotBlank() && b.nick.equals(item.nick, ignoreCase = true))
            }
            if (!dup) {
                current.add(0, item)
                added++
            }
        }
        if (added > 0) saveAll(current)
        return added to current
    }
}

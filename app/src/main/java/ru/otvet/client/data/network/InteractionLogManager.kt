package ru.otvet.client.data.network

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class InteractionEntry(
    val id: String,
    val otherUserId: Long = 0L,
    val otherUsername: String = "",
    val otherNick: String = "",
    val topicId: Long = 0L,
    val topicTitle: String = "",
    val text: String = "",
    val isMine: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis(),
    val source: String = "local"
)

object InteractionLogManager {
    private const val PREFS_NAME = "otvet_interactions_prefs"
    private const val KEY_ENTRIES = "entries_json"
    private const val MAX_ENTRIES = 500

    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private val listType = object : TypeToken<List<InteractionEntry>>() {}.type

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun loadAll(): MutableList<InteractionEntry> {
        if (!::prefs.isInitialized) return mutableListOf()
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return mutableListOf()
        return try {
            val parsed: List<InteractionEntry>? = gson.fromJson(raw, listType)
            parsed?.toMutableList() ?: mutableListOf()
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    private fun saveAll(list: List<InteractionEntry>) {
        if (!::prefs.isInitialized) return
        val trimmed = list.sortedByDescending { it.timestampMs }.take(MAX_ENTRIES)
        prefs.edit().putString(KEY_ENTRIES, gson.toJson(trimmed)).apply()
    }

    fun record(entry: InteractionEntry) {
        if (entry.topicId <= 0L) return
        if (entry.otherUserId <= 0L && entry.otherUsername.isBlank()) return
        val all = loadAll()
        val dedupKey = "${entry.topicId}_${entry.isMine}_${entry.text.trim().take(60)}"
        val exists = all.any {
            it.id == entry.id ||
                "${it.topicId}_${it.isMine}_${it.text.trim().take(60)}" == dedupKey
        }
        if (exists) return
        all.add(0, entry)
        saveAll(all)
    }

    fun getForUser(userId: Long, username: String): List<InteractionEntry> {
        val cleanUname = username.trim().removePrefix("@")
        return loadAll().filter { item ->
            (userId > 0L && item.otherUserId == userId) ||
                (cleanUname.isNotBlank() && item.otherUsername.equals(cleanUname, ignoreCase = true))
        }.sortedByDescending { it.timestampMs }
    }
}

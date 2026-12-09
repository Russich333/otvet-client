package ru.otvet.client.data.network

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import java.util.UUID

object SessionManager {
    private const val PREFS_NAME = "otvet_session_prefs"
    private const val KEY_COOKIE = "cookie_header"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USERNAME = "username"
    private const val KEY_NICK = "nick"
    private const val KEY_AVATAR = "avatar_url"
    private const val KEY_LEVEL = "user_level"
    private const val KEY_COMPACT_MODE = "compact_mode"
    private const val KEY_LVID = "mt_lvid"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LVID, null).isNullOrBlank()) {
            val generated = UUID.randomUUID().toString().replace("-", "")
            prefs.edit().putString(KEY_LVID, generated).apply()
        }
    }

    fun getLvid(): String = prefs.getString(KEY_LVID, "14f9c113c3a2d58bc299b15e7fed1875") ?: "14f9c113c3a2d58bc299b15e7fed1875"

    fun syncCookiesFromWebView(): String {
        val cookieMap = linkedMapOf<String, String>()
        val saved = prefs.getString(KEY_COOKIE, "").orEmpty()
        parseCookieString(saved, cookieMap)

        val urls = listOf(
            "https://otvet.mail.ru",
            "https://otvet.mail.ru/",
            "https://mail.ru",
            "https://auth.mail.ru"
        )
        for (url in urls) {
            val raw = try {
                CookieManager.getInstance().getCookie(url)
            } catch (_: Exception) {
                null
            }
            if (!raw.isNullOrBlank()) {
                parseCookieString(raw, cookieMap)
            }
        }

        val merged = cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
        if (merged.isNotBlank()) {
            prefs.edit().putString(KEY_COOKIE, merged).apply()
        }
        return merged
    }

    private fun parseCookieString(raw: String, out: MutableMap<String, String>) {
        raw.split(";").forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim()
                val v = part.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    out[k] = v
                }
            }
        }
    }

    fun getCookie(): String {
        val merged = syncCookiesFromWebView()
        return merged.ifBlank { prefs.getString(KEY_COOKIE, "") ?: "" }
    }

    fun isLoggedIn(): Boolean {
        if (getUserId() > 0 || getUsername().isNotBlank()) return true
        val cookie = getCookie()
        return cookie.contains("Mpop=") || cookie.contains("sdc=") || cookie.contains("t=") || cookie.contains("vk")
    }

    fun saveUserInfo(
        userId: Long = 0L,
        username: String? = null,
        nick: String? = null,
        avatarUrl: String? = null,
        level: Int? = null
    ) {
        val ed = prefs.edit()
        if (userId > 0) ed.putLong(KEY_USER_ID, userId)
        if (!username.isNullOrBlank()) ed.putString(KEY_USERNAME, username.trim())
        if (!nick.isNullOrBlank()) ed.putString(KEY_NICK, nick.trim())
        if (!avatarUrl.isNullOrBlank()) ed.putString(KEY_AVATAR, avatarUrl.trim())
        if (level != null && level >= 0) ed.putInt(KEY_LEVEL, level)
        ed.apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, 0L)
    fun getUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""
    fun getNick(): String = prefs.getString(KEY_NICK, "") ?: ""
    fun getAvatarUrl(): String = prefs.getString(KEY_AVATAR, "") ?: ""
    fun getLevel(): Int = prefs.getInt(KEY_LEVEL, 0)

    fun isCompactMode(): Boolean = prefs.getBoolean(KEY_COMPACT_MODE, false)

    fun setCompactMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_MODE, enabled).apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_COOKIE)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_NICK)
            .remove(KEY_AVATAR)
            .remove(KEY_LEVEL)
            .apply()
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }
}

package ru.otvet.client.data.network

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager

object SessionManager {
    private const val PREFS_NAME = "otvet_session_prefs"
    private const val KEY_COOKIE = "cookie_header"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_COMPACT_MODE = "compact_mode"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveCookie(cookie: String) {
        if (cookie.isNotBlank()) {
            prefs.edit().putString(KEY_COOKIE, cookie).apply()
        }
    }

    fun getCookie(): String {
        val webCookie = try {
            CookieManager.getInstance().getCookie("https://otvet.mail.ru")
        } catch (_: Exception) {
            null
        }
        if (!webCookie.isNullOrBlank()) {
            saveCookie(webCookie)
            return webCookie
        }
        return prefs.getString(KEY_COOKIE, "") ?: ""
    }

    fun isLoggedIn(): Boolean {
        val cookie = getCookie()
        return cookie.contains("Mpop=") || cookie.contains("sdc=") || cookie.contains("t=") || cookie.contains("vk")
    }

    fun saveUserId(userId: Long) {
        if (userId > 0) {
            prefs.edit().putLong(KEY_USER_ID, userId).apply()
        }
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, 0L)

    fun isCompactMode(): Boolean = prefs.getBoolean(KEY_COMPACT_MODE, false)

    fun setCompactMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPACT_MODE, enabled).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_COOKIE).remove(KEY_USER_ID).apply()
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }
}

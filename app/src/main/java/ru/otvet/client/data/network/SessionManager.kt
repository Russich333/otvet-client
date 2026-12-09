package ru.otvet.client.data.network

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import java.util.UUID

object SessionManager {
    private const val PREFS_NAME = "otvet_session_prefs"
    private const val KEY_COOKIE = "cookie_header"
    private const val KEY_AUTH = "auth_header"
    private const val KEY_CSRF = "csrf_header"
    private const val KEY_UA = "user_agent_header"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USERNAME = "username"
    private const val KEY_NICK = "nick"
    private const val KEY_AVATAR = "avatar_url"
    private const val KEY_LEVEL = "user_level"
    private const val KEY_COMPACT_MODE = "compact_mode"
    private const val KEY_LVID = "mt_lvid"

    private const val DEFAULT_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LVID, null).isNullOrBlank()) {
            val generated = UUID.randomUUID().toString().replace("-", "")
            prefs.edit().putString(KEY_LVID, generated).apply()
        }
    }

    fun getLvid(): String =
        prefs.getString(KEY_LVID, "14f9c113c3a2d58bc299b15e7fed1875")
            ?: "14f9c113c3a2d58bc299b15e7fed1875"

    fun getAuthorization(): String = prefs.getString(KEY_AUTH, "") ?: ""

    fun getCsrfToken(): String = prefs.getString(KEY_CSRF, "") ?: ""

    fun getUserAgent(): String =
        prefs.getString(KEY_UA, DEFAULT_UA)?.takeIf { it.isNotBlank() } ?: DEFAULT_UA

    fun syncCookiesFromWebView(): String {
        return getCookie()
    }

    fun saveManualSession(rawInput: String, username: String) {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }

        val trimmed = rawInput.trim()
        var extractedCookie = ""
        var extractedAuth = ""
        var extractedCsrf = ""
        var extractedLvid = ""
        var extractedUa = ""

        if (trimmed.startsWith("curl ", ignoreCase = true) || trimmed.startsWith("curl\t", ignoreCase = true)) {
            val normalized = trimmed
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("^\n", " ")
                .replace("\\\n", " ")
                .replace("\n", " ")

            val isCmd = !normalized.contains(" -H '") && !normalized.contains(" -b '") &&
                (normalized.contains(" -H \"") || normalized.contains(" -b \""))

            val unescaped = if (isCmd) {
                normalized.replace("^\"", "\"").replace("^&", "&").replace("^%", "%").replace("^|", "|").replace("^^", "^")
            } else {
                normalized
            }

            val cookieRegex = if (isCmd) {
                Regex("(?:^|\\s)(?:-b|--cookie)\\s+\"([^\"]+)\"")
            } else {
                Regex("(?:^|\\s)(?:-b|--cookie)\\s+'([^']+)'")
            }
            cookieRegex.find(unescaped)?.let { m ->
                extractedCookie = m.groupValues[1]
            }

            val headerRegex = if (isCmd) {
                Regex("(?:^|\\s)(?:-H|--header)\\s+\"([^\"]+)\"")
            } else {
                Regex("(?:^|\\s)(?:-H|--header)\\s+'([^']+)'")
            }
            headerRegex.findAll(unescaped).forEach { m ->
                val headerLine = m.groupValues[1]
                val colon = headerLine.indexOf(':')
                if (colon > 0) {
                    val name = headerLine.substring(0, colon).trim().lowercase()
                    val value = headerLine.substring(colon + 1).trim()
                    when (name) {
                        "cookie" -> if (value.isNotBlank()) extractedCookie = value
                        "authorization" -> if (value.isNotBlank()) extractedAuth = value
                        "x-csrf-token", "csrf-token", "x-xsrf-token" -> if (value.isNotBlank()) extractedCsrf = value
                        "mt-lvid" -> if (value.isNotBlank()) extractedLvid = value
                        "user-agent" -> if (value.isNotBlank()) extractedUa = value
                    }
                }
            }
        } else {
            // Support pasting raw headers block or single Cookie line
            val lines = trimmed.lines()
            val foundHeaderLines = lines.any {
                val low = it.trim().lowercase()
                low.startsWith("cookie:") || low.startsWith("authorization:") || low.startsWith("user-agent:")
            }
            if (foundHeaderLines) {
                for (line in lines) {
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val name = line.substring(0, colon).trim().lowercase()
                        val value = line.substring(colon + 1).trim()
                        when (name) {
                            "cookie" -> if (value.isNotBlank()) extractedCookie = value
                            "authorization" -> if (value.isNotBlank()) extractedAuth = value
                            "x-csrf-token", "csrf-token", "x-xsrf-token" -> if (value.isNotBlank()) extractedCsrf = value
                            "mt-lvid" -> if (value.isNotBlank()) extractedLvid = value
                            "user-agent" -> if (value.isNotBlank()) extractedUa = value
                        }
                    }
                }
            } else {
                var cleaned = trimmed
                    .replace("\r", " ")
                    .replace("\n", " ")
                    .trim()
                if (cleaned.startsWith("cookie:", ignoreCase = true)) {
                    cleaned = cleaned.substring(7).trim()
                } else if (cleaned.startsWith("cookie", ignoreCase = true) && cleaned.length > 6 && cleaned[6].isWhitespace()) {
                    cleaned = cleaned.substring(6).trim()
                }
                extractedCookie = cleaned
            }
        }

        val cookiePairs = extractedCookie.split(";")
            .map { it.trim() }
            .filter { it.contains("=") && !it.startsWith("_ga") && !it.startsWith("_ym") }

        val finalCookie = cookiePairs.joinToString("; ").ifBlank { extractedCookie.trim() }

        if (extractedLvid.isBlank()) {
            cookiePairs.firstOrNull { it.startsWith("tmr_lvid=") }?.let {
                extractedLvid = it.substringAfter("=").trim()
            }
        }

        val ed = prefs.edit()
            .putString(KEY_COOKIE, finalCookie)
            .putString(KEY_AUTH, extractedAuth)
            .putString(KEY_CSRF, extractedCsrf)
        if (extractedLvid.isNotBlank()) ed.putString(KEY_LVID, extractedLvid)
        if (extractedUa.isNotBlank()) ed.putString(KEY_UA, extractedUa)
        ed.apply()

        if (username.isNotBlank()) {
            saveUserInfo(username = username.removePrefix("@").trim())
        }
    }

    fun getCookie(): String {
        return prefs.getString(KEY_COOKIE, "") ?: ""
    }

    fun hasValidAuthTokens(): Boolean {
        val cookie = getCookie()
        val auth = getAuthorization()
        return auth.isNotBlank() ||
            cookie.contains("Mpop=") ||
            cookie.contains("sdc=") ||
            cookie.contains("t=") ||
            cookie.contains("mc=")
    }

    fun isLoggedIn(): Boolean {
        if (getUserId() > 0 || getUsername().isNotBlank()) return true
        return hasValidAuthTokens()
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
            .remove(KEY_AUTH)
            .remove(KEY_CSRF)
            .remove(KEY_UA)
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

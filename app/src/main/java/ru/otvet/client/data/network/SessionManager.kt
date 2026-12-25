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
    private const val KEY_WEBVIEW_AUTH = "webview_auth_enabled"
    private const val KEY_LAST_TOKEN_REFRESH = "last_token_refresh_ms"
    private const val KEY_FONT_SCALE = "font_scale_multiplier"
    private const val KEY_SEARCH_HISTORY = "search_history_json"
    private const val KEY_DRAFT_Q_TITLE = "draft_q_title"
    private const val KEY_DRAFT_Q_BODY = "draft_q_body"
    private const val KEY_DRAFT_Q_TAGS = "draft_q_tags"
    private const val KEY_DRAFT_Q_SPACE = "draft_q_space"
    private const val KEY_DRAFT_ANS_PREFIX = "draft_ans_"

    const val CLEAN_MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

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
        prefs.getString(KEY_UA, CLEAN_MOBILE_UA)?.takeIf { it.isNotBlank() } ?: CLEAN_MOBILE_UA

    fun isWebViewAuthEnabled(): Boolean = prefs.getBoolean(KEY_WEBVIEW_AUTH, false)

    fun collectAllDomainCookies(): String {
        val cm = try {
            CookieManager.getInstance()
        } catch (_: Exception) {
            return ""
        }
        val urls = listOf(
            "https://otvet.mail.ru/",
            "https://mail.ru/",
            "https://account.mail.ru/",
            "https://auth.mail.ru/",
            "https://id.vk.com/"
        )
        val merged = linkedMapOf<String, String>()
        for (u in urls) {
            val raw = try {
                cm.getCookie(u).orEmpty()
            } catch (_: Exception) {
                ""
            }
            if (raw.isNotBlank()) {
                raw.split(";").forEach { pair ->
                    val trimmed = pair.trim()
                    val eq = trimmed.indexOf('=')
                    if (eq > 0) {
                        val k = trimmed.substring(0, eq).trim()
                        val v = trimmed.substring(eq + 1).trim()
                        if (k.isNotEmpty() && !k.startsWith("_ga") && !k.startsWith("_ym")) {
                            merged[k] = v
                        }
                    }
                }
            }
        }
        return merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    fun syncCookiesFromWebView(): String {
        val merged = collectAllDomainCookies()
        if (merged.isNotBlank()) {
            val currentMap = linkedMapOf<String, String>()
            getCookie().split(";").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    currentMap[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
                }
            }
            merged.split(";").forEach { pair ->
                val eq = pair.indexOf('=')
                if (eq > 0) {
                    currentMap[pair.substring(0, eq).trim()] = pair.substring(eq + 1).trim()
                }
            }
            val combined = currentMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
            val ed = prefs.edit().putString(KEY_COOKIE, combined)
            currentMap["tmr_lvid"]?.takeIf { it.isNotBlank() }?.let {
                ed.putString(KEY_LVID, it)
            }
            ed.apply()
        }
        return getCookie()
    }

    fun saveCapturedWebAuth(
        authorization: String? = null,
        csrfToken: String? = null,
        extraCookie: String? = null,
        lvid: String? = null,
        markWebViewEnabled: Boolean = true
    ) {
        try {
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
        val webCookies = collectAllDomainCookies()
        val combinedCookie = listOf(getCookie(), extraCookie.orEmpty(), webCookies)
            .filter { it.isNotBlank() }
            .flatMap { it.split(";") }
            .map { it.trim() }
            .filter { it.contains("=") && !it.startsWith("_ga") && !it.startsWith("_ym") }
            .associate {
                val eq = it.indexOf('=')
                it.substring(0, eq).trim() to it.substring(eq + 1).trim()
            }
            .entries
            .joinToString("; ") { "${it.key}=${it.value}" }

        val ed = prefs.edit()
        if (combinedCookie.isNotBlank()) ed.putString(KEY_COOKIE, combinedCookie)
        if (!authorization.isNullOrBlank()) ed.putString(KEY_AUTH, authorization.trim())
        if (!csrfToken.isNullOrBlank()) ed.putString(KEY_CSRF, csrfToken.trim())
        if (!lvid.isNullOrBlank()) ed.putString(KEY_LVID, lvid.trim())
        if (markWebViewEnabled) {
            ed.putBoolean(KEY_WEBVIEW_AUTH, true)
            ed.putString(KEY_UA, CLEAN_MOBILE_UA)
            ed.putLong(KEY_LAST_TOKEN_REFRESH, System.currentTimeMillis())
        }
        ed.apply()
    }

    fun saveManualSession(rawInput: String, username: String) {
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
            .putBoolean(KEY_WEBVIEW_AUTH, false)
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
            .putBoolean(KEY_WEBVIEW_AUTH, false)
            .apply()
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        } catch (_: Exception) {
        }
    }

    fun getFontScale(): Float = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.9f, 1.2f)

    fun setFontScale(scale: Float) {
        prefs.edit().putFloat(KEY_FONT_SCALE, scale.coerceIn(0.9f, 1.2f)).apply()
    }

    fun getSearchHistory(): List<String> {
        val raw = prefs.getString(KEY_SEARCH_HISTORY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("\u001F").map { it.trim() }.filter { it.isNotBlank() }
    }

    fun addSearchHistory(query: String): List<String> {
        val clean = query.trim()
        if (clean.isBlank()) return getSearchHistory()
        val list = getSearchHistory().toMutableList()
        list.removeAll { it.equals(clean, ignoreCase = true) }
        list.add(0, clean)
        val trimmed = list.take(12)
        prefs.edit().putString(KEY_SEARCH_HISTORY, trimmed.joinToString("\u001F")).apply()
        return trimmed
    }

    fun removeSearchHistory(query: String): List<String> {
        val list = getSearchHistory().filterNot { it.equals(query, ignoreCase = true) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, list.joinToString("\u001F")).apply()
        return list
    }

    fun clearSearchHistory() {
        prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    fun saveAnswerDraft(topicId: Long, text: String) {
        val key = "$KEY_DRAFT_ANS_PREFIX$topicId"
        if (text.isBlank()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, text).apply()
        }
    }

    fun getAnswerDraft(topicId: Long): String {
        return prefs.getString("$KEY_DRAFT_ANS_PREFIX$topicId", "") ?: ""
    }

    fun clearAnswerDraft(topicId: Long) {
        prefs.edit().remove("$KEY_DRAFT_ANS_PREFIX$topicId").apply()
    }

    fun saveQuestionDraft(title: String, body: String, tags: String, spaceId: Int) {
        prefs.edit()
            .putString(KEY_DRAFT_Q_TITLE, title)
            .putString(KEY_DRAFT_Q_BODY, body)
            .putString(KEY_DRAFT_Q_TAGS, tags)
            .putInt(KEY_DRAFT_Q_SPACE, spaceId)
            .apply()
    }

    fun getQuestionDraftTitle(): String = prefs.getString(KEY_DRAFT_Q_TITLE, "") ?: ""
    fun getQuestionDraftBody(): String = prefs.getString(KEY_DRAFT_Q_BODY, "") ?: ""
    fun getQuestionDraftTags(): String = prefs.getString(KEY_DRAFT_Q_TAGS, "") ?: ""
    fun getQuestionDraftSpaceId(): Int = prefs.getInt(KEY_DRAFT_Q_SPACE, 1)

    fun clearQuestionDraft() {
        prefs.edit()
            .remove(KEY_DRAFT_Q_TITLE)
            .remove(KEY_DRAFT_Q_BODY)
            .remove(KEY_DRAFT_Q_TAGS)
            .remove(KEY_DRAFT_Q_SPACE)
            .apply()
    }

    fun getLastTokenRefreshAt(): Long = prefs.getLong(KEY_LAST_TOKEN_REFRESH, 0L)

    fun isProactiveRefreshDue(maxAgeMinutes: Long = 25L): Boolean {
        if (!isWebViewAuthEnabled()) return false
        val last = getLastTokenRefreshAt()
        if (last <= 0L) return true
        return (System.currentTimeMillis() - last) >= maxAgeMinutes * 60_000L
    }
}

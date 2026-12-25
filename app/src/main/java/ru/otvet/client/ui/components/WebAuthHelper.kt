package ru.otvet.client.ui.components

import android.annotation.SuppressLint
import android.os.Message
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.json.JSONObject
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.ui.theme.*

private const val TOKEN_CAPTURE_JS = """
(function() {
  if (window.__otvetHookInstalled) return;
  window.__otvetHookInstalled = true;

  function report(auth, csrf, lvid, bodyText) {
    try {
      if (window.OtvetBridge) {
        window.OtvetBridge.onCaptured(
          auth || '',
          csrf || '',
          lvid || '',
          document.cookie || '',
          bodyText || ''
        );
      }
    } catch (e) {}
  }

  function scanStorage() {
    try {
      var foundAuth = '';
      for (var i = 0; i < localStorage.length; i++) {
        var k = localStorage.key(i);
        var v = localStorage.getItem(k) || '';
        if (k && (k.toLowerCase().indexOf('token') !== -1 || k.toLowerCase().indexOf('auth') !== -1)) {
          if (v.indexOf('Bearer ') === 0) {
            foundAuth = v;
          } else if (v.length > 25 && v.length < 1500 && v.indexOf('{') === -1 && v.indexOf(' ') === -1) {
            if (k.toLowerCase().indexOf('access') !== -1) foundAuth = 'Bearer ' + v;
          } else if (v.indexOf('access_token') !== -1) {
            try {
              var obj = JSON.parse(v);
              if (obj && obj.access_token) foundAuth = 'Bearer ' + obj.access_token;
            } catch (err) {}
          }
        }
      }
      if (foundAuth) report(foundAuth, '', '', '');
    } catch (e) {}
  }

  var origFetch = window.fetch;
  if (origFetch) {
    window.fetch = function(input, init) {
      var auth = '', csrf = '', lvid = '';
      try {
        var hdrs = (init && init.headers) || (input && input.headers);
        if (hdrs) {
          if (typeof hdrs.forEach === 'function') {
            hdrs.forEach(function(val, key) {
              var lk = String(key).toLowerCase();
              if (lk === 'authorization') auth = val;
              if (lk === 'x-csrf-token' || lk === 'csrf-token') csrf = val;
              if (lk === 'mt-lvid') lvid = val;
            });
          } else {
            for (var k in hdrs) {
              var lk2 = String(k).toLowerCase();
              if (lk2 === 'authorization') auth = hdrs[k];
              if (lk2 === 'x-csrf-token' || lk2 === 'csrf-token') csrf = hdrs[k];
              if (lk2 === 'mt-lvid') lvid = hdrs[k];
            }
          }
        }
      } catch (e) {}
      if (auth || csrf || lvid) report(auth, csrf, lvid, '');
      return origFetch.apply(this, arguments).then(function(resp) {
        try {
          var u = typeof input === 'string' ? input : (input && input.url) || '';
          if (u.indexOf('/api/auth/') !== -1 || u.indexOf('/api/notificator/') !== -1) {
            resp.clone().text().then(function(txt) {
              report(auth, csrf, lvid, txt);
            }).catch(function(){});
          }
        } catch (e) {}
        return resp;
      });
    };
  }

  var origOpen = XMLHttpRequest.prototype.open;
  var origSetHeader = XMLHttpRequest.prototype.setRequestHeader;
  XMLHttpRequest.prototype.open = function(method, url) {
    this.__reqUrl = url;
    this.__reqHeaders = {};
    return origOpen.apply(this, arguments);
  };
  XMLHttpRequest.prototype.setRequestHeader = function(name, value) {
    if (this.__reqHeaders) {
      this.__reqHeaders[String(name).toLowerCase()] = value;
    }
    return origSetHeader.apply(this, arguments);
  };
  var origSend = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.send = function() {
    var h = this.__reqHeaders || {};
    var auth = h['authorization'] || '';
    var csrf = h['x-csrf-token'] || h['csrf-token'] || '';
    var lvid = h['mt-lvid'] || '';
    if (auth || csrf || lvid) report(auth, csrf, lvid, '');
    return origSend.apply(this, arguments);
  };

  setInterval(scanStorage, 1200);
  scanStorage();
})();
"""

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VkIdWebLoginScreen(
    onSuccess: (userId: Long, username: String, avatar: String, nick: String) -> Unit,
    onCancel: () -> Unit
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember { mutableStateOf("https://otvet.mail.ru/") }
    var statusHint by remember { mutableStateOf("Нажмите «Войти» на сайте и выберите VK ID") }
    var finished by remember { mutableStateOf(false) }

    fun handleCaptured(auth: String, csrf: String, lvid: String, docCookie: String, bodyJson: String) {
        if (finished) return
        SessionManager.saveCapturedWebAuth(
            authorization = auth.takeIf { it.isNotBlank() },
            csrfToken = csrf.takeIf { it.isNotBlank() },
            extraCookie = docCookie.takeIf { it.isNotBlank() },
            lvid = lvid.takeIf { it.isNotBlank() },
            markWebViewEnabled = true
        )

        var detectedId = 0L
        var detectedUser = ""
        var detectedNick = ""
        var detectedAvatar = ""

        if (bodyJson.isNotBlank() && bodyJson.trimStart().startsWith("{")) {
            try {
                val root = JSONObject(bodyJson)
                val obj = root.optJSONObject("result") ?: root
                val uid = obj.optLong("id", 0L)
                val uname = obj.optString("username", "")
                if (uid > 0 && uname.isNotBlank()) {
                    detectedId = uid
                    detectedUser = uname
                    detectedNick = obj.optString("nick", "")
                    detectedAvatar = obj.optString("avatar", "")
                }
            } catch (_: Exception) {
            }
        }

        val allCookies = SessionManager.getCookie()
        val hasRealSession = auth.isNotBlank() ||
            allCookies.contains("Mpop=") ||
            allCookies.contains("sdc=") ||
            detectedId > 0

        if (hasRealSession && (detectedId > 0 || auth.isNotBlank() || allCookies.contains("Mpop="))) {
            finished = true
            SessionManager.saveUserInfo(
                userId = detectedId,
                username = detectedUser.ifBlank { null },
                nick = detectedNick.ifBlank { null },
                avatarUrl = detectedAvatar.ifBlank { null }
            )
            onSuccess(detectedId, detectedUser, detectedAvatar, detectedNick)
        }
    }

    Scaffold(
        containerColor = BgDark,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Отмена",
                            tint = TextPrimary
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Вход через VK ID / Mail.ru",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = statusHint,
                            color = AccentBlueBright,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = TextSecondary)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)

                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        cm.setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            javaScriptCanOpenWindowsAutomatically = true
                            setSupportMultipleWindows(true)
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            userAgentString = SessionManager.CLEAN_MOBILE_UA
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        }

                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onCaptured(auth: String, csrf: String, lvid: String, docCookie: String, bodyText: String) {
                                    post {
                                        handleCaptured(auth, csrf, lvid, docCookie, bodyText)
                                    }
                                }
                            },
                            "OtvetBridge"
                        )

                        webChromeClient = object : WebChromeClient() {
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Boolean,
                                isUserGesture: Boolean,
                                resultMsg: Message?
                            ): Boolean {
                                // Redirect VK ID popup window into the same WebView so OAuth never gets stuck
                                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                val tempWebView = WebView(ctx).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                                            val target = req?.url?.toString()
                                            if (!target.isNullOrBlank()) {
                                                view?.loadUrl(target)
                                            }
                                            return true
                                        }
                                    }
                                }
                                transport.webView = tempWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val url = request?.url?.toString() ?: return false
                                if (url.startsWith("http://") || url.startsWith("https://")) {
                                    currentUrl = url
                                    return false
                                }
                                // Block external vk:// app deep-links so VK ID completes inside WebView
                                return true
                            }

                            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse? {
                                val reqUrl = request?.url?.toString().orEmpty()
                                val headers = request?.requestHeaders.orEmpty()
                                if (reqUrl.contains("otvet.mail.ru/api/")) {
                                    val auth = headers["Authorization"] ?: headers["authorization"]
                                    val csrf = headers["X-CSRF-Token"] ?: headers["x-csrf-token"]
                                    val lvid = headers["mt-lvid"]
                                    if (!auth.isNullOrBlank() || !csrf.isNullOrBlank()) {
                                        post {
                                            handleCaptured(auth.orEmpty(), csrf.orEmpty(), lvid.orEmpty(), "", "")
                                        }
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val u = url.orEmpty()
                                currentUrl = u
                                statusHint = when {
                                    u.contains("id.vk.com") -> "Авторизация VK ID..."
                                    u.contains("account.mail.ru") -> "Подтверждение аккаунта Mail.ru..."
                                    else -> "otvet.mail.ru — нажмите «Войти»"
                                }
                                view?.evaluateJavascript(TOKEN_CAPTURE_JS, null)
                                CookieManager.getInstance().flush()
                                handleCaptured("", "", "", "", "")
                            }
                        }

                        webViewRef = this
                        loadUrl("https://otvet.mail.ru/")
                    }
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SilentSessionRefresher(
    triggerId: Int,
    onRefreshed: (Boolean) -> Unit
) {
    if (triggerId <= 0) return

    LaunchedEffect(triggerId) {
        // Safety timeout if background refresh takes too long
        delay(12_000L)
        onRefreshed(false)
    }

    Box(
        modifier = Modifier
            .size(1.dp)
            .alpha(0f)
    ) {
        AndroidView(
            modifier = Modifier.size(1.dp),
            factory = { ctx ->
                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                WebView(ctx).apply {
                    cm.setAcceptThirdPartyCookies(this, true)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        userAgentString = SessionManager.CLEAN_MOBILE_UA
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onCaptured(auth: String, csrf: String, lvid: String, docCookie: String, bodyText: String) {
                                post {
                                    SessionManager.saveCapturedWebAuth(
                                        authorization = auth.takeIf { it.isNotBlank() },
                                        csrfToken = csrf.takeIf { it.isNotBlank() },
                                        extraCookie = docCookie.takeIf { it.isNotBlank() },
                                        lvid = lvid.takeIf { it.isNotBlank() },
                                        markWebViewEnabled = true
                                    )
                                    if (auth.isNotBlank() || docCookie.contains("sdc=")) {
                                        onRefreshed(true)
                                    }
                                }
                            }
                        },
                        "OtvetBridge"
                    )
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): android.webkit.WebResourceResponse? {
                            val reqUrl = request?.url?.toString().orEmpty()
                            val headers = request?.requestHeaders.orEmpty()
                            if (reqUrl.contains("otvet.mail.ru/api/")) {
                                val auth = headers["Authorization"] ?: headers["authorization"]
                                val csrf = headers["X-CSRF-Token"] ?: headers["x-csrf-token"]
                                val lvid = headers["mt-lvid"]
                                if (!auth.isNullOrBlank() || !csrf.isNullOrBlank()) {
                                    post {
                                        SessionManager.saveCapturedWebAuth(
                                            authorization = auth,
                                            csrfToken = csrf,
                                            lvid = lvid,
                                            markWebViewEnabled = true
                                        )
                                        onRefreshed(true)
                                    }
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            view?.evaluateJavascript(TOKEN_CAPTURE_JS, null)
                            CookieManager.getInstance().flush()
                            SessionManager.syncCookiesFromWebView()
                        }
                    }
                    loadUrl("https://otvet.mail.ru/")
                }
            }
        )
    }
}

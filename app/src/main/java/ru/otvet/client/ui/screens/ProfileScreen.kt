package ru.otvet.client.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import ru.otvet.client.data.network.SessionManager
import ru.otvet.client.ui.theme.*
import ru.otvet.client.viewmodel.OtvetViewModel

@Composable
fun ProfileScreen(
    viewModel: OtvetViewModel
) {
    var showWebViewAuth by remember { mutableStateOf(false) }

    if (showWebViewAuth) {
        VkIdAuthWebView(
            onAuthFinished = {
                showWebViewAuth = false
                viewModel.refreshMeta()
                viewModel.loadFeed(reset = true)
            },
            onCancel = { showWebViewAuth = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(16.dp)
    ) {
        Text(
            text = "Аккаунт и настройки",
            color = TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Auth Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (viewModel.isLoggedIn) "Вы вошли через VK ID" else "Вы не авторизованы",
                    color = if (viewModel.isLoggedIn) UpvoteGreen else TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (viewModel.isLoggedIn) {
                        "Доступны публикация вопросов, ответы, оценки и закладки."
                    } else {
                        "Войдите через VK ID, чтобы задавать вопросы, писать ответы и оценивать посты."
                    },
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                if (viewModel.isLoggedIn) {
                    OutlinedButton(
                        onClick = {
                            SessionManager.clearSession()
                            viewModel.refreshMeta()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Выйти из аккаунта", color = DownvoteRed)
                    }
                } else {
                    Button(
                        onClick = { showWebViewAuth = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
                    ) {
                        Text("Войти через VK ID", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Karma Card
        viewModel.karma?.let { karma ->
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Карма аккаунта: ${karma.totalScore}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    karma.score?.let { sc ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Знания: ${sc.knowledge}  •  Обсуждения: ${sc.discussion}  •  История: ${sc.history}",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Settings Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Компактная лента", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text("Скрывать описания и фото в списке", color = TextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = viewModel.isCompactMode,
                    onCheckedChange = { viewModel.toggleCompactMode() }
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VkIdAuthWebView(
    onAuthFinished: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardDark)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Авторизация VK ID",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancel) {
                Text("Отмена", color = TextSecondary)
            }
            Button(
                onClick = {
                    val cookies = CookieManager.getInstance().getCookie("https://otvet.mail.ru").orEmpty()
                    SessionManager.saveCookie(cookies)
                    onAuthFinished()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Готово")
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            val cookies = CookieManager.getInstance().getCookie("https://otvet.mail.ru").orEmpty()
                            if (cookies.isNotBlank()) {
                                SessionManager.saveCookie(cookies)
                            }
                        }
                    }
                    loadUrl("https://otvet.mail.ru/")
                }
            }
        )
    }
}

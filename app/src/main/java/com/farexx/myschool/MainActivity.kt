package com.farexx.myschool

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.farexx.myschool.ui.FloatingNavBar
import com.farexx.myschool.ui.theme.MySchoolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = TokenStore(this)

        setContent {
            MySchoolTheme(darkTheme = true) {
                var token by remember { mutableStateOf(store.token) }
                if (token.isNullOrBlank()) {
                    LoginScreen(
                        onToken = { t ->
                            store.token = t
                            token = t
                        }
                    )
                } else {
                    App(
                        store = store,
                        onExpired = {
                            store.token = null
                            token = null
                        },
                        onLogout = {
                            store.clear()
                            CookieManager.getInstance().removeAllCookies(null)
                            token = null
                        }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginScreen(onToken: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_green),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x44000000))
        )
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text(
                "Вход через Госуслуги",
                color = Color(0xFFF1F7EC),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(20.dp)
            )
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp))
                TextButton(onClick = { error = null; attempt++ }) { Text("Повторить") }
            }

            key(attempt) {
                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    factory = { ctx ->
                        val state = UUID.randomUUID().toString()
                        var handled = false
                        fun intercept(uri: Uri): Boolean {
                            if (!uri.toString().startsWith(DiaryApi.REDIRECT, ignoreCase = true)) return false
                            val code = uri.getQueryParameter("code")
                            if (!handled) {
                                handled = true
                                if (code == null) error = "Вход не завершён" else scope.launch {
                                    try {
                                        onToken(DiaryApi.exchange(code, uri.getQueryParameter("state") ?: state))
                                    } catch (e: Exception) {
                                        error = e.message ?: "Не удалось войти"
                                    }
                                }
                            }
                            return true
                        }
                        WebView(ctx).apply {
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): Boolean =
                                    intercept(request.url) || request.url.scheme !in listOf("http", "https")

                                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                    if (intercept(Uri.parse(url))) view.stopLoading()
                                }
                            }
                            loadUrl(DiaryApi.loginUrl(state))
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun App(store: TokenStore, onExpired: () -> Unit, onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(3) }
    var diary by remember { mutableStateOf<Diary?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            diary = DiaryApi.sync(store.token.orEmpty()) { store.token = it }
        } catch (e: AuthExpired) {
            onExpired()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Нет соединения"
        }
        loading = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.bg_green),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x44000000))
        )

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { it / 8 }
                )) togetherWith (fadeOut(tween(160)) + slideOutVertically(
                    animationSpec = tween(160),
                    targetOffsetY = { -it / 10 }
                ))
            },
            label = "tabContent"
        ) { current ->
            DiaryScreen(current, diary, loading, error, { reload++ }, onLogout)
        }

        FloatingNavBar(
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

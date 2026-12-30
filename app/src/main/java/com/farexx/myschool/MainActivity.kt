package com.farexx.myschool

import android.annotation.SuppressLint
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
                        onLogout = {
                            store.clear()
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
        Column(Modifier.fillMaxSize()) {
            Text(
                "Вход через Госуслуги",
                color = Color(0xFFF1F7EC),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(20.dp)
            )

            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                val u = request.url.toString()
                                val token = Regex("access_token=([^&]+)").find(u)?.groupValues?.getOrNull(1)
                                    ?: Regex("code=([^&]+)").find(u)?.groupValues?.getOrNull(1)
                                if (!token.isNullOrBlank() && u.contains("gosuslugi.ru")) {
                                    onToken(token)
                                    return true
                                }
                                view.loadUrl(u)
                                return true
                            }
                        }
                        loadUrl("https://www.gosuslugi.ru/")
                    }
                }
            )
        }
    }
}

@Composable
fun App(onLogout: () -> Unit) {
    var tab by remember { mutableIntStateOf(3) }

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
            when (current) {
                0 -> PlaceholderScreen("Главная", "Здесь будет главный экран")
                1 -> PlaceholderScreen("Уроки", "Расписание")
                2 -> PlaceholderScreen("Задания", "Домашние задания")
                3 -> PlaceholderScreen("Оценки", "Оценки и средний балл")
                4 -> PlaceholderScreen("Ещё", "Настройки и сервисы")
            }
        }

        FloatingNavBar(
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun PlaceholderScreen(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(subtitle, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Вход выполнен. Здесь будут данные.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
    }
}
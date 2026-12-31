package com.farexx.myschool

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.lifecycle.lifecycleScope
import com.farexx.myschool.ui.FloatingNavBar
import com.farexx.myschool.ui.theme.MySchoolTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {

    private lateinit var store: TokenStore

    private var tokenState by mutableStateOf<String?>(null)
    private var loginError by mutableStateOf<String?>(null)
    private var callbackHandled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        store = TokenStore(this)
        tokenState = store.token

        setContent {
            MySchoolTheme(darkTheme = true) {
                val currentToken = tokenState

                if (currentToken.isNullOrBlank()) {
                    LoginScreen(
                        error = loginError,
                        onLogin = {
                            loginError = null

                            val state = UUID.randomUUID().toString()
                            store.pendingState = state

                            val customTabs = CustomTabsIntent.Builder()
                                .setShowTitle(true)
                                .build()

                            customTabs.launchUrl(
                                this,
                                Uri.parse(DiaryApi.loginUrl(state))
                            )
                        }
                    )
                } else {
                    App(
                        store = store,
                        onExpired = {
                            store.token = null
                            tokenState = null
                        },
                        onLogout = {
                            store.clear()
                            tokenState = null
                            loginError = null
                        }
                    )
                }
            }
        }

        handleAuthIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val uri = intent?.data ?: return

        if (uri.scheme != "dnevnik-mes") return
        if (uri.host != "authRegionRedirect") return
        if (callbackHandled) return

        callbackHandled = true

        val code = uri.getQueryParameter("code")
        val returnedState = uri.getQueryParameter("state")
        val expectedState = store.pendingState

        if (code.isNullOrBlank()) {
            loginError = "Сервер не вернул код авторизации"
            callbackHandled = false
            return
        }

        if (expectedState.isNullOrBlank() || returnedState != expectedState) {
            loginError = "Не удалось проверить авторизацию. Попробуйте войти снова."
            store.pendingState = null
            callbackHandled = false
            return
        }

        store.pendingState = null

        lifecycleScope.launch {
            try {
                val token = DiaryApi.exchange(code, returnedState)
                store.token = token
                tokenState = token
                loginError = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loginError = e.message ?: "Не удалось завершить авторизацию"
                callbackHandled = false
            }
        }
    }
}

@Composable
fun LoginScreen(
    error: String?,
    onLogin: () -> Unit
) {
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Вход через Госуслуги",
                color = Color(0xFFF1F7EC),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
            )

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onLogin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    "Войти через Госуслуги",
                    fontSize = 16.sp
                )
            }

            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun App(
    store: TokenStore,
    onExpired: () -> Unit,
    onLogout: () -> Unit
) {
    var tab by remember { mutableIntStateOf(3) }
    var diary by remember { mutableStateOf<Diary?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null

        try {
            diary = DiaryApi.sync(store.token.orEmpty()) {
                store.token = it
            }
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
                (
                    fadeIn(tween(220)) +
                        slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            initialOffsetY = { it / 8 }
                        )
                    ) togetherWith (
                    fadeOut(tween(160)) +
                        slideOutVertically(
                            animationSpec = tween(160),
                            targetOffsetY = { -it / 10 }
                        )
                    )
            },
            label = "tabContent"
        ) { current ->
            DiaryScreen(
                current,
                diary,
                loading,
                error,
                { reload++ },
                onLogout
            )
        }

        FloatingNavBar(
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
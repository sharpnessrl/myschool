package com.farexx.myschool

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farexx.myschool.ui.FloatingNavBar
import com.farexx.myschool.ui.theme.MySchoolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MySchoolTheme(darkTheme = true) {
                App()
            }
        }
    }
}

@Composable
fun App() {
    var tab by remember { mutableIntStateOf(3) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF10160D), Color(0xFF162012))
                )
            )
    ) {
        // Если добавишь картинку в res/drawable/bg_green.png — раскомментируй:
        // Image(
        //     painter = painterResource(R.drawable.bg_green),
        //     contentDescription = null,
        //     contentScale = ContentScale.Crop,
        //     modifier = Modifier.fillMaxSize()
        // )

        BackgroundDecor()

        when (tab) {
            0 -> PlaceholderScreen("Главная", "Здесь будет главный экран")
            1 -> PlaceholderScreen("Уроки", "Расписание")
            2 -> PlaceholderScreen("Задания", "Домашние задания")
            3 -> PlaceholderScreen("Оценки", "Оценки и средний балл")
            4 -> PlaceholderScreen("Ещё", "Настройки и сервисы")
        }

        FloatingNavBar(
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun BackgroundDecor() {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .size(240.dp)
                .offset(x = (-60).dp, y = 80.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF34482A).copy(alpha = 0.55f))
        )
        Box(
            Modifier
                .size(180.dp)
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = (-30).dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF5E8F42).copy(alpha = 0.35f))
        )
        Box(
            Modifier
                .size(140.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-30).dp, y = (-80).dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF8FCB74).copy(alpha = 0.22f))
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
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(subtitle, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Карточка в цветах MD3 — светлее на тёмном фоне.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
    }
}
package com.farexx.myschool

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun day(iso: String): String = runCatching {
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
        .replaceFirstChar { it.uppercase() }
}.getOrDefault(iso)

@Composable
private fun Item(title: String, vararg lines: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            lines.filter { it.isNotBlank() }.forEach {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun DiaryScreen(
    tab: Int,
    diary: Diary?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onLogout: () -> Unit
) {
    val today = LocalDate.now().toString()
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                listOf("Главная", "Уроки", "Задания", "Оценки", "Ещё")[tab],
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineMedium
            )
        }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (error != null) item { Item("Не удалось обновить", error) }
        if (tab == 4) {
            item { Button(onClick = onRefresh, enabled = !loading) { Text("Синхронизировать") } }
            item { OutlinedButton(onClick = onLogout) { Text("Выйти") } }
        }
        if (diary == null) return@LazyColumn

        when (tab) {
            0 -> {
                item { Item(diary.student, diary.className) }
                val now = diary.lessons.filter { it.date == today }
                item {
                    Item(
                        "Сегодня",
                        if (now.isEmpty()) "Уроков нет"
                        else now.joinToString("\n") { "${it.start}  ${it.name}" }
                    )
                }
                val averages = diary.subjects.mapNotNull { it.average.replace(',', '.').toDoubleOrNull() }
                if (averages.isNotEmpty()) item {
                    Item("Средний балл", "%.2f".format(averages.average()))
                }
            }
            1 -> {
                if (diary.lessons.isEmpty()) item { Item("Расписание пусто", "На ближайшие недели уроков нет") }
                diary.lessons.groupBy { it.date }.forEach { (date, list) ->
                    item {
                        Item(day(date), *list.map {
                            "${it.start}–${it.end}  ${it.name}" + if (it.room.isBlank()) "" else " · каб. ${it.room}"
                        }.toTypedArray())
                    }
                }
            }
            2 -> {
                if (diary.homework.isEmpty()) item { Item("Заданий нет") }
                items(diary.homework) {
                    Item(it.subject, day(it.date), it.text, if (it.done) "✓ Выполнено" else "")
                }
            }
            3 -> {
                if (diary.subjects.isEmpty()) item { Item("Оценок пока нет") }
                items(diary.subjects) { s ->
                    Item(
                        if (s.average.isBlank()) s.name else "${s.name} — ${s.average}",
                        s.period,
                        s.marks.joinToString("  ") { if (it.weight > 1) "${it.value}×${it.weight}" else it.value }
                    )
                }
            }
        }
    }
}
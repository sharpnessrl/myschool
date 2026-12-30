package com.farexx.myschool

import android.util.Base64
import android.webkit.CookieManager
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// Эндпоинты сверены с открытым клиентом github.com/mikkikss/MySchool (MIT)

data class Mark(val value: String, val weight: Int)
data class Subject(val name: String, val period: String, val average: String, val marks: List<Mark>)
data class Lesson(val date: String, val start: String, val end: String, val name: String, val room: String)
data class Homework(val date: String, val subject: String, val text: String, val done: Boolean)
data class Diary(
    val student: String,
    val className: String,
    val subjects: List<Subject>,
    val lessons: List<Lesson>,
    val homework: List<Homework>
)

class AuthExpired : Exception("Сессия истекла")

private fun JSONObject.s(k: String) = if (isNull(k)) "" else optString(k)
private fun JSONArray?.objects() =
    if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }

object DiaryApi {
    const val HOST = "https://myschool.mosreg.ru"
    const val REDIRECT = "dnevnik-mes://authRegionRedirect"

    fun loginUrl(state: String) = "$HOST/v3/auth/esia/login?redirect_url=$REDIRECT&state=$state"

    private fun enc(v: String) = URLEncoder.encode(v, "UTF-8")

    private fun request(path: String, token: String?, method: String = "GET"): String {
        val c = URL("$HOST/$path").openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("Accept", "application/json")
            c.setRequestProperty("X-Mes-Subsystem", "familymp")
            c.setRequestProperty("X-Mes-Role", "student")
            c.setRequestProperty("Client-Type", "diary-mobile")
            val saved = CookieManager.getInstance().getCookie(HOST).orEmpty()
                .split(";").map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("aupd_token=") }
            val cookies = if (token == null) saved else saved + "aupd_token=$token"
            if (cookies.isNotEmpty()) c.setRequestProperty("Cookie", cookies.joinToString("; "))
            if (token != null) {
                c.setRequestProperty("auth-token", token)
                c.setRequestProperty("Authorization", "Bearer $token")
            }
            val code = c.responseCode
            if (code == 401 || code == 403) throw AuthExpired()
            if (code !in 200..299) error("Ошибка сервера $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    suspend fun exchange(code: String, state: String): String = withContext(Dispatchers.IO) {
        val body = request("v3/auth/token?code=${enc(code)}&state=${enc(state)}", null)
        JSONObject(body).s("token").ifBlank { error("Сервер не выдал токен") }
    }

    private fun expiresSoon(token: String): Boolean = runCatching {
        val payload = String(Base64.decode(token.split(".")[1], Base64.URL_SAFE))
        val exp = JSONObject(payload).getLong("exp")
        exp - System.currentTimeMillis() / 1000 < 300
    }.getOrDefault(false)

    private fun refresh(token: String): String? = runCatching {
        val body = request("v3/token/refresh", token, "POST")
        Regex("eyJ[\\w-]+\\.[\\w-]+\\.[\\w-]+").find(body)?.value
    }.getOrNull()

    /** Загружает дневник. onToken вызывается, если токен удалось продлить. */
    suspend fun sync(start: String, onToken: (String) -> Unit): Diary {
        var token = start
        if (expiresSoon(token)) {
            withContext(Dispatchers.IO) { refresh(token) }?.let { token = it; onToken(it) }
        }
        return try {
            load(token)
        } catch (e: AuthExpired) {
            val fresh = withContext(Dispatchers.IO) { refresh(token) } ?: throw e
            onToken(fresh)
            load(fresh)
        }
    }

    private suspend fun load(token: String): Diary = withContext(Dispatchers.IO) {
        val child = JSONObject(request("api/family/mobile/v1/profile", token))
            .optJSONArray("children").objects().firstOrNull() ?: error("Профиль ученика не найден")
        val id = child.getLong("id")
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val end = monday.plusDays(20)

        val subjects = JSONObject(request("api/family/mobile/v1/subject_marks?student_id=$id", token))
            .optJSONArray("payload").objects().map { subject(it, today.toString()) }

        val lessons = JSONObject(
            request(
                "api/eventcalendar/v1/api/events?person_ids=${enc(child.s("contingent_guid"))}" +
                    "&begin_date=$monday&end_date=$end&expand=homework,marks",
                token
            )
        ).optJSONArray("response").objects()
            .filter { it.s("subject_name").isNotBlank() }
            .map {
                val from = it.s("start_at")
                Lesson(
                    from.take(10), from.drop(11).take(5), it.s("finish_at").drop(11).take(5),
                    it.s("subject_name"), it.s("room_number")
                )
            }
            .sortedBy { it.date + it.start }

        val homework = JSONObject(
            request("api/family/mobile/v1/homeworks?student_id=$id&from=$today&to=$end", token)
        ).optJSONArray("payload").objects().map {
            Homework(
                it.s("date").take(10), it.s("subject_name"),
                it.s("homework").ifBlank { it.s("description") }, it.optBoolean("is_done")
            )
        }.sortedBy { it.date }

        Diary(
            "${child.s("first_name")} ${child.s("last_name")}".trim(),
            child.s("class_name"), subjects, lessons, homework
        )
    }

    private fun subject(o: JSONObject, today: String): Subject {
        val periods = o.optJSONArray("periods").objects()
        val period = periods.firstOrNull { today >= it.s("start_iso").take(10) && today <= it.s("end_iso").take(10) && (it.optJSONArray("marks")?.length() ?: 0) > 0 }
            ?: periods.lastOrNull { (it.optJSONArray("marks")?.length() ?: 0) > 0 }
        val marks = period?.optJSONArray("marks").objects()
            .map { Mark(it.s("value"), it.optInt("weight", 1).coerceAtLeast(1)) }
        val numeric = marks.filter { it.value.toDoubleOrNull() != null }
        val computed = if (numeric.isEmpty()) "" else "%.2f".format(
            numeric.sumOf { it.value.toDouble() * it.weight } / numeric.sumOf { it.weight }
        )
        return Subject(
            o.s("subject_name"), period?.s("title").orEmpty(),
            period?.s("value").orEmpty().ifBlank { computed }, marks
        )
    }
}
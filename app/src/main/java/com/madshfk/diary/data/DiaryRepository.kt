package com.madshfk.diary.data

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class AuthExpiredException(message: String = "Сессия истекла") : Exception(message)
class ApiException(message: String) : Exception(message)

class DiaryRepository(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val base = "https://one.umnik-zo.ru"
    private val userAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val cacheDir: File
        get() = File(context.filesDir, "diary_cache").apply { mkdirs() }

    private fun get(cookie: String, url: String, accept: String): String {
        val req = Request.Builder()
            .url(url)
            .header("Cookie", cookie)
            .header("Accept", accept)
            .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
            .header("User-Agent", userAgent)
            .build()

        val response = try {
            client.newCall(req).execute()
        } catch (e: Exception) {
            throw ApiException("Нет связи с сервером. Проверьте интернет.")
        }
        response.use { resp ->
            val finalUrl = resp.request.url.toString()
            if (finalUrl.contains("/auth/login") || finalUrl.contains("/error/access_denied")) {
                throw AuthExpiredException()
            }
            if (resp.code == 401 || resp.code == 403) throw AuthExpiredException()
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw ApiException("Сервер ответил ошибкой ${resp.code}")
            return body
        }
    }

    fun fetchParticipants(cookie: String): List<Participant> {
        val body = get(cookie, "$base/edv/index/participant/", "text/html,application/xhtml+xml")
        if (looksLikeLogin(body)) throw AuthExpiredException()
        runCatching { File(cacheDir, "debug_participants.html").writeText(body) }
        val list = ParticipantParser.parse(body)
        if (list.isEmpty()) {
            if (body.contains("access_denied") || body.contains("auth/login")) {
                throw AuthExpiredException()
            }
            throw ApiException("В профиле не найден ученик")
        }
        return list
    }

    fun fetchDiary(cookie: String, guid: String, weekStart: LocalDate): DiaryWeek {
        val date = formatRuDate(weekStart)
        val url = "$base/edv/index/diary/$guid?date=$date"
        val cache = File(cacheDir, "${guid}_$date.json")
        try {
            val body = get(cookie, url, "application/json, text/javascript, */*; q=0.01")
            if (looksLikeLogin(body)) throw AuthExpiredException()
            val json = try {
                JSONObject(body)
            } catch (e: Exception) {
                runCatching { File(cacheDir, "debug_diary_error.txt").writeText("non-json body:\n" + body.take(4000)) }
                throw ApiException("Сервер вернул неожиданный ответ")
            }
            if (!json.optBoolean("success", false)) {
                val msg = json.optString("message", "")
                if (isAuthMessage(msg)) throw AuthExpiredException()
                runCatching { File(cacheDir, "debug_diary_error.txt").writeText("success=false: $msg\n" + body.take(4000)) }
                throw ApiException(msg.ifBlank { "Не удалось загрузить дневник" })
            }
            runCatching { cache.writeText(body) }
            runCatching { File(cacheDir, "debug_diary_error.txt").delete() }
            return DiaryParser.parse(json, weekStart).copy(
                fetchedAt = System.currentTimeMillis(),
                offline = false
            )
        } catch (e: AuthExpiredException) {
            throw e
        } catch (e: Exception) {
            val message = if (e is ApiException) e.message
                else "Нет связи с сервером. Проверьте интернет."
            val cached = readCachedDiary(cache, weekStart)
            if (cached != null) return cached.copy(
                fromCache = true,
                fetchedAt = cache.lastModified(),
                offline = true,
                offlineMessage = message ?: "Нет связи с сервером. Проверьте интернет."
            )
            throw if (e is ApiException) e else ApiException(message ?: "Нет связи с сервером. Проверьте интернет.")
        }
    }

    private fun readCachedDiary(cache: File, weekStart: LocalDate? = null): DiaryWeek? {
        if (!cache.exists()) return null
        return runCatching {
            val week = DiaryParser.parse(JSONObject(cache.readText()), weekStart)
            if (week.days.isNotEmpty() || week.periods.isNotEmpty()) week else null
        }.getOrNull()
    }

    fun collectDiagnostics(
        selectedGuid: String?,
        weekStart: LocalDate,
        selectedDate: LocalDate
    ): String {
        val sb = StringBuilder()
        sb.appendLine("weer diary ${AppInfo.VERSION}")
        sb.appendLine("Сегодня: ${LocalDate.now()}")
        sb.appendLine("guid: ${selectedGuid ?: "нет"}")
        sb.appendLine("Неделя с: $weekStart, выбран день: $selectedDate")

        val participantsFile = File(cacheDir, "debug_participants.html")
        if (participantsFile.exists()) {
            val text = participantsFile.readText()
            sb.appendLine("Участники: файл ${text.length} симв.")
            val idx = text.indexOf("participant")
            if (idx >= 0) {
                sb.appendLine("Фрагмент профиля:")
                sb.appendLine(text.substring((idx - 100).coerceAtLeast(0), (idx + 700).coerceAtMost(text.length)))
            }
        } else {
            sb.appendLine("Участники: файл не найден")
        }

        val errorFile = File(cacheDir, "debug_diary_error.txt")
        if (errorFile.exists()) {
            sb.appendLine("Последняя ошибка дневника:")
            sb.appendLine(errorFile.readText().take(2000))
        }

        val weekFile = selectedGuid?.let { File(cacheDir, "${it}_${formatRuDate(weekStart)}.json") }
        if (weekFile != null && weekFile.exists()) {
            val body = weekFile.readText()
            sb.appendLine("Ответ дневника: ${body.length} байт")
            val json = runCatching { JSONObject(body) }.getOrNull()
            if (json != null) {
                sb.appendLine("Корневые ключи: ${json.keys().asSequence().toList()}")
                sb.appendLine("success=${json.opt("success")} message=${json.opt("message")}")
                val data = json.optJSONObject("data")
                if (data == null) {
                    sb.appendLine("data отсутствует или не объект")
                } else {
                    sb.appendLine("Ключи data: ${data.keys().asSequence().toList()}")
                    val diary = data.opt("diary")
                    sb.appendLine("Тип diary: ${diary?.javaClass?.simpleName ?: "null"}")
                    if (diary is JSONObject) {
                        val keys = diary.keys().asSequence().toList()
                        sb.appendLine("Ключи diary: $keys")
                        for (k in keys) {
                            val v = diary.opt(k)
                            val arr = v as? org.json.JSONArray
                            sb.appendLine("  [$k] ${v?.javaClass?.simpleName ?: "null"} len=${arr?.length() ?: "-"}")
                            val first = arr?.optJSONObject(0)
                            if (first != null) {
                                sb.appendLine("    first keys=${first.keys().asSequence().toList()}")
                                for (f in listOf("date", "subject", "lessonNumber", "periodMark", "topic", "homework", "teacher", "lessonTimeBegin", "lessonTimeEnd")) {
                                    if (first.has(f)) sb.appendLine("    $f=${first.opt(f)?.toString()?.take(160)}")
                                }
                                if (first.has("marksRaw")) sb.appendLine("    marksRaw=${first.opt("marksRaw")?.toString()?.take(160)}")
                                if (first.has("absenceRaw")) sb.appendLine("    absenceRaw=${first.opt("absenceRaw")?.toString()?.take(160)}")
                            }
                        }
                    } else if (diary is org.json.JSONArray) {
                        sb.appendLine("diary — массив, len=${diary.length()}")
                        val first = diary.optJSONObject(0)
                        if (first != null) {
                            sb.appendLine("  first keys=${first.keys().asSequence().toList()}")
                            sb.appendLine("  first=${first.toString().take(700)}")
                        }
                    }
                    val periods = data.optJSONArray("edu_periods")
                    sb.appendLine("edu_periods: ${periods?.length() ?: "нет"}")
                }
                val parsed = runCatching { DiaryParser.parse(json, weekStart) }.getOrNull()
                if (parsed != null) {
                    sb.appendLine("Распарсено: дней=${parsed.days.size}, уроков=${parsed.days.values.sumOf { it.size }}, периодов=${parsed.periods.size}")
                    for ((d, lessons) in parsed.days) {
                        sb.appendLine("  $d: ${lessons.size} (${lessons.take(3).joinToString("; ") { "${it.number}. ${it.subject}" }})")
                    }
                }
                val rawExcerpt = runCatching { json.toString(2) }.getOrDefault(body)
                sb.appendLine("Фрагмент ответа:")
                sb.appendLine(rawExcerpt.take(2500))
            } else {
                sb.appendLine("Ответ не является JSON. Фрагмент:")
                sb.appendLine(body.take(2500))
            }
        } else {
            sb.appendLine("Ответ дневника за эту неделю не найден в кэше")
        }

        val cachedWeeks = cacheDir.listFiles()
            ?.filter { selectedGuid != null && it.name.startsWith("${selectedGuid}_") && it.name.endsWith(".json") }
            ?.sortedBy { it.name }
            .orEmpty()
        if (cachedWeeks.isNotEmpty()) {
            sb.appendLine("Кэш недель: ${cachedWeeks.size}")
            for (f in cachedWeeks.takeLast(6)) {
                val name = f.name.removePrefix("${selectedGuid}_").removeSuffix(".json")
                val count = runCatching { DiaryParser.parse(JSONObject(f.readText())) }
                    .getOrNull()?.days?.values?.sumOf { it.size } ?: -1
                val days = runCatching { DiaryParser.parse(JSONObject(f.readText())) }
                    .getOrNull()?.days?.size ?: -1
                sb.appendLine("  $name: файл ${f.length()} байт, дней=$days, уроков=$count")
            }
        }

        val marksFiles = cacheDir.listFiles()?.filter { it.name.startsWith("marks_") }.orEmpty()
        if (marksFiles.isNotEmpty()) {
            sb.appendLine("Файлы оценок: ${marksFiles.joinToString(", ") { "${it.name} (${it.length()})" }.take(600)}")
        }
        return sb.toString().take(9000)
    }

    fun readCachedWeek(guid: String, weekStart: LocalDate): DiaryWeek? {
        val date = formatRuDate(weekStart)
        val cache = File(cacheDir, "${guid}_$date.json")
        return readCachedDiary(cache, weekStart)
    }

    fun fetchMarks(cookie: String, guid: String, period: EduPeriod): MarksResult {
        val begin = period.dateBegin
        val end = period.dateEnd
        val key = "${guid}_${begin}_${end}".replace(".", "")
        val htmlCache = File(cacheDir, "marks_$key.html")
        val jsonCache = File(cacheDir, "marks_$key.json")
        var authError: AuthExpiredException? = null
        var lastError: String? = null

        val htmlUrl = "$base/edv/index/report/marks/$guid?begin=$begin&end=$end&format=html"
        try {
            val body = get(cookie, htmlUrl, "text/html,application/xhtml+xml")
            if (looksLikeLogin(body)) throw AuthExpiredException()
            if (body.contains("Ученик не найден")) throw AuthExpiredException()
            val list = MarksParser.parseHtml(body)
            if (list.isNotEmpty()) {
                runCatching { htmlCache.writeText(body) }
                return MarksResult(list, fetchedAt = System.currentTimeMillis())
            }
            lastError = "Сервер не вернул оценки"
        } catch (e: AuthExpiredException) {
            authError = e
        } catch (e: Exception) {
            lastError = e.message
            // fall through to JSON fallback
        }

        if (authError == null) {
            try {
                val body = get(
                    cookie,
                    "$base/edv/index/diary/$guid/marks-report?withDates=1",
                    "application/json"
                )
                if (looksLikeLogin(body)) throw AuthExpiredException()
                val json = try {
                    JSONObject(body)
                } catch (e: Exception) {
                    null
                }
                if (json != null && !json.optBoolean("success", false)) {
                    val msg = json.optString("message", "")
                    if (isAuthMessage(msg)) throw AuthExpiredException()
                    if (msg.isNotBlank()) lastError = msg
                }
                val list = MarksParser.parseMarksReportJson(body)
                if (list.isNotEmpty()) {
                    runCatching { jsonCache.writeText(body) }
                    return MarksResult(list, fetchedAt = System.currentTimeMillis())
                }
                if (lastError.isNullOrBlank()) lastError = "Сервер не вернул оценки"
            } catch (e: AuthExpiredException) {
                authError = e
            } catch (e: Exception) {
                lastError = e.message ?: lastError
                // ignore and try cache
            }
        }

        if (authError != null) throw authError

        val offlineMessage = lastError?.takeIf { it.isNotBlank() }
            ?: "Нет связи с сервером. Проверьте интернет."

        if (htmlCache.exists()) {
            val list = runCatching { MarksParser.parseHtml(htmlCache.readText()) }
                .getOrDefault(emptyList())
            if (list.isNotEmpty()) return MarksResult(
                list,
                fromCache = true,
                fetchedAt = htmlCache.lastModified(),
                offline = true,
                offlineMessage = offlineMessage
            )
        }
        if (jsonCache.exists()) {
            val list = runCatching { MarksParser.parseMarksReportJson(jsonCache.readText()) }
                .getOrDefault(emptyList())
            if (list.isNotEmpty()) return MarksResult(
                list,
                fromCache = true,
                fetchedAt = jsonCache.lastModified(),
                offline = true,
                offlineMessage = offlineMessage
            )
        }
        throw ApiException("Не удалось загрузить оценки. $offlineMessage")
    }

    private fun looksLikeLogin(body: String): Boolean {
        val head = body.take(6000)
        return (head.contains("passport.umnik-zo.ru") && head.contains("/auth/login")) ||
            head.contains("btn-auth-passport") ||
            head.contains("Электронные журналы и дневники</title>")
    }

    private fun isAuthMessage(msg: String): Boolean {
        val m = msg.lowercase()
        return m.contains("авториз") || m.contains("сесси") || m.contains("войдите") ||
            m.contains("доступ") || m.contains("auth")
    }
}

package com.madshfk.diary.data

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.time.LocalDate

internal fun jsonString(o: JSONObject, key: String): String? {
    if (!o.has(key) || o.isNull(key)) return null
    return when (val v = o.opt(key)) {
        null, JSONObject.NULL -> null
        is String -> v
        is Number, is Boolean -> v.toString()
        else -> null
    }
}

object ParticipantParser {
    private val gradeRegex = Regex("(\\S+)\\s+класс", RegexOption.IGNORE_CASE)

    fun parse(html: String): List<Participant> {
        val doc = Jsoup.parse(html)
        val result = mutableListOf<Participant>()

        val ul = doc.selectFirst("ul#participants")
        if (ul != null) {
            for (a in ul.select("a[data-guid]")) {
                val guid = a.attr("data-guid").trim()
                if (guid.isEmpty()) continue
                val divs = a.select("div").map { clean(it.text()) }.filter { it.isNotEmpty() }
                val name = divs.getOrNull(0).orEmpty()
                val rest = divs.drop(1).joinToString(", ")
                val (grade, school) = splitGradeSchool(rest)
                result.add(Participant(guid, name, grade, school))
            }
        }

        if (result.isEmpty()) {
            val el = doc.selectFirst("#participant[data-guid]")
            val guid = el?.attr("data-guid")?.trim().orEmpty()
            if (guid.isNotEmpty()) {
                val text = clean(doc.selectFirst(".one-participant")?.text().orEmpty())
                val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val name = parts.getOrNull(0).orEmpty()
                val (grade, school) = splitGradeSchool(parts.drop(1).joinToString(", "))
                result.add(Participant(guid, name, grade, school))
            }
        }
        return result
    }

    private fun splitGradeSchool(text: String): Pair<String, String> {
        val parts = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        var grade = ""
        var school = ""
        for (p in parts) {
            val m = gradeRegex.find(p)
            if (m != null) {
                if (grade.isEmpty()) grade = m.groupValues[1]
            } else if (school.isEmpty()) {
                school = p
            }
        }
        return grade to school
    }

    private fun clean(s: String): String =
        s.replace('\u00A0', ' ').replace(Regex("\\s+"), " ").trim()
}

object DiaryParser {
    private val weekdayOffsets = listOf(
        "понедельник" to 0, "monday" to 0,
        "вторник" to 1, "tuesday" to 1,
        "среда" to 2, "среду" to 2, "wednesday" to 2,
        "четверг" to 3, "thursday" to 3,
        "пятница" to 4, "пятницу" to 4, "friday" to 4,
        "суббота" to 5, "субботу" to 5, "saturday" to 5,
        "воскресенье" to 6, "sunday" to 6
    )
    private val dayDateRegex = Regex("(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{2,4}))?")

    fun parse(json: JSONObject, weekStart: LocalDate? = null): DiaryWeek {
        val data = json.optJSONObject("data") ?: return DiaryWeek(emptyMap(), emptyList())

        val periods = mutableListOf<EduPeriod>()
        val periodsArr = data.optJSONArray("edu_periods")
        if (periodsArr != null) {
            for (i in 0 until periodsArr.length()) {
                val o = periodsArr.optJSONObject(i) ?: continue
                val name = jsonString(o, "name")?.trim().orEmpty()
                if (name.isEmpty()) continue
                periods.add(
                    EduPeriod(
                        guid = jsonString(o, "eduPeriodGuid")
                            ?: jsonString(o, "schoolEduPeriodGuid") ?: "",
                        parentGuid = jsonString(o, "parentEduPeriodGuid") ?: "",
                        name = name,
                        dateBegin = jsonString(o, "dateBegin") ?: "",
                        dateEnd = jsonString(o, "dateEnd") ?: ""
                    )
                )
            }
        }

        val days = sortedMapOf<LocalDate, MutableList<Lesson>>()

        fun addLesson(item: JSONObject, dayKey: String?) {
            val date = resolveDate(item, dayKey, weekStart) ?: return
            val lesson = parseLesson(item) ?: return
            days.getOrPut(date) { mutableListOf() }.add(lesson)
        }

        fun addLessons(arr: JSONArray, dayKey: String?) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val nested = item.optJSONArray("lessons") ?: item.optJSONArray("items")
                if (nested != null) {
                    val nestedKey = jsonString(item, "weekday")
                        ?: jsonString(item, "dayName")
                        ?: jsonString(item, "date")
                        ?: dayKey
                    addLessons(nested, nestedKey)
                } else {
                    addLesson(item, dayKey)
                }
            }
        }

        fun addDiaryContainer(container: Any?) {
            when (container) {
                is JSONObject -> {
                    val keys = container.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        when (val value = container.opt(key)) {
                            is JSONArray -> addLessons(value, key)
                            is JSONObject -> {
                                val nested = value.optJSONArray("lessons")
                                    ?: value.optJSONArray("items")
                                if (nested != null) {
                                    val nestedKey = jsonString(value, "weekday")
                                        ?: jsonString(value, "dayName")
                                        ?: jsonString(value, "date")
                                        ?: key
                                    addLessons(nested, nestedKey)
                                } else if (jsonString(value, "subject") != null) {
                                    addLesson(value, key)
                                } else {
                                    // Some responses nest days one level deeper.
                                    val innerKeys = value.keys()
                                    while (innerKeys.hasNext()) {
                                        val innerKey = innerKeys.next()
                                        val inner = value.opt(innerKey)
                                        if (inner is JSONArray) addLessons(inner, innerKey)
                                        else if (inner is JSONObject) addLesson(inner, innerKey)
                                    }
                                }
                            }
                        }
                    }
                }
                is JSONArray -> {
                    for (i in 0 until container.length()) {
                        val item = container.optJSONObject(i) ?: continue
                        val lessons = item.optJSONArray("lessons") ?: item.optJSONArray("items")
                        if (lessons != null) {
                            val key = jsonString(item, "weekday")
                                ?: jsonString(item, "dayName")
                                ?: jsonString(item, "date")
                            addLessons(lessons, key)
                        } else {
                            addLesson(item, jsonString(item, "weekday") ?: jsonString(item, "date"))
                        }
                    }
                }
            }
        }

        addDiaryContainer(data.opt("diary"))

        val result = LinkedHashMap<LocalDate, List<Lesson>>()
        for ((d, list) in days) {
            result[d] = list.sortedWith(
                compareBy<Lesson> { it.number ?: Int.MAX_VALUE }
                    .thenBy { it.timeBegin ?: "99:99" }
            )
        }
        return DiaryWeek(result, periods)
    }

    private fun resolveDate(item: JSONObject, dayKey: String?, weekStart: LocalDate?): LocalDate? {
        parseRuDate(jsonString(item, "date"))?.let { return it }
        parseRuDate(jsonString(item, "lessonDate"))?.let { return it }
        val key = dayKey.orEmpty()
        if (key.isNotBlank()) {
            val year = weekStart?.year ?: LocalDate.now().year
            dayDateRegex.find(key)?.let { m ->
                val day = m.groupValues[1].toIntOrNull() ?: return@let
                val month = m.groupValues[2].toIntOrNull() ?: return@let
                val parsedYear = m.groupValues[3].takeIf { it.isNotEmpty() }
                    ?.toIntOrNull()
                    ?.let { if (it < 100) 2000 + it else it }
                    ?: year
                runCatching { LocalDate.of(parsedYear, month, day) }.getOrNull()?.let { return it }
            }
            val lower = key.lowercase()
            val offset = weekdayOffsets.firstOrNull { lower.contains(it.first) }?.second
            if (offset != null && weekStart != null) {
                return weekStart.plusDays(offset.toLong())
            }
        }
        return null
    }

    private fun hasPeriodMark(o: JSONObject): Boolean {
        if (!o.has("periodMark") || o.isNull("periodMark")) return false
        return when (val v = o.opt("periodMark")) {
            null, JSONObject.NULL -> false
            is Boolean -> v
            is Number -> v.toDouble() != 0.0 && !v.toDouble().isNaN()
            is String -> {
                val t = v.trim().lowercase()
                t.isNotEmpty() && t != "0" && t != "false" && t != "null" && t != "нет"
            }
            else -> false
        }
    }

    private fun parseLesson(o: JSONObject): Lesson? {
        val subject = jsonString(o, "subject")?.trim().orEmpty()
        if (subject.isEmpty() || subject.lowercase().startsWith("комментарий")) return null
        // periodMark is only set on the special "итоговая оценка" rows; regular
        // lessons may carry 0 / "" / false here, which must not hide the lesson.
        if (hasPeriodMark(o)) return null
        val periodMark = jsonString(o, "periodMark")

        val number: Int? = when (val raw = o.opt("lessonNumber") ?: o.opt("lesson_number")) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
        if (number == null) return null

        val marks = stringList(o.optJSONArray("marksRaw") ?: o.optJSONArray("marks"))
        val absences = stringList(o.optJSONArray("absenceRaw") ?: o.optJSONArray("absences"))

        var prevText: String? = null
        var prevDate: String? = null
        when (val prev = o.opt("previousHomework")) {
            is JSONObject -> {
                prevText = jsonString(prev, "homework")?.trim()?.takeIf { it.isNotEmpty() }
                prevDate = jsonString(prev, "date")?.trim()?.takeIf { it.isNotEmpty() }
            }
            is String -> if (prev.isNotBlank()) prevText = prev.trim()
        }

        val timeBegin = jsonString(o, "lessonTimeBegin")?.trim()?.takeIf { it.isNotEmpty() }
            ?: jsonString(o, "lessonTime")?.trim()?.takeIf { it.isNotEmpty() }
        val timeEnd = jsonString(o, "lessonTimeEnd")?.trim()?.takeIf { it.isNotEmpty() }

        return Lesson(
            number = number,
            subject = subject,
            topic = jsonString(o, "topic")?.trim()?.takeIf { it.isNotEmpty() },
            homework = cleanHomework(jsonString(o, "homework")),
            prevHomework = cleanHomework(prevText),
            prevHomeworkDate = prevDate,
            teacher = jsonString(o, "teacher")?.trim()?.takeIf { it.isNotEmpty() },
            marks = marks,
            absences = absences,
            timeBegin = timeBegin,
            timeEnd = timeEnd,
            periodMark = periodMark
        )
    }

    private fun stringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            if (arr.isNull(i)) continue
            val v = arr.opt(i) ?: continue
            val s = when (v) {
                is JSONObject -> jsonString(v, "SHORT_NAME") ?: jsonString(v, "FULL_NAME")
                    ?: jsonString(v, "name") ?: ""
                else -> v.toString()
            }.trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }
}

object MarksParser {
    fun parseHtml(html: String): List<SubjectMarks> {
        val doc = Jsoup.parse(html)
        val table = doc.selectFirst("table#sheet0") ?: return emptyList()
        val rows = table.select("tr")
        val out = mutableListOf<SubjectMarks>()
        for (idx in 4 until rows.size) {
            val cells = rows[idx].select("td")
            if (cells.isEmpty()) continue
            var name = ""
            var marksRaw = ""
            var avgRaw = ""
            var noshow: Int? = null
            var passes: Int? = null
            var illes: Int? = null
            for (td in cells) {
                val cls = td.classNames().firstOrNull() ?: continue
                val text = td.text().trim()
                when (cls) {
                    "column1" -> name = text
                    "column2" -> marksRaw = text
                    "column3" -> avgRaw = text
                    "column4" -> noshow = text.toIntOrNull()
                    "column5" -> passes = text.toIntOrNull()
                    "column6" -> illes = text.toIntOrNull()
                }
            }
            if (name.isEmpty()) continue
            val marks = marksRaw.split(",", ";", " ")
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "нет" && it != "-" && it != "—" }
            val avg = avgRaw.replace(',', '.').toDoubleOrNull()?.takeIf { !it.isNaN() }
                ?: computeAverage(marks)
            out.add(SubjectMarks(name, marks, avg, passes, illes, noshow))
        }
        return out
    }

    fun computeAverage(marks: List<String>): Double? {
        val nums = marks.mapNotNull { it.replace(',', '.').toDoubleOrNull() }
        if (nums.isEmpty()) return null
        return nums.average()
    }

    fun parseMarksReportJson(body: String): List<SubjectMarks> {
        val root = try {
            JSONObject(body)
        } catch (e: Exception) {
            return emptyList()
        }
        if (!root.optBoolean("success", true)) return emptyList()
        val data = root.opt("data") ?: return emptyList()
        val arr: JSONArray = when (data) {
            is JSONArray -> data
            is JSONObject -> data.optJSONArray("marks") ?: data.optJSONArray("data")
            else -> null
        } ?: return emptyList()

        val grouped = LinkedHashMap<String, MutableList<MarkDetail>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val subject = (jsonString(o, "subject") ?: jsonString(o, "name") ?: "").trim()
            val mark = (jsonString(o, "mark") ?: jsonString(o, "value")
                ?: jsonString(o, "markValue") ?: "").trim()
            if (subject.isEmpty() || mark.isEmpty()) continue
            val weight = parseWeight(o.opt("weight"))
            val detail = MarkDetail(
                mark = mark,
                weight = weight,
                date = firstJsonString(o, "markDate", "date", "lessonDate", "dateMark", "workDate"),
                periodName = firstJsonString(o, "periodName", "period", "eduPeriodName"),
                type = firstJsonString(o, "type", "workType", "markType", "kind", "controlForm"),
                comment = firstJsonString(o, "comment", "note", "teacherComment")
            )
            grouped.getOrPut(subject) { mutableListOf() }.add(detail)
        }
        return grouped.map { (subj, details) ->
            val marks = details.map { it.mark }
            val weights = details.map { it.weight ?: 1.0 }
            SubjectMarks(
                subject = subj,
                marks = marks,
                average = weightedAverage(marks, weights),
                weights = weights,
                details = details
            )
        }
    }

    private fun parseWeight(raw: Any?): Double? {
        val value = when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.trim().replace(',', '.').toDoubleOrNull()
            else -> null
        } ?: return null
        return value.takeIf { !it.isNaN() && it > 0.0 }
    }

    private fun firstJsonString(o: JSONObject, vararg keys: String): String? {
        for (key in keys) {
            val value = jsonString(o, key)?.trim()
            if (!value.isNullOrEmpty()) return value
        }
        return null
    }
}

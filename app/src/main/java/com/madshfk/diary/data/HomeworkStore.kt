package com.madshfk.diary.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class LocalLesson(
    val date: LocalDate,
    val number: Int?,
    val subject: String,
    val topic: String?,
    val homework: String?,
    val timeBegin: String?,
    val timeEnd: String?
)

data class MarksPeriodSummary(
    val key: String,
    val periodName: String,
    val dateBegin: String,
    val dateEnd: String,
    val average: Double?,
    val riskCount: Int,
    val subjectCount: Int
)

data class SubjectAverage(
    val subject: String,
    val average: Double?,
    val riskCount: Int
)

data class MarksWidgetSnapshot(
    val periodName: String,
    val updatedAt: Long,
    val subjects: List<SubjectAverage>
)

object HomeworkStatus {
    const val TODO = "todo"
    const val DOING = "doing"
    const val DONE = "done"
}

fun homeworkKey(guid: String?, date: LocalDate, number: Int?, subject: String): String =
    "${guid.orEmpty()}|$date|${number ?: 0}|${subject.trim().lowercase()}"

fun homeworkKey(guid: String?, date: LocalDate, lesson: Lesson): String =
    homeworkKey(guid, date, lesson.number, lesson.subject)

fun dayNoteKey(date: LocalDate): String = "day|$date"

fun lessonNoteKey(date: LocalDate, number: Int?, subject: String): String =
    "lesson|$date|${number ?: 0}|${subject.trim().lowercase()}"

class HomeworkStore(context: Context) {
    private val prefs = context.getSharedPreferences("diary_local", Context.MODE_PRIVATE)

    var activeGuid: String?
        get() = prefs.getString("active_guid", null)
        set(value) {
            prefs.edit().putString("active_guid", value).apply()
        }

    // ---- Homework statuses ----

    fun loadStatuses(guid: String): Map<String, String> {
        val raw = prefs.getString("hw_$guid", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key, "")
                if (value.isNotBlank()) out[key] = value
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveStatuses(guid: String, statuses: Map<String, String>) {
        val obj = JSONObject()
        for ((key, value) in statuses) {
            if (value.isNotBlank() && value != HomeworkStatus.TODO) obj.put(key, value)
        }
        prefs.edit().putString("hw_$guid", obj.toString()).apply()
    }

    // ---- Cached lessons for widgets and overdue list ----

    fun loadLessons(guid: String): List<LocalLesson> {
        val raw = prefs.getString("lessons_$guid", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<LocalLesson>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val date = parseIsoDate(jsonString(o, "date")) ?: continue
                val subject = jsonString(o, "subject")?.trim().orEmpty()
                if (subject.isEmpty()) continue
                out.add(
                    LocalLesson(
                        date = date,
                        number = jsonString(o, "number")?.toIntOrNull(),
                        subject = subject,
                        topic = jsonString(o, "topic")?.takeIf { it.isNotBlank() },
                        homework = jsonString(o, "homework")?.takeIf { it.isNotBlank() },
                        timeBegin = jsonString(o, "timeBegin")?.takeIf { it.isNotBlank() },
                        timeEnd = jsonString(o, "timeEnd")?.takeIf { it.isNotBlank() }
                    )
                )
            }
            out.sortedWith(
                compareBy<LocalLesson> { it.date }
                    .thenBy { it.number ?: Int.MAX_VALUE }
                    .thenBy { it.timeBegin ?: "99:99" }
            )
        }.getOrDefault(emptyList())
    }

    fun saveWeekLessons(guid: String, weekStart: LocalDate, days: Map<LocalDate, List<Lesson>>) {
        val existing = loadLessons(guid).filter { mondayOf(it.date) != weekStart }
        val fresh = mutableListOf<LocalLesson>()
        for ((date, lessons) in days) {
            for (lesson in lessons) {
                fresh.add(
                    LocalLesson(
                        date = date,
                        number = lesson.number,
                        subject = lesson.subject,
                        topic = lesson.topic,
                        homework = lesson.homework,
                        timeBegin = lesson.timeBegin,
                        timeEnd = lesson.timeEnd
                    )
                )
            }
        }
        val today = LocalDate.now()
        val merged = (existing + fresh)
            .filter { !it.date.isBefore(today.minusDays(60)) && !it.date.isAfter(today.plusDays(60)) }
            .distinctBy { Triple(it.date, it.number, it.subject) }
            .sortedWith(
                compareBy<LocalLesson> { it.date }
                    .thenBy { it.number ?: Int.MAX_VALUE }
                    .thenBy { it.timeBegin ?: "99:99" }
            )
        val arr = JSONArray()
        for (l in merged) {
            arr.put(JSONObject().apply {
                put("date", l.date.toString())
                put("number", l.number ?: JSONObject.NULL)
                put("subject", l.subject)
                put("topic", l.topic ?: JSONObject.NULL)
                put("homework", l.homework ?: JSONObject.NULL)
                put("timeBegin", l.timeBegin ?: JSONObject.NULL)
                put("timeEnd", l.timeEnd ?: JSONObject.NULL)
            })
        }
        prefs.edit().putString("lessons_$guid", arr.toString()).apply()
    }

    // ---- Offline notes ----

    fun loadNotes(guid: String): Map<String, String> {
        val raw = prefs.getString("notes_$guid", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val out = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optString(key, "")
                if (value.isNotBlank()) out[key] = value
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveNotes(guid: String, notes: Map<String, String>) {
        val obj = JSONObject()
        for ((key, value) in notes) {
            if (value.isNotBlank()) obj.put(key, value)
        }
        prefs.edit().putString("notes_$guid", obj.toString()).apply()
    }

    // ---- Marks history / widget snapshot ----

    fun loadMarksHistory(guid: String): List<MarksPeriodSummary> {
        val raw = prefs.getString("marks_history_$guid", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<MarksPeriodSummary>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = jsonString(o, "key")?.takeIf { it.isNotBlank() } ?: continue
                out.add(
                    MarksPeriodSummary(
                        key = key,
                        periodName = jsonString(o, "periodName").orEmpty(),
                        dateBegin = jsonString(o, "dateBegin").orEmpty(),
                        dateEnd = jsonString(o, "dateEnd").orEmpty(),
                        average = jsonString(o, "average")?.toDoubleOrNull(),
                        riskCount = jsonString(o, "riskCount")?.toIntOrNull() ?: 0,
                        subjectCount = jsonString(o, "subjectCount")?.toIntOrNull() ?: 0
                    )
                )
            }
            out.sortedBy { it.dateBegin }
        }.getOrDefault(emptyList())
    }

    fun saveMarksPeriod(
        guid: String,
        period: EduPeriod,
        subjects: List<SubjectMarks>,
        updatedAt: Long = System.currentTimeMillis()
    ) {
        val key = periodKeyOf(period) ?: return
        val allMarks = subjects.flatMap { it.marks }
        val allWeights = subjects.flatMap { sm ->
            effectiveWeights(sm.marks, sm.weights)
        }
        val avg = weightedAverage(allMarks, allWeights)
        val risks = allMarks.count { isRiskMark(it) }
        val summary = MarksPeriodSummary(
            key = key,
            periodName = period.name,
            dateBegin = period.dateBegin,
            dateEnd = period.dateEnd,
            average = avg,
            riskCount = risks,
            subjectCount = subjects.size
        )
        val current = loadMarksHistory(guid).filter { it.key != key } + summary
        val trimmed = current.sortedBy { it.dateBegin }.takeLast(12)
        val arr = JSONArray()
        for (s in trimmed) {
            arr.put(JSONObject().apply {
                put("key", s.key)
                put("periodName", s.periodName)
                put("dateBegin", s.dateBegin)
                put("dateEnd", s.dateEnd)
                put("average", s.average ?: JSONObject.NULL)
                put("riskCount", s.riskCount)
                put("subjectCount", s.subjectCount)
            })
        }
        val widgetArr = JSONArray()
        for (sm in subjects) {
            widgetArr.put(JSONObject().apply {
                put("subject", sm.subject)
                put("average", (sm.average ?: weightedAverage(sm.marks, sm.weights)) ?: JSONObject.NULL)
                put("riskCount", sm.marks.count { isRiskMark(it) })
            })
        }
        val snapshot = JSONObject().apply {
            put("periodName", period.name)
            put("updatedAt", updatedAt)
            put("subjects", widgetArr)
        }
        prefs.edit()
            .putString("marks_history_$guid", arr.toString())
            .putString("marks_widget_$guid", snapshot.toString())
            .apply()
    }

    fun loadMarksWidget(guid: String): MarksWidgetSnapshot? {
        val raw = prefs.getString("marks_widget_$guid", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("subjects") ?: return@runCatching null
            val subjects = mutableListOf<SubjectAverage>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val subject = jsonString(item, "subject")?.trim().orEmpty()
                if (subject.isEmpty()) continue
                subjects.add(
                    SubjectAverage(
                        subject = subject,
                        average = jsonString(item, "average")?.toDoubleOrNull(),
                        riskCount = jsonString(item, "riskCount")?.toIntOrNull() ?: 0
                    )
                )
            }
            if (subjects.isEmpty()) null
            else MarksWidgetSnapshot(
                periodName = jsonString(o, "periodName").orEmpty(),
                updatedAt = jsonString(o, "updatedAt")?.toLongOrNull() ?: 0L,
                subjects = subjects
            )
        }.getOrNull()
    }

    private fun parseIsoDate(s: String?): LocalDate? =
        if (s.isNullOrBlank()) null else runCatching { LocalDate.parse(s.trim()) }.getOrNull()
}

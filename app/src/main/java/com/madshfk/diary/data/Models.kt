package com.madshfk.diary.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

object AppInfo {
    const val VERSION = "1.0.0"
}

data class Participant(
    val guid: String,
    val name: String,
    val grade: String,
    val school: String
)

data class EduPeriod(
    val guid: String,
    val parentGuid: String,
    val name: String,
    val dateBegin: String,
    val dateEnd: String
) {
    fun beginDate(): LocalDate? = parseRuDate(dateBegin)
    fun endDate(): LocalDate? = parseRuDate(dateEnd)
}

fun periodKeyOf(p: EduPeriod?): String? =
    p?.let { "${it.name}_${it.dateBegin}_${it.dateEnd}" }

data class Lesson(
    val number: Int?,
    val subject: String,
    val topic: String?,
    val homework: String?,
    val prevHomework: String?,
    val prevHomeworkDate: String?,
    val teacher: String?,
    val marks: List<String>,
    val absences: List<String>,
    val timeBegin: String?,
    val timeEnd: String?,
    val periodMark: String?
)

data class DiaryWeek(
    val days: Map<LocalDate, List<Lesson>>,
    val periods: List<EduPeriod>,
    val fromCache: Boolean = false,
    val fetchedAt: Long? = null,
    val offline: Boolean = false,
    val offlineMessage: String? = null
)

data class MarkDetail(
    val mark: String,
    val weight: Double? = null,
    val date: String? = null,
    val periodName: String? = null,
    val type: String? = null,
    val comment: String? = null
)

data class SubjectMarks(
    val subject: String,
    val marks: List<String>,
    val average: Double?,
    val passes: Int? = null,
    val illes: Int? = null,
    val noshow: Int? = null,
    val weights: List<Double> = emptyList(),
    val details: List<MarkDetail> = emptyList()
)

data class MarksResult(
    val subjects: List<SubjectMarks>,
    val fromCache: Boolean = false,
    val fetchedAt: Long? = null,
    val offline: Boolean = false,
    val offlineMessage: String? = null
)

private val RU_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

fun parseRuDate(s: String?): LocalDate? {
    if (s.isNullOrBlank()) return null
    return try {
        LocalDate.parse(s.trim(), RU_DATE)
    } catch (e: Exception) {
        null
    }
}

fun formatRuDate(d: LocalDate): String = d.format(RU_DATE)

fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun cleanHomework(h: String?): String? {
    if (h.isNullOrBlank()) return null
    val t = h.trim()
    val lower = t.lowercase()
    if (lower == "нет" || lower == "не задано" || lower == "-" || lower.contains("нет домашнего задания")) {
        return null
    }
    return t
}

fun parseLessonTime(raw: String?): LocalTime? {
    val t = raw?.trim().orEmpty()
    if (t.length < 5) return null
    return runCatching { LocalTime.parse(t.take(5)) }.getOrNull()
}

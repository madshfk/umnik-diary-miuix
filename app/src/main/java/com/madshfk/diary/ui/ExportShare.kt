package com.madshfk.diary.ui

import android.content.Context
import android.content.Intent
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.Lesson
import com.madshfk.diary.data.dayNoteKey
import com.madshfk.diary.data.effectiveLessonTime
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.lessonNoteKey
import java.time.LocalDate

/** Text export of homework for a day or a whole week, plus Android share sheet. */
object ExportShare {
    fun dayText(
        date: LocalDate,
        lessons: List<Lesson>,
        guid: String?,
        statuses: Map<String, String>,
        notes: Map<String, String>,
        shortened: Boolean
    ): String {
        val sb = StringBuilder()
        sb.appendLine("weer diary · ${dayFullText(date)}")
        sb.appendLine()
        if (lessons.isEmpty()) {
            sb.appendLine("Уроков нет")
        } else {
            lessons.forEach { appendLesson(sb, date, it, guid, statuses, notes, shortened) }
        }
        notes[dayNoteKey(date)]?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine()
            sb.appendLine("Заметка дня: $it")
        }
        return sb.toString().trim()
    }

    fun weekText(
        weekStart: LocalDate,
        days: Map<LocalDate, List<Lesson>>,
        guid: String?,
        statuses: Map<String, String>,
        notes: Map<String, String>,
        shortened: Boolean
    ): String {
        val sb = StringBuilder()
        sb.appendLine("weer diary · неделя ${weekRangeText(weekStart)}")
        val hasAny = (0..6).any { days[weekStart.plusDays(it.toLong())].orEmpty().isNotEmpty() }
        if (!hasAny) {
            sb.appendLine()
            sb.appendLine("Уроков нет")
            return sb.toString().trim()
        }
        for (i in 0..6) {
            val date = weekStart.plusDays(i.toLong())
            val lessons = days[date].orEmpty()
            val dayNote = notes[dayNoteKey(date)]?.takeIf { it.isNotBlank() }
            if (lessons.isEmpty() && dayNote == null) continue
            sb.appendLine()
            sb.appendLine("— ${dayFullText(date)} —")
            lessons.forEach { appendLesson(sb, date, it, guid, statuses, notes, shortened) }
            if (dayNote != null) sb.appendLine("Заметка дня: $dayNote")
        }
        return sb.toString().trim()
    }

    private fun appendLesson(
        sb: StringBuilder,
        date: LocalDate,
        lesson: Lesson,
        guid: String?,
        statuses: Map<String, String>,
        notes: Map<String, String>,
        shortened: Boolean
    ) {
        val (begin, end) = effectiveLessonTime(
            lesson.number,
            lesson.timeBegin,
            lesson.timeEnd,
            shortened
        )
        val time = listOfNotNull(begin, end).joinToString("–")
        val title = buildString {
            lesson.number?.let { append("$it. ") }
            append(lesson.subject)
            if (time.isNotBlank()) append(" ($time)")
        }
        sb.appendLine(title)
        lesson.topic?.takeIf { it.isNotBlank() }?.let { sb.appendLine("  Тема: $it") }
        lesson.homework?.takeIf { it.isNotBlank() }?.let { hw ->
            val status = statuses[homeworkKey(guid, date, lesson.number, lesson.subject)]
            val mark = when (status) {
                HomeworkStatus.DONE -> " [выполнено]"
                HomeworkStatus.DOING -> " [в работе]"
                else -> ""
            }
            sb.appendLine("  ДЗ$mark: $hw")
        }
        notes[lessonNoteKey(date, lesson.number, lesson.subject)]?.takeIf { it.isNotBlank() }?.let {
            sb.appendLine("  Заметка: $it")
        }
    }

    fun share(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "weer diary")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Поделиться ДЗ").apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}

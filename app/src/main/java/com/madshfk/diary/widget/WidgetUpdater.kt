package com.madshfk.diary.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.madshfk.diary.MainActivity
import com.madshfk.diary.R
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.HomeworkStore
import com.madshfk.diary.data.LocalLesson
import com.madshfk.diary.data.SettingsStore
import com.madshfk.diary.data.effectiveLessonTime
import com.madshfk.diary.data.homeworkKey
import com.madshfk.diary.data.parseLessonTime
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

object WidgetUpdater {
    fun updateAll(context: Context) {
        updateSchedule(context)
        updateMarks(context)
    }

    fun updateSchedule(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val store = HomeworkStore(context)
        val shortened = SettingsStore(context).load().shortenedLessons
        val guid = store.activeGuid
        val lessons = if (guid != null) store.loadLessons(guid) else emptyList()
        val statuses = if (guid != null) store.loadStatuses(guid) else emptyMap()

        val nowDate = LocalDate.now()
        val nowTime = LocalTime.now()
        val todayLessons = lessons.filter { it.date == nowDate }
            .sortedWith(compareBy<LocalLesson> { it.number ?: Int.MAX_VALUE }.thenBy { it.timeBegin ?: "99:99" })

        fun window(l: LocalLesson): Pair<LocalTime, LocalTime>? {
            val (effBegin, effEnd) = effectiveLessonTime(l.number, l.timeBegin, l.timeEnd, shortened)
            val begin = parseLessonTime(effBegin) ?: return null
            val end = parseLessonTime(effEnd) ?: begin.plusMinutes(45)
            return begin to end
        }

        val current = todayLessons.firstOrNull { l ->
            val w = window(l) ?: return@firstOrNull false
            !nowTime.isBefore(w.first) && nowTime.isBefore(w.second)
        }
        val nextToday = todayLessons.firstOrNull { l ->
            val w = window(l) ?: return@firstOrNull false
            w.first.isAfter(nowTime)
        }
        val future = lessons
            .filter { it.date.isAfter(nowDate) }
            .sortedWith(
                compareBy<LocalLesson> { it.date }
                    .thenBy { it.number ?: Int.MAX_VALUE }
                    .thenBy { it.timeBegin ?: "99:99" }
            )
            .firstOrNull()

        val chosen = current ?: nextToday ?: future
        val subtitle: String
        val body: String
        if (chosen == null) {
            subtitle = if (lessons.isEmpty()) "Нет данных" else "Уроков не найдено"
            body = if (lessons.isEmpty()) "Откройте приложение, чтобы загрузить расписание" else "На ближайшие дни уроков нет"
        } else {
            subtitle = when {
                chosen === current -> "Сейчас идёт"
                chosen === nextToday -> "Следующий урок · сегодня"
                chosen.date == nowDate.plusDays(1) -> "Следующий урок · завтра"
                else -> "Следующий урок · ${dayNum(chosen.date)}"
            }
            val (effBegin, effEnd) = effectiveLessonTime(chosen.number, chosen.timeBegin, chosen.timeEnd, shortened)
            val time = buildString {
                effBegin?.take(5)?.let { append(it) }
                effEnd?.take(5)?.let {
                    if (isNotEmpty()) append("–")
                    append(it)
                }
            }
            body = listOfNotNull(
                chosen.number?.let { "$it." },
                chosen.subject,
                time.takeIf { it.isNotBlank() }
            ).joinToString(" ")
        }

        val chosenHomework = chosen?.homework?.takeIf { it.isNotBlank() }
        val pendingLesson = lessons.asSequence()
            .filter { !it.date.isBefore(nowDate) }
            .filter { l ->
                val hw = l.homework
                hw != null && hw.isNotBlank() && statuses[homeworkKey(guid, l.date, l.number, l.subject)] != HomeworkStatus.DONE
            }
            .sortedWith(
                compareBy<LocalLesson> { it.date }
                    .thenBy { it.number ?: Int.MAX_VALUE }
                    .thenBy { it.timeBegin ?: "99:99" }
            )
            .firstOrNull()

        val homeworkText: String
        if (chosenHomework != null && chosen != null) {
            val status = statuses[homeworkKey(guid, chosen.date, chosen.number, chosen.subject)]
            val suffix = when (status) {
                HomeworkStatus.DONE -> " · выполнено"
                HomeworkStatus.DOING -> " · в работе"
                else -> ""
            }
            homeworkText = "ДЗ: ${chosenHomework.take(150)}$suffix"
        } else if (pendingLesson != null) {
            val prefix = if (pendingLesson.date == nowDate) "ДЗ на сегодня" else "ДЗ на ${dayNum(pendingLesson.date)}"
            homeworkText = "$prefix (${pendingLesson.subject}): ${pendingLesson.homework.orEmpty().take(130)}"
        } else {
            homeworkText = ""
        }

        val views = RemoteViews(context.packageName, R.layout.widget_schedule)
        views.setTextViewText(R.id.widget_schedule_title, "weer diary")
        views.setTextViewText(R.id.widget_schedule_subtitle, subtitle)
        views.setTextViewText(R.id.widget_schedule_body, body)
        if (homeworkText.isBlank()) {
            views.setViewVisibility(R.id.widget_schedule_homework, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_schedule_homework, View.VISIBLE)
            views.setTextViewText(R.id.widget_schedule_homework, homeworkText)
        }
        views.setOnClickPendingIntent(R.id.widget_schedule_root, openApp(context, 0))
        for (id in ids) manager.updateAppWidget(id, views)
    }

    fun updateMarks(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, MarksWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val store = HomeworkStore(context)
        val guid = store.activeGuid
        val snapshot = if (guid != null) store.loadMarksWidget(guid) else null

        val subtitle: String
        val body: String
        if (snapshot == null || snapshot.subjects.isEmpty()) {
            subtitle = "Нет данных"
            body = "Откройте раздел «Оценки», чтобы загрузить средние баллы"
        } else {
            subtitle = snapshot.periodName.ifBlank { "Текущий период" }
            val lines = snapshot.subjects.take(6).map { s ->
                val avg = s.average?.let { String.format(Locale.US, "%.2f", it) } ?: "—"
                val risk = if (s.riskCount > 0) " (!)" else ""
                "${s.subject} — $avg$risk"
            }.toMutableList()
            if (snapshot.subjects.size > 6) lines.add("… и ещё ${snapshot.subjects.size - 6}")
            body = lines.joinToString("\n")
        }

        val views = RemoteViews(context.packageName, R.layout.widget_marks)
        views.setTextViewText(R.id.widget_marks_title, "Средние баллы")
        views.setTextViewText(R.id.widget_marks_subtitle, subtitle)
        views.setTextViewText(R.id.widget_marks_body, body)
        views.setOnClickPendingIntent(R.id.widget_marks_root, openApp(context, 1))
        for (id in ids) manager.updateAppWidget(id, views)
    }

    private fun openApp(context: Context, tab: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("tab", tab)
        }
        return PendingIntent.getActivity(
            context,
            100 + tab,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun dayNum(date: LocalDate): String =
        String.format(Locale.US, "%02d.%02d", date.dayOfMonth, date.monthValue)
}

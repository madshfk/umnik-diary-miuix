package com.madshfk.diary

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.madshfk.diary.data.HomeworkStatus
import com.madshfk.diary.data.HomeworkStore
import com.madshfk.diary.data.LocalLesson
import com.madshfk.diary.data.SettingsStore
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object ReminderScheduler {
    const val CHANNEL_ID = "homework_reminders"
    private const val REQUEST_CODE = 1900
    const val NOTIFICATION_ID = 1901

    fun update(context: Context) {
        val enabled = SettingsStore(context).load().remindersEnabled
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pending = pendingIntent(context)
        if (!enabled) {
            alarmManager.cancel(pending)
            return
        }
        val now = ZonedDateTime.now()
        var trigger = now.toLocalDate().atTime(19, 0).atZone(ZoneId.systemDefault())
        if (!trigger.isAfter(now)) trigger = trigger.plusDays(1)
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                trigger.toInstant().toEpochMilli(),
                pending
            )
        }
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun buildReminderText(context: Context): Pair<String, String>? {
        val store = HomeworkStore(context)
        val guid = store.activeGuid ?: return null
        val lessons = store.loadLessons(guid)
        val statuses = store.loadStatuses(guid)
        val tomorrow = LocalDate.now().plusDays(1)
        val tomorrowLessons = lessons.filter { it.date == tomorrow }
        if (tomorrowLessons.isEmpty()) return null

        val pending = tomorrowLessons.filter { lesson ->
            val hw = lesson.homework ?: return@filter false
            hw.isNotBlank() && statuses[homeworkKeyFor(guid, lesson)] != HomeworkStatus.DONE
        }
        val controls = tomorrowLessons.filter { isControlWork(it) }
        if (pending.isEmpty() && controls.isEmpty()) return null

        val title = when {
            pending.isNotEmpty() && controls.isNotEmpty() -> "Завтра: ДЗ и контрольная"
            controls.isNotEmpty() -> "Завтра контрольная работа"
            else -> "Невыполненное ДЗ на завтра"
        }
        val lines = mutableListOf<String>()
        for (l in pending.take(5)) {
            val hw = l.homework.orEmpty().replace(Regex("\\s+"), " ").trim().take(110)
            lines.add("${l.subject}: $hw")
        }
        val pendingSubjects = pending.map { it.subject.lowercase() }.toSet()
        for (l in controls) {
            val marker = l.topic?.takeIf { it.isNotBlank() }?.take(80)
                ?: l.homework?.takeIf { it.isNotBlank() }?.take(80)
                ?: ""
            if (l.subject.lowercase() !in pendingSubjects) {
                lines.add("Контрольная: ${l.subject}" + if (marker.isNotEmpty()) " — $marker" else "")
            }
        }
        if (lines.isEmpty()) return null
        return title to lines.joinToString("\n")
    }

    private fun homeworkKeyFor(guid: String, lesson: LocalLesson): String =
        com.madshfk.diary.data.homeworkKey(guid, lesson.date, lesson.number, lesson.subject)

    private fun isControlWork(lesson: LocalLesson): Boolean {
        val text = listOfNotNull(lesson.topic, lesson.homework).joinToString(" ").lowercase()
        if (text.isBlank()) return false
        return controlKeywords.any { text.contains(it) }
    }

    private val controlKeywords = listOf(
        "контрольн",
        "самостоятельн",
        "проверочн",
        "диктант",
        "зачёт",
        "зачет",
        "тест",
        "срез",
        "пробн"
    )

    internal fun showNotification(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Напоминания о ДЗ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Вечерние напоминания о невыполненном ДЗ и контрольных"
            }
            manager.createNotificationChannel(channel)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            1901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_diary)
            .setContentTitle(title)
            .setContentText(text.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val enabled = SettingsStore(context).load().remindersEnabled
        if (!enabled) return
        val content = ReminderScheduler.buildReminderText(context)
        if (content != null) {
            ReminderScheduler.showNotification(context, content.first, content.second)
        }
        ReminderScheduler.update(context)
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.update(context)
        }
    }
}

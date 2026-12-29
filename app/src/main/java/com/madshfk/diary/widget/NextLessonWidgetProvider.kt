package com.madshfk.diary.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

internal const val ACTION_REFRESH_NEXT_LESSON = "com.madshfk.diary.widget.REFRESH_NEXT_LESSON"

class NextLessonWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateNextLesson(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_NEXT_LESSON) {
            WidgetUpdater.updateNextLesson(context)
        } else {
            super.onReceive(context, intent)
        }
    }
}

package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.model.BuiltInDhikrs
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DhikrReminderWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.ACTION_REFRESH_REMINDER_WIDGET"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, DhikrReminderWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                val prefs = AppPreferences(context)
                val settings = prefs.current()
                val period = TimeSchedule.currentPeriod()
                val category = TimeSchedule.periodToCategory(period)
                val today = TimeSchedule.todayDateKey()
                val dao = AppDatabase.getInstance(context).dhikrDao()
                val repo = com.example.data.repository.DhikrRepository(dao, prefs)
                val activeItems = repo.getActiveItemsForCategorySync(category)
                val activeIds = activeItems.map { it.id }.toSet()
                val total = activeItems.size
                val progress = dao.getProgressForCategorySync(today, category.id)
                val completed = progress.count { it.completed && activeIds.contains(it.dhikrId) }
                val isDay = TimeSchedule.isDayBackground(settings.appearanceMode, period)

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(NotificationHelper.EXTRA_OPEN_CATEGORY, category.id)
                }
                val openPending = PendingIntent.getActivity(
                    context,
                    3001,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val refreshIntent = Intent(context, DhikrReminderWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    3002,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_dhikr_reminder)
                    views.setInt(
                        R.id.widget_reminder_root,
                        "setBackgroundResource",
                        if (isDay) R.drawable.widget_bg_day else R.drawable.widget_bg_night,
                    )
                    views.setTextViewText(R.id.widget_reminder_badge, period.badgeLabel)
                    views.setTextViewText(R.id.widget_reminder_title, period.title)
                    views.setTextViewText(
                        R.id.widget_reminder_subtitle,
                        "$completed of $total completed",
                    )
                    views.setProgressBar(R.id.widget_reminder_progress, total.coerceAtLeast(1), completed, false)
                    views.setTextViewText(
                        R.id.widget_reminder_action,
                        when {
                            total > 0 && completed >= total -> "Completed · Review  ›"
                            completed > 0 -> "Continue Dhikr  ›"
                            else -> "Start Dhikr  ›"
                        },
                    )
                    views.setOnClickPendingIntent(R.id.widget_reminder_root, openPending)
                    views.setOnClickPendingIntent(R.id.widget_reminder_action, openPending)
                    views.setOnClickPendingIntent(R.id.widget_reminder_refresh, refreshPending)
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}

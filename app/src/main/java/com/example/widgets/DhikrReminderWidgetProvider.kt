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
import com.example.data.model.DhikrPeriod
import com.example.data.translations.DhikrTranslations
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
        val pendingResult = goAsync()
        updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds) {
            pendingResult.finish()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            val pendingResult = goAsync()
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(
                ComponentName(appCtx, DhikrReminderWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(appCtx, manager, ids) { pendingResult.finish() }
            } else {
                pendingResult.finish()
            }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.ACTION_REFRESH_REMINDER_WIDGET"

        fun updateAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(
                ComponentName(appCtx, DhikrReminderWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                updateWidgets(appCtx, manager, ids, onComplete = null)
            }
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            onComplete: (() -> Unit)? = null,
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    DhikrTranslations.init(context)
                    val prefs = AppPreferences(context)
                    val settings = prefs.current()
                    val lang = settings.selectedLanguage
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

                    val badgeText = when (period) {
                        DhikrPeriod.MORNING -> DhikrTranslations.ui("now_morning", lang, period.badgeLabel)
                        DhikrPeriod.EVENING -> DhikrTranslations.ui("now_evening", lang, period.badgeLabel)
                        DhikrPeriod.BEDTIME -> DhikrTranslations.ui("now_bedtime", lang, period.badgeLabel)
                    }
                    val titleText = when (period) {
                        DhikrPeriod.MORNING -> DhikrTranslations.ui("morning_title", lang, period.title)
                        DhikrPeriod.EVENING -> DhikrTranslations.ui("evening_title", lang, period.title)
                        DhikrPeriod.BEDTIME -> DhikrTranslations.ui("bedtime_title", lang, period.title)
                    }
                    val subtitleText = DhikrTranslations.uiFormat(
                        "widget_completed_fmt",
                        lang,
                        "{0} of {1} completed",
                        completed,
                        total,
                    )
                    val actionText = when {
                        total > 0 && completed >= total -> DhikrTranslations.ui("widget_action_done", lang, "Completed · Review  ›")
                        completed > 0 -> DhikrTranslations.ui("widget_action_continue", lang, "Continue Dhikr  ›")
                        else -> DhikrTranslations.ui("widget_action_start", lang, "Start Dhikr  ›")
                    }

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
                        views.setTextViewText(R.id.widget_reminder_badge, badgeText)
                        views.setTextViewText(R.id.widget_reminder_title, titleText)
                        views.setTextViewText(R.id.widget_reminder_subtitle, subtitleText)
                        views.setProgressBar(R.id.widget_reminder_progress, total.coerceAtLeast(1), completed, false)
                        views.setTextViewText(R.id.widget_reminder_action, actionText)
                        views.setOnClickPendingIntent(R.id.widget_reminder_root, openPending)
                        views.setOnClickPendingIntent(R.id.widget_reminder_action, openPending)
                        views.setOnClickPendingIntent(R.id.widget_reminder_refresh, refreshPending)
                        manager.updateAppWidget(widgetId, views)
                    }
                } catch (_: Exception) {
                    // Prevent widget broadcast crash on any unexpected storage error
                } finally {
                    onComplete?.invoke()
                }
            }
        }
    }
}

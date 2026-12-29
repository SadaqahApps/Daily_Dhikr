package com.example.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.model.BuiltInMorning
import com.example.data.repository.DhikrRepository
import com.example.data.translations.DhikrTranslations
import com.example.data.translations.TransliterationLocalizer
import com.example.ui.screens.categoryLabelForDhikr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

open class CustomDuaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        updateWidgets(context.applicationContext, appWidgetManager, appWidgetIds, forceAdvanceId = null) {
            pendingResult.finish()
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        updateWidgets(context.applicationContext, appWidgetManager, intArrayOf(appWidgetId), forceAdvanceId = null) {
            pendingResult.finish()
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val prefs = AppPreferences(context)
        appWidgetIds.forEach { widgetId ->
            cancelRotation(context, widgetId)
            prefs.clearWidgetInstance(widgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH -> {
                val pendingResult = goAsync()
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val ids = getAllWidgetIds(appCtx, manager)
                if (ids.isNotEmpty()) {
                    updateWidgets(appCtx, manager, ids, forceAdvanceId = null) { pendingResult.finish() }
                } else {
                    pendingResult.finish()
                }
                return
            }
            ACTION_NEXT_DUA, ACTION_ROTATE_DUA -> {
                val pendingResult = goAsync()
                val appCtx = context.applicationContext
                val manager = AppWidgetManager.getInstance(appCtx)
                val widgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID,
                )
                if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    updateWidgets(appCtx, manager, intArrayOf(widgetId), forceAdvanceId = widgetId) {
                        pendingResult.finish()
                    }
                } else {
                    val ids = getAllWidgetIds(appCtx, manager)
                    if (ids.isNotEmpty()) {
                        updateWidgets(appCtx, manager, ids, forceAdvanceId = null) { pendingResult.finish() }
                    } else {
                        pendingResult.finish()
                    }
                }
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.example.ACTION_REFRESH_CUSTOM_WIDGET"
        const val ACTION_NEXT_DUA = "com.example.ACTION_NEXT_CUSTOM_WIDGET_DUA"
        const val ACTION_ROTATE_DUA = "com.example.ACTION_ROTATE_CUSTOM_WIDGET_DUA"
        const val EXTRA_OPEN_DHIKR_ID = "extra_open_dhikr_id"

        private fun getAllWidgetIds(context: Context, manager: AppWidgetManager): IntArray {
            val classes = listOf(
                CustomDuaWidgetProvider::class.java,
                CustomDuaWidgetSmallProvider::class.java,
                CustomDuaWidgetLargeProvider::class.java,
            )
            return classes.flatMap { cls ->
                manager.getAppWidgetIds(ComponentName(context, cls)).toList()
            }.distinct().toIntArray()
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = getAllWidgetIds(context, manager)
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids, forceAdvanceId = null, onComplete = null)
            }
        }

        fun updateSingle(context: Context, appWidgetId: Int) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val prefs = AppPreferences(appCtx)
            val rotHours = prefs.getWidgetRotationHoursForInstance(appWidgetId)
            CoroutineScope(Dispatchers.IO).launch {
                val repo = DhikrRepository(
                    dao = AppDatabase.getInstance(appCtx).dhikrDao(),
                    preferences = prefs,
                )
                val count = if (prefs.hasExplicitWidgetConfigForInstance(appWidgetId)) {
                    prefs.getWidgetDhikrIdsForInstance(appWidgetId).size
                } else {
                    repo.getBookmarkedDhikrsSync().size
                }
                scheduleOrCancelRotation(appCtx, appWidgetId, count, rotHours)
                updateWidgets(appCtx, manager, intArrayOf(appWidgetId), forceAdvanceId = null, onComplete = null)
            }
        }

        /** Syncs all placed Custom Dua widgets with the user's bookmarked duas & rotation interval. */
        fun syncAllInstancesFromBookmarks(
            context: Context,
            forceClearCustom: Boolean = false,
        ) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = getAllWidgetIds(appCtx, manager)
            if (ids.isEmpty()) return
            val prefs = AppPreferences(appCtx)
            val settings = prefs.current()
            CoroutineScope(Dispatchers.IO).launch {
                val repo = DhikrRepository(
                    dao = AppDatabase.getInstance(appCtx).dhikrDao(),
                    preferences = prefs,
                )
                val bookmarkCount = repo.getBookmarkedDhikrsSync().size
                ids.forEach { widgetId ->
                    prefs.syncBookmarkWidgetConfigToInstance(widgetId, forceClearCustom = forceClearCustom)
                    val count = if (prefs.hasExplicitWidgetConfigForInstance(widgetId)) {
                        prefs.getWidgetDhikrIdsForInstance(widgetId).size
                    } else {
                        bookmarkCount
                    }
                    scheduleOrCancelRotation(
                        appCtx,
                        widgetId,
                        count,
                        settings.widgetRotationHours,
                    )
                }
                updateWidgets(appCtx, manager, ids, forceAdvanceId = null, onComplete = null)
            }
        }

        fun rescheduleAllRotations(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = getAllWidgetIds(appCtx, manager)
            if (ids.isEmpty()) return
            val prefs = AppPreferences(appCtx)
            CoroutineScope(Dispatchers.IO).launch {
                val repo = DhikrRepository(
                    dao = AppDatabase.getInstance(appCtx).dhikrDao(),
                    preferences = prefs,
                )
                val bookmarkCount = repo.getBookmarkedDhikrsSync().size
                ids.forEach { widgetId ->
                    val count = if (prefs.hasExplicitWidgetConfigForInstance(widgetId)) {
                        prefs.getWidgetDhikrIdsForInstance(widgetId).size
                    } else {
                        bookmarkCount
                    }
                    val hours = prefs.getWidgetRotationHoursForInstance(widgetId)
                    scheduleOrCancelRotation(appCtx, widgetId, count, hours)
                }
            }
        }

        fun scheduleOrCancelRotation(
            context: Context,
            appWidgetId: Int,
            itemCount: Int,
            rotationHours: Int,
        ) {
            if (itemCount > 1 && rotationHours > 0) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val intervalMs = rotationHours * 60L * 60L * 1000L
                val pending = buildRotatePendingIntent(context, appWidgetId)
                alarmManager.cancel(pending)
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC,
                    System.currentTimeMillis() + intervalMs,
                    intervalMs,
                    pending,
                )
            } else {
                cancelRotation(context, appWidgetId)
            }
        }

        private fun cancelRotation(context: Context, appWidgetId: Int) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(buildRotatePendingIntent(context, appWidgetId))
        }

        private fun buildRotatePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, CustomDuaWidgetProvider::class.java).apply {
                action = ACTION_ROTATE_DUA
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                5000 + appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun buildNextPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, CustomDuaWidgetProvider::class.java).apply {
                action = ACTION_NEXT_DUA
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getBroadcast(
                context,
                6000 + appWidgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            forceAdvanceId: Int?,
            onComplete: (() -> Unit)? = null,
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appCtx = context.applicationContext
                    DhikrTranslations.init(appCtx)
                    val prefs = AppPreferences(appCtx)
                    val settings = prefs.current()
                    val lang = settings.selectedLanguage
                    val approxLocation = prefs.getApproxLocation()
                    val period = TimeSchedule.currentPeriod(
                        latitude = approxLocation?.first,
                        longitude = approxLocation?.second,
                    )
                    val isDay = TimeSchedule.isDayBackground(settings.appearanceMode, period)
                    val repo = DhikrRepository(
                        dao = AppDatabase.getInstance(appCtx).dhikrDao(),
                        preferences = prefs,
                    )

                    val bookmarkedList = repo.getBookmarkedDhikrsSync()
                    val fallbackList = bookmarkedList.ifEmpty {
                        repo.getAllWidgetCandidateDhikrsSync()
                    }.ifEmpty {
                        listOf(BuiltInMorning.items.first())
                    }
                    val nowMs = System.currentTimeMillis()
                    val nextLabel = DhikrTranslations.ui("widget_next", lang, "Next ›")

                    appWidgetIds.forEach { widgetId ->
                        val resolvedItems = if (prefs.hasExplicitWidgetConfigForInstance(widgetId)) {
                            prefs.getWidgetDhikrIdsForInstance(widgetId)
                                .mapNotNull { repo.getDhikrByIdSync(it) }
                                .ifEmpty { fallbackList }
                        } else {
                            fallbackList
                        }
                        val rotationHours = prefs.getWidgetRotationHoursForInstance(widgetId)

                        var index = prefs.getWidgetCurrentIndexForInstance(widgetId)
                        if (index >= resolvedItems.size) index = 0

                        val lastRotateMs = prefs.getWidgetLastRotateMsForInstance(widgetId)
                        val intervalMs = rotationHours * 60L * 60L * 1000L
                        val elapsedReady = resolvedItems.size > 1 &&
                            rotationHours > 0 &&
                            lastRotateMs > 0L &&
                            (nowMs - lastRotateMs) >= intervalMs

                        if (resolvedItems.size > 1 && (forceAdvanceId == widgetId || elapsedReady)) {
                            index = (index + 1) % resolvedItems.size
                            prefs.setWidgetCurrentIndexForInstance(widgetId, index)
                        } else if (lastRotateMs == 0L) {
                            prefs.setWidgetCurrentIndexForInstance(widgetId, index)
                        }

                        val dhikr = resolvedItems[index]
                        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(EXTRA_OPEN_DHIKR_ID, dhikr.id)
                        }
                        val openPending = PendingIntent.getActivity(
                            appCtx,
                            4000 + widgetId,
                            openIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )

                        val localizedTitle = if (dhikr.isCustom) {
                            dhikr.title
                        } else {
                            DhikrTranslations.titleFor(dhikr.id, lang, dhikr.title)
                        }
                        val localizedTranslation = if (dhikr.isCustom) {
                            dhikr.translation
                        } else {
                            DhikrTranslations.translationFor(dhikr.id, lang, dhikr.translation)
                        }

                        val hideBody = lang.hidesTranslationAndTransliteration
                        val localizedTranslit = TransliterationLocalizer.localize(
                            dhikr.transliteration,
                            lang,
                            dhikr.arabic,
                        )
                        val bodyText = if (hideBody) {
                            ""
                        } else {
                            when {
                                settings.showTranslation && localizedTranslation.isNotBlank() -> localizedTranslation
                                settings.showTransliteration && localizedTranslit.isNotBlank() -> localizedTranslit
                                localizedTranslation.isNotBlank() -> localizedTranslation
                                else -> localizedTranslit
                            }
                        }

                        val baseTag = if (dhikr.isCustom) {
                            DhikrTranslations.ui("widget_tag_custom", lang, "Custom · Dua")
                        } else {
                            val catShort = categoryLabelForDhikr(dhikr, lang)
                            DhikrTranslations.uiFormat(
                                "widget_tag_bookmarked_fmt",
                                lang,
                                "Bookmarked · {0}",
                                catShort,
                            )
                        }
                        val tagText = buildString {
                            if (resolvedItems.size > 1) {
                                append("${index + 1}/${resolvedItems.size} · ")
                            }
                            append(baseTag)
                            if (resolvedItems.size > 1 && rotationHours > 0) {
                                append(" · ${rotationHours}h")
                            }
                        }

                        val options = manager.getAppWidgetOptions(widgetId)
                        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
                        val isCompact = minW < 200 || minH < 115
                        val isLarge = minH >= 185

                        val views = RemoteViews(appCtx.packageName, R.layout.widget_custom_dua)
                        views.setInt(
                            R.id.widget_custom_root,
                            "setBackgroundResource",
                            if (isDay) R.drawable.widget_bg_day else R.drawable.widget_bg_night,
                        )
                        views.setTextViewText(R.id.widget_custom_tag, tagText)
                        views.setTextViewText(R.id.widget_custom_count, "${dhikr.targetCount}×")
                        views.setTextViewText(R.id.widget_custom_title, localizedTitle)
                        views.setTextViewText(R.id.widget_custom_arabic, dhikr.arabic)
                        views.setTextViewText(R.id.widget_custom_body, bodyText)
                        views.setTextViewTextSize(
                            R.id.widget_custom_title,
                            TypedValue.COMPLEX_UNIT_SP,
                            when {
                                isCompact -> 12f
                                isLarge -> 17f
                                else -> 15f
                            },
                        )
                        views.setTextViewTextSize(
                            R.id.widget_custom_arabic,
                            TypedValue.COMPLEX_UNIT_SP,
                            when {
                                isCompact -> 14f
                                isLarge -> 20f
                                else -> 17f
                            },
                        )
                        views.setTextViewTextSize(
                            R.id.widget_custom_body,
                            TypedValue.COMPLEX_UNIT_SP,
                            when {
                                isCompact -> 10.5f
                                isLarge -> 13.5f
                                else -> 12f
                            },
                        )
                        views.setInt(R.id.widget_custom_arabic, "setMaxLines", when {
                            isCompact -> 2
                            isLarge -> 5
                            else -> 2
                        })
                        views.setInt(R.id.widget_custom_body, "setMaxLines", when {
                            isCompact -> 2
                            isLarge -> 6
                            else -> 3
                        })
                        views.setViewVisibility(
                            R.id.widget_custom_body,
                            if (hideBody || bodyText.isBlank()) View.GONE else View.VISIBLE,
                        )
                        views.setTextViewText(R.id.widget_custom_next, nextLabel)
                        views.setViewVisibility(
                            R.id.widget_custom_next,
                            if (resolvedItems.size > 1) View.VISIBLE else View.GONE,
                        )
                        views.setOnClickPendingIntent(R.id.widget_custom_next, buildNextPendingIntent(appCtx, widgetId))
                        views.setOnClickPendingIntent(R.id.widget_custom_root, openPending)
                        manager.updateAppWidget(widgetId, views)
                    }
                } catch (_: Exception) {
                    // Prevent broadcast receiver crashes on unexpected storage/widget errors
                } finally {
                    onComplete?.invoke()
                }
            }
        }
    }
}

class CustomDuaWidgetSmallProvider : CustomDuaWidgetProvider()
class CustomDuaWidgetLargeProvider : CustomDuaWidgetProvider()


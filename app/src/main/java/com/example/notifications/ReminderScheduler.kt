package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_DHIKR_REMINDER = "com.example.ACTION_DHIKR_REMINDER"
    const val EXTRA_CATEGORY_ID = "extra_category_id"

    private const val REQ_MORNING = 2001
    private const val REQ_EVENING = 2002
    private const val REQ_BEDTIME = 2003
    private const val MIN_NEXT_DAY_GUARD_MS = 60_000L

    fun syncAll(context: Context, settings: AppSettings) {
        NotificationHelper.ensureChannel(context)
        if (!settings.notificationsEnabled) {
            cancel(context, DhikrCategory.MORNING)
            cancel(context, DhikrCategory.EVENING)
            cancel(context, DhikrCategory.BEDTIME)
            return
        }

        if (settings.morningReminderEnabled) {
            scheduleDaily(context, DhikrCategory.MORNING, settings.morningReminderHour, settings.morningReminderMinute)
        } else {
            cancel(context, DhikrCategory.MORNING)
        }

        if (settings.eveningReminderEnabled) {
            scheduleDaily(context, DhikrCategory.EVENING, settings.eveningReminderHour, settings.eveningReminderMinute)
        } else {
            cancel(context, DhikrCategory.EVENING)
        }

        if (settings.bedtimeReminderEnabled) {
            scheduleDaily(context, DhikrCategory.BEDTIME, settings.bedtimeReminderHour, settings.bedtimeReminderMinute)
        } else {
            cancel(context, DhikrCategory.BEDTIME)
        }
    }

    /**
     * Reschedules only the category that just triggered so the next occurrence fires
     * at the same local wall-clock time on the following day (DST-safe).
     */
    fun syncAfterTrigger(context: Context, settings: AppSettings, category: DhikrCategory) {
        if (!settings.notificationsEnabled) {
            cancel(context, category)
            return
        }
        val (enabled, hour, minute) = when (category) {
            DhikrCategory.MORNING -> Triple(settings.morningReminderEnabled, settings.morningReminderHour, settings.morningReminderMinute)
            DhikrCategory.EVENING -> Triple(settings.eveningReminderEnabled, settings.eveningReminderHour, settings.eveningReminderMinute)
            DhikrCategory.BEDTIME -> Triple(settings.bedtimeReminderEnabled, settings.bedtimeReminderHour, settings.bedtimeReminderMinute)
            else -> return
        }
        if (enabled) {
            scheduleDaily(context, category, hour, minute, forceNextDay = true)
        } else {
            cancel(context, category)
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Fall through to app details screen
            }
        }
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallback)
        } catch (_: Exception) {
            // No settings handler available
        }
    }

    fun computeNextTriggerMillis(
        hour24: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        forceNextDay: Boolean = false,
    ): Long {
        val safeHour = hour24.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, safeMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay) {
                // Guard against AlarmManager waking slightly before the scheduled minute
                while (timeInMillis <= nowMillis + MIN_NEXT_DAY_GUARD_MS) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            } else if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    fun scheduleDaily(
        context: Context,
        category: DhikrCategory,
        hour24: Int,
        minute: Int,
        forceNextDay: Boolean = false,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context, category)
        val triggerAtMillis = computeNextTriggerMillis(
            hour24 = hour24,
            minute = minute,
            forceNextDay = forceNextDay,
        )

        // Replace any previously queued alarm for this category with a Doze-aware one-shot alarm.
        // Unlike setInexactRepeating (which Android defers by hours), exact alarms fire at the
        // chosen minute and reschedule cleanly in ReminderReceiver after each delivery.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Permission revoked between check and schedule — fall through to Doze-safe fallback
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    fun cancel(context: Context, category: DhikrCategory) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, category))
    }

    private fun buildPendingIntent(context: Context, category: DhikrCategory): PendingIntent {
        val reqCode = when (category) {
            DhikrCategory.MORNING -> REQ_MORNING
            DhikrCategory.EVENING -> REQ_EVENING
            DhikrCategory.BEDTIME -> REQ_BEDTIME
            else -> REQ_MORNING
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DHIKR_REMINDER
            putExtra(EXTRA_CATEGORY_ID, category.id)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

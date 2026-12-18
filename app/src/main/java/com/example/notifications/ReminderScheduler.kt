package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import java.util.Calendar

object ReminderScheduler {

    const val ACTION_DHIKR_REMINDER = "com.example.ACTION_DHIKR_REMINDER"
    const val EXTRA_CATEGORY_ID = "extra_category_id"

    private const val REQ_MORNING = 2001
    private const val REQ_EVENING = 2002
    private const val REQ_BEDTIME = 2003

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

    fun scheduleDaily(context: Context, category: DhikrCategory, hour24: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, category)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
        )
    }

    fun cancel(context: Context, category: DhikrCategory) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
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

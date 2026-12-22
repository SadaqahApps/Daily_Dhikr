package com.example.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppPreferences
import com.example.data.model.DhikrCategory
import com.example.widgets.CustomDuaWidgetProvider
import com.example.widgets.DhikrReminderWidgetProvider

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = AppPreferences(context)
        val settings = prefs.current()
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                ReminderScheduler.syncAll(context, settings)
                DhikrReminderWidgetProvider.updateAll(context)
                CustomDuaWidgetProvider.rescheduleAllRotations(context)
            }
            ReminderScheduler.ACTION_DHIKR_REMINDER -> {
                val categoryId = intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY_ID)
                val category = DhikrCategory.entries.firstOrNull { it.id == categoryId }
                    ?: DhikrCategory.MORNING
                val categoryEnabled = settings.notificationsEnabled && when (category) {
                    DhikrCategory.MORNING -> settings.morningReminderEnabled
                    DhikrCategory.EVENING -> settings.eveningReminderEnabled
                    DhikrCategory.BEDTIME -> settings.bedtimeReminderEnabled
                    else -> false
                }
                if (categoryEnabled) {
                    NotificationHelper.showReminder(context, category)
                }
                ReminderScheduler.syncAfterTrigger(context, settings, category)
                DhikrReminderWidgetProvider.updateAll(context)
            }
        }
    }
}

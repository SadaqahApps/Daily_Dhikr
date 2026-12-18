package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppPreferences
import com.example.data.model.DhikrCategory
import com.example.widgets.DhikrReminderWidgetProvider

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val prefs = AppPreferences(context)
                ReminderScheduler.syncAll(context, prefs.current())
                DhikrReminderWidgetProvider.updateAll(context)
                com.example.widgets.CustomDuaWidgetProvider.rescheduleAllRotations(context)
            }
            ReminderScheduler.ACTION_DHIKR_REMINDER -> {
                val categoryId = intent.getStringExtra(ReminderScheduler.EXTRA_CATEGORY_ID)
                val category = DhikrCategory.entries.firstOrNull { it.id == categoryId }
                    ?: DhikrCategory.MORNING
                NotificationHelper.showReminder(context, category)
                DhikrReminderWidgetProvider.updateAll(context)
            }
        }
    }
}

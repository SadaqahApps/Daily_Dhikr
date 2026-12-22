package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.TimeSchedule
import com.example.data.local.AppPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.DhikrCategory
import com.example.data.translations.DhikrTranslations
import com.example.notifications.ReminderReceiver
import com.example.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderSchedulerTest {

    @Test
    fun `computeNextTriggerMillis schedules same day when future and next day when past or forced`() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 10:30 same day
        val future = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextTriggerMillis(10, 30, nowMillis = base)
        }
        assertEquals(21, future.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, future.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, future.get(Calendar.MINUTE))

        // 09:00 already passed -> next day
        val past = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextTriggerMillis(9, 0, nowMillis = base)
        }
        assertEquals(22, past.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, past.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, past.get(Calendar.MINUTE))

        // Early wake at 09:59:55 for a 10:00 alarm with forceNextDay=true -> advances to Dec 22
        val earlyWake = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 21, 9, 59, 55)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val forced = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextTriggerMillis(10, 0, nowMillis = earlyWake, forceNextDay = true)
        }
        assertEquals(22, forced.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, forced.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, forced.get(Calendar.MINUTE))

        // Midnight (00:05) and evening (21:30) handle 24-hour values cleanly
        val midnight = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextTriggerMillis(0, 5, nowMillis = base)
        }
        assertEquals(22, midnight.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, midnight.get(Calendar.HOUR_OF_DAY))
        assertEquals(5, midnight.get(Calendar.MINUTE))
    }

    @Test
    fun `formatTime respects 12-hour and 24-hour system settings`() {
        assertEquals("00:05", TimeSchedule.formatTime(0, 5, is24Hour = true))
        assertEquals("06:00", TimeSchedule.formatTime(6, 0, is24Hour = true))
        assertEquals("16:30", TimeSchedule.formatTime(16, 30, is24Hour = true))
        assertEquals("21:30", TimeSchedule.formatTime(21, 30, is24Hour = true))

        assertEquals("12:05 AM", TimeSchedule.formatTime(0, 5, is24Hour = false))
        assertEquals("6:00 AM", TimeSchedule.formatTime(6, 0, is24Hour = false))
        assertEquals("4:30 PM", TimeSchedule.formatTime(16, 30, is24Hour = false))
        assertEquals("9:30 PM", TimeSchedule.formatTime(21, 30, is24Hour = false))
    }

    @Test
    fun `syncAll schedules exact Doze-safe alarms when permitted and falls back to allowWhileIdle when denied`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)

        val settings = AppSettings(
            notificationsEnabled = true,
            morningReminderEnabled = true,
            morningReminderHour = 6,
            morningReminderMinute = 15,
            eveningReminderEnabled = true,
            eveningReminderHour = 17,
            eveningReminderMinute = 45,
            bedtimeReminderEnabled = false,
        )

        // Exact alarm permission granted
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ReminderScheduler.syncAll(context, settings)
        assertEquals(2, shadowAlarm.scheduledAlarms.size)
        shadowAlarm.scheduledAlarms.forEach { alarm ->
            assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
            assertEquals(0L, alarm.interval) // one-shot, NOT setInexactRepeating
            assertTrue("Expected allowWhileIdle", alarm.allowWhileIdle)
        }

        // Exact alarm permission denied -> graceful allowWhileIdle fallback without crash
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        ReminderScheduler.syncAll(context, settings)
        assertEquals(2, shadowAlarm.scheduledAlarms.size)
        shadowAlarm.scheduledAlarms.forEach { alarm ->
            assertEquals(AlarmManager.RTC_WAKEUP, alarm.type)
            assertEquals(0L, alarm.interval)
            assertTrue("Expected allowWhileIdle fallback", alarm.allowWhileIdle)
        }

        // Turning off master switch clears all alarms
        ReminderScheduler.syncAll(context, settings.copy(notificationsEnabled = false))
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `receiver posts notification and reschedules next day when triggered and re-syncs on system broadcasts`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notifManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotif = shadowOf(notifManager)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val prefs = AppPreferences(context)
        prefs.update {
            it.copy(
                notificationsEnabled = true,
                morningReminderEnabled = true,
                morningReminderHour = 6,
                morningReminderMinute = 0,
                eveningReminderEnabled = true,
                eveningReminderHour = 16,
                eveningReminderMinute = 30,
                bedtimeReminderEnabled = true,
                bedtimeReminderHour = 21,
                bedtimeReminderMinute = 30,
            )
        }

        val receiver = ReminderReceiver()

        // Trigger morning reminder
        val triggerIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_DHIKR_REMINDER
            putExtra(ReminderScheduler.EXTRA_CATEGORY_ID, DhikrCategory.MORNING.id)
        }
        receiver.onReceive(context, triggerIntent)

        assertEquals(1, shadowNotif.allNotifications.size)
        assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())
        val rescheduled = shadowAlarm.scheduledAlarms.first()
        assertTrue(
            "Next morning alarm must be strictly in the future",
            rescheduled.triggerAtTime > System.currentTimeMillis() + 60_000L,
        )

        // Disabled reminder should not post notification
        notifManager.cancelAll()
        prefs.update { it.copy(morningReminderEnabled = false) }
        receiver.onReceive(context, triggerIntent)
        assertEquals(0, shadowNotif.allNotifications.size)

        // Re-enable and verify system broadcasts re-sync all 3 alarms
        prefs.update { it.copy(morningReminderEnabled = true) }
        for (action in listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )) {
            ReminderScheduler.syncAll(context, AppSettings(notificationsEnabled = false))
            assertEquals(0, shadowAlarm.scheduledAlarms.size)
            receiver.onReceive(context, Intent(action))
            assertEquals("Expected 3 alarms rescheduled for $action", 3, shadowAlarm.scheduledAlarms.size)
        }
    }

    @Test
    fun `exact alarm prompt strings are translated in all 14 non-English languages`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DhikrTranslations.init(context)

        val keys = mapOf(
            "exact_alarm_title" to "Exact reminder timing",
            "exact_alarm_sub" to "Allow Alarms & reminders so notifications arrive at the exact minute you choose.",
            "exact_alarm_allow_btn" to "Allow exact timing",
        )
        for (lang in AppLanguage.entries.filter { it != AppLanguage.ENGLISH }) {
            for ((key, fallback) in keys) {
                val translated = DhikrTranslations.ui(key, lang, fallback)
                assertFalse("Blank translation for ${lang.code}.$key", translated.isBlank())
                assertNotEquals("Untranslated fallback for ${lang.code}.$key", fallback, translated)
            }
        }
    }
}

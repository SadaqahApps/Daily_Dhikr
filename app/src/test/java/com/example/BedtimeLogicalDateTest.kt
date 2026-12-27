package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.TimeSchedule
import com.example.data.local.AppDatabase
import com.example.data.local.ProgressEntity
import com.example.data.model.BuiltInBedtime
import com.example.data.model.DhikrCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BedtimeLogicalDateTest {

    private fun londonCalendar(day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("Europe/London")).apply {
            set(2026, Calendar.DECEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun logicalDate(calendar: Calendar): String =
        TimeSchedule.bedtimeDateKey(calendar, latitude = 51.5, longitude = -0.1)

    @Test
    fun `bedtime logical date stays on prior date through midnight until Fajr`() {
        val fajr = com.example.data.SalahTimeCalculator.fajrBoundaryForDate(
            londonCalendar(28, 12, 0),
            latitude = 51.5,
            longitude = -0.1,
        )
        val oneMinuteAfterFajr = (fajr.clone() as Calendar).apply { add(Calendar.MINUTE, 1) }

        assertEquals("2026-12-27", logicalDate(londonCalendar(27, 23, 59)))
        assertEquals("2026-12-27", logicalDate(londonCalendar(28, 0, 1)))
        assertEquals("2026-12-27", logicalDate(londonCalendar(28, 1, 0)))
        assertEquals("2026-12-28", logicalDate(fajr))
        assertEquals("2026-12-28", logicalDate(oneMinuteAfterFajr))
    }

    @Test
    fun `bedtime date uses timezone fallback for invalid location and leaves other date keys alone`() {
        val afterMidnight = londonCalendar(28, 1, 0)
        assertEquals(
            "2026-12-27",
            TimeSchedule.bedtimeDateKey(afterMidnight, latitude = Double.NaN, longitude = 999.0),
        )
        assertEquals("2026-12-28", TimeSchedule.todayDateKey(afterMidnight))
    }

    @Test
    fun `reopening before Fajr reads and preserves bedtime completion from logical date`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val item = BuiltInBedtime.items.first()
            val previousLogicalDate = logicalDate(londonCalendar(28, 1, 0))
            assertEquals("2026-12-27", previousLogicalDate)

            db.dhikrDao().upsertProgress(
                ProgressEntity(
                    dateKey = previousLogicalDate,
                    dhikrId = item.id,
                    categoryId = DhikrCategory.BEDTIME.id,
                    currentCount = item.targetCount,
                    targetCount = item.targetCount,
                    completed = true,
                ),
            )

            // Recompute as a newly opened process would, then reload the row by
            // that logical date. The prior date record must remain untouched.
            val reopenedLogicalDate = logicalDate(londonCalendar(28, 1, 0))
            val saved = db.dhikrDao().observeProgressForDate(reopenedLogicalDate).first()
                .single { it.dhikrId == item.id }
            assertEquals(previousLogicalDate, saved.dateKey)
            assertTrue(saved.completed)
            assertTrue(
                db.dhikrDao().observeProgressForDate("2026-12-28").first()
                    .none { it.dhikrId == item.id },
            )
        } finally {
            db.close()
        }
    }
}

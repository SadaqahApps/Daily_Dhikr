package com.example.data

import android.util.Log
import com.example.data.model.SalahPrayer
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Backend-only astronomical prayer time calculator used exclusively to decide
 * which After-Salah tab should be selected automatically.
 *
 * Uses the standard NOAA / MWL solar position equations (Fajr 18°, Isha 17°,
 * Shafi'i Asr shadow factor 1.0) with no network calls and no UI exposure.
 */
object SalahTimeCalculator {

    const val DEFAULT_ADVANCE_MINUTES = 30
    private const val LOG_TAG = "SalahTimeCalculator"
    private const val MIN_LOCAL_DHUHR_HOUR = 8.0
    private const val MAX_LOCAL_DHUHR_HOUR = 16.0

    private const val FAJR_ANGLE_DEG = 18.0
    private const val ISHA_ANGLE_DEG = 17.0
    private const val SUNRISE_SUNSET_ANGLE_DEG = 0.833
    private const val DEG_TO_RAD = PI / 180.0
    private const val RAD_TO_DEG = 180.0 / PI

    /**
     * Minutes relative to local midnight for each prayer on the given date.
     * Values may be outside 0..1439 when the location and device time zone put
     * a solar event on an adjacent civil date.
     */
    data class DailyPrayerMinutes(
        val fajr: Double,
        val dhuhr: Double,
        val asr: Double,
        val maghrib: Double,
        val isha: Double,
    )

    /**
     * Threshold minutes from local midnight when each prayer tab becomes active.
     */
    data class PrayerSwitchThresholds(
        val fajr: Int,
        val dhuhr: Int,
        val asr: Int,
        val maghrib: Int,
        val isha: Int,
    )

    fun activePrayerFor(
        now: Calendar = Calendar.getInstance(),
        latitude: Double? = null,
        longitude: Double? = null,
        advanceMinutes: Int = DEFAULT_ADVANCE_MINUTES,
    ): SalahPrayer {
        val providedCoordinatesAreValid = latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
        val (lat, requestedLon) = resolveCoordinates(latitude, longitude, now.timeZone)
        val currentMillis = now.timeInMillis
        val today = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun offsetAtLocalNoon(date: Calendar): Double {
            val noon = (date.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12) }
            return noon.timeZone.getOffset(noon.timeInMillis) / 3_600_000.0
        }

        fun timesFor(date: Calendar, longitude: Double): DailyPrayerMinutes? = runCatching {
            calculatePrayerMinutes(
                year = date.get(Calendar.YEAR),
                month = date.get(Calendar.MONTH) + 1,
                day = date.get(Calendar.DAY_OF_MONTH),
                latitude = lat,
                longitude = longitude,
                tzOffsetHours = offsetAtLocalNoon(date),
            )
        }.getOrNull()?.takeIf(::hasFinitePrayerTimes)

        val todayOffsetHours = offsetAtLocalNoon(today)
        val rawTodayTimes = timesFor(today, requestedLon)
        val todayTimes = rawTodayTimes ?: timesFor(
            today,
            approxCoordinatesForTimeZone(today.timeZone).second,
        )
        val solarNoonOutsideLocalDay = todayTimes == null ||
            todayTimes.dhuhr / 60.0 !in MIN_LOCAL_DHUHR_HOUR..MAX_LOCAL_DHUHR_HOUR
        // A stale location or a device whose time zone does not match its
        // coordinates can move calculated solar noon out of a plausible local
        // daytime range. Keep the location latitude, but align longitude to the
        // local time-zone meridian so today's prayer windows remain a local-day
        // schedule and yesterday's Isha cannot overtake today's Fajr.
        val effectiveLongitude = if (solarNoonOutsideLocalDay) {
            todayOffsetHours * 15.0
        } else {
            requestedLon
        }
        val effectiveTodayTimes = if (solarNoonOutsideLocalDay) {
            timesFor(today, effectiveLongitude) ?: todayTimes
        } else {
            todayTimes
        }

        // A valid longitude can place solar noon outside the device's civil-day
        // window. Consider adjacent civil dates for overnight transitions.
        val switches = (-2..2).flatMap { dayOffset ->
            val date = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, dayOffset) }
            val times = timesFor(date, effectiveLongitude)
                ?: timesFor(date, approxCoordinatesForTimeZone(date.timeZone).second)
                ?: return@flatMap emptyList()
            listOf(
                SalahPrayer.FAJR to times.fajr,
                SalahPrayer.DHUHR to times.dhuhr,
                SalahPrayer.ASR to times.asr,
                SalahPrayer.MAGHRIB to times.maghrib,
                SalahPrayer.ISHA to times.isha,
            ).map { (prayer, minuteOffset) ->
                // Prayer times are exposed to the rest of this calculator at
                // whole-minute precision, so switch at that same minute minus
                // the requested lead time.
                val switchMinute = minuteOffset.toInt() - advanceMinutes
                prayer to (date.timeInMillis + switchMinute * 60_000L)
            }
        }
        val selected = switches.asSequence()
            .filter { (_, switchAt) -> switchAt <= currentMillis }
            .maxByOrNull { (_, switchAt) -> switchAt }
        val currentDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).apply {
            timeZone = now.timeZone
        }
        val currentThresholds = effectiveTodayTimes?.let {
            "Fajr=${formatMinuteOffset(it.fajr - advanceMinutes)}," +
                "Dhuhr=${formatMinuteOffset(it.dhuhr - advanceMinutes)}," +
                "Asr=${formatMinuteOffset(it.asr - advanceMinutes)}," +
                "Maghrib=${formatMinuteOffset(it.maghrib - advanceMinutes)}," +
                "Isha=${formatMinuteOffset(it.isha - advanceMinutes)}"
        } ?: "unavailable"
        val selectedAt = selected?.let { currentDateFormat.format(it.second) } ?: "none"
        Log.d(
            LOG_TAG,
            "now=${currentDateFormat.format(now.time)} zone=${now.timeZone.id} " +
                "offsetHours=$todayOffsetHours locationSource=${if (providedCoordinatesAreValid) "approx" else "timezone-fallback"} " +
                "longitudeAligned=$solarNoonOutsideLocalDay " +
                "prayerMinutes=${effectiveTodayTimes?.let(::formatPrayerMinutes) ?: "unavailable"} " +
                "switchThresholds=$currentThresholds selected=${selected?.first ?: SalahPrayer.ISHA} " +
                "selectedThresholdAt=$selectedAt",
        )
        return selected?.first ?: SalahPrayer.ISHA
    }

    /** Returns the local instant when Fajr begins on [localDate]. */
    fun fajrBoundaryForDate(
        localDate: Calendar,
        latitude: Double? = null,
        longitude: Double? = null,
    ): Calendar {
        val (lat, requestedLon) = resolveCoordinates(latitude, longitude, localDate.timeZone)
        val dateStart = (localDate.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val noon = (dateStart.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12) }
        val offsetHours = noon.timeZone.getOffset(noon.timeInMillis) / 3_600_000.0

        fun timesAt(longitudeForDate: Double): DailyPrayerMinutes? = runCatching {
            calculatePrayerMinutes(
                year = dateStart.get(Calendar.YEAR),
                month = dateStart.get(Calendar.MONTH) + 1,
                day = dateStart.get(Calendar.DAY_OF_MONTH),
                latitude = lat,
                longitude = longitudeForDate,
                tzOffsetHours = offsetHours,
            )
        }.getOrNull()?.takeIf(::hasFinitePrayerTimes)

        val rawTimes = timesAt(requestedLon)
        val fallbackLongitude = approxCoordinatesForTimeZone(dateStart.timeZone).second
        val referenceTimes = rawTimes ?: timesAt(fallbackLongitude)
        val alignLongitude = referenceTimes == null ||
            referenceTimes.dhuhr / 60.0 !in MIN_LOCAL_DHUHR_HOUR..MAX_LOCAL_DHUHR_HOUR
        val effectiveLongitude = if (alignLongitude) offsetHours * 15.0 else requestedLon
        val times = timesAt(effectiveLongitude)
            ?: timesAt(fallbackLongitude)
            ?: calculatePrayerMinutes(
                year = dateStart.get(Calendar.YEAR),
                month = dateStart.get(Calendar.MONTH) + 1,
                day = dateStart.get(Calendar.DAY_OF_MONTH),
                latitude = approxCoordinatesForTimeZone(dateStart.timeZone).first,
                longitude = fallbackLongitude,
                tzOffsetHours = offsetHours,
            )

        return (dateStart.clone() as Calendar).apply {
            add(Calendar.MINUTE, times.fajr.toInt())
        }
    }

    const val DHIKR_MORNING_ADVANCE_MINUTES = 30
    const val DHIKR_BEDTIME_AFTER_MAGHRIB_MINUTES = 60

    /**
     * Determines the active Daily Dhikr card period using calculated local prayer times
     * across adjacent civil dates so midnight rollover, DST transitions, and timezone
     * offsets produce continuous non-overlapping windows:
     * - Morning: [Fajr - 30 min, Asr)
     * - Evening: [Asr, Maghrib + 60 min)
     * - Bedtime: [Maghrib + 60 min, Next Fajr - 30 min)
     */
    fun activeDhikrPeriodFor(
        now: Calendar = Calendar.getInstance(),
        latitude: Double? = null,
        longitude: Double? = null,
    ): com.example.data.model.DhikrPeriod {
        val (lat, requestedLon) = resolveCoordinates(latitude, longitude, now.timeZone)
        val currentMillis = now.timeInMillis
        val today = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        fun offsetAtLocalNoon(date: Calendar): Double {
            val noon = (date.clone() as Calendar).apply { set(Calendar.HOUR_OF_DAY, 12) }
            return noon.timeZone.getOffset(noon.timeInMillis) / 3_600_000.0
        }

        fun timesFor(date: Calendar, lon: Double): DailyPrayerMinutes? = runCatching {
            calculatePrayerMinutes(
                year = date.get(Calendar.YEAR),
                month = date.get(Calendar.MONTH) + 1,
                day = date.get(Calendar.DAY_OF_MONTH),
                latitude = lat,
                longitude = lon,
                tzOffsetHours = offsetAtLocalNoon(date),
            )
        }.getOrNull()?.takeIf(::hasFinitePrayerTimes)

        val todayOffsetHours = offsetAtLocalNoon(today)
        val fallbackLon = approxCoordinatesForTimeZone(today.timeZone).second
        val referenceTimes = timesFor(today, requestedLon) ?: timesFor(today, fallbackLon)
        val solarNoonOutsideLocalDay = referenceTimes == null ||
            referenceTimes.dhuhr / 60.0 !in MIN_LOCAL_DHUHR_HOUR..MAX_LOCAL_DHUHR_HOUR
        val effectiveLongitude = if (solarNoonOutsideLocalDay) {
            todayOffsetHours * 15.0
        } else {
            requestedLon
        }

        val switches = (-2..2).flatMap { dayOffset ->
            val date = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, dayOffset) }
            val times = timesFor(date, effectiveLongitude)
                ?: timesFor(date, approxCoordinatesForTimeZone(date.timeZone).second)
                ?: return@flatMap emptyList()
            // Anchor to local noon so DST spring-forward/fall-back days match offsetAtLocalNoon.
            val noonMillis = (date.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val morningStartMinute = times.fajr.toInt() - DHIKR_MORNING_ADVANCE_MINUTES
            val eveningStartMinute = times.asr.toInt()
            val bedtimeStartMinute = times.maghrib.toInt() + DHIKR_BEDTIME_AFTER_MAGHRIB_MINUTES
            listOf(
                com.example.data.model.DhikrPeriod.MORNING to (noonMillis + (morningStartMinute - 720) * 60_000L),
                com.example.data.model.DhikrPeriod.EVENING to (noonMillis + (eveningStartMinute - 720) * 60_000L),
                com.example.data.model.DhikrPeriod.BEDTIME to (noonMillis + (bedtimeStartMinute - 720) * 60_000L),
            )
        }

        return switches.asSequence()
            .filter { (_, switchAt) -> switchAt <= currentMillis }
            .maxByOrNull { (_, switchAt) -> switchAt }
            ?.first
            ?: com.example.data.model.DhikrPeriod.BEDTIME
    }

    private fun formatPrayerMinutes(times: DailyPrayerMinutes): String =
        "Fajr=${formatMinuteOffset(times.fajr)}," +
            "Dhuhr=${formatMinuteOffset(times.dhuhr)}," +
            "Asr=${formatMinuteOffset(times.asr)}," +
            "Maghrib=${formatMinuteOffset(times.maghrib)}," +
            "Isha=${formatMinuteOffset(times.isha)}"

    private fun formatMinuteOffset(minutes: Double): String {
        if (!minutes.isFinite()) return "invalid"
        val totalMinutes = minutes.toInt()
        val dayOffset = Math.floorDiv(totalMinutes, 24 * 60)
        val minuteOfDay = Math.floorMod(totalMinutes, 24 * 60)
        return String.format(Locale.US, "%+d %02d:%02d", dayOffset, minuteOfDay / 60, minuteOfDay % 60)
    }

    internal fun selectPrayerForMinute(
        minuteOfDay: Int,
        t: PrayerSwitchThresholds,
    ): SalahPrayer {
        return when {
            minuteOfDay < t.fajr -> SalahPrayer.ISHA
            minuteOfDay < t.dhuhr -> SalahPrayer.FAJR
            minuteOfDay < t.asr -> SalahPrayer.DHUHR
            minuteOfDay < t.maghrib -> SalahPrayer.ASR
            minuteOfDay < t.isha -> SalahPrayer.MAGHRIB
            else -> SalahPrayer.ISHA
        }
    }

    internal fun buildSwitchThresholds(
        times: DailyPrayerMinutes,
        advanceMinutes: Int = DEFAULT_ADVANCE_MINUTES,
    ): PrayerSwitchThresholds {
        val fajr = (times.fajr - advanceMinutes).toInt().coerceIn(0, 1400)
        val dhuhr = maxOf(fajr + 1, (times.dhuhr - advanceMinutes).toInt()).coerceIn(1, 1410)
        val asr = maxOf(dhuhr + 1, (times.asr - advanceMinutes).toInt()).coerceIn(2, 1420)
        val maghrib = maxOf(asr + 1, (times.maghrib - advanceMinutes).toInt()).coerceIn(3, 1430)
        val isha = maxOf(maghrib + 1, (times.isha - advanceMinutes).toInt()).coerceIn(4, 1439)
        return PrayerSwitchThresholds(
            fajr = fajr,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha,
        )
    }

    internal fun calculatePrayerMinutes(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        tzOffsetHours: Double,
    ): DailyPrayerMinutes {
        val safeLat = latitude.takeIf { it.isFinite() }?.coerceIn(-65.0, 65.0) ?: 0.0
        val safeLon = longitude.takeIf { it.isFinite() }?.coerceIn(-180.0, 180.0) ?: 0.0
        val jd = julianDate(year, month, day) - safeLon / (15.0 * 24.0)
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d

        val ra = fixHour(atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))
        val eqt = q / 15.0 - ra

        // Keep the solar events on a continuous timeline. Wrapping solar noon
        // to 0..24 here loses whether the other events belong to the prior or
        // following civil date when device time zone and longitude differ.
        val dhuhrHours = 12.0 + tzOffsetHours - safeLon / 15.0 - eqt

        val sunriseHa = hourAngleHours(safeLat, decl, SUNRISE_SUNSET_ANGLE_DEG)
        val sunriseHours = sunriseHa?.let { dhuhrHours - it } ?: (dhuhrHours - 6.0)
        val sunsetHours = sunriseHa?.let { dhuhrHours + it } ?: (dhuhrHours + 6.0)

        val nightDurationHours = ((sunriseHours + 24.0) - sunsetHours).coerceIn(2.0, 22.0)

        // Fajr (18° below horizon, angle-based fallback at high latitudes)
        val fajrHa = hourAngleHours(safeLat, decl, FAJR_ANGLE_DEG)
        val fajrHours = fajrHa?.let { dhuhrHours - it }
            ?: (sunriseHours - nightDurationHours * (FAJR_ANGLE_DEG / 60.0))

        // Isha (17° below horizon, angle-based fallback at high latitudes)
        val ishaHa = hourAngleHours(safeLat, decl, ISHA_ANGLE_DEG)
        val ishaHours = ishaHa?.let { dhuhrHours + it }
            ?: (sunsetHours + nightDurationHours * (ISHA_ANGLE_DEG / 60.0))

        // Asr (standard Shafi'i: shadow length = object length + noon shadow)
        // Asr altitude is above the horizon. hourAngleHours takes an angle
        // below the horizon, so pass the negated altitude.
        val asrAltitude = atanDeg(1.0 / (1.0 + tanDeg(abs(safeLat - decl))))
        val asrHa = hourAngleHours(safeLat, decl, -asrAltitude)
        val asrHours = asrHa?.let { dhuhrHours + it }
            ?: (dhuhrHours + (sunsetHours - dhuhrHours) * 0.55)

        // These are astronomical event times, not values to clamp into an
        // arbitrary daytime range. Their real ordering and day offsets matter
        // for locations whose local solar day crosses midnight.
        val fajrMin = fajrHours * 60.0
        val dhuhrMin = dhuhrHours * 60.0
        val asrMin = asrHours * 60.0
        val maghribMin = sunsetHours * 60.0
        val ishaMin = ishaHours * 60.0

        return DailyPrayerMinutes(
            fajr = fajrMin,
            dhuhr = dhuhrMin,
            asr = asrMin,
            maghrib = maghribMin,
            isha = ishaMin,
        )
    }

    private fun hasFinitePrayerTimes(times: DailyPrayerMinutes): Boolean =
        times.fajr.isFinite() && times.dhuhr.isFinite() && times.asr.isFinite() &&
            times.maghrib.isFinite() && times.isha.isFinite()

    fun resolveCoordinates(
        cachedLat: Double?,
        cachedLon: Double?,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Pair<Double, Double> {
        if (cachedLat != null && cachedLon != null &&
            cachedLat.isFinite() && cachedLon.isFinite() &&
            cachedLat in -90.0..90.0 && cachedLon in -180.0..180.0
        ) {
            return cachedLat to cachedLon
        }
        return approxCoordinatesForTimeZone(timeZone)
    }

    internal fun approxCoordinatesForTimeZone(timeZone: TimeZone): Pair<Double, Double> {
        val id = timeZone.id
        TIMEZONE_APPROX_COORDS[id]?.let { return it }

        val offsetHours = timeZone.getOffset(System.currentTimeMillis()) / 3_600_000.0
        val approxLon = (offsetHours * 15.0).coerceIn(-180.0, 180.0)
        val approxLat = when {
            id.startsWith("Europe/") -> 48.0
            id.startsWith("America/Argentina") || id.startsWith("America/Sao_Paulo") ||
                id.startsWith("America/Santiago") -> -30.0
            id.startsWith("America/") -> 37.0
            id.startsWith("Australia/") -> -31.0
            id.startsWith("Pacific/Auckland") -> -36.8
            id.startsWith("Africa/Johannesburg") -> -26.2
            id.startsWith("Africa/") -> 15.0
            id.startsWith("Asia/") -> 28.0
            else -> 32.0
        }
        return approxLat to approxLon
    }

    private fun hourAngleHours(lat: Double, decl: Double, angleBelowHorizonDeg: Double): Double? {
        val cosHa = (-sinDeg(angleBelowHorizonDeg) - sinDeg(lat) * sinDeg(decl)) /
            (cosDeg(lat) * cosDeg(decl))
        if (!cosHa.isFinite() || cosHa < -1.0 || cosHa > 1.0) return null
        return acosDeg(cosHa) / 15.0
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sinDeg(deg: Double): Double = sin(deg * DEG_TO_RAD)
    private fun cosDeg(deg: Double): Double = cos(deg * DEG_TO_RAD)
    private fun tanDeg(deg: Double): Double = tan(deg * DEG_TO_RAD)
    private fun asinDeg(v: Double): Double = asin(v.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    private fun acosDeg(v: Double): Double = acos(v.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
    private fun atanDeg(v: Double): Double = atan(v) * RAD_TO_DEG
    private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * RAD_TO_DEG

    private fun fixAngle(angle: Double): Double {
        val a = angle - 360.0 * floor(angle / 360.0)
        return if (a < 0) a + 360.0 else a
    }

    private fun fixHour(hour: Double): Double {
        val h = hour - 24.0 * floor(hour / 24.0)
        return if (h < 0) h + 24.0 else h
    }

    private val TIMEZONE_APPROX_COORDS: Map<String, Pair<Double, Double>> = mapOf(
        // Europe
        "Europe/London" to (51.5 to -0.1),
        "Europe/Dublin" to (53.3 to -6.3),
        "Europe/Paris" to (48.9 to 2.4),
        "Europe/Berlin" to (52.5 to 13.4),
        "Europe/Amsterdam" to (52.4 to 4.9),
        "Europe/Brussels" to (50.8 to 4.4),
        "Europe/Madrid" to (40.4 to -3.7),
        "Europe/Rome" to (41.9 to 12.5),
        "Europe/Zurich" to (47.4 to 8.5),
        "Europe/Vienna" to (48.2 to 16.4),
        "Europe/Stockholm" to (59.3 to 18.1),
        "Europe/Oslo" to (59.9 to 10.8),
        "Europe/Copenhagen" to (55.7 to 12.6),
        "Europe/Helsinki" to (60.2 to 24.9),
        "Europe/Istanbul" to (41.0 to 29.0),
        "Europe/Moscow" to (55.8 to 37.6),
        "Europe/Warsaw" to (52.2 to 21.0),
        "Europe/Athens" to (38.0 to 23.7),
        "Europe/Lisbon" to (38.7 to -9.1),
        // North America
        "America/New_York" to (40.7 to -74.0),
        "America/Detroit" to (42.3 to -83.0),
        "America/Toronto" to (43.7 to -79.4),
        "America/Montreal" to (45.5 to -73.6),
        "America/Chicago" to (41.9 to -87.6),
        "America/Winnipeg" to (49.9 to -97.1),
        "America/Denver" to (39.7 to -105.0),
        "America/Phoenix" to (33.4 to -112.1),
        "America/Edmonton" to (53.5 to -113.5),
        "America/Los_Angeles" to (34.1 to -118.2),
        "America/Vancouver" to (49.3 to -123.1),
        "America/Anchorage" to (61.2 to -149.9),
        "Pacific/Honolulu" to (21.3 to -157.8),
        "America/Mexico_City" to (19.4 to -99.1),
        // Middle East & North Africa
        "Asia/Riyadh" to (24.7 to 46.7),
        "Asia/Dubai" to (25.2 to 55.3),
        "Asia/Qatar" to (25.3 to 51.5),
        "Asia/Kuwait" to (29.4 to 47.9),
        "Asia/Bahrain" to (26.2 to 50.6),
        "Asia/Muscat" to (23.6 to 58.4),
        "Asia/Amman" to (31.9 to 35.9),
        "Asia/Baghdad" to (33.3 to 44.4),
        "Asia/Jerusalem" to (31.8 to 35.2),
        "Asia/Beirut" to (33.9 to 35.5),
        "Asia/Damascus" to (33.5 to 36.3),
        "Asia/Tehran" to (35.7 to 51.4),
        "Africa/Cairo" to (30.0 to 31.2),
        "Africa/Casablanca" to (33.6 to -7.6),
        "Africa/Algiers" to (36.8 to 3.1),
        "Africa/Tunis" to (36.8 to 10.2),
        "Africa/Tripoli" to (32.9 to 13.2),
        // Sub-Saharan Africa
        "Africa/Lagos" to (6.5 to 3.4),
        "Africa/Nairobi" to (-1.3 to 36.8),
        "Africa/Addis_Ababa" to (9.0 to 38.7),
        "Africa/Khartoum" to (15.5 to 32.5),
        "Africa/Dakar" to (14.7 to -17.5),
        "Africa/Johannesburg" to (-26.2 to 28.0),
        // South & Southeast Asia
        "Asia/Karachi" to (24.9 to 67.0),
        "Asia/Kolkata" to (22.6 to 88.4),
        "Asia/Calcutta" to (22.6 to 88.4),
        "Asia/Dhaka" to (23.8 to 90.4),
        "Asia/Colombo" to (6.9 to 79.9),
        "Asia/Kabul" to (34.5 to 69.2),
        "Asia/Tashkent" to (41.3 to 69.3),
        "Asia/Kuala_Lumpur" to (3.1 to 101.7),
        "Asia/Singapore" to (1.3 to 103.8),
        "Asia/Jakarta" to (-6.2 to 106.8),
        "Asia/Makassar" to (-5.1 to 119.4),
        "Asia/Manila" to (14.6 to 121.0),
        "Asia/Bangkok" to (13.8 to 100.5),
        // East Asia & Oceania
        "Asia/Tokyo" to (35.7 to 139.7),
        "Asia/Seoul" to (37.6 to 127.0),
        "Asia/Shanghai" to (31.2 to 121.5),
        "Asia/Hong_Kong" to (22.3 to 114.2),
        "Australia/Sydney" to (-33.9 to 151.2),
        "Australia/Melbourne" to (-37.8 to 145.0),
        "Australia/Brisbane" to (-27.5 to 153.0),
        "Australia/Perth" to (-32.0 to 115.9),
        "Pacific/Auckland" to (-36.8 to 174.8),
        // South America
        "America/Sao_Paulo" to (-23.6 to -46.6),
        "America/Argentina/Buenos_Aires" to (-34.6 to -58.4),
        "America/Bogota" to (4.7 to -74.1),
        "America/Lima" to (-12.0 to -77.0),
        "America/Santiago" to (-33.4 to -70.7),
    )
}

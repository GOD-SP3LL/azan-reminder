package com.azan.reminder.core

import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.*

enum class Madhab {
    STANDARD, // 1x shadow (Shafi'i, Maliki, Hanbali)
    HANAFI    // 2x shadow
}

enum class HighLatitudeRule(val title: String, val description: String) {
    TWILIGHT_ANGLE("Angle-based", "Portion of night based on twilight angle (angle / 60)"),
    MIDDLE_OF_THE_NIGHT("Middle of the night", "Fajr and Isha at most halfway through the night (1/2)"),
    SEVENTH_OF_THE_NIGHT("One-seventh", "Fajr and Isha at most one-seventh of the night (1/7)")
}

enum class CalculationAuthority(
    val title: String,
    val description: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaIntervalMinutes: Int? = null
) {
    MUSLIM_WORLD_LEAGUE("Muslim World League", "Fajr 18° · Isha 17°", 18.0, 17.0),
    ISNA("Islamic Society of North America", "Fajr 15° · Isha 15°", 15.0, 15.0),
    EGYPTIAN("Egyptian General Authority", "Fajr 19.5° · Isha 17.5°", 19.5, 17.5),
    UMM_AL_QURA("Umm al-Qura, Makkah", "Fajr 18.5° · Isha 90 min after Maghrib", 18.5, 0.0, 90),
    KARACHI("Univ. of Islamic Sciences, Karachi", "Fajr 18° · Isha 18°", 18.0, 18.0),
    MOONSIGHTING("Moonsighting Committee", "Seasonal adjustment", 18.0, 18.0),
    DIYANET("Diyanet İşleri Başkanlığı", "Fajr 18° · Isha 17°", 18.0, 17.0),
    DUBAI("Dubai, UAE", "Fajr 18.2° · Isha 18.2°", 18.2, 18.2),
    KUWAIT("Kuwait", "Fajr 18° · Isha 17.5°", 18.0, 17.5),
    QATAR("Qatar", "Fajr 18° · Isha 90 min", 18.0, 0.0, 90),
    SINGAPORE("MUIS, Singapore", "Fajr 20° · Isha 18°", 20.0, 18.0),
    TEHRAN("Institute of Geophysics, Tehran", "Fajr 17.7° · Isha 14°", 17.7, 14.0)
}

data class Coordinates(val latitude: Double, val longitude: Double)

data class CityLocation(
    val name: String,
    val country: String,
    val coordinates: Coordinates,
    val defaultAuthority: CalculationAuthority,
    val timeZoneId: String
)

data class PrayerSchedule(
    val fajr: Date,
    val sunrise: Date,
    val dhuhr: Date,
    val asr: Date,
    val maghrib: Date,
    val isha: Date,
    val currentPrayer: String, // "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"
    val nextPrayer: String,
    val timeRemainingMillis: Long,
    val timeRemainingFormatted: String,
    val progressPercent: Int,
    val qiblaBearing: Double,
    val qiblaCardinal: String,
    val hijriDateString: String
)

data class UpcomingIqamath(
    val prayerKey: String,
    val adhanTime: Date,
    val iqamathTime: Date,
    val offsetMinutes: Int,
    val remainingMillis: Long,
    val progressPercent: Int,
    val isInIqamathWindow: Boolean
)

object AstronomicalCalculator {

    const val PRE_PRAYER_REMINDER_MINUTES = 5
    const val PRE_PRAYER_REMINDER_MILLIS = PRE_PRAYER_REMINDER_MINUTES * 60_000L

    /**
     * Compact countdown string used inside circular widget gauges and compact labels.
     * Displays hours+minutes (>1h), minutes down to 1m (5m..1m), and seconds below 1m (59s..1s).
     */
    fun formatCompactRemaining(remainingMillis: Long): String {
        val clamped = max(0L, remainingMillis)
        if (clamped <= 0L) return "Now"
        if (clamped < 60_000L) {
            val secs = ((clamped + 500L) / 1000L).coerceIn(1L, 59L)
            return "${secs}s"
        }
        val hours = clamped / 3_600_000L
        return if (hours > 0L) {
            val mins = (clamped % 3_600_000L) / 60_000L
            "${hours}h ${mins}m"
        } else {
            val mins = ((clamped + 58_000L) / 60_000L).coerceIn(1L, 59L)
            "${mins}m"
        }
    }

    /**
     * Prefixed countdown phrase ("in 5m", "in 45s", or "now").
     */
    fun formatInRemaining(remainingMillis: Long): String {
        val compact = formatCompactRemaining(remainingMillis)
        return if (compact == "Now") "now" else "in $compact"
    }

    private data class IqamathSlot(
        val key: String,
        val adhanMillis: Long,
        val offsetMin: Int,
        val iqamathMillis: Long
    )

    private fun extractEnabledIqamathSlots(
        schedule: PrayerSchedule,
        iqamathMinutes: Map<String, Int>
    ): List<IqamathSlot> {
        val fard = listOf(
            "fajr" to schedule.fajr,
            "dhuhr" to schedule.dhuhr,
            "asr" to schedule.asr,
            "maghrib" to schedule.maghrib,
            "isha" to schedule.isha
        )
        return fard.mapNotNull { (key, adhanDate) ->
            val offsetMin = iqamathMinutes[key] ?: 0
            if (offsetMin <= 0) null
            else IqamathSlot(
                key = key,
                adhanMillis = adhanDate.time,
                offsetMin = offsetMin,
                iqamathMillis = adhanDate.time + offsetMin * 60_000L
            )
        }
    }

    /**
     * Finds the next upcoming Fard Iqamath (Fajr, Dhuhr, Asr, Maghrib, Isha — Sunrise omitted),
     * wrapping cleanly to tomorrow's Fajr Iqamath after tonight's Isha Iqamath passes, and computes
     * progress either within the active post-Adhan Iqamath window or since the previous Iqamath milestone.
     */
    fun findUpcomingIqamath(
        coordinates: Coordinates,
        now: Date,
        authority: CalculationAuthority,
        madhab: Madhab,
        adjustmentsMinutes: Map<String, Int>,
        highLatitudeRule: HighLatitudeRule,
        iqamathMinutes: Map<String, Int>,
        todaySchedule: PrayerSchedule
    ): UpcomingIqamath? {
        val nowMillis = now.time
        val enabledToday = extractEnabledIqamathSlots(todaySchedule, iqamathMinutes)

        for (idx in enabledToday.indices) {
            val slot = enabledToday[idx]
            if (slot.iqamathMillis > nowMillis) {
                val inWindow = nowMillis >= slot.adhanMillis
                val startMillis = if (inWindow) {
                    slot.adhanMillis
                } else if (idx > 0) {
                    enabledToday[idx - 1].iqamathMillis
                } else {
                    val calYesterday = Calendar.getInstance().apply {
                        time = now
                        add(Calendar.DAY_OF_YEAR, -1)
                    }
                    val yesterdaySchedule = calculate(
                        coordinates = coordinates,
                        date = calYesterday.time,
                        authority = authority,
                        madhab = madhab,
                        adjustmentsMinutes = adjustmentsMinutes,
                        highLatitudeRule = highLatitudeRule
                    )
                    extractEnabledIqamathSlots(yesterdaySchedule, iqamathMinutes)
                        .lastOrNull()?.iqamathMillis
                        ?: (slot.iqamathMillis - 8 * 3_600_000L)
                }
                val span = (slot.iqamathMillis - startMillis).coerceAtLeast(1L)
                val progress = (((nowMillis - startMillis).toDouble() / span.toDouble()) * 100.0)
                    .toInt()
                    .coerceIn(0, 100)
                return UpcomingIqamath(
                    prayerKey = slot.key,
                    adhanTime = Date(slot.adhanMillis),
                    iqamathTime = Date(slot.iqamathMillis),
                    offsetMinutes = slot.offsetMin,
                    remainingMillis = slot.iqamathMillis - nowMillis,
                    progressPercent = progress,
                    isInIqamathWindow = inWindow
                )
            }
        }

        // All of today's Iqamaths have passed; pick tomorrow's first enabled Fard Iqamath
        val calTomorrow = Calendar.getInstance().apply {
            time = now
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrowSchedule = calculate(
            coordinates = coordinates,
            date = calTomorrow.time,
            authority = authority,
            madhab = madhab,
            adjustmentsMinutes = adjustmentsMinutes,
            highLatitudeRule = highLatitudeRule
        )
        val firstTomorrow = extractEnabledIqamathSlots(tomorrowSchedule, iqamathMinutes).firstOrNull()
            ?: return null
        val startMillis = enabledToday.lastOrNull()?.iqamathMillis ?: todaySchedule.isha.time
        val span = (firstTomorrow.iqamathMillis - startMillis).coerceAtLeast(1L)
        val progress = (((nowMillis - startMillis).toDouble() / span.toDouble()) * 100.0)
            .toInt()
            .coerceIn(0, 100)
        return UpcomingIqamath(
            prayerKey = firstTomorrow.key,
            adhanTime = Date(firstTomorrow.adhanMillis),
            iqamathTime = Date(firstTomorrow.iqamathMillis),
            offsetMinutes = firstTomorrow.offsetMin,
            remainingMillis = max(0L, firstTomorrow.iqamathMillis - nowMillis),
            progressPercent = progress,
            isInIqamathWindow = false
        )
    }

    val PRESET_CITIES = listOf(
        CityLocation("New York, NY", "USA", Coordinates(40.7128, -74.0060), CalculationAuthority.ISNA, "America/New_York"),
        CityLocation("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh"),
        CityLocation("Istanbul", "Türkiye", Coordinates(41.0082, 28.9784), CalculationAuthority.DIYANET, "Europe/Istanbul"),
        CityLocation("London", "United Kingdom", Coordinates(51.5074, -0.1278), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London"),
        CityLocation("Cairo", "Egypt", Coordinates(30.0444, 31.2357), CalculationAuthority.EGYPTIAN, "Africa/Cairo")
    )

    fun getRecommendedAuthority(latitude: Double, longitude: Double, countryCode: String? = null): CalculationAuthority {
        val cc = countryCode?.uppercase(java.util.Locale.US) ?: ""
        return when {
            cc == "SA" -> CalculationAuthority.UMM_AL_QURA
            cc in listOf("IN", "PK", "BD", "AF") -> CalculationAuthority.KARACHI
            cc in listOf("EG", "SD", "LY", "DZ", "TN", "MA", "SY", "IQ", "LB") -> CalculationAuthority.EGYPTIAN
            cc == "AE" -> CalculationAuthority.DUBAI
            cc == "KW" -> CalculationAuthority.KUWAIT
            cc == "QA" -> CalculationAuthority.QATAR
            cc == "TR" -> CalculationAuthority.DIYANET
            cc in listOf("SG", "MY", "ID", "BN") -> CalculationAuthority.SINGAPORE
            cc == "IR" -> CalculationAuthority.TEHRAN
            cc in listOf("US", "CA") -> CalculationAuthority.ISNA
            // Geographic bounding boxes:
            latitude in 5.0..38.0 && longitude in 60.0..95.0 -> CalculationAuthority.KARACHI
            latitude in 12.0..33.0 && longitude in 34.0..60.0 -> CalculationAuthority.UMM_AL_QURA
            latitude in 10.0..36.0 && longitude in -18.0..35.0 -> CalculationAuthority.EGYPTIAN
            latitude in 35.0..72.0 && longitude in -12.0..42.0 -> CalculationAuthority.MUSLIM_WORLD_LEAGUE
            else -> CalculationAuthority.MUSLIM_WORLD_LEAGUE
        }
    }

    fun getDefaultLocationFromSystem(): CityLocation {
        val tz = TimeZone.getDefault().id
        val loc = java.util.Locale.getDefault().country.uppercase(java.util.Locale.US)
        return when {
            tz.contains("Kolkata") || tz.contains("Calcutta") || loc == "IN" ->
                CityLocation("Current Location (India)", "India", Coordinates(28.6139, 77.2090), CalculationAuthority.KARACHI, "Asia/Kolkata")
            tz.contains("Karachi") || loc == "PK" ->
                CityLocation("Current Location (Pakistan)", "Pakistan", Coordinates(24.8607, 67.0011), CalculationAuthority.KARACHI, "Asia/Karachi")
            tz.contains("Riyadh") || loc == "SA" ->
                CityLocation("Current Location (Makkah)", "Saudi Arabia", Coordinates(21.4225, 39.8262), CalculationAuthority.UMM_AL_QURA, "Asia/Riyadh")
            tz.contains("Dubai") || loc == "AE" ->
                CityLocation("Current Location (UAE)", "UAE", Coordinates(25.2048, 55.2708), CalculationAuthority.DUBAI, "Asia/Dubai")
            tz.contains("Cairo") || loc == "EG" ->
                CityLocation("Current Location (Egypt)", "Egypt", Coordinates(30.0444, 31.2357), CalculationAuthority.EGYPTIAN, "Africa/Cairo")
            tz.contains("Istanbul") || loc == "TR" ->
                CityLocation("Current Location (Türkiye)", "Türkiye", Coordinates(41.0082, 28.9784), CalculationAuthority.DIYANET, "Europe/Istanbul")
            tz.contains("London") || loc == "GB" ->
                CityLocation("Current Location (UK)", "United Kingdom", Coordinates(51.5074, -0.1278), CalculationAuthority.MUSLIM_WORLD_LEAGUE, "Europe/London")
            tz.contains("Jakarta") || loc == "ID" ->
                CityLocation("Current Location (Indonesia)", "Indonesia", Coordinates(-6.2088, 106.8456), CalculationAuthority.SINGAPORE, "Asia/Jakarta")
            tz.contains("Singapore") || loc == "SG" ->
                CityLocation("Current Location (Singapore)", "Singapore", Coordinates(1.3521, 103.8198), CalculationAuthority.SINGAPORE, "Asia/Singapore")
            tz.contains("New_York") || tz.contains("Chicago") || tz.contains("Los_Angeles") || loc == "US" ->
                CityLocation("Current Location (US)", "USA", Coordinates(40.7128, -74.0060), CalculationAuthority.ISNA, "America/New_York")
            else -> {
                val coords = Coordinates(21.4225, 39.8262)
                val auth = getRecommendedAuthority(coords.latitude, coords.longitude, loc)
                CityLocation("Current Location", "Local", coords, auth, TimeZone.getDefault().id)
            }
        }
    }

    fun calculate(
        coordinates: Coordinates,
        date: Date = Date(),
        authority: CalculationAuthority = CalculationAuthority.ISNA,
        madhab: Madhab = Madhab.STANDARD,
        adjustmentsMinutes: Map<String, Int> = emptyMap(),
        timeZone: TimeZone = TimeZone.getDefault(),
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE
    ): PrayerSchedule {
        val cal = Calendar.getInstance(timeZone).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)

        // Julian Day Number
        val jd = julianDay(year, month, day) - (coordinates.longitude / (360.0 * 24.0))

        // Solar coordinates
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(toRadians(g)) + 0.020 * sin(toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = toDegrees(atan2(cos(toRadians(e)) * sin(toRadians(l)), cos(toRadians(l)))) / 15.0
        val solarDeclination = toDegrees(asin(sin(toRadians(e)) * sin(toRadians(l))))
        val equationOfTime = (q / 15.0) - fixHour(ra)

        // Midday (Dhuhr with exact timezone daylight saving offset + 1 min Zawwal buffer)
        val tzOffsetHours = timeZone.getOffset(date.time) / 3600000.0
        val midday = 12.0 - equationOfTime + tzOffsetHours - (coordinates.longitude / 15.0)
        val dhuhrDate = timeFromDecimalHours(cal, midday + (1.0 / 60.0))

        // Sunrise & Sunset (horizon angle 0.833°)
        val sunAlt = 0.833
        val sunriseHourAngle = hourAngle(sunAlt, coordinates.latitude, solarDeclination)
        val sunriseDate = timeFromDecimalHours(cal, midday - sunriseHourAngle)
        val maghribDate = timeFromDecimalHours(cal, midday + sunriseHourAngle)

        // Fajr
        val fajrAngle = authority.fajrAngle
        val fajrHourAngle = hourAngle(fajrAngle, coordinates.latitude, solarDeclination)
        var fajrDate = timeFromDecimalHours(cal, midday - fajrHourAngle)

        // Asr
        val shadowFactor = if (madhab == Madhab.HANAFI) 2.0 else 1.0
        val asrAlt = toDegrees(atan(1.0 / (shadowFactor + tan(toRadians(abs(coordinates.latitude - solarDeclination))))))
        val asrHourAngle = hourAngle(-asrAlt, coordinates.latitude, solarDeclination)
        val asrDate = timeFromDecimalHours(cal, midday + asrHourAngle)

        // Isha
        var ishaDate: Date = if (authority.ishaIntervalMinutes != null && authority.ishaIntervalMinutes > 0) {
            Date(maghribDate.time + authority.ishaIntervalMinutes * 60 * 1000L)
        } else {
            val ishaAngle = authority.ishaAngle
            val ishaHourAngle = hourAngle(ishaAngle, coordinates.latitude, solarDeclination)
            timeFromDecimalHours(cal, midday + ishaHourAngle)
        }

        // Apply High Latitude Rule clamping
        val nightDurationMillis = max(0L, ((24.0 - 2.0 * sunriseHourAngle) * 3600.0 * 1000.0).toLong())
        if (nightDurationMillis > 0L) {
            val fajrPortion = when (highLatitudeRule) {
                HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> 1.0 / 2.0
                HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> 1.0 / 7.0
                HighLatitudeRule.TWILIGHT_ANGLE -> authority.fajrAngle / 60.0
            }
            val safeFajrDate = Date(sunriseDate.time - (nightDurationMillis * fajrPortion).toLong())
            if (safeFajrDate.after(fajrDate)) {
                fajrDate = safeFajrDate
            }

            if (authority.ishaIntervalMinutes == null || authority.ishaIntervalMinutes <= 0) {
                val ishaPortion = when (highLatitudeRule) {
                    HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> 1.0 / 2.0
                    HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> 1.0 / 7.0
                    HighLatitudeRule.TWILIGHT_ANGLE -> authority.ishaAngle / 60.0
                }
                val safeIshaDate = Date(maghribDate.time + (nightDurationMillis * ishaPortion).toLong())
                if (safeIshaDate.before(ishaDate)) {
                    ishaDate = safeIshaDate
                }
            }
        }

        // Apply per-prayer minute adjustments (-60 to +60 min)
        val adjustedFajr = applyOffset(fajrDate, adjustmentsMinutes["fajr"] ?: 0)
        val adjustedSunrise = applyOffset(sunriseDate, adjustmentsMinutes["sunrise"] ?: 0)
        val adjustedDhuhr = applyOffset(dhuhrDate, adjustmentsMinutes["dhuhr"] ?: 0)
        val adjustedAsr = applyOffset(asrDate, adjustmentsMinutes["asr"] ?: 0)
        val adjustedMaghrib = applyOffset(maghribDate, adjustmentsMinutes["maghrib"] ?: 0)
        val adjustedIsha = applyOffset(ishaDate, adjustmentsMinutes["isha"] ?: 0)

        // Determine current and next prayer
        val now = date.time

        val currentPrayer: String
        val nextPrayer: String
        val currentPrayerStart: Long
        val nextPrayerTarget: Long

        if (now < adjustedFajr.time) {
            currentPrayer = "isha"
            nextPrayer = "fajr"
            currentPrayerStart = adjustedIsha.time - 24 * 3600 * 1000L
            nextPrayerTarget = adjustedFajr.time
        } else if (now < adjustedSunrise.time) {
            currentPrayer = "fajr"
            nextPrayer = "sunrise"
            currentPrayerStart = adjustedFajr.time
            nextPrayerTarget = adjustedSunrise.time
        } else if (now < adjustedDhuhr.time) {
            currentPrayer = "sunrise"
            nextPrayer = "dhuhr"
            currentPrayerStart = adjustedSunrise.time
            nextPrayerTarget = adjustedDhuhr.time
        } else if (now < adjustedAsr.time) {
            currentPrayer = "dhuhr"
            nextPrayer = "asr"
            currentPrayerStart = adjustedDhuhr.time
            nextPrayerTarget = adjustedAsr.time
        } else if (now < adjustedMaghrib.time) {
            currentPrayer = "asr"
            nextPrayer = "maghrib"
            currentPrayerStart = adjustedAsr.time
            nextPrayerTarget = adjustedMaghrib.time
        } else if (now < adjustedIsha.time) {
            currentPrayer = "maghrib"
            nextPrayer = "isha"
            currentPrayerStart = adjustedMaghrib.time
            nextPrayerTarget = adjustedIsha.time
        } else {
            currentPrayer = "isha"
            nextPrayer = "fajr"
            currentPrayerStart = adjustedIsha.time
            nextPrayerTarget = adjustedFajr.time + 24 * 3600 * 1000L
        }

        val remainingMillis = max(0L, nextPrayerTarget - now)
        val formattedRemaining = formatInRemaining(remainingMillis)

        val totalDuration = max(1L, nextPrayerTarget - currentPrayerStart)
        val elapsed = now - currentPrayerStart
        val progress = min(100, max(0, ((elapsed.toDouble() / totalDuration) * 100).toInt()))

        // Qibla bearing from Kaaba coordinates (21.4225° N, 39.8262° E)
        val qibla = calculateQibla(coordinates.latitude, coordinates.longitude)

        // Hijri date astronomical calculation
        val hijriDateStr = HijriCalendarHelper.getHijriDate(date).formatted

        return PrayerSchedule(
            fajr = adjustedFajr,
            sunrise = adjustedSunrise,
            dhuhr = adjustedDhuhr,
            asr = adjustedAsr,
            maghrib = adjustedMaghrib,
            isha = adjustedIsha,
            currentPrayer = currentPrayer,
            nextPrayer = nextPrayer,
            timeRemainingMillis = remainingMillis,
            timeRemainingFormatted = formattedRemaining,
            progressPercent = progress,
            qiblaBearing = qibla.first,
            qiblaCardinal = qibla.second,
            hijriDateString = hijriDateStr
        )
    }

    private fun calculateQibla(lat: Double, lng: Double): Pair<Double, String> {
        val kaabaLat = toRadians(21.4225)
        val kaabaLng = toRadians(39.8262)
        val userLat = toRadians(lat)
        val userLng = toRadians(lng)
        val dLng = kaabaLng - userLng

        val y = sin(dLng)
        val x = cos(userLat) * tan(kaabaLat) - sin(userLat) * cos(dLng)
        var qibla = toDegrees(atan2(y, x))
        qibla = (qibla + 360.0) % 360.0

        val rounded = qibla.roundToInt()
        val cardinal = when {
            rounded in 23..67 -> "${rounded}° NE"
            rounded in 68..112 -> "${rounded}° E"
            rounded in 113..157 -> "${rounded}° SE"
            rounded in 158..202 -> "${rounded}° S"
            rounded in 203..247 -> "${rounded}° SW"
            rounded in 248..292 -> "${rounded}° W"
            rounded in 293..337 -> "${rounded}° NW"
            else -> "${rounded}° N"
        }
        return Pair(qibla, cardinal)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hourAngle(altitude: Double, latitude: Double, declination: Double): Double {
        val num = -sin(toRadians(altitude)) - sin(toRadians(latitude)) * sin(toRadians(declination))
        val den = cos(toRadians(latitude)) * cos(toRadians(declination))
        val cosHA = num / den
        val clamped = max(-1.0, min(1.0, cosHA))
        return toDegrees(acos(clamped)) / 15.0
    }

    private fun timeFromDecimalHours(cal: Calendar, hours: Double): Date {
        val copy = cal.clone() as Calendar
        val totalSec = (hours * 3600.0).roundToInt()
        val h = (totalSec / 3600) % 24
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        copy.set(Calendar.HOUR_OF_DAY, (h + 24) % 24)
        copy.set(Calendar.MINUTE, m)
        copy.set(Calendar.SECOND, s)
        copy.set(Calendar.MILLISECOND, 0)
        return copy.time
    }

    private fun applyOffset(date: Date, offsetMinutes: Int): Date {
        val clamped = max(-60, min(60, offsetMinutes))
        return Date(date.time + clamped * 60 * 1000L)
    }

    private fun fixAngle(a: Double): Double {
        var res = a - 360.0 * floor(a / 360.0)
        if (res < 0) res += 360.0
        return res
    }

    private fun fixHour(h: Double): Double {
        var res = h - 24.0 * floor(h / 24.0)
        if (res < 0) res += 24.0
        return res
    }

    private fun toRadians(deg: Double) = deg * (Math.PI / 180.0)
    private fun toDegrees(rad: Double) = rad * (180.0 / Math.PI)

    private fun approximateHijri(cal: Calendar): String {
        return HijriCalendarHelper.getHijriDate(cal.time).formatted
    }
}

package com.azan.reminder.core

import android.icu.util.IslamicCalendar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object HijriCalendarHelper {

    val HIJRI_MONTH_NAMES = listOf(
        "Muharram",
        "Safar",
        "Rabi' al-Awwal",
        "Rabi' al-Thani",
        "Jumada al-Awwal",
        "Jumada al-Thani",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah"
    )

    data class HijriDate(
        val day: Int,
        val month: Int, // 1..12
        val monthName: String,
        val year: Int,
        val formatted: String
    )

    data class UpcomingIslamicEvent(
        val title: String,               // e.g. "Mawlid al-Nabi" or "White Days (Ayyam al-Beed)"
        val hijriDateText: String,       // e.g. "12 Rabi' al-Awwal" or "13, 14, 15 Safar"
        val gregorianDateText: String,   // e.g. "Sep 4, 2026" or "Nov 23, 24, 25"
        val daysRemaining: Int,          // 0 if today, 1 if tomorrow, > 1 if future
        val relativeText: String,        // e.g. "Today", "Tomorrow", "in 15 days"
        val subtitle: String,            // e.g. "Sep 4, 2026 · in 15 days"
        val gregorianStartDate: Date
    )

    data class WhiteDaysInfo(
        val hijriMonthName: String,
        val hijriDaysText: String, // e.g. "13, 14, 15 Safar"
        val gregorianDatesText: String // e.g. "Nov 23, 24, 25"
    )

    data class UpcomingMonthInfo(
        val monthNameWithYear: String, // e.g. "Jumada al-Thani 1448"
        val gregorianStartDateText: String // e.g. "Dec 10, 2026"
    )

    private data class IslamicEventTemplate(
        val title: String,
        val month: Int, // 1..12
        val dayStart: Int,
        val dayEnd: Int = dayStart,
        val hijriFormat: ((monthName: String) -> String)? = null
    )

    // Important dates in Sunni and Shafi'i fiqh and Islamic tradition
    private val SUNNI_SHAFI_EVENTS = listOf(
        // Month 1: Muharram (Sacred Month & Islamic New Year)
        IslamicEventTemplate("Islamic New Year", 1, 1, 1) { "1 Muharram" },
        IslamicEventTemplate("Tasu'a (Sunnah Fast)", 1, 9, 9) { "9 Muharram" },
        IslamicEventTemplate("Day of Ashura (Sunnah Fast)", 1, 10, 10) { "10 Muharram" },

        // Month 3: Rabi' al-Awwal
        IslamicEventTemplate("1st of Rabi' al-Awwal", 3, 1, 1) { "1 Rabi' al-Awwal" },
        IslamicEventTemplate("Mawlid al-Nabi (Prophet's Birthday)", 3, 12, 12) { "12 Rabi' al-Awwal" },

        // Month 4: Rabi' al-Thani
        IslamicEventTemplate("1st of Rabi' al-Thani", 4, 1, 1) { "1 Rabi' al-Thani" },

        // Month 5: Jumada al-Awwal
        IslamicEventTemplate("1st of Jumada al-Awwal", 5, 1, 1) { "1 Jumada al-Awwal" },

        // Month 6: Jumada al-Thani
        IslamicEventTemplate("1st of Jumada al-Thani", 6, 1, 1) { "1 Jumada al-Thani" },

        // Month 7: Rajab (Sacred Month)
        IslamicEventTemplate("1st of Rajab (Sacred Month)", 7, 1, 1) { "1 Rajab" },
        IslamicEventTemplate("Isra and Mi'raj", 7, 27, 27) { "27 Rajab" },

        // Month 8: Sha'ban
        IslamicEventTemplate("1st of Sha'ban", 8, 1, 1) { "1 Sha'ban" },
        IslamicEventTemplate("Night of Mid-Sha'ban (Nisf Sha'ban)", 8, 15, 15) { "15 Sha'ban" },

        // Month 9: Ramadan (Holy Month of Fasting)
        IslamicEventTemplate("First Day of Ramadan", 9, 1, 1) { "1 Ramadan" },
        IslamicEventTemplate("Laylat al-Qadr (27th Night)", 9, 27, 27) { "27 Ramadan" },

        // Month 10: Shawwal
        IslamicEventTemplate("Eid al-Fitr", 10, 1, 1) { "1 Shawwal" },
        IslamicEventTemplate("Six Fasts of Shawwal (Sunnah)", 10, 2, 7) { "2–7 Shawwal" },

        // Month 11: Dhu al-Qi'dah (Sacred Month)
        IslamicEventTemplate("1st of Dhu al-Qi'dah (Sacred Month)", 11, 1, 1) { "1 Dhu al-Qi'dah" },

        // Month 12: Dhu al-Hijjah (Sacred Month & Hajj)
        IslamicEventTemplate("1st of Dhu al-Hijjah (Sacred 10 Days)", 12, 1, 1) { "1 Dhu al-Hijjah" },
        IslamicEventTemplate("Day of Tarwiyah (Hajj begins)", 12, 8, 8) { "8 Dhu al-Hijjah" },
        IslamicEventTemplate("Day of Arafah (Sunnah Fast)", 12, 9, 9) { "9 Dhu al-Hijjah" },
        IslamicEventTemplate("Eid al-Adha", 12, 10, 10) { "10 Dhu al-Hijjah" },
        IslamicEventTemplate("Days of Tashreeq", 12, 11, 13) { "11–13 Dhu al-Hijjah" }
    )

    fun getHijriDate(date: Date = Date(), offsetDays: Int = 0): HijriDate {
        val adjustedDate = if (offsetDays != 0) {
            Date(date.time + offsetDays * 86400000L)
        } else {
            date
        }

        try {
            val icuCal = IslamicCalendar()
            icuCal.time = adjustedDate
            val day = icuCal.get(IslamicCalendar.DATE)
            val month = icuCal.get(IslamicCalendar.MONTH) // 0..11
            val year = icuCal.get(IslamicCalendar.YEAR)
            val monthName = if (month in HIJRI_MONTH_NAMES.indices) HIJRI_MONTH_NAMES[month] else "Month ${month + 1}"
            return HijriDate(
                day = day,
                month = month + 1,
                monthName = monthName,
                year = year,
                formatted = "$day $monthName ${year}H"
            )
        } catch (_: Throwable) {
            // Algorithmic Kuwaiti fallback
            val cal = Calendar.getInstance().apply { time = adjustedDate }
            val (hy, hm, hd) = kuwaitiGregorianToHijri(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            val monthName = if (hm in 1..12) HIJRI_MONTH_NAMES[hm - 1] else "Month $hm"
            return HijriDate(
                day = hd,
                month = hm,
                monthName = monthName,
                year = hy,
                formatted = "$hd $monthName ${hy}H"
            )
        }
    }

    fun hijriToGregorianDate(hy: Int, hm: Int, hd: Int): Date {
        try {
            val icuCal = IslamicCalendar()
            icuCal.set(IslamicCalendar.YEAR, hy)
            icuCal.set(IslamicCalendar.MONTH, hm - 1)
            icuCal.set(IslamicCalendar.DATE, hd)
            icuCal.set(IslamicCalendar.HOUR_OF_DAY, 12)
            icuCal.set(IslamicCalendar.MINUTE, 0)
            icuCal.set(IslamicCalendar.SECOND, 0)
            icuCal.set(IslamicCalendar.MILLISECOND, 0)
            return icuCal.time
        } catch (_: Throwable) {
            val jd = kuwaitiHijriToJulianDay(hy, hm, hd)
            val (gy, gm, gd) = julianDayToGregorian(jd)
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, gy)
                set(Calendar.MONTH, gm - 1)
                set(Calendar.DAY_OF_MONTH, gd)
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.time
        }
    }

    /**
     * Finds the immediate next upcoming Islamic events/days based on Sunni and Shafi'i tradition.
     * Includes White Days, Mawlid al-Nabi, Isra & Mi'raj, Mid-Sha'ban, Ramadan, Laylat al-Qadr,
     * Eid al-Fitr, Shawwal fasts, Sacred Months (Rajab, Dhu al-Qi'dah, Dhu al-Hijjah, Muharram),
     * Day of Arafah, Eid al-Adha, Ashura, and Islamic New Year.
     */
    fun getNextUpcomingEvents(date: Date = Date(), offsetDays: Int = 0, count: Int = 2): List<UpcomingIslamicEvent> {
        val adjustedToday = if (offsetDays != 0) Date(date.time + offsetDays * 86400000L) else date
        val todayHijri = getHijriDate(adjustedToday)

        val cal = Calendar.getInstance().apply {
            time = adjustedToday
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMidnight = cal.timeInMillis

        val candidates = mutableListOf<UpcomingIslamicEvent>()
        val yearsToScan = listOf(todayHijri.year, todayHijri.year + 1)

        val gSingleFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
        val gMonthFormat = SimpleDateFormat("MMM d", Locale.US)
        val gDayFormat = SimpleDateFormat("d", Locale.US)

        for (y in yearsToScan) {
            // 1. Annual specific events
            for (tmpl in SUNNI_SHAFI_EVENTS) {
                val sDate = hijriToGregorianDate(y, tmpl.month, tmpl.dayStart)
                val eDate = if (tmpl.dayStart == tmpl.dayEnd) sDate else hijriToGregorianDate(y, tmpl.month, tmpl.dayEnd)

                val endMidnight = Calendar.getInstance().apply {
                    time = eDate
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                if (endMidnight < todayMidnight) continue

                val startMidnight = Calendar.getInstance().apply {
                    time = sDate
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val diffDays = ((startMidnight - todayMidnight) / 86400000L).toInt()
                val daysRemaining = Math.max(0, diffDays)
                val relativeText = when {
                    diffDays <= 0 -> "Today"
                    diffDays == 1 -> "Tomorrow"
                    else -> "in $diffDays days"
                }

                val monthName = HIJRI_MONTH_NAMES[tmpl.month - 1]
                val hijriText = tmpl.hijriFormat?.invoke(monthName) ?: "$monthName ${tmpl.dayStart}"

                val gregText = if (tmpl.dayStart == tmpl.dayEnd) {
                    gSingleFormat.format(sDate)
                } else {
                    "${gMonthFormat.format(sDate)}–${gDayFormat.format(eDate)}, ${SimpleDateFormat("yyyy", Locale.US).format(eDate)}"
                }

                val subtitle = "$gregText · $relativeText"

                candidates.add(
                    UpcomingIslamicEvent(
                        title = tmpl.title,
                        hijriDateText = hijriText,
                        gregorianDateText = gregText,
                        daysRemaining = daysRemaining,
                        relativeText = relativeText,
                        subtitle = subtitle,
                        gregorianStartDate = sDate
                    )
                )
            }

            // 2. White Days for every month in year y
            for (m in 1..12) {
                val (wStart, wEnd) = if (m == 12) Pair(14, 15) else Pair(13, 15)
                val sDate = hijriToGregorianDate(y, m, wStart)
                val eDate = hijriToGregorianDate(y, m, wEnd)

                val endMidnight = Calendar.getInstance().apply {
                    time = eDate
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis

                if (endMidnight < todayMidnight) continue

                val startMidnight = Calendar.getInstance().apply {
                    time = sDate
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis

                val diffDays = ((startMidnight - todayMidnight) / 86400000L).toInt()
                val daysRemaining = Math.max(0, diffDays)
                val relativeText = when {
                    diffDays <= 0 -> "Today"
                    diffDays == 1 -> "Tomorrow"
                    else -> "in $diffDays days"
                }

                val mName = HIJRI_MONTH_NAMES[m - 1]
                val hijriText = if (m == 12) "14, 15 $mName" else "13, 14, 15 $mName"

                val midDate = if (m != 12) hijriToGregorianDate(y, m, 14) else null
                val gregText = if (midDate != null) {
                    "${gMonthFormat.format(sDate)}, ${gDayFormat.format(midDate)}, ${gDayFormat.format(eDate)}"
                } else {
                    "${gMonthFormat.format(sDate)}, ${gDayFormat.format(eDate)}"
                }

                val subtitle = "$gregText · $relativeText"

                candidates.add(
                    UpcomingIslamicEvent(
                        title = "White Days (Ayyam al-Beed)",
                        hijriDateText = hijriText,
                        gregorianDateText = gregText,
                        daysRemaining = daysRemaining,
                        relativeText = relativeText,
                        subtitle = subtitle,
                        gregorianStartDate = sDate
                    )
                )
            }
        }

        // Sort by chronological start date
        candidates.sortBy { it.gregorianStartDate.time }

        val result = mutableListOf<UpcomingIslamicEvent>()
        val seen = mutableSetOf<String>()
        for (event in candidates) {
            val key = "${event.title}|${event.hijriDateText}"
            if (seen.add(key)) {
                result.add(event)
                if (result.size == count) break
            }
        }
        return result
    }

    fun getWhiteDays(date: Date = Date(), offsetDays: Int = 0): WhiteDaysInfo {
        val currentHijri = getHijriDate(date, offsetDays)
        val targetNextMonth = currentHijri.day > 15

        val targetMonthIndex: Int
        val targetYear: Int
        val targetMonthName: String

        if (targetNextMonth) {
            if (currentHijri.month == 12) {
                targetMonthIndex = 0 // Muharram
                targetYear = currentHijri.year + 1
            } else {
                targetMonthIndex = currentHijri.month
                targetYear = currentHijri.year
            }
            targetMonthName = HIJRI_MONTH_NAMES[targetMonthIndex]
        } else {
            targetMonthIndex = currentHijri.month - 1
            targetYear = currentHijri.year
            targetMonthName = currentHijri.monthName
        }

        val gDateFormat = SimpleDateFormat("MMM d", Locale.US)
        val dayMonthFormat = SimpleDateFormat("d", Locale.US)

        try {
            val icuCal = IslamicCalendar()
            icuCal.set(IslamicCalendar.YEAR, targetYear)
            icuCal.set(IslamicCalendar.MONTH, targetMonthIndex)
            icuCal.set(IslamicCalendar.DATE, 13)
            val d13 = icuCal.time

            icuCal.set(IslamicCalendar.DATE, 14)
            val d14 = icuCal.time

            icuCal.set(IslamicCalendar.DATE, 15)
            val d15 = icuCal.time

            val gregText = "${gDateFormat.format(d13)}, ${dayMonthFormat.format(d14)}, ${dayMonthFormat.format(d15)}"

            return WhiteDaysInfo(
                hijriMonthName = targetMonthName,
                hijriDaysText = "13, 14, 15 $targetMonthName",
                gregorianDatesText = gregText
            )
        } catch (_: Throwable) {
            val targetHm = targetMonthIndex + 1
            val jd13 = kuwaitiHijriToJulianDay(targetYear, targetHm, 13)
            val jd14 = kuwaitiHijriToJulianDay(targetYear, targetHm, 14)
            val jd15 = kuwaitiHijriToJulianDay(targetYear, targetHm, 15)

            val (_, m13, day13) = julianDayToGregorian(jd13)
            val (_, _, day14) = julianDayToGregorian(jd14)
            val (_, _, day15) = julianDayToGregorian(jd15)

            val monthStr = SimpleDateFormat("MMM", Locale.US).format(Calendar.getInstance().apply {
                set(Calendar.MONTH, m13 - 1)
            }.time)

            return WhiteDaysInfo(
                hijriMonthName = targetMonthName,
                hijriDaysText = "13, 14, 15 $targetMonthName",
                gregorianDatesText = "$monthStr $day13, $day14, $day15"
            )
        }
    }

    fun getUpcomingMonth(date: Date = Date(), offsetDays: Int = 0): UpcomingMonthInfo {
        val currentHijri = getHijriDate(date, offsetDays)
        val nextMonthIndex = if (currentHijri.month == 12) 0 else currentHijri.month
        val nextYear = if (currentHijri.month == 12) currentHijri.year + 1 else currentHijri.year
        val nextMonthName = HIJRI_MONTH_NAMES[nextMonthIndex]

        val gDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)

        try {
            val icuCal = IslamicCalendar()
            icuCal.set(IslamicCalendar.YEAR, nextYear)
            icuCal.set(IslamicCalendar.MONTH, nextMonthIndex)
            icuCal.set(IslamicCalendar.DATE, 1)
            val startDate = icuCal.time

            return UpcomingMonthInfo(
                monthNameWithYear = "$nextMonthName $nextYear",
                gregorianStartDateText = gDateFormat.format(startDate)
            )
        } catch (_: Throwable) {
            val targetHm = nextMonthIndex + 1
            val jd1 = kuwaitiHijriToJulianDay(nextYear, targetHm, 1)
            val (gy, gm, gd) = julianDayToGregorian(jd1)
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, gy)
                set(Calendar.MONTH, gm - 1)
                set(Calendar.DAY_OF_MONTH, gd)
            }
            return UpcomingMonthInfo(
                monthNameWithYear = "$nextMonthName $nextYear",
                gregorianStartDateText = gDateFormat.format(cal.time)
            )
        }
    }

    private fun kuwaitiGregorianToHijri(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = Math.floor(y / 100.0).toInt()
        val b = 2 - a + Math.floor(a / 4.0).toInt()
        val jd = Math.floor(365.25 * (y + 4716)).toLong() + Math.floor(30.6001 * (m + 1)).toLong() + day + b - 1524L

        val l = jd - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l2 = l - 10631L * n + 354L
        val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) + (l2 / 5670L) * ((43L * l2) / 15238L)
        val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) - (j / 16L) * ((15238L * j) / 43L) + 29L
        val hm = ((24L * l3) / 709L).toInt()
        val hd = (l3 - ((709L * hm) / 24L)).toInt()
        val hy = (30L * n + j - 30L).toInt()
        return Triple(hy, hm, hd)
    }

    private fun kuwaitiHijriToJulianDay(hy: Int, hm: Int, hd: Int): Long {
        return ((11L * hy + 3L) / 30L) + 354L * hy + 30L * hm - ((hm - 1L) / 2L) + hd + 1948440L - 385L
    }

    private fun julianDayToGregorian(jd: Long): Triple<Int, Int, Int> {
        val z = jd
        val a = if (z < 2299161L) z else {
            val alpha = Math.floor((z - 1867216.25) / 36524.25).toLong()
            z + 1L + alpha - Math.floor(alpha / 4.0).toLong()
        }
        val b = a + 1524L
        val c = Math.floor((b - 122.1) / 365.25).toLong()
        val d = Math.floor(365.25 * c).toLong()
        val e = Math.floor((b - d) / 30.6001).toLong()
        val day = (b - d - Math.floor(30.6001 * e).toLong()).toInt()
        val month = if (e < 14L) (e - 1L).toInt() else (e - 13L).toInt()
        val year = if (month > 2) (c - 4716L).toInt() else (c - 4715L).toInt()
        return Triple(year, month, day)
    }
}

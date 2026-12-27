package com.example.data

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure Calendar-based date/time utilities compatible with API 24+ (no java.time desugaring needed).
 * Reuses thread-local Calendar and locale-scoped SimpleDateFormat instances to avoid per-call allocations.
 */
object DateUtils {

    const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    private class LocaleFormatter(private val pattern: String) {
        private val threadLocal = object : ThreadLocal<Pair<Locale, SimpleDateFormat>>() {
            override fun initialValue(): Pair<Locale, SimpleDateFormat> {
                val locale = Locale.getDefault()
                return locale to SimpleDateFormat(pattern, locale)
            }
        }

        fun format(epochMillis: Long): String {
            val currentLocale = Locale.getDefault()
            val cached = threadLocal.get()
            val fmt = if (cached != null && cached.first == currentLocale) {
                cached.second
            } else {
                SimpleDateFormat(pattern, currentLocale).also {
                    threadLocal.set(currentLocale to it)
                }
            }
            return fmt.format(Date(epochMillis))
        }
    }

    private val calendarLocal = object : ThreadLocal<Calendar>() {
        override fun initialValue(): Calendar = Calendar.getInstance()
    }

    private val fmtDayShortLetter = LocaleFormatter("EEEEE")
    private val fmtDayShortName = LocaleFormatter("EEE")
    private val fmtMonthShort = LocaleFormatter("MMM")
    private val fmtFullDate = LocaleFormatter("MMMM d, yyyy")
    private val fmtMediumDate = LocaleFormatter("d MMM yyyy")
    private val fmtShortDate = LocaleFormatter("MMM d")

    private inline fun <T> withCalendar(epochMillis: Long, block: (Calendar) -> T): T {
        val cal = calendarLocal.get() ?: Calendar.getInstance().also { calendarLocal.set(it) }
        cal.timeInMillis = epochMillis
        return block(cal)
    }

    fun startOfDayMillis(epochMillis: Long = System.currentTimeMillis()): Long {
        return withCalendar(epochMillis) { cal ->
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }
    }

    fun addDays(startOfDay: Long, days: Int): Long {
        return withCalendar(startOfDay) { cal ->
            cal.add(Calendar.DAY_OF_YEAR, days)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }
    }

    /** Positive delay until the start of the next local calendar day (handles DST safely). */
    fun millisUntilNextMidnight(nowMillis: Long = System.currentTimeMillis()): Long {
        val nextMidnight = addDays(startOfDayMillis(nowMillis), 1)
        return (nextMidnight - nowMillis).coerceAtLeast(1_000L)
    }

    fun startOfWeekSunday(epochMillis: Long = System.currentTimeMillis()): Long =
        startOfWeek(epochMillis, WeekStartDay.SUNDAY)

    fun startOfWeek(
        epochMillis: Long = System.currentTimeMillis(),
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    ): Long {
        val dayStart = startOfDayMillis(epochMillis)
        val firstDay = if (weekStartDay == WeekStartDay.SUNDAY) Calendar.SUNDAY else Calendar.MONDAY
        return withCalendar(dayStart) { cal ->
            val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
            val offset = (dow - firstDay + 7) % 7
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            cal.timeInMillis
        }
    }

    fun startOfMonth(epochMillis: Long = System.currentTimeMillis()): Long {
        val dayStart = startOfDayMillis(epochMillis)
        return withCalendar(dayStart) { cal ->
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.timeInMillis
        }
    }

    fun dayOfWeekIndexSundayFirst(epochMillis: Long): Int =
        dayOfWeekIndex(epochMillis, WeekStartDay.SUNDAY)

    fun dayOfWeekIndex(
        epochMillis: Long,
        weekStartDay: WeekStartDay = WeekStartDay.MONDAY,
    ): Int {
        val firstDay = if (weekStartDay == WeekStartDay.SUNDAY) Calendar.SUNDAY else Calendar.MONDAY
        return withCalendar(epochMillis) { cal ->
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            ((dow - firstDay + 7) % 7).coerceIn(0, 6)
        }
    }

    fun weekDayLetters(weekStartDay: WeekStartDay): List<String> =
        if (weekStartDay == WeekStartDay.SUNDAY) {
            listOf("S", "M", "T", "W", "T", "F", "S")
        } else {
            listOf("M", "T", "W", "T", "F", "S", "S")
        }

    fun weekDayShortNames(weekStartDay: WeekStartDay): List<String> =
        if (weekStartDay == WeekStartDay.SUNDAY) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        } else {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        }

    fun dayOfWeekShortLetter(epochMillis: Long): String {
        return fmtDayShortLetter.format(epochMillis).uppercase(Locale.getDefault()).take(1)
    }

    fun dayOfWeekShortName(epochMillis: Long): String {
        return fmtDayShortName.format(epochMillis)
    }

    fun dayOfMonth(epochMillis: Long): Int {
        return withCalendar(epochMillis) { cal -> cal.get(Calendar.DAY_OF_MONTH) }
    }

    fun monthShortName(epochMillis: Long): String {
        return fmtMonthShort.format(epochMillis)
    }

    fun hourOfDay(epochMillis: Long): Int {
        return withCalendar(epochMillis) { cal -> cal.get(Calendar.HOUR_OF_DAY) }
    }

    fun epochAtTime(dayStartMillis: Long, hour: Int, minute: Int): Long {
        return withCalendar(dayStartMillis) { cal ->
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }
    }

    fun formatFullDate(epochMillis: Long): String = fmtFullDate.format(epochMillis)

    fun formatMediumDate(epochMillis: Long): String = fmtMediumDate.format(epochMillis)

    fun formatShortDate(epochMillis: Long): String = fmtShortDate.format(epochMillis)

    fun formatMinutesOfDay(context: Context, minutesOfDay: Int): String {
        return formatMinutesOfDay(DateFormat.is24HourFormat(context), minutesOfDay)
    }

    fun formatMinutesOfDay(is24Hour: Boolean, minutesOfDay: Int): String {
        val safe = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val h24 = safe / 60
        val m = safe % 60
        return if (is24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", h24, m)
        } else {
            val suffix = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            String.format(Locale.getDefault(), "%d:%02d %s", h12, m, suffix)
        }
    }

    fun formatMinutesCompactParts(context: Context, minutesOfDay: Int): Pair<String, String> {
        return formatMinutesCompactParts(DateFormat.is24HourFormat(context), minutesOfDay)
    }

    fun formatMinutesCompactParts(is24Hour: Boolean, minutesOfDay: Int): Pair<String, String> {
        val safe = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        val h24 = safe / 60
        val m = safe % 60
        return if (is24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", h24, m) to "24H"
        } else {
            val suffix = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            String.format(Locale.getDefault(), "%02d:%02d", h12, m) to suffix
        }
    }

    fun formatDuration(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = (startOfDayMillis(nowMillis) - startOfDayMillis(timestampMillis)) / ONE_DAY_MILLIS
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 && days <= 0L -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days in 2..6 -> "$days days ago"
            else -> formatShortDate(timestampMillis)
        }
    }
}

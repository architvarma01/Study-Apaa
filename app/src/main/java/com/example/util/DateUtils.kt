package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * API 24-safe date helpers using ISO-8601 "yyyy-MM-dd" strings.
 * Avoids java.time (API 26+) so minSdk 24 devices never need core library desugaring.
 */
object DateUtils {
    private val ISO_FORMAT = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val DISPLAY_SHORT = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d", Locale.getDefault())
    }
    private val DISPLAY_FULL = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault())
    }
    private val DISPLAY_MONTH_YEAR = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    }
    private val DISPLAY_DAY_MONTH = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    }
    private val TIMESTAMP_FILE = ThreadLocal.withInitial {
        SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    private val MONTH_NAMES = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    fun todayIso(): String = formatIso(Date())

    fun formatIso(date: Date): String = ISO_FORMAT.get()!!.format(date)

    fun formatIso(year: Int, monthZeroBased: Int, dayOfMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return formatIso(cal.time)
    }

    fun millisToIso(millis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return formatIso(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun isoToUtcMillis(iso: String): Long {
        val parts = iso.split("-")
        if (parts.size != 3) return System.currentTimeMillis()
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            set(Calendar.YEAR, parts[0].toIntOrNull() ?: 2026)
            set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
            set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isValidIso(iso: String): Boolean {
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(iso)) return false
        return runCatching { ISO_FORMAT.get()!!.parse(iso) != null }.getOrDefault(false)
    }

    fun parseIso(iso: String): Date? = runCatching { ISO_FORMAT.get()!!.parse(iso) }.getOrNull()

    fun addDays(iso: String, deltaDays: Int): String {
        val base = parseIso(iso) ?: return todayIso()
        val cal = Calendar.getInstance().apply {
            time = base
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return formatIso(cal.time)
    }

    fun currentYear(): String = todayIso().substring(0, 4)

    fun currentMonth(): String = todayIso().substring(5, 7)

    fun yearOf(iso: String): String = if (iso.length >= 4) iso.substring(0, 4) else currentYear()

    fun monthOf(iso: String): String = if (iso.length >= 7) iso.substring(5, 7) else currentMonth()

    fun monthShortName(monthTwoDigit: String): String {
        val index = (monthTwoDigit.toIntOrNull() ?: 1) - 1
        return MONTH_NAMES.getOrElse(index) { monthTwoDigit }
    }

    fun formatDisplayShort(iso: String): String {
        val d = parseIso(iso) ?: return iso
        return DISPLAY_SHORT.get()!!.format(d)
    }

    fun formatDisplayDayMonth(iso: String): String {
        if (iso == todayIso()) return "Today"
        if (iso == addDays(todayIso(), -1)) return "Yesterday"
        val d = parseIso(iso) ?: return iso
        return DISPLAY_DAY_MONTH.get()!!.format(d)
    }

    fun formatDisplayFull(iso: String): String {
        val d = parseIso(iso) ?: return iso
        return DISPLAY_FULL.get()!!.format(d)
    }

    fun formatMonthYear(yearMonth: String): String {
        val d = parseIso("$yearMonth-01") ?: return yearMonth
        return DISPLAY_MONTH_YEAR.get()!!.format(d)
    }

    fun formatTimestampForFile(): String = TIMESTAMP_FILE.get()!!.format(Date())

    fun formatRelativeDateTime(millis: Long): String {
        if (millis <= 0L) return "Never"
        val fmt = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatDuration(minutes: Int): String {
        if (minutes <= 0) return "0m"
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun formatHoursDecimal(minutes: Int): String {
        val hours = minutes / 60.0
        return if (hours % 1.0 == 0.0) {
            String.format(Locale.US, "%.0fh", hours)
        } else {
            String.format(Locale.US, "%.1fh", hours)
        }
    }

    fun currentYearMonth(): String = todayIso().substring(0, 7)

    fun yearMonthOf(iso: String): String = if (iso.length >= 7) iso.substring(0, 7) else currentYearMonth()

    fun dayNumber(iso: String): Int = iso.substringAfterLast("-").toIntOrNull() ?: 1

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
        )
    }

    fun daysInMonth(yearMonth: String): Int {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * Returns 0 for Monday .. 6 for Sunday for the 1st day of the given yyyy-MM month.
     */
    fun firstWeekdayOffsetMonday(yearMonth: String): Int {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    fun isoForMonthDay(yearMonth: String, dayOfMonth: Int): String =
        String.format(Locale.US, "%s-%02d", yearMonth, dayOfMonth)

    fun lastNDatesEnding(endIso: String, count: Int): List<String> {
        return (count - 1 downTo 0).map { offset -> addDays(endIso, -offset) }
    }

    fun weekdayLetter(iso: String): String {
        val d = parseIso(iso) ?: return ""
        val cal = Calendar.getInstance().apply { time = d }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "M"
            Calendar.TUESDAY -> "T"
            Calendar.WEDNESDAY -> "W"
            Calendar.THURSDAY -> "T"
            Calendar.FRIDAY -> "F"
            Calendar.SATURDAY -> "S"
            Calendar.SUNDAY -> "S"
            else -> ""
        }
    }

    fun computeLongestStreak(sortedUniqueDates: Collection<String>): Int {
        if (sortedUniqueDates.isEmpty()) return 0
        val sorted = sortedUniqueDates.distinct().sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            if (addDays(sorted[i - 1], 1) == sorted[i]) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    fun daysBetween(fromIso: String, toIso: String): Int {
        val fromUtc = isoToUtcMillis(fromIso)
        val toUtc = isoToUtcMillis(toIso)
        val diffMs = toUtc - fromUtc
        return (diffMs / 86_400_000L).toInt()
    }

    fun weekdayShortName(iso: String): String {
        val d = parseIso(iso) ?: return ""
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        return fmt.format(d)
    }
}

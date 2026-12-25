package com.example.data

import java.util.Calendar
import java.util.Locale

/**
 * API 24-safe local calendar day utilities (avoids java.time crash on Android 7.0/7.1).
 */
object DateUtils {
    private const val MS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }
        return utc.timeInMillis / MS_PER_DAY
    }

    fun startOfCurrentWeekEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = when (dow) {
            Calendar.SUNDAY -> 6
            else -> dow - Calendar.MONDAY
        }
        return todayEpochDay() - daysFromMonday
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.minimalDaysInFirstWeek = 4
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%d-W%02d", year, week)
    }

    fun formatDayMonth(epochDay: Long): String {
        val cal = calendarForEpochDay(epochDay)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%02d/%02d", d, m)
    }

    fun formatFullDate(epochDay: Long): String {
        val cal = calendarForEpochDay(epochDay)
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%02d/%02d/%d", d, m, y)
    }

    fun yearMonthKey(epochDay: Long): Pair<Int, Int> {
        val cal = calendarForEpochDay(epochDay)
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun monthKeyOffset(monthsAgo: Int): Triple<Int, Int, String> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.add(Calendar.MONTH, -monthsAgo)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        return Triple(y, m, "Th$m")
    }

    private fun calendarForEpochDay(epochDay: Long): Calendar {
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MS_PER_DAY
        }
    }
}

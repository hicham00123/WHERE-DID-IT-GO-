package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * API-24-compatible date utilities anchored to local calendar days represented as epoch days.
 */
object DateUtils {
    fun currentTimeMinutes(): Int = Calendar.getInstance().let {
        it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE)
    }

    fun formatTimeMinutes(minutes: Int): String {
        val safe = minutes.coerceIn(0, 1439)
        return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
    }

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return calendarToEpochDay(cal)
    }

    fun calendarToEpochDay(cal: Calendar): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        utc.set(Calendar.MILLISECOND, 0)
        return TimeUnit.MILLISECONDS.toDays(utc.timeInMillis)
    }

    fun epochDayToCalendar(epochDay: Long): Calendar {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        val local = Calendar.getInstance()
        local.clear()
        local.set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        local.set(Calendar.MILLISECOND, 0)
        return local
    }

    fun epochDayToMillis(epochDay: Long): Long {
        return epochDayToCalendar(epochDay).timeInMillis
    }

    fun millisToEpochDay(millis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = millis
        val local = Calendar.getInstance()
        local.clear()
        local.set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        return calendarToEpochDay(local)
    }

    fun startOfWeekEpochDay(referenceEpochDay: Long = todayEpochDay()): Long {
        val cal = epochDayToCalendar(referenceEpochDay)
        cal.firstDayOfWeek = Calendar.MONDAY
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val diff = when (dayOfWeek) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DAY_OF_YEAR, -diff)
        return calendarToEpochDay(cal)
    }

    fun startOfMonthEpochDay(referenceEpochDay: Long = todayEpochDay()): Long {
        val cal = epochDayToCalendar(referenceEpochDay)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return calendarToEpochDay(cal)
    }

    fun endOfMonthEpochDay(referenceEpochDay: Long = todayEpochDay()): Long {
        val cal = epochDayToCalendar(referenceEpochDay)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return calendarToEpochDay(cal)
    }

    fun startOfBillingMonthEpochDay(referenceEpochDay: Long = todayEpochDay(), startDay: Int = 1): Long {
        val clampedStart = startDay.coerceIn(1, 28)
        if (clampedStart == 1) return startOfMonthEpochDay(referenceEpochDay)
        val cal = epochDayToCalendar(referenceEpochDay)
        val currentDom = cal.get(Calendar.DAY_OF_MONTH)
        if (currentDom < clampedStart) {
            cal.add(Calendar.MONTH, -1)
        }
        val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, clampedStart.coerceAtMost(maxDom))
        return calendarToEpochDay(cal)
    }

    fun endOfBillingMonthEpochDay(cycleStartEpochDay: Long, startDay: Int = 1): Long {
        val clampedStart = startDay.coerceIn(1, 28)
        if (clampedStart == 1) return endOfMonthEpochDay(cycleStartEpochDay)
        val cal = epochDayToCalendar(cycleStartEpochDay)
        cal.add(Calendar.MONTH, 1)
        val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, clampedStart.coerceAtMost(maxDom))
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return calendarToEpochDay(cal)
    }

    fun addBillingMonths(cycleStartEpochDay: Long, months: Int, startDay: Int = 1): Long {
        val clampedStart = startDay.coerceIn(1, 28)
        val cal = epochDayToCalendar(cycleStartEpochDay)
        cal.add(Calendar.MONTH, months)
        val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, clampedStart.coerceAtMost(maxDom))
        return calendarToEpochDay(cal)
    }

    fun addDays(epochDay: Long, days: Int): Long {
        val cal = epochDayToCalendar(epochDay)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return calendarToEpochDay(cal)
    }

    fun addMonths(epochDay: Long, months: Int): Long {
        val cal = epochDayToCalendar(epochDay)
        cal.add(Calendar.MONTH, months)
        return calendarToEpochDay(cal)
    }

    fun yearMonthKey(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun formatShortDayLabel(epochDay: Long): String {
        val sdf = SimpleDateFormat("EEE", Locale.getDefault())
        return sdf.format(Date(epochDayToMillis(epochDay))).take(3)
    }

    fun formatMonthShort(epochDay: Long): String {
        val sdf = SimpleDateFormat("MMM", Locale.getDefault())
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatMonthFull(epochDay: Long): String {
        val sdf = SimpleDateFormat("MMMM", Locale.getDefault())
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatMonthYear(epochDay: Long): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatOrdinal(day: Int): String {
        val mod100 = day % 100
        val suffix = if (mod100 in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }

    fun formatTransactionDate(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Today"
            today - 1 -> "Yesterday"
            else -> {
                val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
                sdf.format(Date(epochDayToMillis(epochDay)))
            }
        }
    }

    fun formatIsoDate(epochDay: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatDayNumber(epochDay: Long): String {
        val cal = epochDayToCalendar(epochDay)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }
}

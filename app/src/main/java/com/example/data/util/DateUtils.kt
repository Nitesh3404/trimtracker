package com.example.data.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateUtils {
    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = TimeUnit.DAYS.toMillis(epochDay)
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatDate(epochDay: Long, pattern: String = "d MMM yyyy"): String {
        val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
        return sdf.format(epochDayToMillis(epochDay))
    }

    fun formatShortDate(epochDay: Long): String {
        val today = todayEpochDay()
        return when (epochDay) {
            today -> "Today"
            today + 1 -> "Tomorrow"
            today - 1 -> "Yesterday"
            else -> formatDate(epochDay, "d MMM")
        }
    }

    fun formatTime(minuteOfDay: Int): String {
        val hour24 = (minuteOfDay / 60).coerceIn(0, 23)
        val min = (minuteOfDay % 60).coerceIn(0, 59)
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.ENGLISH, "%d:%02d %s", hour12, min, amPm)
    }

    fun formatTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)
        return sdf.format(millis)
    }

    fun formatInr(amount: Int): String {
        val fmt = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${fmt.format(amount)}"
    }

    fun daysBetween(fromEpochDay: Long, toEpochDay: Long): Int {
        return (toEpochDay - fromEpochDay).toInt()
    }

    fun nextRecommendedEpochDay(lastEpochDay: Long, frequencyDays: Int): Long {
        return lastEpochDay + frequencyDays.coerceAtLeast(1)
    }
}

package com.example.util

import com.example.data.model.CountdownSnapshot
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeUtils {

    // Phase 1: Practical & Oral Exams — January 25, 2027 09:00 IST (or device local)
    val phase1TargetMillis: Long by lazy {
        Calendar.getInstance().apply {
            set(2027, Calendar.JANUARY, 25, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // Phase 2: SSC Board Theory Exams — February 15, 2027 11:00
    val phase2TargetMillis: Long by lazy {
        Calendar.getInstance().apply {
            set(2027, Calendar.FEBRUARY, 15, 11, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): CountdownSnapshot {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) {
            return CountdownSnapshot(0, 0, 0, 0, isComplete = true)
        }
        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return CountdownSnapshot(days, hours, minutes, seconds, isComplete = false)
    }

    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun isYesterday(previousDay: String, todayDay: String): Boolean {
        if (previousDay.isBlank()) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val prev = sdf.parse(previousDay) ?: return false
            val curr = sdf.parse(todayDay) ?: return false
            val diffDays = (curr.time - prev.time) / 86_400_000L
            diffDays == 1L
        } catch (_: Exception) {
            false
        }
    }

    fun isSameLocalDay(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val c1 = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val c2 = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
    }

    fun formatDuration(totalSeconds: Long): String {
        val h = totalSeconds / 3600L
        val m = (totalSeconds % 3600L) / 60L
        val s = totalSeconds % 60L
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatShortTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM · HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatRelativePing(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((nowMillis - millis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "NOW"
            diffMin < 60L -> "${diffMin}m AGO"
            diffMin < 1440L -> "${diffMin / 60L}h AGO"
            else -> "${diffMin / 1440L}d AGO"
        }
    }

    fun formatUtcClock(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return sdf.format(Date(nowMillis))
    }

    fun currentHourIndex(): Int {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
}

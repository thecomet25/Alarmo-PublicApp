package com.alarmo.alarm

import com.alarmo.data.Alarm
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pure time math, kept free of Android so it can be unit tested. */
object AlarmTime {

    /** The first time strictly after [after] at which [alarm] would ring, ignoring skip and enabled. */
    fun nextOccurrence(alarm: Alarm, after: ZonedDateTime): ZonedDateTime {
        var date = after.toLocalDate()
        repeat(8) {
            val candidate = date.atTime(alarm.hour, alarm.minute).atZone(after.zone)
            val dayOk = alarm.days.isEmpty() || candidate.dayOfWeek.value in alarm.days
            if (dayOk && candidate.isAfter(after)) return candidate
            date = date.plusDays(1)
        }
        error("No occurrence found for $alarm")
    }

    /** When [alarm] will actually ring next, honouring snooze and "skip once"; null if it is off. */
    fun nextTrigger(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
        if (!alarm.enabled) return null
        alarm.snoozeAt?.let { at ->
            if (at > now.toInstant().toEpochMilli()) return ZonedDateTime.ofInstant(Instant.ofEpochMilli(at), now.zone)
        }
        alarm.quickAt?.let { at ->
            val nowMillis = now.toInstant().toEpochMilli()
            return if (at > nowMillis) ZonedDateTime.ofInstant(Instant.ofEpochMilli(at), now.zone) else null
        }
        val first = nextOccurrence(alarm, now)
        return if (alarm.skipAt == first.toInstant().toEpochMilli()) nextOccurrence(alarm, first) else first
    }

    fun nextTrigger(alarm: Alarm, nowMillis: Long = System.currentTimeMillis()): Long? =
        nextTrigger(alarm, ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault()))
            ?.toInstant()?.toEpochMilli()

    /** "23 h 34 min", "5 min", "under 1 min" */
    fun untilText(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val totalMinutes = ((triggerMillis - nowMillis + 59_999) / 60_000).coerceAtLeast(0)
        if (totalMinutes < 1) return "under 1 min"
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes / 60) % 24
        val minutes = totalMinutes % 60
        return buildList {
            if (days > 0) add("$days d")
            if (hours > 0) add("$hours h")
            if (minutes > 0 || (days == 0L && hours == 0L)) add("$minutes min")
        }.joinToString(" ")
    }

    /**
     * Countdown for the list header: to the second in the last two minutes ("1 min 32 s",
     * "45 s"), otherwise the same as [untilText] ("5 min", "2 h 5 min").
     */
    fun countdownText(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val secs = ((triggerMillis - nowMillis + 999) / 1000).coerceAtLeast(0)
        if (secs > 120) return untilText(triggerMillis, nowMillis)
        val m = secs / 60
        val s = secs % 60
        return when {
            m == 0L -> "$s s"
            s == 0L -> "$m min"
            else -> "$m min $s s"
        }
    }

    /** "Rings in 23 h 34 min" */
    fun ringInText(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String =
        "Rings in " + untilText(triggerMillis, nowMillis)

    /** Sunday-first display order used by the day row: S M T W T F S. */
    val displayDays: List<DayOfWeek> = listOf(
        DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
    )

    fun repeatSummary(days: Set<Int>): String = when {
        days.isEmpty() -> "Once"
        days.size == 7 -> "Every day"
        days == setOf(1, 2, 3, 4, 5) -> "Weekdays"
        days == setOf(6, 7) -> "Weekends"
        else -> displayDays.filter { it.value in days }
            .joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
    }

    /** Time wheel: minutes settled on [minute] after rolling past 59/00 [wraps] times. Returns (hour, minute). */
    fun rollMinute(hour: Int, minute: Int, wraps: Int): Pair<Int, Int> = Math.floorMod(hour + wraps, 24) to minute

    /**
     * Time wheel: the 12-hour wheel settled on [index] (0 = "12", 1..11) after rolling past 11/12
     * [wraps] times. Each wrap crosses noon or midnight, so it flips AM/PM. Returns the 24-hour hour.
     */
    fun rollHour(hour: Int, index: Int, wraps: Int): Int =
        Math.floorMod(index + (if (hour >= 12) 12 else 0) + wraps * 12, 24)

    /**
     * True when an alarm planned for [plannedAt] passed while the phone was restarting: the
     * phone booted within the last 15 minutes ([sinceBootMillis]) and the alarm time fell in
     * the 15 minutes before now. Anything older is treated as genuinely missed.
     */
    fun missedDuringRestart(plannedAt: Long, nowMillis: Long, sinceBootMillis: Long): Boolean {
        val window = 15 * 60_000L
        return plannedAt > 0 && sinceBootMillis < window && plannedAt <= nowMillis && plannedAt > nowMillis - window
    }
}

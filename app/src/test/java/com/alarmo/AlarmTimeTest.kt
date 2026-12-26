package com.alarmo

import com.alarmo.alarm.AlarmTime
import com.alarmo.alarm.MathProblems
import com.alarmo.data.Alarm
import com.alarmo.data.Difficulty
import com.alarmo.data.MathMission
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

class AlarmTimeTest {
    private val zone = ZoneId.of("America/Chicago")
    // Friday, Dec 11 2026, 5:10 AM
    private val now = ZonedDateTime.of(2026, 12, 11, 5, 10, 0, 0, zone)

    @Test fun onceLaterToday() {
        val t = AlarmTime.nextOccurrence(Alarm(hour = 17, minute = 57), now)
        assertEquals(ZonedDateTime.of(2026, 12, 11, 17, 57, 0, 0, zone), t)
    }

    @Test fun onceAlreadyPassedGoesTomorrow() {
        val t = AlarmTime.nextOccurrence(Alarm(hour = 4, minute = 48), now)
        assertEquals(ZonedDateTime.of(2026, 12, 12, 4, 48, 0, 0, zone), t)
    }

    @Test fun sameMinuteIsNotNow() {
        val t = AlarmTime.nextOccurrence(Alarm(hour = 5, minute = 10), now)
        assertEquals(12, t.dayOfMonth)
    }

    @Test fun wednesdayAndSaturdayOnly() {
        val a = Alarm(hour = 17, minute = 57, days = setOf(3, 6))
        assertEquals(ZonedDateTime.of(2026, 12, 12, 17, 57, 0, 0, zone), AlarmTime.nextOccurrence(a, now))
        val afterSat = ZonedDateTime.of(2026, 12, 12, 18, 0, 0, 0, zone)
        assertEquals(ZonedDateTime.of(2026, 12, 16, 17, 57, 0, 0, zone), AlarmTime.nextOccurrence(a, afterSat))
    }

    @Test fun skipOnceJumpsToFollowingDay() {
        val daily = Alarm(hour = 4, minute = 48, days = (1..7).toSet())
        val first = AlarmTime.nextTrigger(daily, now)!!
        val skipped = daily.copy(skipAt = first.toInstant().toEpochMilli())
        assertEquals(first.plusDays(1), AlarmTime.nextTrigger(skipped, now))
    }

    @Test fun disabledHasNoTrigger() {
        assertNull(AlarmTime.nextTrigger(Alarm(enabled = false), now))
    }

    @Test fun quickAlarmRingsAtExactMomentOnlyOnce() {
        val at = now.plusMinutes(25).plusSeconds(17)
        val quick = Alarm(quickAt = at.toInstant().toEpochMilli(), hour = at.hour, minute = at.minute)
        assertEquals(at, AlarmTime.nextTrigger(quick, now))
        assertNull(AlarmTime.nextTrigger(quick, at))
    }

    @Test fun quickDurationText() {
        assertEquals("0 min", com.alarmo.ui.quickDurationText(0))
        assertEquals("45 min", com.alarmo.ui.quickDurationText(45))
        assertEquals("2 h", com.alarmo.ui.quickDurationText(120))
        assertEquals("1 h 25 min", com.alarmo.ui.quickDurationText(85))
    }

    @Test fun ringInText() {
        val base = 1_000_000_000_000L
        assertEquals("Rings in 23 h 34 min", AlarmTime.ringInText(base + (23 * 60 + 34) * 60_000L, base))
        assertEquals("5 min", AlarmTime.untilText(base + 5 * 60_000L, base))
        assertEquals("2 h", AlarmTime.untilText(base + 120 * 60_000L, base))
    }

    @Test fun mathStaysInRangeAndNeverNegative() {
        val r = Random(42)
        repeat(2000) {
            val easy = MathProblems.generate(MathMission(Difficulty.EASY, subtraction = true), r)
            assertTrue(easy.answer in 0..18)
            val normal = MathProblems.generate(MathMission(Difficulty.NORMAL, subtraction = true), r)
            assertTrue(normal.answer in 0..118)
        }
    }

    @Test fun repeatSummary() {
        assertEquals("Every day", AlarmTime.repeatSummary((1..7).toSet()))
        assertEquals("Wed, Sat", AlarmTime.repeatSummary(setOf(3, 6)))
        assertEquals("Once", AlarmTime.repeatSummary(emptySet()))
    }

    @Test fun minuteWheelCarriesIntoHour() {
        assertEquals(5 to 0, AlarmTime.rollMinute(4, 0, 1))      // 4:59 AM -> 5:00 AM
        assertEquals(3 to 59, AlarmTime.rollMinute(4, 59, -1))   // 4:00 AM -> 3:59 AM
        assertEquals(12 to 0, AlarmTime.rollMinute(11, 0, 1))    // 11:59 AM -> 12:00 PM
        assertEquals(0 to 0, AlarmTime.rollMinute(23, 0, 1))     // 11:59 PM -> 12:00 AM
        assertEquals(23 to 59, AlarmTime.rollMinute(0, 59, -1))  // 12:00 AM -> 11:59 PM
        assertEquals(4 to 30, AlarmTime.rollMinute(4, 30, 0))    // no wrap
    }

    @Test fun hourWheelFlipsAmPm() {
        assertEquals(12, AlarmTime.rollHour(11, 0, 1))   // 11 AM -> 12 PM
        assertEquals(0, AlarmTime.rollHour(23, 0, 1))    // 11 PM -> 12 AM
        assertEquals(11, AlarmTime.rollHour(12, 11, -1)) // 12 PM -> 11 AM
        assertEquals(23, AlarmTime.rollHour(0, 11, -1))  // 12 AM -> 11 PM
        assertEquals(17, AlarmTime.rollHour(16, 5, 0))   // 4 PM -> 5 PM, no wrap
        assertEquals(7, AlarmTime.rollHour(9, 7, 2))     // two full turns land back in AM
    }

    @Test fun countdownShowsSecondsInLastTwoMinutes() {
        val t = 1_000_000_000_000L
        assertEquals("2 min", AlarmTime.countdownText(t + 120_000, t))
        assertEquals("1 min 5 s", AlarmTime.countdownText(t + 65_000, t))
        assertEquals("1 min", AlarmTime.countdownText(t + 60_000, t))
        assertEquals("59 s", AlarmTime.countdownText(t + 58_400, t)) // partial seconds round up
        assertEquals("3 min", AlarmTime.countdownText(t + 125_000, t)) // past 2 min: whole minutes
        assertEquals("2 h 5 min", AlarmTime.countdownText(t + (2 * 60 + 5) * 60_000L, t))
    }

    @Test fun catchesAlarmMissedDuringRestart() {
        val now = 1_000_000_000_000L
        val min = 60_000L
        assertTrue(AlarmTime.missedDuringRestart(now - 3 * min, now, 2 * min))      // rang mid-restart
        assertTrue(!AlarmTime.missedDuringRestart(now - 3 * min, now, 60 * min))   // phone wasn't restarting
        assertTrue(!AlarmTime.missedDuringRestart(now - 20 * min, now, 2 * min))   // too long ago
        assertTrue(!AlarmTime.missedDuringRestart(now + 3 * min, now, 2 * min))    // not due yet
        assertTrue(!AlarmTime.missedDuringRestart(0, now, 2 * min))                // nothing planned
    }

    @Test fun snoozeRingsBeforeTheNextScheduledTime() {
        val snoozeAt = now.plusMinutes(9).toInstant().toEpochMilli()
        val a = Alarm(hour = 17, minute = 57, snooze = true, snoozeAt = snoozeAt)
        assertEquals(now.plusMinutes(9), AlarmTime.nextTrigger(a, now))
    }

    @Test fun passedSnoozeIsIgnored() {
        val a = Alarm(hour = 17, minute = 57, snoozeAt = now.minusMinutes(1).toInstant().toEpochMilli())
        assertEquals(ZonedDateTime.of(2026, 12, 11, 17, 57, 0, 0, zone), AlarmTime.nextTrigger(a, now))
    }

    @Test fun switchedOffAlarmDoesNotRingFromSnooze() {
        val a = Alarm(enabled = false, snoozeAt = now.plusMinutes(5).toInstant().toEpochMilli())
        assertNull(AlarmTime.nextTrigger(a, now))
    }

    @Test fun snoozeLimitAndQuickAlarms() {
        assertTrue(Alarm(snooze = true, snoozeLimit = 2, snoozesUsed = 1).canSnooze)
        assertEquals(false, Alarm(snooze = true, snoozeLimit = 2, snoozesUsed = 2).canSnooze)
        assertEquals(false, Alarm(snooze = false).canSnooze)
        assertEquals(false, Alarm(snooze = true, quickAt = 1L).canSnooze)
    }
}

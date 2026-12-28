package com.alarmo

import com.alarmo.alarm.AlarmLinks
import com.alarmo.data.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AlarmLinksTest {
    private val daily = (1..7).toSet()
    private val a = Alarm(id = 1, hour = 4, minute = 50, days = daily)
    private val b = Alarm(id = 2, hour = 4, minute = 54, days = daily, linkedTo = 1)
    private val c = Alarm(id = 3, hour = 4, minute = 59, days = daily, linkedTo = 1)
    private val all = listOf(a, b, c)

    private fun List<Alarm>.times() = sortedBy { it.id }.map { "%d:%02d".format(it.hour, it.minute) }
    private fun List<Alarm>.byId(id: Int) = first { it.id == id }

    @Test fun movingTheFirstMovesAll() {
        val out = AlarmLinks.retime(all, a.copy(hour = 5, minute = 0))
        assertEquals(listOf("5:00", "5:04", "5:09"), out.times())
    }

    @Test fun movingAMiddleOneMovesItAndTheOnesAfter() {
        val out = AlarmLinks.retime(all, b.copy(minute = 56))
        assertEquals(listOf("4:50", "4:56", "5:01"), out.times())
    }

    @Test fun movingTheLastMovesOnlyIt() {
        val out = AlarmLinks.retime(all, c.copy(hour = 5, minute = 5))
        assertEquals(listOf("4:50", "4:54", "5:05"), out.times())
    }

    @Test fun movingAMiddleOneBeforeTheFirstMakesItTheFirst() {
        // 4:54 to 4:40: it and 4:59 move 14 minutes earlier, so 4:40 now leads.
        val out = AlarmLinks.retime(all, b.copy(minute = 40))
        assertEquals(listOf("4:50", "4:40", "4:45"), out.times())
        assertNull(out.byId(2).linkedTo)
        assertEquals(2, out.byId(1).linkedTo)
        assertEquals(2, out.byId(3).linkedTo)
    }

    @Test fun groupsRunPastMidnight() {
        val late = listOf(a.copy(hour = 23, minute = 50), b.copy(hour = 23, minute = 58), c.copy(hour = 0, minute = 5))
        val out = AlarmLinks.retime(late, late[0].copy(hour = 23, minute = 55))
        assertEquals(listOf("23:55", "0:03", "0:10"), out.times())
        assertEquals(listOf(1, 2, 3), AlarmLinks.members(late, 1).map { it.id })
    }

    @Test fun followersTakeTheFirstAlarmsDays() {
        val out = AlarmLinks.retime(all, a.copy(days = setOf(1, 2, 3, 4, 5)))
        out.forEach { assertEquals(setOf(1, 2, 3, 4, 5), it.days) }
    }

    @Test fun eachAlarmKeepsItsOwnSwitchAndSound() {
        val quiet = all.map { if (it.id == 2) it.copy(enabled = false, volume = 0.2f) else it }
        val out = AlarmLinks.retime(quiet, a.copy(minute = 45))
        assertEquals(false, out.byId(2).enabled)
        assertEquals(0.2f, out.byId(2).volume)
    }

    @Test fun linkingAnEarlierAlarmMakesItTheFirst() {
        val early = Alarm(id = 4, hour = 4, minute = 45, days = setOf(6))
        val out = AlarmLinks.link(all + early, early, c)
        assertNull(out.byId(4).linkedTo)
        listOf(1, 2, 3).forEach { assertEquals(4, out.byId(it).linkedTo) }
        // It joins the group, so it takes the group's days rather than imposing its own.
        out.forEach { assertEquals(daily, it.days) }
    }

    @Test fun unlinkingTheFirstHandsTheLeadOn() {
        val out = AlarmLinks.unlink(all, a)
        assertNull(out.byId(1).linkedTo)
        assertNull(out.byId(2).linkedTo)
        assertEquals(2, out.byId(3).linkedTo)
    }

    @Test fun deletingTheFirstHandsTheLeadOn() {
        val rest = all.filter { it.id != 1 }
        val out = AlarmLinks.afterDelete(rest, a)
        assertNull(out.byId(2).linkedTo)
        assertEquals(2, out.byId(3).linkedTo)
    }

    @Test fun gapText() {
        assertEquals("+4 min", AlarmLinks.gapText(4))
        assertEquals("+1 h", AlarmLinks.gapText(60))
        assertEquals("+1 h 5 min", AlarmLinks.gapText(65))
    }
}

package com.alarmo.alarm

import com.alarmo.data.Alarm

/**
 * Linked alarms: a group of alarms on one morning, such as 4:50, 4:54 and 4:59. The group's
 * first (earliest) alarm leads; the others point at it with [Alarm.linkedTo]. Moving an
 * alarm moves it and every alarm after it in the group by the same amount, so the gaps
 * are simply the times that were set. Whichever alarm ends up earliest becomes the first.
 * Linked alarms repeat on the first alarm's days. Switches, skip once, sounds, missions
 * and snooze stay each alarm's own.
 *
 * Everything here is a pure function over the alarm list: callers save what it returns.
 */
object AlarmLinks {
    private const val DAY = 24 * 60

    fun minuteOf(alarm: Alarm) = alarm.hour * 60 + alarm.minute

    /** The id of the group's first alarm, or null if [alarm] isn't linked to anything. */
    fun groupId(all: List<Alarm>, alarm: Alarm): Int? =
        alarm.linkedTo?.takeIf { id -> all.any { it.id == id } }
            ?: alarm.id.takeIf { id -> all.any { it.linkedTo == id } }

    /** The group's alarms, first alarm first, then in the order they ring after it. */
    fun members(all: List<Alarm>, groupId: Int): List<Alarm> {
        val first = all.firstOrNull { it.id == groupId } ?: return emptyList()
        val rest = all.filter { it.linkedTo == groupId && it.id != groupId }
            .sortedWith(compareBy({ offset(first, it) }, { it.id }))
        return listOf(first) + rest
    }

    /** Minutes from [first] to [alarm], 0 until 24 h (so a group can run past midnight). */
    fun offset(first: Alarm, alarm: Alarm): Int = Math.floorMod(minuteOf(alarm) - minuteOf(first), DAY)

    /**
     * The change [edited] makes to its group: [edited] and every alarm after it move by the
     * same amount (all of them, when it's the first). Returns every alarm to save, [edited]
     * included; just [edited] when it isn't linked.
     */
    fun retime(all: List<Alarm>, edited: Alarm): List<Alarm> {
        val old = all.firstOrNull { it.id == edited.id } ?: return listOf(edited)
        val group = groupId(all, old)?.let { members(all, it) } ?: return listOf(edited)
        val first = group.first()
        val at = group.indexOfFirst { it.id == edited.id }
        val delta = shortest(minuteOf(edited) - minuteOf(old))
        val placed = group.mapIndexed { i, a ->
            val position = minuteOf(first) + offset(first, a) + if (i >= at) delta else 0
            (if (a.id == edited.id) edited else a) to position
        }
        // Only the first alarm's repeat days can be edited; the others follow them.
        return regroup(placed, days = if (at == 0) edited.days else first.days)
    }

    /** Joins [alarm] (not linked, or leading its own group) to the group of [above]. */
    fun link(all: List<Alarm>, alarm: Alarm, above: Alarm): List<Alarm> {
        val target = members(all, groupId(all, above) ?: above.id).ifEmpty { listOf(above) }
        // An alarm that leads its own group brings that group along.
        val joining = (if (all.any { it.linkedTo == alarm.id }) members(all, alarm.id) else listOf(alarm))
            .filter { j -> target.none { it.id == j.id } }
        val first = target.first()
        val base = minuteOf(first)
        val placed = target.map { it to base + offset(first, it) } +
            joining.map { it to base + shortest(minuteOf(it) - base) }
        return regroup(placed, days = first.days)
    }

    /** Takes [alarm] out of its group. If it was the first, the next one leads the rest. */
    fun unlink(all: List<Alarm>, alarm: Alarm): List<Alarm> {
        val id = groupId(all, alarm) ?: return emptyList()
        val group = members(all, id)
        val rest = group.filter { it.id != alarm.id }
        return listOf(alarm.copy(linkedTo = null)) + relead(rest)
    }

    /** Breaks the whole group apart. */
    fun unlinkAll(all: List<Alarm>, alarm: Alarm): List<Alarm> {
        val id = groupId(all, alarm) ?: return emptyList()
        return members(all, id).map { it.copy(linkedTo = null) }
    }

    /** After [deleted] is removed: if it led a group, the next alarm leads the rest. */
    fun afterDelete(all: List<Alarm>, deleted: Alarm): List<Alarm> {
        val rest = all.filter { it.linkedTo == deleted.id && it.id != deleted.id }
            .sortedWith(compareBy({ offset(deleted, it) }, { it.id }))
        return relead(rest)
    }

    private fun relead(rest: List<Alarm>): List<Alarm> {
        val lead = rest.firstOrNull() ?: return emptyList()
        return rest.map { it.copy(linkedTo = if (it.id == lead.id) null else lead.id) }
    }

    /** Lays out [placed] (alarm to minute, which may run past either midnight) as a group. */
    private fun regroup(placed: List<Pair<Alarm, Int>>, days: Set<Int>): List<Alarm> {
        val ordered = placed.sortedBy { it.second }
        val leadId = ordered.first().first.id
        return ordered.map { (a, position) ->
            val t = Math.floorMod(position, DAY)
            val moved = t != minuteOf(a)
            a.copy(
                hour = t / 60, minute = t % 60,
                linkedTo = if (a.id == leadId) null else leadId,
                days = days,
                skipAt = if (moved) null else a.skipAt,
            )
        }
    }

    /** A change in minutes taken the short way round the clock: 11:50 PM to 12:10 AM is +20. */
    private fun shortest(minutes: Int): Int {
        val m = Math.floorMod(minutes, DAY)
        return if (m > DAY / 2) m - DAY else m
    }

    /** "+4 min", "+1 h 5 min" */
    fun gapText(minutes: Int): String = when {
        minutes < 60 -> "+$minutes min"
        minutes % 60 == 0 -> "+${minutes / 60} h"
        else -> "+${minutes / 60} h ${minutes % 60} min"
    }
}

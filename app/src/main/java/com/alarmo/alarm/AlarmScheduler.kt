package com.alarmo.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.alarmo.data.AlarmRepository
import com.alarmo.data.Storage
import com.alarmo.ui.MainActivity

object AlarmScheduler {

    /**
     * Cancels and re-registers every alarm with the system. Cheap enough to call after
     * any change. [nowMillis] lets the receiver look a little ahead so an alarm that
     * fires a few milliseconds early is never scheduled again for the same minute.
     */
    fun rescheduleAll(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)

        // A skip that has already passed is spent; forget it.
        AlarmRepository.alarms.value
            .filter { it.skipAt != null && it.skipAt < nowMillis }
            .forEach { stale -> AlarmRepository.update(stale.id) { it.copy(skipAt = null) } }

        val prefs = Storage.of(context).getSharedPreferences("scheduler", Context.MODE_PRIVATE)
        val catchUpId = planCatchUp(prefs)
        val catchUpAt = prefs.getLong(KEY_CATCH_UP_AT, 0)

        // Quick alarms delete themselves after ringing; clean up any that were missed
        // (phone off at the time, etc.), but never one that is ringing or being caught up.
        val ringingId = RingSession.state.value?.alarm?.id
        AlarmRepository.alarms.value
            .filter { it.quickAt != null && it.quickAt < nowMillis - 5 * 60_000 && it.id != ringingId && it.id != catchUpId }
            .forEach { AlarmRepository.delete(it.id) }

        var soonest: Pair<Int, Long>? = null
        for (alarm in AlarmRepository.alarms.value) {
            val pending = firePendingIntent(context, alarm.id)
            alarmManager.cancel(pending)
            val trigger = (if (alarm.id == catchUpId) catchUpAt else AlarmTime.nextTrigger(alarm, nowMillis)) ?: continue
            if (soonest == null || trigger < soonest.second) soonest = alarm.id to trigger
            val info = AlarmManager.AlarmClockInfo(trigger, showPendingIntent(context))
            try {
                alarmManager.setAlarmClock(info, pending)
            } catch (_: SecurityException) {
                // Exact alarms not permitted: fall back to the best inexact option.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        }
        // Remember what should ring next, so a restart that swallows it can be caught.
        prefs.edit().apply {
            if (soonest != null) putInt(KEY_PLANNED_ID, soonest.first).putLong(KEY_PLANNED_AT, soonest.second)
            else remove(KEY_PLANNED_ID).remove(KEY_PLANNED_AT)
        }.commit()
        Notifications.updateNextAlarm(context)
    }

    /**
     * If the phone restarted over an alarm's time (say an overnight update at 4:48), ring it a
     * few seconds after boot instead of skipping to its next day. Returns the alarm to catch
     * up, if any. Decided once per boot and kept until it rings.
     */
    private fun planCatchUp(prefs: android.content.SharedPreferences): Int? {
        val now = System.currentTimeMillis()
        if (!prefs.contains(KEY_CATCH_UP_ID)) {
            val id = prefs.getInt(KEY_PLANNED_ID, -1)
            val at = prefs.getLong(KEY_PLANNED_AT, 0)
            if (AlarmTime.missedDuringRestart(at, now, SystemClock.elapsedRealtime()) &&
                AlarmRepository.get(id)?.enabled == true
            ) {
                prefs.edit().putInt(KEY_CATCH_UP_ID, id).putLong(KEY_CATCH_UP_AT, now + 3_000).commit()
            }
        }
        if (!prefs.contains(KEY_CATCH_UP_ID)) return null
        // A catch-up that somehow never rang is dropped after a while.
        if (prefs.getLong(KEY_CATCH_UP_AT, 0) < now - 10 * 60_000) {
            prefs.edit().remove(KEY_CATCH_UP_ID).remove(KEY_CATCH_UP_AT).commit()
            return null
        }
        return prefs.getInt(KEY_CATCH_UP_ID, -1)
    }

    /**
     * Called as an alarm rings: it was delivered, so it must not later look missed, and a
     * catch-up for it (if that is what this was) is done.
     */
    fun rang(context: Context, id: Int) {
        val prefs = Storage.of(context).getSharedPreferences("scheduler", Context.MODE_PRIVATE)
        prefs.edit().apply {
            if (prefs.getInt(KEY_PLANNED_ID, -1) == id) remove(KEY_PLANNED_ID).remove(KEY_PLANNED_AT)
            if (prefs.getInt(KEY_CATCH_UP_ID, -1) == id) remove(KEY_CATCH_UP_ID).remove(KEY_CATCH_UP_AT)
        }.commit()
    }

    private const val KEY_PLANNED_ID = "planned_id"
    private const val KEY_PLANNED_AT = "planned_at"
    private const val KEY_CATCH_UP_ID = "catch_up_id"
    private const val KEY_CATCH_UP_AT = "catch_up_at"

    fun nextRing(nowMillis: Long = System.currentTimeMillis()): Pair<Int, Long>? =
        AlarmRepository.alarms.value
            .mapNotNull { a -> AlarmTime.nextTrigger(a, nowMillis)?.let { a.id to it } }
            .minByOrNull { it.second }

    private fun firePendingIntent(context: Context, id: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, id,
            Intent(context, AlarmReceiver::class.java)
                .setAction(AlarmReceiver.ACTION_FIRE)
                .putExtra(AlarmReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun showPendingIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

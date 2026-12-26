package com.alarmo.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.alarmo.data.AlarmRepository

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val id = intent.getIntExtra(EXTRA_ID, -1)
        val alarm = AlarmRepository.get(id) ?: return
        if (!alarm.enabled) return

        AlarmScheduler.rang(context, id)
        // A one-time alarm turns itself off once it has rung (snoozing turns it back on).
        // Ringing on schedule, rather than from a snooze, starts a fresh count of snoozes.
        val fromSnooze = alarm.snoozeAt != null
        AlarmRepository.update(id) {
            it.copy(
                enabled = it.enabled && it.repeats,
                skipAt = if (it.repeats) it.skipAt else null,
                snoozeAt = null,
                snoozesUsed = if (fromSnooze) it.snoozesUsed else 0,
            )
        }
        AlarmScheduler.rescheduleAll(context, System.currentTimeMillis() + 60_000)

        ContextCompat.startForegroundService(context, AlarmService.startIntent(context, id))
    }

    companion object {
        const val ACTION_FIRE = "com.alarmo.FIRE"
        const val EXTRA_ID = "alarm_id"
    }
}

/** Re-registers alarms after reboot, app update, or clock/time zone changes. */
class SystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Application.onCreate already ran and rescheduled; doing it again is harmless.
        AlarmScheduler.rescheduleAll(context)
    }
}

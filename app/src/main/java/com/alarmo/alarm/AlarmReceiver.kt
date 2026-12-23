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
        // A one-time alarm turns itself off once it has rung.
        if (!alarm.repeats) AlarmRepository.update(id) { it.copy(enabled = false, skipAt = null) }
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

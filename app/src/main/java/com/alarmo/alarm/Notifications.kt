package com.alarmo.alarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.alarmo.R
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.data.AppSettings
import com.alarmo.ring.RingActivity
import com.alarmo.ui.MainActivity
import com.alarmo.ui.formatTime

object Notifications {
    const val CHANNEL_RINGING = "ringing"
    const val CHANNEL_NEXT = "next_alarm"
    const val ID_RINGING = 1
    const val ID_NEXT = 2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RINGING, "Ringing alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Shows the alarm screen when an alarm goes off"
                setSound(null, null) // the service plays the sound itself
                enableVibration(false)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_NEXT, "Next alarm", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Optional reminder of your next alarm"
                setShowBadge(false)
            },
        )
    }

    fun ringing(context: Context, alarm: Alarm): Notification {
        val open = PendingIntent.getActivity(
            context, 1,
            Intent(context, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(if (alarm.isQuick) "Quick alarm" else alarm.label.ifBlank { "Alarm" })
            .setContentText(formatTime(alarm.hour, alarm.minute) + if (alarm.mission != null) " · Tap to start mission" else " · Tap to dismiss")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .build()
    }

    fun updateNextAlarm(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val next = AlarmScheduler.nextRing()
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!AppSettings.current.showNextAlarmNotification || next == null || !allowed) {
            nm.cancel(ID_NEXT)
            return
        }
        val alarm = AlarmRepository.get(next.first) ?: return
        val time = java.time.Instant.ofEpochMilli(next.second).atZone(java.time.ZoneId.systemDefault())
        val notification = NotificationCompat.Builder(context, CHANNEL_NEXT)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("[Next alarm] " + formatTime(time.hour, time.minute))
            .setContentText(alarm.label.ifBlank { AlarmTime.ringInText(next.second) })
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    context, 2, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            .build()
        nm.notify(ID_NEXT, notification)
    }
}

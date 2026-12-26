package com.alarmo.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.data.AppSettings
import com.alarmo.ring.RingActivity

/**
 * Plays the alarm. Runs as a foreground service so the system cannot kill it while ringing,
 * and posts the full-screen notification that brings up [RingActivity] over the lock screen.
 */
class AlarmService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    /** Separate from [handler], which mute and dismiss timers clear. */
    private val keeper = Handler(Looper.getMainLooper())

    /**
     * Android lets no app block Home or the app switcher, so while an alarm rings this checks
     * every second and brings the ring screen back if it was left with the screen on. (With
     * the screen off it stays put: it's still on top when the phone wakes, and reopening it
     * would switch the screen back on.) Needs "Appear on top" to start from the background.
     */
    private val bringBack = object : Runnable {
        override fun run() {
            if (alarm == null) return
            val screenOn = getSystemService(PowerManager::class.java).isInteractive
            if (screenOn && !RingActivity.isShown) showRingScreen()
            keeper.postDelayed(this, 1000)
        }
    }

    private fun showRingScreen() {
        runCatching {
            startActivity(
                Intent(this, RingActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            )
        }
    }
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var savedAlarmVolume: Int? = null
    private var alarm: Alarm? = null
    private var rampStartedAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val found = AlarmRepository.get(intent.getIntExtra(EXTRA_ID, -1))
                if (found == null) {
                    stopRinging()
                    return START_NOT_STICKY
                }
                begin(found)
            }
            ACTION_MUTE -> setMuted(true)
            ACTION_UNMUTE -> setMuted(false)
            ACTION_DISMISS -> {
                alarm?.let { a -> AlarmRepository.update(a.id) { it.copy(snoozesUsed = 0) } }
                stopRinging()
            }
            ACTION_SNOOZE -> snooze()
            else -> if (alarm == null) stopRinging()
        }
        return START_NOT_STICKY
    }

    private fun begin(newAlarm: Alarm) {
        // A second alarm while one is ringing simply takes over (a replaced quick alarm is done).
        alarm?.takeIf { it.isQuick && it.id != newAlarm.id }?.let { AlarmRepository.delete(it.id) }
        releaseOutputs()
        handler.removeCallbacksAndMessages(null)
        alarm = newAlarm
        // Publish the session before the notification so the ring screen never sees "nothing ringing".
        RingSession.start(newAlarm)

        val notification = Notifications.ringing(this, newAlarm)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Notifications.ID_RINGING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
        } else {
            startForeground(Notifications.ID_RINGING, notification)
        }

        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alarmo:ringing")
            .apply { acquire(65 * 60_000L) }

        // Volume 0 means no sound. So that an alarm can never go off with neither sound nor
        // vibration, it then vibrates even if vibrate is switched off.
        startSound(newAlarm)
        if (newAlarm.vibrate || newAlarm.volume <= 0f) startVibration()

        val autoDismiss = AppSettings.current.autoDismissMinutes
        if (autoDismiss > 0) handler.postDelayed({ stopRinging() }, autoDismiss * 60_000L)

        // If the phone is in use, the full-screen intent only shows a banner. Opening the ring
        // screen directly works from the background once "Appear on top" is allowed.
        showRingScreen()
        keeper.removeCallbacks(bringBack)
        keeper.postDelayed(bringBack, 1000)
    }

    private fun startSound(alarm: Alarm) {
        if (alarm.volume <= 0f) return
        val audio = getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        savedAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        val target = (alarm.volume * max).toInt().coerceIn(1, max)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_ALARM, target, 0) }

        val candidates = listOfNotNull(
            alarm.soundUri?.let(Uri::parse),
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
            Settings.System.DEFAULT_ALARM_ALERT_URI,
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            // Last resort, always readable (it ships inside the app): right after a restart,
            // before the first unlock, a ringtone on the phone's storage may not be.
            Uri.parse("android.resource://$packageName/${com.alarmo.R.raw.fallback_alarm}"),
        )
        for (uri in candidates) {
            val mp = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    setDataSource(this@AlarmService, uri)
                    isLooping = true
                    prepare()
                }
            }.getOrNull() ?: continue
            player = mp
            break
        }
        val mp = player ?: return
        if (alarm.gentleWakeSeconds > 0) {
            mp.setVolume(MIN_RAMP, MIN_RAMP)
            rampStartedAt = System.currentTimeMillis()
            handler.post(rampStep)
        }
        mp.start()
    }

    private val rampStep = object : Runnable {
        override fun run() {
            val mp = player ?: return
            val total = (alarm?.gentleWakeSeconds ?: 0) * 1000f
            val fraction = if (total <= 0) 1f else ((System.currentTimeMillis() - rampStartedAt) / total).coerceIn(0f, 1f)
            val volume = MIN_RAMP + (1f - MIN_RAMP) * fraction * fraction
            if (RingSession.state.value?.muted != true) runCatching { mp.setVolume(volume, volume) }
            if (fraction < 1f) handler.postDelayed(this, 250)
        }
    }

    private fun startVibration() {
        val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        vibrator = v
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 700), 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    private fun setMuted(muted: Boolean) {
        val current = alarm ?: return
        player?.let { mp ->
            runCatching {
                if (muted) mp.setVolume(0f, 0f) else mp.setVolume(1f, 1f)
            }
        }
        if (!muted) RingSession.setMuted(false, countIt = false)
        if (muted) {
            vibrator?.cancel()
        } else if (current.vibrate) {
            startVibration()
        }
    }

    private fun releaseOutputs() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        vibrator?.cancel()
        vibrator = null
        savedAlarmVolume?.let { saved ->
            runCatching { getSystemService(AudioManager::class.java).setStreamVolume(AudioManager.STREAM_ALARM, saved, 0) }
        }
        savedAlarmVolume = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    /** Stops ringing and sets the alarm to ring again in its snooze length. */
    private fun snooze() {
        val current = alarm?.let { AlarmRepository.get(it.id) } ?: return
        if (!current.canSnooze) return
        val at = System.currentTimeMillis() + current.snoozeMinutes * 60_000L
        AlarmRepository.update(current.id) {
            it.copy(enabled = true, snoozeAt = at, snoozesUsed = it.snoozesUsed + 1)
        }
        stopRinging()
        AlarmScheduler.rescheduleAll(this)
    }

    private fun stopRinging() {
        // A quick alarm is single-use: once it's done ringing it disappears from the list.
        alarm?.takeIf { it.isQuick }?.let {
            AlarmRepository.delete(it.id)
            AlarmScheduler.rescheduleAll(this)
        }
        handler.removeCallbacksAndMessages(null)
        keeper.removeCallbacks(bringBack)
        releaseOutputs()
        alarm = null
        RingSession.end()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        keeper.removeCallbacks(bringBack)
        releaseOutputs()
        RingSession.end()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "com.alarmo.START"
        private const val ACTION_MUTE = "com.alarmo.MUTE"
        private const val ACTION_UNMUTE = "com.alarmo.UNMUTE"
        private const val ACTION_DISMISS = "com.alarmo.DISMISS"
        private const val ACTION_SNOOZE = "com.alarmo.SNOOZE"
        private const val EXTRA_ID = "alarm_id"
        private const val MIN_RAMP = 0.05f

        fun startIntent(context: Context, id: Int) =
            Intent(context, AlarmService::class.java).setAction(ACTION_START).putExtra(EXTRA_ID, id)

        fun mute(context: Context) = send(context, ACTION_MUTE)
        fun unmute(context: Context) = send(context, ACTION_UNMUTE)
        fun dismiss(context: Context) = send(context, ACTION_DISMISS)
        fun snooze(context: Context) = send(context, ACTION_SNOOZE)

        private fun send(context: Context, action: String) {
            if (RingSession.state.value == null && action != ACTION_DISMISS) return
            runCatching { context.startService(Intent(context, AlarmService::class.java).setAction(action)) }
        }
    }
}

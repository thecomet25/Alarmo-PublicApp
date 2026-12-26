package com.alarmo.ring

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.alarmo.alarm.AlarmService
import com.alarmo.alarm.RingSession
import com.alarmo.data.Alarm
import com.alarmo.data.AppSettings
import com.alarmo.ui.AlarmoTheme
import com.alarmo.ui.applySystemBars
import com.alarmo.ui.isAppInDarkTheme
import kotlinx.serialization.json.Json

/**
 * The screen shown while an alarm rings (or in preview). Shows over the lock screen and
 * cannot be backed out of until the mission is solved.
 */
class RingActivity : ComponentActivity() {

    private var previewAlarm by mutableStateOf<Alarm?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        readIntent(intent)

        setContent {
            val dark = isAppInDarkTheme()
            LaunchedEffect(dark) { applySystemBars(this@RingActivity, dark) }
            AlarmoTheme(dark) {
                val session by RingSession.state.collectAsState()
                val preview = previewAlarm
                val alarm = preview ?: session?.alarm

                LaunchedEffect(alarm) { if (alarm == null) finish() }
                BackHandler(enabled = preview == null) { /* the mission is the only way out */ }
                if (alarm == null) return@AlarmoTheme

                RingScreen(
                    alarm = alarm,
                    preview = preview != null,
                    muted = preview != null || session?.muted == true,
                    onStartMission = { startMission() },
                    onMissionAbandoned = { if (preview == null) AlarmService.unmute(this) },
                    onDone = {
                        if (preview == null) AlarmService.dismiss(this)
                        finish()
                    },
                    onExitPreview = { finish() },
                    onSnooze = when {
                        !alarm.canSnooze -> null
                        preview != null -> ({ finish() })
                        else -> ({ AlarmService.snooze(this@RingActivity); finish() })
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isShown = true
    }

    override fun onStop() {
        isShown = false
        super.onStop()
    }

    /** Home or the app switcher was pressed: come straight back if an alarm is still ringing. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (previewAlarm == null && RingSession.state.value != null) {
            runCatching {
                startActivity(Intent(this, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        previewAlarm = intent?.getStringExtra(EXTRA_PREVIEW)?.let { runCatching { Json.decodeFromString<Alarm>(it) }.getOrNull() }
    }

    private fun startMission() {
        if (previewAlarm != null) return
        val session = RingSession.state.value ?: return
        val settings = AppSettings.current
        val allowed = settings.muteDuringMission && (settings.muteLimit == 0 || session.mutesUsed < settings.muteLimit)
        if (allowed) {
            RingSession.setMuted(true, countIt = true)
            AlarmService.mute(this)
        }
    }

    companion object {
        private const val EXTRA_PREVIEW = "preview_alarm"

        /** Whether the ring screen is on screen; the alarm service reopens it when it isn't. */
        @Volatile var isShown = false
            private set

        fun previewIntent(context: Context, alarm: Alarm): Intent =
            Intent(context, RingActivity::class.java)
                .putExtra(EXTRA_PREVIEW, Json.encodeToString(alarm))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

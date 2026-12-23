package com.alarmo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.sp
import com.alarmo.alarm.AlarmScheduler
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.data.AppSettings
import java.time.Instant
import java.time.ZoneId

private val steps = listOf(1 to "1 min", 5 to "5 min", 10 to "10 min", 15 to "15 min", 30 to "30 min", 60 to "1 hour")
private const val MAX_MINUTES = 24 * 60

/** "0 min", "45 min", "2 h", "1 h 25 min" */
fun quickDurationText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

/**
 * Bottom sheet for a quick alarm: tap time steps to add up to 24 hours from now, pick the
 * sound, save. Uses the default alarm settings for everything else, and no mission.
 */
@Composable
fun QuickAlarmSheet(onClose: () -> Unit) {
    val context = LocalContext.current
    val defaults = remember { AppSettings.current.defaults }
    // Opens with the last quick alarm's sound, volume and vibrate; the duration always starts at 0.
    var minutes by remember { mutableIntStateOf(0) }
    var sound by remember {
        mutableStateOf(
            AppSettings.current.lastQuickSound
                ?: Alarm(soundUri = defaults.soundUri, soundTitle = defaults.soundTitle, volume = defaults.volume, vibrate = defaults.vibrate),
        )
    }
    var soundMenu by remember { mutableStateOf(false) }
    val now = rememberNow()
    val haptics = LocalHapticFeedback.current
    val ringAt = Instant.ofEpochMilli(now + minutes * 60_000L).atZone(ZoneId.systemDefault())

    BackHandler(onBack = onClose)

    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.Scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(AppColors.Background)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(64.dp)) {
                Text(
                    "Quick alarm", color = AppColors.TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterEnd)) {
                    Icon(Icons.Outlined.Close, "Close", tint = AppColors.TextPrimary)
                }
            }

            val active = minutes > 0
            Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                Text(
                    quickDurationText(minutes),
                    color = if (active) AppColors.TextPrimary else AppColors.TextDisabled,
                    style = ClockStyle, fontSize = 60.sp,
                )
                if (active) {
                    IconButton(onClick = { minutes = 0 }, modifier = Modifier.align(Alignment.CenterEnd)) {
                        Icon(Icons.Outlined.Refresh, "Reset", tint = AppColors.TextSecondary)
                    }
                }
            }
            Text(
                if (active) "Rings at ${formatTime(ringAt.hour, ringAt.minute)}" else "Tap below to add time",
                color = AppColors.TextSecondary, fontSize = 15.sp,
            )

            Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (step, label) ->
                            val fits = minutes + step <= MAX_MINUTES
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(62.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(AppColors.CardRaised)
                                    .clickable(enabled = fits) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        minutes += step
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("+$label", color = if (fits) AppColors.TextPrimary else AppColors.TextDisabled, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            if (minutes >= MAX_MINUTES) {
                Text("24 hours is the most a quick alarm can be.", color = AppColors.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }

            SectionCard(Modifier.padding(top = 24.dp)) {
                Box {
                    SettingRow(
                        "Sound", icon = Icons.Outlined.MusicNote, value = sound.soundTitle,
                        onClick = { soundMenu = true },
                    )
                    SoundPickerMenu(sound, expanded = soundMenu, onDismiss = { soundMenu = false }) { uri, title ->
                        sound = sound.copy(soundUri = uri, soundTitle = title)
                    }
                }
                Divider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // The speaker follows the slider: muted at 0 (no sound), one wave when low,
                    // full waves when loud.
                    val volumeIcon = when {
                        sound.volume <= 0f -> Icons.AutoMirrored.Outlined.VolumeOff
                        sound.volume < 0.5f -> Icons.AutoMirrored.Outlined.VolumeDown
                        else -> Icons.AutoMirrored.Outlined.VolumeUp
                    }
                    Icon(volumeIcon, null, tint = AppColors.TextPrimary, modifier = Modifier.size(22.dp))
                    AlarmoSlider(
                        value = sound.volume,
                        onValueChange = { sound = sound.copy(volume = it) },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f).padding(start = 16.dp, end = 4.dp),
                    )
                }
                Divider()
                SettingRow("Vibrate", icon = Icons.Outlined.Vibration, checked = sound.vibrate, onClick = { sound = sound.copy(vibrate = !sound.vibrate) })
            }

            ActionButton(
                "Save",
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                enabled = active,
            ) {
                if (!active) return@ActionButton
                val at = System.currentTimeMillis() + minutes * 60_000L
                val time = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
                AlarmRepository.save(
                    defaults.copy(
                        id = 0, hour = time.hour, minute = time.minute, days = emptySet(), enabled = true,
                        label = "", mission = null, skipAt = null, quickAt = at,
                        soundUri = sound.soundUri, soundTitle = sound.soundTitle,
                        volume = sound.volume, vibrate = sound.vibrate,
                    ),
                )
                AlarmScheduler.rescheduleAll(context)
                AppSettings.update {
                    it.copy(
                        lastQuickSound = Alarm(soundUri = sound.soundUri, soundTitle = sound.soundTitle, volume = sound.volume, vibrate = sound.vibrate),
                    )
                }
                onClose()
            }
        }
    }
}

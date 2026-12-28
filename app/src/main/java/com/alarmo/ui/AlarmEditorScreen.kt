package com.alarmo.ui

import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.outlined.Link
import com.alarmo.alarm.AlarmLinks
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Snooze
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.IconButton
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmo.alarm.AlarmScheduler
import com.alarmo.alarm.AlarmTime
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.data.AppSettings
import com.alarmo.data.MathMission

private val hourLabels = listOf("12") + (1..11).map { "%02d".format(it) }
private val minuteLabels = (0..59).map { "%02d".format(it) }

val gentleOptions = listOf(0 to "Off", 10 to "10 seconds", 30 to "30 seconds", 60 to "1 minute", 120 to "2 minutes", 300 to "5 minutes")

/**
 * Create/edit an alarm. In [defaultsMode] it edits the template for new alarms instead,
 * so the time, repeat and label sections are hidden.
 */
@Composable
fun AlarmEditorScreen(initial: Alarm, defaultsMode: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf(initial) }
    var missionOpen by remember { mutableStateOf(false) }
    val now = rememberNow()

    val allAlarms by AlarmRepository.alarms.collectAsState()
    val linking = AppSettings.state.collectAsState().value.linkedAlarms
    val stored = allAlarms.firstOrNull { it.id == initial.id }
    val inGroup = !defaultsMode && linking && stored != null && AlarmLinks.groupId(allAlarms, stored) != null

    Box(Modifier.screen()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = if (defaultsMode) "Defaults for new alarms" else if (initial.id == 0) "New alarm" else "Wake-up alarm",
                icon = Icons.Outlined.Close,
                onBack = onClose,
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .imePadding(),
            ) {
                if (!defaultsMode) {
                    LabelField(draft.label) { draft = draft.copy(label = it) }

                    val trigger = AlarmTime.nextTrigger(draft.copy(enabled = true, skipAt = null), now)
                    Text(
                        trigger?.let { AlarmTime.ringInText(it, now) } ?: "",
                        color = AppColors.TextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 22.dp, bottom = 8.dp),
                    )
                    TimeWheels(draft.hour, draft.minute) { change ->
                        // Apply to the current draft, not the values from the last frame.
                        val (h, m) = change(draft.hour, draft.minute)
                        draft = draft.copy(hour = h, minute = m)
                    }
                    if (inGroup) LinkNote(allAlarms, draft)
                    val first = if (inGroup) stored?.linkedTo?.let { id -> allAlarms.firstOrNull { it.id == id } } else null
                    if (first != null) RepeatsWithNote(first)
                    else RepeatSection(draft.days) { draft = draft.copy(days = it) }
                }
                MissionSection(draft.mission, onOpen = { missionOpen = true }, onRemove = { draft = draft.copy(mission = null) })
                SoundSection(draft) { draft = it }
                SnoozeSection(draft) { draft = it }
                Spacer(Modifier.height(110.dp))
            }
        }

        BottomFade(Modifier.align(Alignment.BottomCenter)) {
        ActionButton("Save", modifier = Modifier.fillMaxWidth()) {
            if (defaultsMode) {
                AppSettings.update { it.copy(defaults = draft.copy(id = 0, skipAt = null, label = "", snoozeAt = null, snoozesUsed = 0, linkedTo = null, linkOpen = true)) }
            } else {
                val saved = draft.copy(enabled = true, skipAt = null, snoozeAt = null, snoozesUsed = 0)
                // A linked alarm moves the alarms after it (all of them, if it's the first).
                if (inGroup) AlarmRepository.saveAll(AlarmLinks.retime(AlarmRepository.alarms.value, saved))
                else AlarmRepository.save(saved)
                AlarmScheduler.rescheduleAll(context)
            }
            onClose()
        }
        }

        if (missionOpen) {
            MathMissionSheet(
                initial = draft.mission ?: MathMission(),
                onClose = { missionOpen = false },
                onComplete = { draft = draft.copy(mission = it); missionOpen = false },
                onPreview = { mission ->
                    context.startActivity(com.alarmo.ring.RingActivity.previewIntent(context, draft.copy(mission = mission)))
                },
            )
        }
    }
}

@Composable
private fun LabelField(label: String, onChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AppColors.Card)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Edit, null, tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f)) {
            if (label.isEmpty()) Text("Alarm name", color = AppColors.TextSecondary, fontSize = 16.sp)
            BasicTextField(
                value = label,
                onValueChange = { onChange(it.take(40)) },
                singleLine = true,
                textStyle = TextStyle(color = AppColors.TextPrimary, fontSize = 16.sp, fontFamily = Inter),
                cursorBrush = SolidColor(AppColors.TextPrimary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TimeWheels(hour: Int, minute: Int, update: ((hour: Int, minute: Int) -> Pair<Int, Int>) -> Unit) {
    val pm = hour >= 12
    Box(Modifier.fillMaxWidth().height(192.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(18.dp)).background(AppColors.Card),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Rolling past 11 <-> 12 flips AM/PM, like a real clock.
            WheelPicker(hourLabels, hour % 12, onSelected = { idx, wraps ->
                update { h, m -> AlarmTime.rollHour(h, idx, wraps) to m }
            })
            Text(":", color = AppColors.TextSecondary, style = ClockStyle, fontSize = 40.sp, modifier = Modifier.padding(horizontal = 6.dp))
            // Rolling past 59 <-> 00 moves the hour (and AM/PM) along with it.
            WheelPicker(minuteLabels, minute, onSelected = { mm, wraps -> update { h, _ -> AlarmTime.rollMinute(h, mm, wraps) } })
            WheelPicker(
                listOf("AM", "PM"), if (pm) 1 else 0, loop = false, width = 76.dp, fontSize = 22.sp,
                onSelected = { idx, _ -> update { h, m -> (h % 12 + idx * 12) to m } },
            )
        }
    }
}

@Composable
private fun RepeatSection(days: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val all = (1..7).toSet()
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Repeat", color = AppColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f).padding(start = 20.dp),
        )
        val daily = days == all
        Text(
            if (daily) "Clear" else "Every day",
            color = AppColors.TextPrimary,
            fontSize = 14.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onChange(if (daily) emptySet() else all) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        AlarmTime.displayDays.forEach { day ->
            val on = day.value in days
            val bg by animateColorAsState(if (on) AppColors.Key else AppColors.Background, label = "day")
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .border(1.dp, if (on) AppColors.Key else AppColors.Outline, CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onChange(if (on) days - day.value else days + day.value)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    day.name.first().toString(),
                    color = if (on) AppColors.TextPrimary else AppColors.TextDisabled,
                    fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MissionSection(mission: MathMission?, onOpen: () -> Unit, onRemove: () -> Unit) {
    SectionHeader("Wake-up mission")
    SectionCard {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AppColors.CardRaised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (mission != null) Icons.Outlined.Calculate else Icons.Outlined.Add, null,
                    tint = AppColors.TextPrimary, modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (mission != null) "Math" else "Add a mission",
                    color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                )
                Text(
                    if (mission != null) {
                        "${mission.difficulty.label} \u00b7 ${mission.count} problem${if (mission.count == 1) "" else "s"}" +
                            if (mission.subtraction) " \u00b7 + and \u2212" else ""
                    } else "Without one, the alarm stops with a tap",
                    color = AppColors.TextSecondary, fontSize = 13.sp,
                )
            }
            if (mission != null) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Close, "Remove mission", tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SoundSection(draft: Alarm, onChange: (Alarm) -> Unit) {
    val context = LocalContext.current
    var previewing by remember { mutableStateOf(false) }
    var gentleMenu by remember { mutableStateOf(false) }
    var soundMenu by remember { mutableStateOf(false) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPreview() {
        player.value?.let { runCatching { it.stop() }; it.release() }
        player.value = null
        previewing = false
    }
    DisposableEffect(Unit) { onDispose { stopPreview() } }

    SectionHeader("Alarm sound")
    SectionCard {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(AppColors.CardRaised).clickable {
                    if (previewing) stopPreview() else {
                        player.value = startPreview(context, draft)
                        previewing = player.value != null
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (previewing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, "Preview sound",
                    tint = AppColors.TextPrimary, modifier = Modifier.size(22.dp),
                )
            }
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth().clickable { soundMenu = true }.padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        draft.soundTitle, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = AppColors.TextDisabled, modifier = Modifier.size(20.dp))
                }
                SoundPickerMenu(draft, expanded = soundMenu, onDismiss = { soundMenu = false }) { uri, title ->
                    stopPreview()
                    onChange(draft.copy(soundUri = uri, soundTitle = title))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (draft.volume <= 0f) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeDown,
                null, tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp),
            )
            AlarmoSlider(
                value = draft.volume,
                onValueChange = {
                    onChange(draft.copy(volume = it))
                    player.value?.let { p -> runCatching { p.setVolume(it, it) } }
                },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Icon(Icons.AutoMirrored.Outlined.VolumeUp, null, tint = AppColors.TextSecondary, modifier = Modifier.size(20.dp))
        }
        Divider()
        SettingRow(
            "Vibrate", icon = Icons.Outlined.Vibration, checked = draft.vibrate,
            onClick = { onChange(draft.copy(vibrate = !draft.vibrate)) },
        )
        Divider()
        Box {
            SettingRow(
                "Gentle wake-up",
                subtitle = "Starts quiet and rises to full volume",
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                value = gentleOptions.firstOrNull { it.first == draft.gentleWakeSeconds }?.second ?: "${draft.gentleWakeSeconds} seconds",
                onClick = { gentleMenu = true },
            )
            DropdownMenu(
                expanded = gentleMenu, onDismissRequest = { gentleMenu = false },
                containerColor = AppColors.CardRaised, shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                gentleOptions.forEach { (secs, label) ->
                    DropdownMenuItem(
                        text = { Text(label, color = AppColors.TextPrimary) },
                        trailingIcon = if (secs == draft.gentleWakeSeconds) {
                            { Icon(Icons.Outlined.Check, null, tint = AppColors.TextPrimary, modifier = Modifier.size(18.dp)) }
                        } else null,
                        onClick = { onChange(draft.copy(gentleWakeSeconds = secs)); gentleMenu = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun SnoozeSection(draft: Alarm, onChange: (Alarm) -> Unit) {
    SectionHeader("Snooze")
    SectionCard {
        SettingRow(
            "Snooze", subtitle = if (draft.snooze) null else "Off: the alarm can only be dismissed",
            icon = Icons.Outlined.Snooze, checked = draft.snooze,
            onClick = { onChange(draft.copy(snooze = !draft.snooze)) },
        )
        if (draft.snooze) {
            Divider()
            ChoiceRow(
                "Snooze length", Icons.Outlined.Timer, (1..30).toList(), draft.snoozeMinutes,
                label = { "$it min" },
            ) { onChange(draft.copy(snoozeMinutes = it)) }
            Divider()
            ChoiceRow(
                "Snoozes allowed", Icons.Outlined.Repeat, (1..5).toList(), draft.snoozeLimit,
                label = { if (it == 1) "1 time" else "$it times" },
            ) { onChange(draft.copy(snoozeLimit = it)) }
        }
    }
}

/** A row showing the current value that opens a dropdown of [options]. */
@Composable
private fun <T> ChoiceRow(title: String, icon: ImageVector, options: List<T>, current: T, label: (T) -> String, onPick: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SettingRow(title, icon = icon, value = label(current), onClick = { open = true })
        DropdownMenu(
            expanded = open, onDismissRequest = { open = false },
            containerColor = AppColors.CardRaised, shape = RoundedCornerShape(16.dp),
            modifier = Modifier.align(Alignment.CenterEnd).heightIn(max = 360.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option), color = AppColors.TextPrimary) },
                    trailingIcon = if (option == current) {
                        { Icon(Icons.Outlined.Check, null, tint = AppColors.TextPrimary, modifier = Modifier.size(18.dp)) }
                    } else null,
                    onClick = { onPick(option); open = false },
                )
            }
        }
    }
}

/** Previews how the linked alarms will move when this one is saved: "4:54 AM → 5:04 AM". */
@Composable
private fun LinkNote(all: List<Alarm>, draft: Alarm) {
    val before = all.associateBy { it.id }
    val after = AlarmLinks.retime(all, draft)
    val moves = after.filter { it.id != draft.id }.mapNotNull { a ->
        val old = before[a.id] ?: return@mapNotNull null
        if (old.hour == a.hour && old.minute == a.minute) null
        else formatTime(old.hour, old.minute) + "  \u2192  " + formatTime(a.hour, a.minute)
    }
    val wasFirst = before[draft.id]?.linkedTo == null
    val becomesFirst = !wasFirst && after.firstOrNull { it.id == draft.id }?.linkedTo == null
    val delta = AlarmLinks.minuteOf(draft) - (before[draft.id]?.let { AlarmLinks.minuteOf(it) } ?: AlarmLinks.minuteOf(draft))
    Column(
        Modifier
            .padding(top = 18.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AppColors.Card)
            .border(1.dp, AppColors.Accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Link, null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
            val headline = when {
                moves.isEmpty() && delta == 0 -> if (wasFirst) "Linked: moving this moves the rest" else "Linked: moving this moves the ones after it"
                moves.isEmpty() -> "No linked alarms after this one move"
                else -> "Linked alarms move with it"
            }
            Text(headline, color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 8.dp))
        }
        moves.forEach {
            Text(it, color = AppColors.TextSecondary, fontSize = 15.sp, modifier = Modifier.padding(start = 26.dp, top = 6.dp))
        }
        if (becomesFirst) {
            Text("This becomes the first alarm", color = AppColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(start = 26.dp, top = 8.dp))
        }
    }
}

/** A linked alarm repeats on its first alarm's days. */
@Composable
private fun RepeatsWithNote(first: Alarm) {
    SectionHeader("Repeat")
    SectionCard {
        // Not a button: the days are changed on the first alarm.
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Link, null, tint = AppColors.TextSecondary, modifier = Modifier.size(22.dp))
            Column(Modifier.padding(start = 18.dp)) {
                Text(AlarmTime.repeatSummary(first.days), color = AppColors.TextPrimary, fontSize = 16.sp)
                Text(
                    "Same days as the first alarm (${formatTime(first.hour, first.minute)})",
                    color = AppColors.TextSecondary, fontSize = 13.sp,
                )
            }
        }
    }
}

/** Keeps a bottom button readable over scrolling content: background fades in behind it. */
@Composable
fun BottomFade(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val bg = AppColors.Background
    Box(
        modifier
            .fillMaxWidth()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to bg.copy(alpha = 0f), 0.35f to bg, 1f to bg))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 12.dp),
    ) { content() }
}

/** A hairline between rows inside a card. */
@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().padding(start = 58.dp, end = 16.dp).height(1.dp).background(AppColors.Outline.copy(alpha = 0.6f)))
}

/**
 * The "choose a sound" menu: the phone's own alarm sounds, or any audio file.
 * [onPicked] gets the sound's URI (null = phone default) and a display title.
 */
@Composable
fun SoundPickerMenu(current: Alarm, expanded: Boolean, onDismiss: () -> Unit, onPicked: (String?, String) -> Unit) {
    val context = LocalContext.current
    val systemPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        if (uri == null) onPicked(null, "Default alarm sound")
        else onPicked(uri.toString(), RingtoneManager.getRingtone(context, uri)?.getTitle(context) ?: "Alarm sound")
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        onPicked(uri.toString(), displayName(context, uri))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = AppColors.CardRaised, shape = RoundedCornerShape(16.dp)) {
        DropdownMenuItem(text = { Text("Phone alarm sounds", color = AppColors.TextPrimary) }, onClick = {
            onDismiss()
            systemPicker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current.soundUri?.let(Uri::parse)),
            )
        })
        DropdownMenuItem(text = { Text("Audio file\u2026", color = AppColors.TextPrimary) }, onClick = {
            onDismiss()
            filePicker.launch(arrayOf("audio/*"))
        })
    }
}

private fun startPreview(context: Context, alarm: Alarm): MediaPlayer? {
    val uri = alarm.soundUri?.let(Uri::parse)
        ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ?: return null
    return runCatching {
        MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            setDataSource(context, uri)
            isLooping = true
            prepare()
            setVolume(alarm.volume, alarm.volume)
            start()
        }
    }.getOrNull()
}

private fun displayName(context: Context, uri: Uri): String =
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0).substringBeforeLast('.') else null
        }
    }.getOrNull() ?: "Custom sound"

package com.alarmo.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.alarmo.alarm.AlarmScheduler
import com.alarmo.alarm.AlarmTime
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.ring.RingActivity
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AlarmListScreen(onEdit: (Alarm) -> Unit, onAdd: () -> Unit, onFixPermissions: () -> Unit = {}) {
    val alarms by AlarmRepository.alarms.collectAsState()
    val now = rememberNow()
    val next = remember(alarms, now) { AlarmScheduler.nextRing(now) }
    var addMenu by remember { mutableStateOf(false) }
    var quickSheet by remember { mutableStateOf(false) }
    // Some permissions (full-screen alarm in particular) can be reset when the app is updated,
    // so re-check every time the list comes back into view.
    val context = LocalContext.current
    var problems by remember { mutableStateOf(emptyList<String>()) }
    LifecycleResumeEffect(Unit) {
        problems = runCatching { reliabilityProblems(context) }.getOrDefault(emptyList())
        onPauseOrDispose {}
    }

    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(Modifier.padding(start = 6.dp, top = 8.dp, bottom = 12.dp)) {
                    Text(
                        next?.let { "Next alarm in " + AlarmTime.countdownText(it.second, now) } ?: "No alarms on",
                        color = AppColors.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                    )
                    if (next != null) {
                        val at = Instant.ofEpochMilli(next.second).atZone(ZoneId.systemDefault())
                        Text(
                            dayWord(at.toLocalDate()) + " \u00b7 " + formatTime(at.hour, at.minute),
                            color = AppColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
            if (problems.isNotEmpty()) {
                item { PermissionBanner(problems, onFixPermissions) }
            }
            if (alarms.isEmpty()) {
                item {
                    Text(
                        "Tap + to add your first alarm.",
                        color = AppColors.TextSecondary, fontSize = 15.sp,
                        modifier = Modifier.padding(start = 6.dp, top = 16.dp),
                    )
                }
            }
            items(alarms, key = { it.id }) { alarm ->
                AlarmCard(alarm, now, onClick = { onEdit(alarm) }, modifier = Modifier.animateItem())
            }
        }

        // Scrim and the two choices behind the + button.
        AnimatedVisibility(addMenu, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(AppColors.Scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { addMenu = false },
            )
        }
        if (addMenu) BackHandler { addMenu = false }
        AnimatedVisibility(
            addMenu,
            enter = fadeIn() + slideInVertically { it / 4 },
            exit = fadeOut() + slideOutVertically { it / 4 },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 100.dp),
        ) {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AddChoice("Quick alarm", "Ring after a set time", Icons.Outlined.Bolt) { addMenu = false; quickSheet = true }
                AddChoice("Alarm", "Set a time and days", Icons.Outlined.Alarm) { addMenu = false; onAdd() }
            }
        }

        val turn by animateFloatAsState(if (addMenu) 45f else 0f, label = "fab")
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(60.dp)
                .shadow(8.dp, CircleShape, ambientColor = AppColors.Scrim, spotColor = AppColors.Scrim)
                .clip(CircleShape)
                .background(AppColors.AccentFill)
                .clickable { addMenu = !addMenu },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Add, if (addMenu) "Close" else "Add alarm",
                tint = AppColors.OnAction, modifier = Modifier.size(30.dp).rotate(turn),
            )
        }
    }
    if (quickSheet) QuickAlarmSheet(onClose = { quickSheet = false })
}

@Composable
private fun AddChoice(title: String, hint: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .width(232.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(AppColors.CardRaised),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = AppColors.TextPrimary, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(hint, color = AppColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

/** Current time, refreshed every 15 seconds so "Ring in ..." stays accurate. */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        // Tick on each whole second so countdowns change in step with the clock.
        while (true) {
            delay(1_000 - System.currentTimeMillis() % 1_000)
            now = System.currentTimeMillis()
        }
    }
    return now
}

private val skipFormat = DateTimeFormatter.ofPattern("EEE, MMM d")
private val nextFormat = DateTimeFormatter.ofPattern("EEEE")

private fun dayWord(date: java.time.LocalDate): String {
    val today = java.time.LocalDate.now()
    return when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> date.format(nextFormat)
    }
}

@Composable
private fun AlarmCard(alarm: Alarm, now: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dim by animateFloatAsState(if (alarm.enabled) 1f else 0.38f, label = "dim")
    var menuOpen by remember { mutableStateOf(false) }
    val (clock, amPm) = formatTime(alarm.hour, alarm.minute).split(" ").let { it[0] to it.getOrElse(1) { "" } }

    Box(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(AppColors.Card)
            .clickable(enabled = !alarm.isQuick, onClick = onClick)
            .animateContentSize()
            .padding(start = 22.dp, end = 12.dp, top = 18.dp, bottom = 16.dp),
    ) {
        Column(Modifier.alpha(dim).padding(end = 64.dp)) {
            DayLetters(alarm)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                Text(clock, color = AppColors.TextPrimary, style = ClockStyle, fontSize = 52.sp)
                Text(
                    amPm, color = AppColors.TextSecondary, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 6.dp, bottom = 10.dp),
                )
                if (alarm.mission != null) {
                    Icon(
                        Icons.Outlined.Calculate, "Math mission", tint = AppColors.TextSecondary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 13.dp).size(18.dp),
                    )
                }
            }
            val caption = when {
                alarm.isQuick -> "Quick alarm"
                else -> alarm.label
            }
            if (caption.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    if (alarm.isQuick) {
                        Icon(Icons.Outlined.Bolt, null, tint = AppColors.TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(caption, color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (alarm.enabled && alarm.snoozeAt != null && alarm.snoozeAt > System.currentTimeMillis()) {
                val until = Instant.ofEpochMilli(alarm.snoozeAt).atZone(ZoneId.systemDefault())
                Text(
                    "Snoozed until ${until.format(DateTimeFormatter.ofPattern("h:mm a"))}",
                    color = AppColors.TextSecondary, fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.CardRaised)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (alarm.enabled && alarm.skipAt != null) {
                val skipped = Instant.ofEpochMilli(alarm.skipAt).atZone(ZoneId.systemDefault())
                Text(
                    "Skipping ${skipped.format(skipFormat)}",
                    color = AppColors.TextSecondary, fontSize = 13.sp,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppColors.CardRaised)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        Box(Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 2.dp)) {
            AlarmoSwitch(alarm.enabled) { on ->
                if (alarm.isQuick && !on) AlarmRepository.delete(alarm.id)
                else AlarmRepository.update(alarm.id) { it.copy(enabled = on, skipAt = null, snoozeAt = null, snoozesUsed = 0) }
                AlarmScheduler.rescheduleAll(context)
            }
        }
        if (!alarm.isQuick) Box(Modifier.align(Alignment.BottomEnd)) {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Outlined.MoreVert, "More", tint = AppColors.TextSecondary)
            }
            AlarmMenu(alarm, now, menuOpen, onDismiss = { menuOpen = false }, context = context)
        }
    }
}

@Composable
private fun DayLetters(alarm: Alarm) {
    if (!alarm.repeats) {
        Text("One-time", color = AppColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        return
    }
    val summary = AlarmTime.repeatSummary(alarm.days)
    if (summary == "Every day" || summary == "Weekdays" || summary == "Weekends") {
        Text(summary, color = AppColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        return
    }
    Row {
        AlarmTime.displayDays.forEach { day ->
            val on = day.value in alarm.days
            Text(
                day.name.first().toString(),
                color = if (on) AppColors.TextPrimary else AppColors.TextPrimary.copy(alpha = 0.3f),
                fontSize = 13.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun AlarmMenu(alarm: Alarm, now: Long, open: Boolean, onDismiss: () -> Unit, context: Context) {
    DropdownMenu(
        expanded = open,
        onDismissRequest = onDismiss,
        containerColor = AppColors.CardRaised,
        shape = RoundedCornerShape(16.dp),
    ) {
        val colors = MenuDefaults.itemColors(textColor = AppColors.TextPrimary, leadingIconColor = AppColors.TextPrimary)
        val danger = MenuDefaults.itemColors(textColor = AppColors.Error, leadingIconColor = AppColors.Error)

        @Composable
        fun item(text: String, icon: ImageVector, destructive: Boolean = false, action: () -> Unit) =
            DropdownMenuItem(
                text = { Text(text, fontSize = 15.sp) },
                leadingIcon = { Icon(icon, null, modifier = Modifier.size(20.dp)) },
                colors = if (destructive) danger else colors,
                onClick = { onDismiss(); action() },
            )

        item("Delete", Icons.Outlined.Delete, destructive = true) {
            AlarmRepository.delete(alarm.id)
            AlarmScheduler.rescheduleAll(context)
        }
        item("Preview alarm", Icons.Outlined.PlayCircle) {
            context.startActivity(RingActivity.previewIntent(context, alarm))
        }
        if (alarm.enabled) {
            if (alarm.skipAt == null) {
                item("Skip once", Icons.Outlined.SkipNext) {
                    val upcoming = AlarmTime.nextTrigger(alarm.copy(skipAt = null), now) ?: return@item
                    AlarmRepository.update(alarm.id) { it.copy(skipAt = upcoming) }
                    AlarmScheduler.rescheduleAll(context)
                }
            } else {
                item("Cancel skip", Icons.AutoMirrored.Outlined.Undo) {
                    AlarmRepository.update(alarm.id) { it.copy(skipAt = null) }
                    AlarmScheduler.rescheduleAll(context)
                }
            }
        }
        item("Duplicate alarm", Icons.Outlined.ContentCopy) {
            AlarmRepository.save(alarm.copy(id = 0, skipAt = null))
            AlarmScheduler.rescheduleAll(context)
        }
    }
}

@Composable
private fun PermissionBanner(problems: List<String>, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.ErrorOutline, null, tint = AppColors.Error, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                if (problems.size == 1) "${problems[0]} is off" else "${problems.size} permissions are off",
                color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            )
            Text("Alarms may not ring properly. Tap to fix.", color = AppColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = AppColors.TextDisabled, modifier = Modifier.size(20.dp))
    }
}

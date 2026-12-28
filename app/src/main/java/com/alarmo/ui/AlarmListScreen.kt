package com.alarmo.ui

import androidx.compose.material3.TextButton
import androidx.compose.material.icons.outlined.SystemUpdate
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Link
import com.alarmo.update.Updates
import com.alarmo.data.AppSettings
import com.alarmo.alarm.AlarmLinks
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
    val settings by AppSettings.state.collectAsState()
    val rows = remember(alarms, settings.linkedAlarms) { cardRows(alarms, settings.linkedAlarms) }
    val now = rememberNow()
    val next = remember(alarms, now) { AlarmScheduler.nextRing(now) }
    var addMenu by remember { mutableStateOf(false) }
    var quickSheet by remember { mutableStateOf(false) }
    // Some permissions (full-screen alarm in particular) can be reset when the app is updated,
    // so re-check every time the list comes back into view.
    val context = LocalContext.current
    var problems by remember { mutableStateOf(emptyList<String>()) }
    val preview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        problems = runCatching { reliabilityProblems(context) }.getOrDefault(emptyList())
        if (!preview) scope.launch { Updates.check() }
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
            if (Updates.available(context, settings)) {
                item { UpdateBanner(settings.latestBuild) }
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
            items(rows, key = { it.alarm.id }) { row ->
                AlarmCard(
                    row.alarm, now, onClick = { onEdit(row.alarm) }, modifier = Modifier.animateItem(),
                    role = row.role, above = row.above, linking = settings.linkedAlarms,
                )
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

/** How a card sits in a linked group (see [AlarmLinks]). */
sealed interface LinkRole {
    data object None : LinkRole
    /** A group's first alarm, with the dropdown for the rest. */
    data class First(val linked: List<Alarm>, val open: Boolean) : LinkRole
    /** A linked alarm, [gap] minutes after the first: drawn smaller and indented. */
    data class Linked(val gap: Int) : LinkRole
}

private data class CardRow(val alarm: Alarm, val role: LinkRole, val above: Alarm?)

/** The cards in order. With linking on, each group shows under its first alarm. */
private fun cardRows(alarms: List<Alarm>, linking: Boolean): List<CardRow> {
    val out = mutableListOf<CardRow>()
    fun add(alarm: Alarm, role: LinkRole) { out += CardRow(alarm, role, out.lastOrNull()?.alarm) }
    for (alarm in alarms) {
        val group = if (linking && !alarm.isQuick) AlarmLinks.groupId(alarms, alarm) else null
        when (group) {
            null -> add(alarm, LinkRole.None)
            alarm.id -> {
                val linked = AlarmLinks.members(alarms, group).drop(1)
                add(alarm, LinkRole.First(linked, alarm.linkOpen))
                if (alarm.linkOpen) linked.forEach { add(it, LinkRole.Linked(AlarmLinks.offset(alarm, it))) }
            }
            else -> Unit // shown under its first alarm
        }
    }
    return out
}

@Composable
private fun AlarmCard(
    alarm: Alarm, now: Long, onClick: () -> Unit, modifier: Modifier = Modifier,
    role: LinkRole = LinkRole.None, above: Alarm? = null, linking: Boolean = false,
) {
    if (role is LinkRole.Linked) {
        // Indented, with a thin accent rail tying it to the alarm above.
        Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(
                Modifier.padding(start = 14.dp, end = 12.dp).width(2.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(1.dp)).background(AppColors.Accent.copy(alpha = 0.5f)),
            )
            AlarmCardBody(alarm, now, onClick, Modifier.weight(1f), role, above, linking)
        }
    } else {
        AlarmCardBody(alarm, now, onClick, modifier, role, above, linking)
    }
}

@Composable
private fun AlarmCardBody(
    alarm: Alarm, now: Long, onClick: () -> Unit, modifier: Modifier,
    role: LinkRole, above: Alarm?, linking: Boolean,
) {
    val context = LocalContext.current
    val linked = role is LinkRole.Linked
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
            .padding(start = 22.dp, end = 12.dp, top = if (linked) 12.dp else 18.dp, bottom = if (linked) 10.dp else 16.dp),
    ) {
        Column(Modifier.alpha(dim).padding(end = 64.dp)) {
            // Linked alarms repeat with their first alarm, so they show their gap instead.
            if (!linked) DayLetters(alarm)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 2.dp)) {
                Text(clock, color = AppColors.TextPrimary, style = ClockStyle, fontSize = if (linked) 40.sp else 52.sp)
                Text(
                    amPm, color = AppColors.TextSecondary, fontSize = if (linked) 15.sp else 18.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 6.dp, bottom = if (linked) 7.dp else 10.dp),
                )
                if (alarm.mission != null) {
                    Icon(
                        Icons.Outlined.Calculate, "Math mission", tint = AppColors.TextSecondary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 13.dp).size(18.dp),
                    )
                }
            }
            if (role is LinkRole.Linked) {
                Text(AlarmLinks.gapText(role.gap), color = AppColors.TextSecondary, fontSize = 13.sp)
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
            if (role is LinkRole.First && role.linked.isNotEmpty()) {
                LinkTag(alarm, role)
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
            AlarmMenu(alarm, now, menuOpen, onDismiss = { menuOpen = false }, context = context, above = above, linking = linking)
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

/** "🔗 2 linked ⌃" when open, "🔗 4:54 · 4:59 ⌄" when closed; tapping folds the group. */
@Composable
private fun LinkTag(alarm: Alarm, role: LinkRole.First) {
    val text = if (role.open) "${role.linked.size} linked"
    else role.linked.joinToString(" \u00b7 ") { formatTime(it.hour, it.minute).substringBefore(" ") }
    Row(
        Modifier
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.CardRaised)
            .clickable { AlarmRepository.update(alarm.id) { it.copy(linkOpen = !role.open) } }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .semantics { stateDescription = if (role.open) "Linked alarms shown" else "Linked alarms hidden" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Link, null, tint = AppColors.Accent, modifier = Modifier.size(16.dp))
        Text(text, color = AppColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
        Icon(
            if (role.open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            if (role.open) "Hide linked alarms" else "Show linked alarms",
            tint = AppColors.TextSecondary, modifier = Modifier.padding(start = 4.dp).size(18.dp),
        )
    }
}

@Composable
private fun AlarmMenu(
    alarm: Alarm, now: Long, open: Boolean, onDismiss: () -> Unit, context: Context,
    above: Alarm? = null, linking: Boolean = false,
) {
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
            // If it led a linked group, the next alarm leads the rest.
            AlarmRepository.saveAll(AlarmLinks.afterDelete(AlarmRepository.alarms.value, alarm))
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
            AlarmRepository.save(alarm.copy(id = 0, skipAt = null, linkedTo = null, linkOpen = true))
            AlarmScheduler.rescheduleAll(context)
        }
        if (linking) {
            val all = AlarmRepository.alarms.value
            val group = AlarmLinks.groupId(all, alarm)
            val aboveGroup = above?.let { AlarmLinks.groupId(all, it) ?: it.id }
            if (above != null && !above.isQuick && alarm.linkedTo == null && aboveGroup != group) {
                item("Link to alarm above", Icons.Outlined.Link) {
                    AlarmRepository.saveAll(AlarmLinks.link(AlarmRepository.alarms.value, alarm, above))
                    AlarmScheduler.rescheduleAll(context)
                }
            }
            if (group != null) {
                item("Unlink", Icons.Outlined.LinkOff) {
                    AlarmRepository.saveAll(AlarmLinks.unlink(AlarmRepository.alarms.value, alarm))
                    AlarmScheduler.rescheduleAll(context)
                }
                if (group == alarm.id) {
                    item("Unlink all", Icons.Outlined.LinkOff) {
                        AlarmRepository.saveAll(AlarmLinks.unlinkAll(AlarmRepository.alarms.value, alarm))
                        AlarmScheduler.rescheduleAll(context)
                    }
                }
            }
        }
    }
}

/** A newer build is on GitHub: a big button to get it, or put it off until the next one. */
@Composable
private fun UpdateBanner(latest: Int) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Card)
            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.SystemUpdate, null, tint = AppColors.Accent, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Build $latest is ready", color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("You have build ${Updates.installedBuild(context)}.", color = AppColors.TextSecondary, fontSize = 13.sp)
            }
            TextButton(onClick = { AppSettings.update { it.copy(updateDismissed = latest) } }) {
                Text("Later", color = AppColors.TextSecondary)
            }
        }
        ActionButton("Download update", Modifier.fillMaxWidth().padding(top = 12.dp)) { Updates.download(context) }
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

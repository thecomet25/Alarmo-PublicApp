package com.alarmo.ui

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.SystemUpdate
import com.alarmo.update.Changelog
import com.alarmo.update.Updates
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmo.BuildConfigInfo
import com.alarmo.alarm.Notifications
import com.alarmo.data.AppSettings
import com.alarmo.data.AccentColor
import com.alarmo.data.ThemeMode
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser

@Composable
fun SettingsScreen(onDefaults: () -> Unit, onAdvanced: () -> Unit, onReliability: () -> Unit) {
    val context = LocalContext.current
    val issues = runCatching { reliabilityIssues(context) }.getOrDefault(0)
    val settings by AppSettings.state.collectAsState()
    var themePicker by remember { mutableStateOf(false) }
    var accentPicker by remember { mutableStateOf(false) }
    var colorWheel by remember { mutableStateOf(false) }
    var whatsNew by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Text(
            "Settings", color = AppColors.TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp, modifier = Modifier.padding(start = 6.dp, top = 36.dp, bottom = 2.dp),
        )
        SectionHeader("Alarms")
        SectionCard {
            SettingRow(
                "Defaults for new alarms", subtitle = "Sound, vibration and mission",
                icon = Icons.Outlined.Tune, onClick = onDefaults,
            )
            Divider()
            SettingRow(
                "Advanced", subtitle = "Auto dismiss, muting, linked alarms",
                icon = Icons.Outlined.SettingsSuggest, onClick = onAdvanced,
            )
        }
        SectionHeader("Appearance")
        SectionCard {
            SettingRow(
                "Theme", icon = if (settings.themeMode == ThemeMode.LIGHT) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                value = settings.themeMode.label, onClick = { themePicker = true },
            )
            Divider()
            SettingRow(
                "Accent color", icon = Icons.Outlined.Palette,
                value = settings.accent.label, onClick = { accentPicker = true },
            )
        }
        SectionHeader("Reliability")
        SectionCard {
            SettingRow(
                "Permissions",
                subtitle = "Needed to ring on time",
                icon = if (issues == 0) Icons.Outlined.VerifiedUser else Icons.Outlined.ReportProblem,
                value = if (issues == 0) "All allowed" else "$issues to fix",
                valueColor = if (issues == 0) AppColors.TextSecondary else AppColors.Error,
                onClick = onReliability,
            )
        }
        SectionHeader("About")
        SectionCard {
            val newer = Updates.available(context, settings.copy(updateDismissed = 0))
            SettingRow(
                "Updates",
                subtitle = "Build ${Updates.installedBuild(context)} installed",
                icon = Icons.Outlined.SystemUpdate,
                value = when {
                    checking -> "Checking…"
                    newer -> "Build ${settings.latestBuild} available"
                    settings.updateCheckedAt == 0L -> "Check now"
                    else -> "Up to date"
                },
                valueColor = if (newer) AppColors.Accent else AppColors.TextSecondary,
                onClick = {
                    if (newer) Updates.download(context)
                    else scope.launch { checking = true; Updates.check(force = true); checking = false }
                },
            )
            Divider()
            SettingRow("What's new", icon = Icons.Outlined.NewReleases, onClick = { whatsNew = true })
        }
        Text(
            "Alarmo ${BuildConfigInfo.versionName(context)}",
            color = AppColors.TextDisabled, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 32.dp, bottom = 24.dp),
        )
    }
    if (accentPicker) {
        ChoiceDialog(
            "Accent color", AccentColor.entries.toList(), settings.accent,
            label = { it.label },
            onPick = { accent ->
                if (accent == AccentColor.CUSTOM) colorWheel = true
                else AppSettings.update { it.copy(accent = accent) }
            },
            onDismiss = { accentPicker = false },
        )
    }
    if (whatsNew) WhatsNewDialog(Changelog.unseen(0)) { whatsNew = false }
    if (colorWheel) {
        ColorWheelDialog(
            initial = settings.customAccent,
            onPick = { argb -> AppSettings.update { it.copy(accent = AccentColor.CUSTOM, customAccent = argb) } },
            onDismiss = { colorWheel = false },
        )
    }
    if (themePicker) {
        ChoiceDialog(
            "Theme", ThemeMode.entries.toList(), settings.themeMode,
            label = { it.label },
            onPick = { mode -> AppSettings.update { it.copy(themeMode = mode) } },
            onDismiss = { themePicker = false },
        )
    }
}

@Composable
fun AdvancedSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by AppSettings.state.collectAsState()
    var picker by remember { mutableStateOf<String?>(null) }

    Column(Modifier.screen()) {
        TopBar("Advanced", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Gap(8)
            SectionCard {
                SettingRow(
                    "Next alarm notification",
                    subtitle = "A quiet reminder in the notification shade",
                    checked = settings.showNextAlarmNotification,
                    onClick = {
                        AppSettings.update { it.copy(showNextAlarmNotification = !it.showNextAlarmNotification) }
                        Notifications.updateNextAlarm(context)
                    },
                )
            }
            Gap(12)
            SectionCard {
                SettingRow(
                    "Auto dismiss",
                    subtitle = "Stop ringing if ignored",
                    value = if (settings.autoDismissMinutes == 0) "Never" else "${settings.autoDismissMinutes} minutes",
                    onClick = { picker = "dismiss" },
                )
            }
            SectionHeader("Linked alarms")
            SectionCard {
                SettingRow(
                    "Linked alarms",
                    subtitle = "Link with ⋮ › Link to alarm above. Moving one moves the ones after it.",
                    checked = settings.linkedAlarms,
                    onClick = { AppSettings.update { it.copy(linkedAlarms = !it.linkedAlarms) } },
                )
            }
            SectionHeader("Mission")
            SectionCard {
                SettingRow(
                    "Mute during mission",
                    subtitle = "Silence while you solve",
                    checked = settings.muteDuringMission,
                    onClick = { AppSettings.update { it.copy(muteDuringMission = !it.muteDuringMission) } },
                )
                Divider()
                SettingRow(
                    "Max muted attempts",
                    subtitle = "Then it rings during the mission",
                    value = if (settings.muteLimit == 0) "Unlimited" else "${settings.muteLimit} times",
                    onClick = { picker = "mute" },
                )
                Divider()
                SettingRow(
                    "Idle timeout",
                    subtitle = "Sound returns if you stop solving",
                    value = "${settings.missionTimeoutSeconds} seconds",
                    onClick = { picker = "timeout" },
                )
            }
            Gap(24)
        }
    }

    when (picker) {
        "dismiss" -> ChoiceDialog(
            "Auto dismiss", listOf(0, 5, 10, 15, 20, 30, 60), settings.autoDismissMinutes,
            label = { if (it == 0) "Never" else "$it minutes" },
            onPick = { v -> AppSettings.update { it.copy(autoDismissMinutes = v) } },
            onDismiss = { picker = null },
        )
        "mute" -> ChoiceDialog(
            "Max muted attempts", listOf(1, 2, 3, 5, 0), settings.muteLimit,
            label = { if (it == 0) "Unlimited" else "$it times" },
            onPick = { v -> AppSettings.update { it.copy(muteLimit = v) } },
            onDismiss = { picker = null },
        )
        "timeout" -> ChoiceDialog(
            "Idle timeout", listOf(15, 30, 45, 60, 90), settings.missionTimeoutSeconds,
            label = { "$it seconds" },
            onPick = { v -> AppSettings.update { it.copy(missionTimeoutSeconds = v) } },
            onDismiss = { picker = null },
        )
    }
}

@Composable
fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, color = AppColors.TextPrimary) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onPick(option); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == selected,
                            onClick = { onPick(option); onDismiss() },
                            colors = RadioButtonDefaults.colors(selectedColor = AppColors.Accent, unselectedColor = AppColors.TextDisabled),
                        )
                        Text(label(option), color = AppColors.TextPrimary, fontSize = 17.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = AppColors.TextPrimary, fontWeight = FontWeight.Medium) } },
    )
}

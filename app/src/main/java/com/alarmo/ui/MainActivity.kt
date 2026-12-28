package com.alarmo.ui

import androidx.compose.runtime.collectAsState
import com.alarmo.update.Changelog
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import com.alarmo.ring.RingActivity
import com.alarmo.alarm.RingSession
import android.content.Intent
import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.alarmo.data.Alarm
import com.alarmo.data.AppSettings

/** Screens other than the two tabs. Kept as simple state; no navigation library needed. */
sealed interface Overlay {
    data class EditAlarm(val alarm: Alarm) : Overlay
    data object EditDefaults : Overlay
    data object AdvancedSettings : Overlay
    data object Reliability : Overlay
}

/** Status/navigation bar icons follow the app's own light/dark choice, not the phone's. */
fun applySystemBars(activity: ComponentActivity, dark: Boolean) {
    val clear = android.graphics.Color.TRANSPARENT
    val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
    activity.enableEdgeToEdge(style, style)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isAppInDarkTheme()
            LaunchedEffect(dark) { applySystemBars(this@MainActivity, dark) }
            AlarmoTheme(dark) { AlarmoRoot() }
        }
    }

    // While an alarm is ringing, the app's only job is that alarm: coming back to Alarmo
    // (icon, recents, after home or screen off) jumps straight to the ringing screen,
    // which lives in its own task and could otherwise be left behind.
    override fun onResume() {
        super.onResume()
        if (RingSession.state.value != null) {
            startActivity(Intent(this, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun AlarmoRoot() {
    var tab by rememberSaveable { mutableStateOf(0) }
    var overlay by remember { mutableStateOf<Overlay?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = overlay != null) { overlay = null }

    // "What's new", once after an update (never on a fresh install).
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val seen = AppSettings.state.collectAsState().value.changelogSeen
    var whatsNew by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (preview || seen >= Changelog.latest) return@LaunchedEffect
        val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        if (info == null || info.firstInstallTime == info.lastUpdateTime) {
            AppSettings.update { it.copy(changelogSeen = Changelog.latest) }
        } else {
            whatsNew = true
        }
    }
    if (whatsNew) {
        WhatsNewDialog(Changelog.unseen(seen)) {
            whatsNew = false
            AppSettings.update { it.copy(changelogSeen = Changelog.latest) }
        }
    }

    Box(Modifier.fillMaxSize().appBackground()) {
        when (val o = overlay) {
            is Overlay.EditAlarm -> AlarmEditorScreen(
                initial = o.alarm,
                defaultsMode = false,
                onClose = { overlay = null },
            )
            Overlay.EditDefaults -> AlarmEditorScreen(
                initial = AppSettings.current.defaults,
                defaultsMode = true,
                onClose = { overlay = null },
            )
            Overlay.AdvancedSettings -> AdvancedSettingsScreen(onBack = { overlay = null })
            Overlay.Reliability -> ReliabilityScreen(onBack = { overlay = null })
            null -> Scaffold(
                // Transparent so the theme's background (unicorn silhouettes) shows through.
                containerColor = Color.Transparent,
                bottomBar = { BottomTabs(tab) { tab = it } },
            ) { padding ->
                Box(Modifier.padding(padding)) {
                    if (tab == 0) {
                        AlarmListScreen(
                            onEdit = { overlay = Overlay.EditAlarm(it) },
                            onAdd = { overlay = Overlay.EditAlarm(AppSettings.current.defaults.copy(id = 0, enabled = true, skipAt = null)) },
                            onFixPermissions = { overlay = Overlay.Reliability },
                        )
                    } else {
                        SettingsScreen(
                            onDefaults = { overlay = Overlay.EditDefaults },
                            onAdvanced = { overlay = Overlay.AdvancedSettings },
                            onReliability = { overlay = Overlay.Reliability },
                        )
                    }
                }
            }
        }
    }
}

/** Convenience for screens that only need a plain full-screen column with system bar insets. */
@Composable
fun Modifier.screen(): Modifier = this.fillMaxSize().appBackground().systemBarsPadding()


@Composable
private fun BottomTabs(selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.background(AppColors.Background)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Outline.copy(alpha = 0.5f)))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp)) {
            TabItem("Alarm", if (selected == 0) Icons.Filled.Alarm else Icons.Outlined.Alarm, selected == 0, Modifier.weight(1f)) { onSelect(0) }
            TabItem("Settings", if (selected == 1) Icons.Filled.Settings else Icons.Outlined.Settings, selected == 1, Modifier.weight(1f)) { onSelect(1) }
        }
    }
}

@Composable
private fun TabItem(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val color = if (selected) AppColors.TextPrimary else AppColors.TextSecondary
    Column(
        modifier
            .fillMaxHeight()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, label, tint = color, modifier = Modifier.size(24.dp))
        Text(
            label, color = color, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

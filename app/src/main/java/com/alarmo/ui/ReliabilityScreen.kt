package com.alarmo.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.alarmo.alarm.AlarmScheduler

private data class Check(val title: String, val explain: String, val ok: Boolean, val fix: Intent?)

private fun checks(context: Context): List<Check> {
    val pkg = Uri.parse("package:${context.packageName}")
    val nm = context.getSystemService(NotificationManager::class.java)
    val am = context.getSystemService(AlarmManager::class.java)
    val pm = context.getSystemService(PowerManager::class.java)
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
    return listOf(
        Check(
            "Notifications",
            "Needed to show the alarm screen.",
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        ),
        Check(
            "Exact alarms",
            "Lets alarms ring at the exact minute.",
            Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms(),
            if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg) else null,
        ),
        Check(
            "Full-screen alarm",
            "Shows the alarm over the lock screen instead of only a banner.",
            Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent(),
            if (Build.VERSION.SDK_INT >= 34) Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg) else null,
        ),
        Check(
            "Appear on top",
            "Lets the alarm take over the screen while you're using the phone, instead of only showing a banner.",
            Settings.canDrawOverlays(context),
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg),
        ),
        Check(
            "Battery optimization off",
            "Stops Android from putting Alarmo to sleep. On Samsung, also make sure Alarmo isn't in Settings › Battery › Background usage limits › Sleeping apps.",
            pm.isIgnoringBatteryOptimizations(context.packageName),
            @SuppressLint("BatteryLife") Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg),
        ),
    ).map { if (it.fix == null) it.copy(fix = appDetails) else it }
}

fun reliabilityIssues(context: Context): Int = checks(context).count { !it.ok }

/** Names of the checks that are failing, e.g. ["Full-screen alarm"]. */
fun reliabilityProblems(context: Context): List<String> = checks(context).filter { !it.ok }.map { it.title }

@Composable
fun ReliabilityScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        AlarmScheduler.rescheduleAll(context) // pick up a newly granted exact-alarm permission
        onPauseOrDispose {}
    }
    val items = remember(refresh) { checks(context) }

    Column(Modifier.screen()) {
        TopBar("Permissions", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                "Your alarm isn't ringing?", color = AppColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp,
                modifier = Modifier.padding(start = 6.dp, top = 12.dp),
            )
            Text(
                "Phones can block alarms to save battery. Everything below should show a green check.",
                color = AppColors.TextSecondary, fontSize = 16.sp,
                modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 16.dp),
            )
            items.forEach { check ->
                SectionCard(Modifier.padding(bottom = 12.dp)) {
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (check.ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null,
                            tint = if (check.ok) AppColors.Success else AppColors.Error,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(check.title, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Text(check.explain, color = AppColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
                        }
                        if (!check.ok && check.fix != null) {
                            TextButton(onClick = {
                                runCatching { context.startActivity(check.fix.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }) { Text("Fix", color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
            Text(
                "Alarms use the phone's alarm volume and ring through Do Not Disturb, as long as DND allows alarms (the default).",
                color = AppColors.TextSecondary, fontSize = 14.sp,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 24.dp),
            )
        }
    }
}

package com.alarmo.ring

import com.alarmo.ui.appBackground
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.alarmo.ui.ClockStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmo.alarm.MathProblems
import com.alarmo.data.Alarm
import com.alarmo.data.AppSettings
import com.alarmo.data.MathMission
import com.alarmo.ui.ActionButton
import com.alarmo.ui.AppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun RingScreen(
    alarm: Alarm,
    preview: Boolean,
    muted: Boolean,
    onStartMission: () -> Unit,
    onMissionAbandoned: () -> Unit,
    onDone: () -> Unit,
    onExitPreview: () -> Unit,
    /** Shown as a Snooze button when not null. */
    onSnooze: (() -> Unit)? = null,
) {
    var inMission by remember { mutableStateOf(false) }
    val mission = alarm.mission

    Column(Modifier.fillMaxSize().appBackground()) {
        Box(Modifier.weight(1f)) {
            if (inMission && mission != null) {
                MissionScreen(
                    mission = mission,
                    muted = muted,
                    onBack = { inMission = false; onMissionAbandoned() },
                    onTimeout = { inMission = false; onMissionAbandoned() },
                    onSolved = onDone,
                )
            } else {
                WakeScreen(
                    alarm = alarm,
                    onSnooze = onSnooze,
                    buttonText = if (mission != null) "Start Mission" else "Dismiss",
                    onButton = {
                        if (mission != null) {
                            onStartMission()
                            inMission = true
                        } else {
                            onDone()
                        }
                    },
                )
            }
        }
        if (preview) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(AppColors.CardRaised)
                    .clickable(onClick = onExitPreview)
                    .navigationBarsPadding()
                    .padding(vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Close, null, tint = AppColors.TextPrimary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(10.dp))
                Text("Exit preview", color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("EEEE, MMMM d")
private val clockFormat = DateTimeFormatter.ofPattern("h:mm")

@Composable
private fun WakeScreen(alarm: Alarm, onSnooze: (() -> Unit)?, buttonText: String, onButton: () -> Unit) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }
    Box(Modifier.fillMaxSize().appBackground().statusBarsPadding()) {
        Column(
            Modifier.align(Alignment.Center).offset(y = (-36).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(now.format(dateFormat), color = AppColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(
                now.format(clockFormat), color = AppColors.TextPrimary, style = ClockStyle, fontSize = 108.sp,
                letterSpacing = (-3).sp, modifier = Modifier.padding(top = 4.dp),
            )
            val title = if (alarm.isQuick) "Quick alarm" else alarm.label
            if (title.isNotBlank()) {
                Text(title, color = AppColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            }
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (onSnooze != null) {
                // Snooze and the main button are the same size, so neither is favored.
                ActionButton(
                    "Snooze · ${alarm.snoozeMinutes} min",
                    Modifier.fillMaxWidth().height(72.dp),
                    color = AppColors.CardRaised, textColor = AppColors.TextPrimary,
                    onClick = onSnooze,
                )
                ActionButton(buttonText, Modifier.fillMaxWidth().height(72.dp), onClick = onButton)
            } else {
                ActionButton(buttonText, Modifier.fillMaxWidth(), onClick = onButton)
            }
        }
    }
}

@Composable
private fun MissionScreen(
    mission: MathMission,
    muted: Boolean,
    onBack: () -> Unit,
    onTimeout: () -> Unit,
    onSolved: () -> Unit,
) {
    val timeoutMs = AppSettings.current.missionTimeoutSeconds * 1000L
    var solved by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(MathProblems.generate(mission)) }
    var input by remember { mutableStateOf("") }
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var remaining by remember { mutableFloatStateOf(1f) }
    var feedback by remember { mutableStateOf<Boolean?>(null) } // true = right, false = wrong
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (true) {
            val left = 1f - (System.currentTimeMillis() - lastTouch).toFloat() / timeoutMs
            remaining = left.coerceIn(0f, 1f)
            if (left <= 0f) { onTimeout(); break }
            delay(50)
        }
    }

    fun press(key: String) {
        if (feedback == true) return
        lastTouch = System.currentTimeMillis()
        feedback = null
        when (key) {
            "del" -> input = input.dropLast(1)
            "ok" -> {
                if (input.isEmpty()) return
                if (input.toIntOrNull() == problem.answer) {
                    feedback = true
                    scope.launch {
                        delay(350)
                        solved++
                        if (solved >= mission.count) {
                            onSolved()
                        } else {
                            problem = MathProblems.generate(mission)
                            input = ""
                            feedback = null
                            lastTouch = System.currentTimeMillis()
                        }
                    }
                } else {
                    feedback = false
                    scope.launch {
                        for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x, tween(45))
                        input = ""
                    }
                }
            }
            else -> if (input.length < 4) input += key
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        LinearProgressIndicator(
            progress = { remaining },
            modifier = Modifier.fillMaxWidth().height(3.dp),
            color = AppColors.TextPrimary,
            trackColor = AppColors.Key,
            drawStopIndicator = {},
        )
        Box(Modifier.fillMaxWidth().height(64.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = AppColors.TextPrimary)
            }
            Row(Modifier.align(Alignment.Center)) {
                Text("${(solved + 1).coerceAtMost(mission.count)}", color = AppColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(" / ${mission.count}", color = AppColors.TextSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
            Icon(
                if (muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                if (muted) "Muted" else "Ringing",
                tint = AppColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).size(22.dp),
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(problem.text, color = AppColors.TextPrimary, style = ClockStyle, fontSize = 64.sp, fontWeight = FontWeight.Normal)
            val border = when (feedback) {
                true -> AppColors.Success
                false -> AppColors.Error
                null -> AppColors.TextPrimary
            }
            Box(
                Modifier
                    .padding(top = 20.dp)
                    .offset { IntOffset(shake.value.roundToInt(), 0) }
                    .fillMaxWidth(0.63f)
                    .height(76.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        when (feedback) {
                            true -> AppColors.Success.copy(alpha = 0.14f)
                            false -> AppColors.Error.copy(alpha = 0.12f)
                            null -> AppColors.Card
                        },
                    )
                    .border(1.5.dp, border, RoundedCornerShape(30.dp))
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(input, color = AppColors.TextPrimary, style = ClockStyle, fontSize = 40.sp, fontWeight = FontWeight.Normal)
            }
        }
        Keypad(onKey = ::press)
    }
}

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val rows = listOf(listOf("7", "8", "9"), listOf("4", "5", "6"), listOf("1", "2", "3"), listOf("del", "0", "ok"))
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val bg = when (key) {
                        "ok" -> AppColors.AccentFill
                        "del" -> SolidColor(AppColors.Key)
                        else -> SolidColor(AppColors.CardRaised)
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onKey(key)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (key) {
                            "ok" -> Icon(Icons.Outlined.Check, "Submit", tint = AppColors.OnAction, modifier = Modifier.size(30.dp))
                            "del" -> Icon(Icons.AutoMirrored.Outlined.Backspace, "Delete", tint = AppColors.TextPrimary, modifier = Modifier.size(24.dp))
                            else -> Text(key, color = AppColors.TextPrimary, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

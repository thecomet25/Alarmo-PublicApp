package com.alarmo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CardShape = RoundedCornerShape(22.dp)

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(AppColors.Card)
            .padding(vertical = 4.dp),
        content = content,
    )
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        color = AppColors.TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 20.dp, top = 26.dp, bottom = 8.dp),
    )
}

/**
 * A compact pill switch. On: filled with the foreground color, knob in the background color.
 * Off: a muted track. The knob springs across and the phone ticks on change.
 */
@Composable
fun AlarmoSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val fill = AppColors.AccentFill
    val on by animateFloatAsState(if (checked) 1f else 0f, label = "track")
    val knob by animateColorAsState(if (checked) AppColors.OnAction else AppColors.TextPrimary.copy(alpha = 0.6f), label = "knob")
    val edge = AppColors.TextPrimary.copy(alpha = if (checked) 0f else 0.4f)
    val x by animateDpAsState(if (checked) 22.dp else 4.dp, spring(dampingRatio = 0.7f, stiffness = 700f), label = "x")
    Box(
        Modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .background(fill, alpha = on)
            .border(1.5.dp, edge, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                onCheckedChange(!checked)
            }
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            },
    ) {
        Box(
            Modifier
                .offset(x = if (checked) x else x + 2.dp)
                .align(Alignment.CenterStart)
                .size(if (checked) 24.dp else 20.dp)
                .clip(CircleShape)
                .background(knob),
        )
    }
}

/** A thin-track slider with a small round knob. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmoSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
) {
    val fg = AppColors.Accent
    val fill = AppColors.AccentFill
    val bg = AppColors.Key
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        modifier = modifier.height(32.dp),
        thumb = {
            Box(
                Modifier
                    .size(20.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(fg),
            )
        },
        track = { state ->
            val fraction = ((state.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(bg)) {
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(CircleShape).background(fill))
            }
        },
    )
}

/** A settings row: title, optional subtitle, and either a switch or a value with a chevron. */
@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    value: String? = null,
    valueColor: Color = AppColors.TextSecondary,
    checked: Boolean? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = AppColors.TextPrimary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = AppColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = AppColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        if (checked != null) {
            AlarmoSwitch(checked) { onClick() }
        } else {
            if (!value.isNullOrEmpty()) Text(value, color = valueColor, fontSize = 15.sp)
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                tint = AppColors.TextDisabled, modifier = Modifier.padding(start = 2.dp).size(20.dp),
            )
        }
    }
}

@Composable
fun TopBar(title: String, icon: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) {
            Icon(icon, contentDescription = "Back", tint = AppColors.TextPrimary)
        }
        Text(title, color = AppColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    /** Null paints the accent: its color, or the rainbow. */
    color: Color? = null,
    textColor: Color = AppColors.OnAction,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                when {
                    !enabled -> Modifier.background(AppColors.TextPrimary.copy(alpha = 0.08f))
                    color == null -> Modifier.background(AppColors.AccentFill)
                    else -> Modifier.background(color)
                },
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) textColor else AppColors.TextPrimary.copy(alpha = 0.38f),
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Gap(height: Int) = Spacer(Modifier.height(height.dp))

val Spaced = Arrangement.spacedBy(12.dp)

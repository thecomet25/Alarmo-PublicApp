package com.alarmo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Pick any accent color: drag on the wheel for hue (around) and strength (center = pale),
 * and use the slider for brightness. The sample shows a button in that color.
 */
@Composable
fun ColorWheelDialog(initial: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val start = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) }
    }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2].coerceAtLeast(0.25f)) }
    val color = Color.hsv(hue, sat, value)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.Card,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Custom color", color = AppColors.TextPrimary) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                HueSatWheel(hue, sat, value) { h, s -> hue = h; sat = s }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Brightness", color = AppColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
                    AlarmoSlider(value, { value = it }, valueRange = 0.25f..1f, modifier = Modifier.weight(1f))
                }
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(color),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Sample", color = onColorFor(color), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(color.toArgb()); onDismiss() }) {
                Text("Use color", color = AppColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}

@Composable
private fun HueSatWheel(hue: Float, sat: Float, value: Float, onChange: (Float, Float) -> Unit) {
    fun pick(p: Offset, w: Float, h: Float) {
        val c = Offset(w / 2, h / 2)
        val r = min(w, h) / 2
        val d = p - c
        val angle = (Math.toDegrees(atan2(d.y.toDouble(), d.x.toDouble())).toFloat() + 360f) % 360f
        onChange(angle, (hypot(d.x, d.y) / r).coerceIn(0f, 1f))
    }
    val hues = remember { (0..360 step 30).map { Color.hsv(it.toFloat() % 360f, 1f, 1f) } }
    Canvas(
        Modifier
            .fillMaxWidth(0.82f)
            .aspectRatio(1f)
            .pointerInput(Unit) { detectTapGestures { pick(it, size.width.toFloat(), size.height.toFloat()) } }
            .pointerInput(Unit) {
                detectDragGestures(onDragStart = { pick(it, size.width.toFloat(), size.height.toFloat()) }) { change, _ ->
                    pick(change.position, size.width.toFloat(), size.height.toFloat())
                }
            },
    ) {
        val r = size.minDimension / 2
        drawCircle(Brush.sweepGradient(hues, center), r)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.White.copy(alpha = 0f)), center, r), r)
        drawCircle(Color.Black.copy(alpha = 1f - value), r)
        val rad = Math.toRadians(hue.toDouble())
        val knob = center + Offset((cos(rad) * sat * r).toFloat(), (sin(rad) * sat * r).toFloat())
        drawCircle(Color.hsv(hue, sat, value), 13.dp.toPx(), knob)
        drawCircle(Color.White, 13.dp.toPx(), knob, style = Stroke(3.dp.toPx()))
        drawCircle(Color.Black.copy(alpha = 0.3f), 14.5.dp.toPx(), knob, style = Stroke(1.dp.toPx()))
    }
}

/** Black or white, whichever reads better on [color]. */
fun onColorFor(color: Color): Color {
    val l = 0.2126f * lin(color.red) + 0.7152f * lin(color.green) + 0.0722f * lin(color.blue)
    return if ((l + 0.05f) / 0.05f >= 1.05f / (l + 0.05f)) Color(0xFF0A0A0B) else Color.White
}

private fun lin(c: Float) = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()

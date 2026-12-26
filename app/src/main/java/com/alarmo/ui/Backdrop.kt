package com.alarmo.ui

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/** Where the silhouettes sit: fraction of width/height, size, facing left or right, tilt. */
private data class Spot(val x: Float, val y: Float, val size: Int, val flip: Boolean, val tilt: Float)

// Spaced so no two ever touch, even on a small 360 x 640 dp screen (at least 75 dp apart).
private val spots = listOf(
    Spot(0.80f, 0.07f, 110, false, -8f),
    Spot(0.18f, 0.22f, 95, true, 6f),
    Spot(0.72f, 0.40f, 120, true, -4f),
    Spot(0.20f, 0.58f, 100, false, 8f),
    Spot(0.78f, 0.76f, 105, false, -10f),
    Spot(0.24f, 0.93f, 90, true, 4f),
)

/**
 * The screen background. For the Rainbow unicorn theme it also scatters a few unicorn
 * silhouettes in a see-through white, a hint above the background in dark and light mode,
 * so they read as a texture rather than a picture.
 */
/**
 * An original unicorn head (horn, ear, flowing mane), facing left, in a 100 x 100 box. One
 * closed outline, drawn straight onto the canvas: with a see-through tint, any overlap or
 * scaled-bitmap seam would show.
 */
private val unicorn: Path = PathParser().parsePathString("M43,98 C45,94 47,89 46,82 C45,75 41,70 35,71 C29,72 23,76 17,74 C11,72 11,65 16,61 C26,52 38,42 45,37 L31,6 L52,33 L56,33 L63,26 C61,30 60,33 60,36 C67,34 75,38 77,46 C73,45 70,46 69,48 C77,50 82,57 81,66 C77,63 73,63 71,65 C79,70 82,79 79,88 C76,85 73,84 71,85 C75,90 75,95 73,98 Z").toPath()

@Composable
fun Modifier.appBackground(): Modifier {
    val palette = LocalPalette.current
    val base = this.background(palette.background)
    val shade = palette.silhouette ?: return base
    return base.drawBehind {
        spots.forEach { s ->
            val side = s.size.dp.toPx()
            val mid = Offset(side / 2, side / 2)
            translate(size.width * s.x - side / 2, size.height * s.y - side / 2) {
                rotate(s.tilt, pivot = mid) {
                    scale(if (s.flip) -1f else 1f, 1f, pivot = mid) {
                        scale(side / 100f, side / 100f, pivot = Offset.Zero) {
                            drawPath(unicorn, shade)
                        }
                    }
                }
            }
        }
    }
}

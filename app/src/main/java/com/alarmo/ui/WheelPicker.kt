package com.alarmo.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * A rolling number wheel showing three rows, the middle one selected.
 * With [loop] the list wraps around (59 -> 00), like a physical dial.
 *
 * [onSelected] fires live, each time a new number reaches the middle (not only when the wheel
 * stops), with that index and how many times the list wrapped since the last call: +1 for
 * 59 -> 00, -1 for 00 -> 59, so callers can carry into the next wheel straight away. Moves
 * made by the app itself (following [selectedIndex]) are not reported.
 */
@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelected: (index: Int, wraps: Int) -> Unit,
    modifier: Modifier = Modifier,
    loop: Boolean = true,
    itemHeight: Dp = 64.dp,
    width: Dp = 90.dp,
    fontSize: TextUnit = 44.sp,
) {
    val count = items.size
    val total = if (loop) count * 1000 else count
    val base = if (loop) (total / 2) - ((total / 2) % count) else 0
    val state = rememberLazyListState(initialFirstVisibleItemIndex = base + selectedIndex)
    val itemPx = with(LocalDensity.current) { itemHeight.toPx() }
    val latestOnSelected by rememberUpdatedState(onSelected)

    val centered by remember {
        derivedStateOf {
            val offset = state.firstVisibleItemScrollOffset
            state.firstVisibleItemIndex + if (offset > itemPx / 2) 1 else 0
        }
    }

    // Raw position last seen, to count wraps; and how many app-driven moves are running
    // (a counter, since a new move can start before a cancelled one has cleaned up).
    val tracker = remember { object { var lastRaw = base + selectedIndex; var ownMoves = 0 } }

    // Wraps are counted from the last position we accounted for, so nothing is lost if an
    // update is skipped; only the user's own scrolling is ever reported.
    fun report(index: Int) {
        if (index == tracker.lastRaw) return
        val wraps = index / count - tracker.lastRaw / count
        tracker.lastRaw = index
        latestOnSelected(index % count, wraps)
    }

    LaunchedEffect(state) {
        snapshotFlow { centered }.collect { index ->
            // Updates can arrive a frame late; only trust them while the user is scrolling.
            if (state.isScrollInProgress && tracker.ownMoves == 0) report(index)
        }
    }

    // The final resting place of every user scroll, read directly rather than through the
    // (possibly late) flow above. The list always ends a drag with a fling, even a slow one.
    val snap = rememberSnapFlingBehavior(state)
    val fling = remember(snap) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val scope = this
                try {
                    return with(snap) { scope.performFling(initialVelocity) }
                } finally {
                    if (tracker.ownMoves == 0) report(centered)
                }
            }
        }
    }

    // Follow outside changes (e.g. AM/PM wheel when hours wrap) without fighting the user.
    LaunchedEffect(selectedIndex) {
        // Leave it alone while the user is dragging it; a move of our own may be retargeted.
        val userScrolling = state.isScrollInProgress && tracker.ownMoves == 0
        if (!userScrolling && centered % count != selectedIndex) {
            val current = centered
            val target = if (loop) {
                // Go the short way around the dial.
                val delta = ((selectedIndex - current % count) + count) % count
                current + if (delta > count / 2) delta - count else delta
            } else {
                // A plain list (AM/PM): just go to the item. The "short way around" math above
                // would turn PM -> AM into one step forward, past the end of the list.
                selectedIndex
            }.coerceIn(0, total - 1)
            tracker.ownMoves++
            try {
                // Short and quick, so a carried hour visibly ticks over while you're still scrolling.
                val px = (target - state.firstVisibleItemIndex) * itemPx - state.firstVisibleItemScrollOffset
                state.animateScrollBy(px, tween(durationMillis = 160, easing = FastOutSlowInEasing))
            } finally {
                tracker.lastRaw = centered
                tracker.ownMoves--
            }
        }
    }

    Box(modifier.width(width).height(itemHeight * 3), contentAlignment = Alignment.Center) {
        LazyColumn(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(total) { index ->
                val distance = abs(index - centered)
                Box(Modifier.height(itemHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        items[index % count],
                        style = ClockStyle,
                        fontSize = fontSize,
                        fontWeight = if (distance == 0) FontWeight.Normal else FontWeight.Light,
                        color = if (distance == 0) AppColors.TextPrimary else AppColors.TextSecondary,
                        modifier = Modifier.graphicsLayer { alpha = if (distance == 0) 1f else 0.5f },
                    )
                }
            }
        }
    }
}

package com.continuity.mahabharata.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/** Observe after children. Never steal a button press, long press or a vertical scroll. */
fun Modifier.readingGestures(
    key: Any,
    toggle: () -> Unit,
    turn: ((Int) -> Unit)? = null,
) = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val slop = viewConfiguration.touchSlop
        var moved = false
        do {
            val change = awaitPointerEvent(PointerEventPass.Final).changes.singleOrNull()
                ?: return@awaitEachGesture
            if (change.id != down.id || change.isConsumed) return@awaitEachGesture
            val delta = change.position - down.position
            moved = moved || delta.getDistance() > slop
            if (!change.pressed) {
                val elapsed = change.uptimeMillis - down.uptimeMillis
                when {
                    !moved && elapsed < viewConfiguration.longPressTimeoutMillis -> toggle()
                    abs(delta.x) > size.width * .16f && abs(delta.x) > abs(delta.y) * 2 ->
                        turn?.invoke(if (delta.x < 0) 1 else -1)
                }
            }
        } while (change.pressed)
    }
}

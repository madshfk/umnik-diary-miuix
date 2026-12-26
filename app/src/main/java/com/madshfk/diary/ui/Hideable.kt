package com.madshfk.diary.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs

/**
 * Vertical drag detector that watches pointers in the Initial pass.
 *
 * Children still receive taps as usual, but once the finger moves vertically past the
 * touch slop the drag is consumed before a child (for example a dock tab or the date
 * strip) can treat the same gesture as a click or horizontal scrub.
 */
fun Modifier.verticalDragAnywhere(
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit = onDragEnd
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var dragging = false
        var lastY = down.position.y
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (dragging) {
                        change.consume()
                        onDragEnd()
                    }
                    break
                }
                if (!dragging) {
                    val total = change.position.y - down.position.y
                    if (abs(total) > viewConfiguration.touchSlop) {
                        dragging = true
                        lastY = down.position.y
                        onDragStart()
                    } else {
                        continue
                    }
                }
                val delta = change.position.y - lastY
                lastY = change.position.y
                change.consume()
                onDrag(delta)
            }
        } catch (t: Throwable) {
            if (dragging) onDragCancel()
            throw t
        }
    }
}

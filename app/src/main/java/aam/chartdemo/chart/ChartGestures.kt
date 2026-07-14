package aam.chartdemo.chart

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Только скролл + инерция (draggable). Простейший случай — без зума и тапа.
 */
@Composable
fun Modifier.scrollFling(camera: Camera): Modifier {
    val decay = rememberSplineBasedDecay<Float>()
    val state = rememberDraggableState { delta -> camera.scrollBy(delta) }
    return draggable(
        state,
        Orientation.Horizontal,
        onDragStopped = { velocity ->
            AnimationState(camera.translateX, velocity)
                .animateDecay(decay) { camera.scrollTo(value) }
        },
    )
}

/**
 * Всё вместе: скролл + зум двумя пальцами + инерция + тап.
 * Отличаем перетаскивание от тапа порогом touchSlop.
 */
@Composable
fun Modifier.chartGestures(camera: Camera, onTap: (Float) -> Unit = {}): Modifier {
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Float>()
    return pointerInput(camera) {
        var fling: Job? = null
        awaitEachGesture {
            val down = awaitFirstDown()
            fling?.cancel()
            val velocity = VelocityTracker()
            var panned = Offset.Zero
            var dragging = false
            do {
                val event = awaitPointerEvent()
                val pan = event.calculatePan()
                panned += pan
                velocity.addPosition(event.changes[0].uptimeMillis, panned)
                if (!dragging) dragging = event.changes.size > 1 ||
                    panned.getDistance() > viewConfiguration.touchSlop
                if (dragging) {
                    camera.scrollBy(pan.x)
                    camera.zoomBy(event.calculateZoom(), event.calculateCentroid().x)
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
            if (dragging) {
                fling = scope.launch {
                    AnimationState(camera.translateX, velocity.calculateVelocity().x)
                        .animateDecay(decay) { camera.scrollTo(value) }
                }
            } else {
                onTap(down.position.x)
            }
        }
    }
}

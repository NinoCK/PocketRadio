package io.github.ninock.pocketradio.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ninock.pocketradio.data.Station
import io.github.ninock.pocketradio.data.Stations
import io.github.ninock.pocketradio.data.nearestStation
import kotlinx.coroutines.launch

private const val LOW = 87f
private const val HIGH = 108.5f
private val Labels = 88..108 step 4

/**
 * The FM dial of an old radio. Its needle springs to the playing [station]; dragging it tunes, snapping to the nearest
 * station when let go, and a tap jumps to the station there. [onTuning] gets the station under the finger (null when
 * the finger is up). Screen readers skip it: the previous and next buttons do the same.
 */
@Composable
fun TuningDial(station: Station, onTuning: (Station?) -> Unit, onTuned: (Station) -> Unit, height: Dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val needle = remember { Animatable(station.mhz) }
    var dragging by remember { mutableStateOf(false) }
    val current by rememberUpdatedState(station)
    val tuning by rememberUpdatedState(onTuning)
    val tuned by rememberUpdatedState(onTuned)

    LaunchedEffect(station, dragging) { if (!dragging) needle.animateTo(station.mhz, spring) }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics {}
            .pointerInput(Unit) {
                detectTapGestures { at -> tuned(nearestStation(mhzAt(at.x, size.width.toFloat()))) }
            }
            .pointerInput(Unit) {
                var under = current
                fun finish(play: Boolean) {
                    dragging = false
                    tuning(null)
                    if (play) tuned(under)
                }
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; under = current },
                    onDragEnd = { finish(play = true) },
                    onDragCancel = { finish(play = false) },
                ) { change, _ ->
                    change.consume()
                    val mhz = mhzAt(change.position.x, size.width.toFloat())
                    scope.launch { needle.snapTo(mhz) }
                    val nearest = nearestStation(mhz)
                    if (nearest != under) {
                        under = nearest
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    tuning(under)
                }
            },
    ) {
        fun x(mhz: Float) = (mhz - LOW) / (HIGH - LOW) * size.width
        val scaleHeight = size.height - 22.dp.toPx()
        for (mhz in 88..108) {
            val long = mhz in Labels
            drawLine(
                color = if (long) scheme.outline else scheme.outlineVariant,
                start = Offset(x(mhz.toFloat()), scaleHeight - (if (long) 20 else 12).dp.toPx()),
                end = Offset(x(mhz.toFloat()), scaleHeight),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            if (long) {
                val label = measurer.measure(mhz.toString(), labelStyle)
                drawText(label, topLeft = Offset(x(mhz.toFloat()) - label.size.width / 2f, size.height - label.size.height))
            }
        }
        for (other in Stations) drawCircle(scheme.primary, radius = 2.5.dp.toPx(), center = Offset(x(other.mhz), 5.dp.toPx()))
        val width = 6.dp.toPx()
        drawRoundRect(
            color = scheme.tertiary,
            topLeft = Offset(x(needle.value) - width / 2, 0f),
            size = Size(width, scaleHeight),
            cornerRadius = CornerRadius(width / 2),
        )
    }
}

private fun mhzAt(x: Float, width: Float): Float = (LOW + x / width * (HIGH - LOW)).coerceIn(87.5f, 108f)

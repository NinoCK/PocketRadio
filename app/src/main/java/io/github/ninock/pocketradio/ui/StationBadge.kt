package io.github.ninock.pocketradio.ui

import android.graphics.Path
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import io.github.ninock.pocketradio.data.Genre
import io.github.ninock.pocketradio.data.Station

/** Each kind of station has its own shape and colour, so a list row says what it is before it is read. */
private val Genre.shape: RoundedPolygon
    get() = when (this) {
        Genre.GREEK -> MaterialShapes.Cookie9Sided
        Genre.INTERNATIONAL -> MaterialShapes.Clover8Leaf
        Genre.TALK -> MaterialShapes.Cookie4Sided
    }

@Composable
fun Genre.container(): Color = when (this) {
    Genre.GREEK -> MaterialTheme.colorScheme.primaryContainer
    Genre.INTERNATIONAL -> MaterialTheme.colorScheme.tertiaryContainer
    Genre.TALK -> MaterialTheme.colorScheme.secondaryContainer
}

@Composable
fun Genre.onContainer(): Color = when (this) {
    Genre.GREEK -> MaterialTheme.colorScheme.onPrimaryContainer
    Genre.INTERNATIONAL -> MaterialTheme.colorScheme.onTertiaryContainer
    Genre.TALK -> MaterialTheme.colorScheme.onSecondaryContainer
}

/**
 * A station's frequency in its kind's shape. The chosen station's badge morphs into a sun, and turns slowly while it
 * plays (it stays still when the phone's animations are off).
 */
@Composable
fun StationBadge(station: Station, active: Boolean, playing: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (active) scheme.primary else station.genre.container(), MaterialTheme.motionScheme.defaultEffectsSpec())
    val content by animateColorAsState(if (active) scheme.onPrimary else station.genre.onContainer(), MaterialTheme.motionScheme.defaultEffectsSpec())
    val morph = remember(station.genre) { Morph(station.genre.shape, MaterialShapes.Sunny) }
    val path = remember { Path() }
    val progress by animateFloatAsState(if (active) 1f else 0f, MaterialTheme.motionScheme.slowSpatialSpec())
    val turn = if (playing) {
        rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(16_000, easing = LinearEasing)))
    } else {
        null
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .drawBehind {
                morph.toPath(progress, path)
                withTransform({
                    turn?.let { rotate(it.value) }
                    scale(this@drawBehind.size.width, this@drawBehind.size.height, pivot = Offset.Zero)
                }) { drawPath(path.asComposePath(), container) }
            },
    ) {
        Text(
            text = station.fm,
            color = content,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            // Sized to the badge, not by the phone's text size: at the largest one the digits would be cut off.
            autoSize = with(LocalDensity.current) {
                TextAutoSize.StepBased(minFontSize = 10.dp.toSp(), maxFontSize = (size * 0.38f).toSp(), stepSize = 1.dp.toSp())
            },
            modifier = Modifier.padding(horizontal = size * 0.16f),
        )
    }
}

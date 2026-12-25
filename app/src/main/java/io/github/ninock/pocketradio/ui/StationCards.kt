package io.github.ninock.pocketradio.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ninock.pocketradio.R
import io.github.ninock.pocketradio.data.Station

/** A corner that springs: tighter while pressed, rounder when the station is the chosen one. */
@Composable
private fun springyShape(interaction: MutableInteractionSource, active: Boolean): Shape {
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 12.dp else if (active) 44.dp else 28.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    return RoundedCornerShape(corner.coerceAtLeast(0.dp))
}

/** A pinned station: a large tile whose frequency can be read at arm's length. */
@Composable
fun PinnedTile(station: Station, active: Boolean, status: Status, onPlay: () -> Unit, onUnpin: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(if (active) scheme.primary else station.genre.container(), effects)
    val content by animateColorAsState(if (active) scheme.onPrimary else station.genre.onContainer(), effects)
    Surface(
        onClick = onPlay,
        shape = springyShape(interaction, active),
        color = container,
        contentColor = content,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().semantics { selected = active },
    ) {
        Box {
            Column(
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.heightIn(min = 148.dp).padding(start = 20.dp, end = 16.dp, top = 56.dp, bottom = 18.dp),
            ) {
                Text(
                    text = station.fm,
                    style = MaterialTheme.typography.displaySmallEmphasized,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 46.sp, stepSize = 1.sp),
                )
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Beside the pin, in space every tile has, so a tile never changes size when it starts to play.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 6.dp)) {
                Box(Modifier.weight(1f)) { if (active) StatusLabel(status, content) }
                PinButton(station, pinned = true, onToggle = onUnpin, tint = content)
            }
        }
    }
}

/** A station of the list: its badge, its name, and the pin that moves it to the top. */
@Composable
fun StationRow(station: Station, active: Boolean, status: Status, onPlay: () -> Unit, onPin: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        if (active) scheme.primaryContainer else scheme.surfaceContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
    Surface(
        onClick = onPlay,
        shape = springyShape(interaction, active),
        color = container,
        contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().semantics { selected = active },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.heightIn(min = 88.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            StationBadge(station, active, playing = active && status == Status.PLAYING, size = 72.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (active) StatusLabel(status, scheme.onPrimaryContainer)
            }
            PinButton(station, pinned = false, onToggle = onPin, tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant)
        }
    }
}

/** How the chosen station is doing, in words: colour alone never says it. */
@Composable
private fun StatusLabel(status: Status, color: Color) {
    val text = when (status) {
        Status.PLAYING -> R.string.status_playing
        Status.CONNECTING, Status.RETRYING -> R.string.status_connecting
        else -> return
    }
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        color = color,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 16.sp, stepSize = 0.5.sp),
    )
}

@Composable
private fun PinButton(station: Station, pinned: Boolean, onToggle: () -> Unit, tint: Color, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    IconToggleButton(
        checked = pinned,
        onCheckedChange = {
            haptics.performHapticFeedback(if (pinned) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
            onToggle()
        },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = IconButtonDefaults.iconToggleButtonColors(contentColor = tint, checkedContentColor = tint),
        modifier = modifier.size(56.dp),
    ) {
        Icon(
            painter = painterResource(if (pinned) R.drawable.ic_push_pin else R.drawable.ic_push_pin_outline),
            contentDescription = stringResource(if (pinned) R.string.unpin else R.string.pin, station.name),
            modifier = Modifier.size(28.dp),
        )
    }
}

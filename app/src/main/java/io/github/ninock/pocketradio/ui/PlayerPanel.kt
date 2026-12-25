package io.github.ninock.pocketradio.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonShapes
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ninock.pocketradio.R
import io.github.ninock.pocketradio.data.Station

/** What is on, the tuning dial (where there is room for it) and three big buttons. */
@Composable
fun PlayerPanel(state: RadioState, radio: RadioViewModel, showDial: Boolean, modifier: Modifier = Modifier) {
    var tuning by remember { mutableStateOf<Station?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = modifier) {
        NowPlaying(state, tuning)
        if (showDial) TuningDial(state.station, onTuning = { tuning = it }, onTuned = radio::play, height = 64.dp)
        Controls(state, radio)
    }
}

@Composable
private fun NowPlaying(state: RadioState, tuning: Station?) {
    val shown = tuning ?: state.station
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(92.dp)) {
            if (tuning == null && (state.status == Status.CONNECTING || state.status == Status.RETRYING)) {
                LoadingIndicator(Modifier.size(92.dp))
            } else {
                StationBadge(shown, active = true, playing = tuning == null && state.status == Status.PLAYING, size = 92.dp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = statusText(state, tuning != null),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = if (state.status == Status.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            // A station higher on the dial comes in from the right, a lower one from the left.
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    val side = if (targetState.mhz >= initialState.mhz) 1 else -1
                    (slideInHorizontally(spatial) { side * it / 3 } + fadeIn(effects)) togetherWith
                        (slideOutHorizontally(spatial) { -side * it / 3 } + fadeOut(effects)) using SizeTransform(clip = false)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { station ->
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 30.sp, stepSize = 1.sp),
                )
            }
            Text(
                text = if (tuning != null) "" else detailText(state),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun statusText(state: RadioState, tuning: Boolean): String = stringResource(
    when {
        tuning -> R.string.status_tuning
        state.status == Status.PLAYING -> R.string.status_playing
        state.offline -> R.string.status_offline
        state.status == Status.CONNECTING -> R.string.status_connecting
        state.status == Status.RETRYING -> R.string.status_retrying
        state.status == Status.FAILED -> R.string.status_failed
        else -> R.string.status_paused
    },
)

@Composable
private fun detailText(state: RadioState): String = when {
    state.offline -> stringResource(R.string.detail_offline)
    state.status == Status.FAILED -> stringResource(R.string.detail_failed)
    state.status == Status.PLAYING && state.song != null -> state.song
    state.status == Status.IDLE -> stringResource(R.string.detail_paused)
    else -> state.station.fmLabel
}

@Composable
private fun Controls(state: RadioState, radio: RadioViewModel) {
    val haptics = LocalHapticFeedback.current
    val sources = remember { List(3) { MutableInteractionSource() } }
    val side = IconButtonShapes(shape = RoundedCornerShape(32.dp), pressedShape = RoundedCornerShape(16.dp))
    val playLabel = stringResource(if (state.wantsPlay) R.string.pause else R.string.play)
    val toggle = {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        radio.playOrPause()
    }
    ButtonGroup(overflowIndicator = {}, modifier = Modifier.fillMaxWidth()) {
        customItem(
            buttonGroupContent = {
                FilledTonalIconButton(
                    onClick = radio::previous,
                    shapes = side,
                    interactionSource = sources[0],
                    modifier = Modifier.weight(1f).animateWidth(sources[0]).height(88.dp),
                ) { Icon(painterResource(R.drawable.ic_skip_previous), stringResource(R.string.previous), Modifier.size(48.dp)) }
            },
            menuContent = {},
        )
        customItem(
            buttonGroupContent = {
                FilledIconToggleButton(
                    checked = state.wantsPlay,
                    onCheckedChange = { toggle() },
                    shapes = IconToggleButtonShapes(
                        shape = RoundedCornerShape(44.dp),
                        pressedShape = RoundedCornerShape(16.dp),
                        checkedShape = RoundedCornerShape(26.dp),
                    ),
                    colors = IconButtonDefaults.filledIconToggleButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        checkedContainerColor = MaterialTheme.colorScheme.primary,
                        checkedContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    interactionSource = sources[1],
                    modifier = Modifier
                        .weight(1.6f)
                        .animateWidth(sources[1])
                        .height(88.dp)
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = playLabel
                            onClick { toggle(); true }
                        },
                ) {
                    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
                    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    AnimatedContent(
                        targetState = state.wantsPlay,
                        transitionSpec = {
                            (scaleIn(spatial, initialScale = 0.4f) + fadeIn(effects)) togetherWith (scaleOut(spatial, targetScale = 0.4f) + fadeOut(effects))
                        },
                    ) { pause ->
                        Icon(painterResource(if (pause) R.drawable.ic_pause else R.drawable.ic_play), null, Modifier.size(56.dp))
                    }
                }
            },
            menuContent = {},
        )
        customItem(
            buttonGroupContent = {
                FilledTonalIconButton(
                    onClick = radio::next,
                    shapes = side,
                    interactionSource = sources[2],
                    modifier = Modifier.weight(1f).animateWidth(sources[2]).height(88.dp),
                ) { Icon(painterResource(R.drawable.ic_skip_next), stringResource(R.string.next), Modifier.size(48.dp)) }
            },
            menuContent = {},
        )
    }
}

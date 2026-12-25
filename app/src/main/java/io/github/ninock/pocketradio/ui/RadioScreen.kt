package io.github.ninock.pocketradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ninock.pocketradio.R
import io.github.ninock.pocketradio.data.Genre
import io.github.ninock.pocketradio.data.Station
import io.github.ninock.pocketradio.data.stationOrder
import kotlinx.coroutines.launch

private val PanelCorner = 40.dp

/** Draws [extra] further down than the space taken, so the list shows behind the panel's rounded corners. */
private fun Modifier.extendDown(extra: Dp): Modifier = layout { measurable, constraints ->
    val height = constraints.maxHeight
    val placeable = measurable.measure(constraints.copy(minHeight = height + extra.roundToPx(), maxHeight = height + extra.roundToPx()))
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/** The whole app: the stations, pinned ones first, and the player, which never leaves the screen. */
@Composable
fun RadioScreen(radio: RadioViewModel) {
    val state = radio.state
    val pins by radio.pins.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    fun togglePin(station: Station) {
        val before = pins
        radio.togglePin(station)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val message = if (station.id in before) R.string.unpinned else R.string.pinned
            val result = snackbar.showSnackbar(
                message = resources.getString(message, station.name),
                actionLabel = resources.getString(R.string.undo),
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) radio.restorePins(before)
        }
    }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints {
            val width = maxWidth
            val height = maxHeight
            val largeText = LocalDensity.current.fontScale > 1.3f
            val panelColor = MaterialTheme.colorScheme.surfaceContainerHigh
            val list: @Composable (Modifier, Dp) -> Unit = { modifier, bottomOverlap ->
                Box(modifier) {
                    StationList(state, pins, if (largeText && width < 480.dp) 1 else 2, bottomOverlap, onPlay = radio::play, onPin = ::togglePin)
                    // Keeps the clock and the battery readable while stations scroll under them.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.safeDrawing)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
                    )
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomOverlap)) { PinMessage(it) }
                }
            }
            if (width > height && width >= 600.dp) {
                Row {
                    list(Modifier.weight(1f).fillMaxHeight(), 0.dp)
                    Surface(color = panelColor, shape = RoundedCornerShape(topStart = PanelCorner, bottomStart = PanelCorner)) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width((width * 0.46f).coerceAtMost(440.dp))
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                                .verticalScroll(rememberScrollState()),
                        ) {
                            PlayerPanel(state, radio, showDial = true, Modifier.padding(20.dp))
                        }
                    }
                }
            } else {
                Column {
                    list(Modifier.weight(1f).fillMaxWidth().extendDown(PanelCorner), PanelCorner)
                    Surface(color = panelColor, shape = RoundedCornerShape(topStart = PanelCorner, topEnd = PanelCorner)) {
                        PlayerPanel(
                            state = state,
                            radio = radio,
                            showDial = height >= 700.dp && !largeText,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Says what happened to a pin, in large text, with a button that takes it back. */
@Composable
private fun PinMessage(data: SnackbarData) {
    Snackbar(
        shape = RoundedCornerShape(28.dp),
        action = {
            TextButton(onClick = data::performAction, colors = ButtonDefaults.textButtonColors(contentColor = SnackbarDefaults.actionContentColor)) {
                Text(data.visuals.actionLabel.orEmpty(), style = MaterialTheme.typography.titleMediumEmphasized)
            }
        },
        modifier = Modifier.padding(12.dp),
    ) { Text(data.visuals.message, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun StationList(
    state: RadioState,
    pins: List<String>,
    columns: Int,
    bottomOverlap: Dp,
    onPlay: (Station) -> Unit,
    onPin: (Station) -> Unit,
) {
    val order = remember(pins) { stationOrder(pins) }
    val pinned = order.take(pins.size)
    val rest = order.drop(pins.size)
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues()
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = insets.calculateTopPadding() + 12.dp, bottom = 20.dp + bottomOverlap),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        header("pinned", R.string.section_pinned)
        if (pinned.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.pins_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.animateItem().padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        }
        items(pinned, key = { it.id }, contentType = { "tile" }) { station ->
            PinnedTile(
                station = station,
                active = station == state.station && state.wantsPlay,
                status = state.status,
                onPlay = { onPlay(station) },
                onUnpin = { onPin(station) },
                modifier = Modifier.animateItem(),
            )
        }
        for (genre in Genre.entries) {
            val stations = rest.filter { it.genre == genre }
            if (stations.isEmpty()) continue
            header(genre.name, genre.title)
            items(stations, key = { it.id }, span = { GridItemSpan(maxLineSpan) }, contentType = { "row" }) { station ->
                StationRow(
                    station = station,
                    active = station == state.station && state.wantsPlay,
                    status = state.status,
                    onPlay = { onPlay(station) },
                    onPin = { onPin(station) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

private val Genre.title: Int
    get() = when (this) {
        Genre.GREEK -> R.string.section_greek
        Genre.INTERNATIONAL -> R.string.section_international
        Genre.TALK -> R.string.section_talk
    }

private fun LazyGridScope.header(key: String, title: Int) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            modifier = Modifier.animateItem().padding(start = 8.dp, top = 14.dp, bottom = 4.dp).semantics { heading() },
        )
    }
}

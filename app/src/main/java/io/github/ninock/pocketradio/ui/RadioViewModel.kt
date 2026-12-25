package io.github.ninock.pocketradio.ui

import android.app.Application
import android.content.ComponentName
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.ninock.pocketradio.data.Station
import io.github.ninock.pocketradio.data.StationStore
import io.github.ninock.pocketradio.data.stationById
import io.github.ninock.pocketradio.playback.RadioService
import io.github.ninock.pocketradio.playback.isOnline

enum class Status { IDLE, CONNECTING, PLAYING, RETRYING, FAILED }

/** What the screen shows of the player: the chosen [station], how it is doing, and the [song] when the station names it. */
data class RadioState(
    val station: Station,
    val status: Status = Status.IDLE,
    val song: String? = null,
    val offline: Boolean = false,
) {
    /** Playing, or trying to: the big button pauses. */
    val wantsPlay: Boolean get() = status == Status.CONNECTING || status == Status.PLAYING || status == Status.RETRYING
}

class RadioViewModel(app: Application) : AndroidViewModel(app) {

    private val store = StationStore.get(app)
    val pins = store.pins

    var state by mutableStateOf(RadioState(store.last))
        private set

    /** The current try has failed at least once: shown until sound comes back or the station changes. */
    private var trouble = false

    private val controller = MediaController.Builder(app, SessionToken(app, ComponentName(app, RadioService::class.java))).buildAsync()

    init {
        withController { player ->
            player.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = refresh(player)
            })
            refresh(player)
        }
    }

    /** Plays [station]; one that is already playing just goes on, so a second tap never stops the music. */
    fun play(station: Station) = withController { player ->
        val index = (0 until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == station.id }
            ?: return@withController
        if (index != player.currentMediaItemIndex) player.seekTo(index, C.TIME_UNSET)
        player.play()
    }

    fun playOrPause() = withController { player ->
        if (player.playWhenReady) player.pause() else player.play()
    }

    fun next() = withController { player ->
        player.seekToNextMediaItem()
        player.play()
    }

    fun previous() = withController { player ->
        player.seekToPreviousMediaItem()
        player.play()
    }

    fun togglePin(station: Station) = store.togglePin(station.id)

    fun restorePins(ids: List<String>) = store.setPins(ids)

    private fun refresh(player: Player) {
        val station = stationById(player.currentMediaItem?.mediaId) ?: return
        if (station != state.station || player.playbackState == Player.STATE_READY) trouble = false
        if (player.playerError != null) trouble = true
        val status = when {
            player.isPlaying -> Status.PLAYING
            player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE -> Status.IDLE
            player.playWhenReady -> if (trouble) Status.RETRYING else Status.CONNECTING
            trouble -> Status.FAILED
            else -> Status.IDLE
        }
        state = RadioState(
            station = station,
            status = status,
            song = player.mediaMetadata.artist?.toString()?.takeIf { it != station.fmLabel },
            offline = trouble && !getApplication<Application>().isOnline(),
        )
    }

    private fun withController(block: (MediaController) -> Unit) {
        controller.addListener(
            { if (!controller.isCancelled) block(controller.get()) },
            ContextCompat.getMainExecutor(getApplication()),
        )
    }

    override fun onCleared() = MediaController.releaseFuture(controller)
}

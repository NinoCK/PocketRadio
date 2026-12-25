package io.github.ninock.pocketradio.playback

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import io.github.ninock.pocketradio.MainActivity
import io.github.ninock.pocketradio.data.Station
import io.github.ninock.pocketradio.data.StationStore
import io.github.ninock.pocketradio.data.stationById
import io.github.ninock.pocketradio.data.stationOrder
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays the radio, also with the screen off or the app closed. Its playlist is every station, in the order of the
 * screen, so previous and next work the same from the app, the notification, the lock screen, headphones and a car.
 */
class RadioService : MediaSessionService() {

    private val scope = MainScope()
    private lateinit var store: StationStore
    private lateinit var player: ExoPlayer
    private var session: MediaSession? = null

    private var attempts = 0
    private var retry: Job? = null
    private var settled: Job? = null

    override fun onCreate() {
        super.onCreate()
        store = StationStore.get(this)
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent("PocketRadio")
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(10_000)
        // Retries are this service's alone (see reconnect): the library's own, inside each of them, would only add to the wait.
        val source = ProgressiveMediaSource.Factory(http).setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(0))
        player = ExoPlayer.Builder(this, source)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            // "Previous" is always the previous station: a live stream has no beginning to go back to.
            .setMaxSeekToPreviousPositionMs(Long.MAX_VALUE)
            .build()
        player.repeatMode = Player.REPEAT_MODE_ALL
        // A stream that ends has dropped: it is reconnected (see the listener), never followed by the next station.
        player.pauseAtEndOfMediaItems = true
        player.addListener(listener)

        val order = stationOrder(store.pins.value)
        player.setMediaItems(order.map { it.mediaItem() }, order.indexOf(store.last), C.TIME_UNSET)
        decorateCurrent(song = null)

        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, LivePlayer(player)).setSessionActivity(openApp).build()

        scope.launch { store.pins.collect(::reorder) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        session?.release()
        session = null
        player.release()
        super.onDestroy()
    }

    /** Puts the playlist in the screen's order after a pin changed, without interrupting what plays. */
    private fun reorder(pins: List<String>) {
        stationOrder(pins).forEachIndexed { to, station ->
            val from = (to until player.mediaItemCount).first { player.getMediaItemAt(it).mediaId == station.id }
            if (from != to) player.moveMediaItem(from, to)
        }
    }

    /** Names the [song] (or, without one, the frequency) under the current station, with its picture. */
    private fun decorateCurrent(song: String?) {
        val item = player.currentMediaItem ?: return
        val station = stationById(item.mediaId) ?: return
        player.replaceMediaItem(player.currentMediaItemIndex, station.mediaItem(song, withArt = true))
    }

    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return
            stationById(mediaItem?.mediaId)?.let { store.last = it }
            retry?.cancel()
            attempts = 0
            decorateCurrent(song = null)
            if (player.playWhenReady && player.playbackState == Player.STATE_IDLE) player.prepare()
        }

        override fun onMetadata(metadata: Metadata) {
            for (i in 0 until metadata.length()) {
                (metadata[i] as? IcyInfo)?.let { decorateCurrent(songFrom(it.rawMetadata)) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            if (player.playWhenReady) reconnect()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            when {
                playWhenReady -> Unit
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> {
                    // Still wanted: only the stream ended. The player waits, not paused, until it is reconnected.
                    player.stop()
                    player.play()
                    reconnect()
                }
                else -> retry?.cancel()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            settled?.cancel()
            // Only a station that holds for a while counts as back; one that keeps dropping runs out of tries.
            if (isPlaying) settled = scope.launch { delay(10_000); attempts = 0 }
        }
    }

    private fun reconnect() {
        val wait = retryDelayMs(attempts++, isOnline())
        retry?.cancel()
        if (wait == null) {
            attempts = 0
            player.pause()
            return
        }
        retry = scope.launch {
            delay(wait)
            player.seekToDefaultPosition()
            player.prepare()
        }
    }
}

private fun Station.mediaItem(song: String? = null, withArt: Boolean = false): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(url)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(name)
            .setArtist(song ?: fmLabel)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .apply { if (withArt) setArtworkData(RadioArtwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
            .build(),
    )
    .build()

/** The player as the session sees it: play always joins the broadcast live, never where the pause left the buffer. */
private class LivePlayer(player: Player) : ForwardingPlayer(player) {
    override fun play() {
        joinLive()
        super.play()
    }

    override fun setPlayWhenReady(playWhenReady: Boolean) {
        if (playWhenReady) joinLive()
        super.setPlayWhenReady(playWhenReady)
    }

    private fun joinLive() {
        if (!playWhenReady && playbackState != STATE_IDLE) {
            stop()
            seekToDefaultPosition()
        }
        if (playbackState == STATE_IDLE) prepare()
    }
}

package io.github.ninock.pocketradio.playback

/** Waits before each new try at a station that dropped or didn't answer. */
private val Waits = longArrayOf(1_000, 2_000, 4_000)
private const val OFFLINE_WAIT = 10_000L
private const val OFFLINE_TRIES = 30

/**
 * How long to wait before try number [attempt] (from 0), or null to give up. A station that doesn't answer while the
 * phone is online is given up after a few tries, so the screen can say so. Without internet the player keeps trying for
 * about five minutes, so music comes back by itself after a tunnel, a lift or a router restart.
 */
fun retryDelayMs(attempt: Int, online: Boolean): Long? = when {
    attempt < Waits.size -> Waits[attempt]
    !online && attempt < OFFLINE_TRIES -> OFFLINE_WAIT
    else -> null
}

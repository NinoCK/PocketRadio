package io.github.ninock.pocketradio

import io.github.ninock.pocketradio.playback.retryDelayMs
import io.github.ninock.pocketradio.playback.songFrom
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackTest {
    private fun song(title: String, charset: Charset = Charsets.UTF_8) = songFrom("StreamTitle='$title';StreamUrl='';".toByteArray(charset))

    @Test fun `songs are read in both encodings Greek stations use`() {
        assertEquals("ΝΙΚΟΣ ΟΙΚΟΝΟΜΟΠΟΥΛΟΣ - ΕΝΟΧΟ ΚΟΡΜΙ", song("ΝΙΚΟΣ ΟΙΚΟΝΟΜΟΠΟΥΛΟΣ - ΕΝΟΧΟ ΚΟΡΜΙ"))
        assertEquals("Μια ζωή", song("Μια ζωή", Charset.forName("windows-1253")))
        assertEquals("My Greatest Hit's", song("My Greatest Hit's"))
        assertEquals("COI LERAY - PLAYERS", song("Now Playing: COI LERAY - PLAYERS"))
    }

    @Test fun `titles that name no song are dropped`() {
        for (junk in listOf("", " -", "//bcsrv/temp/wr18_CurrentSong.txt", "C:\\now.txt", "98.6")) assertNull(junk, song(junk))
        assertNull(songFrom("nothing here".toByteArray()))
    }

    @Test fun `a silent station is given up soon, a lost connection is not`() {
        assertNotNull(retryDelayMs(2, online = true))
        assertNull(retryDelayMs(3, online = true))
        assertNotNull(retryDelayMs(29, online = false))
        assertNull(retryDelayMs(30, online = false))
    }
}

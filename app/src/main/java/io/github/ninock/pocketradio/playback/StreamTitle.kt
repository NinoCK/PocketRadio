package io.github.ninock.pocketradio.playback

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

private val StreamTitlePattern = Regex("StreamTitle='(.*?)'(;|$)", RegexOption.DOT_MATCHES_ALL)
private val Prefix = Regex("^now playing:\\s*", RegexOption.IGNORE_CASE)

/**
 * The song in a stream's ICY metadata block ("StreamTitle='…';"), or null when it says nothing useful. Some Greek
 * stations still send Windows-1253 text, so bytes that aren't valid UTF-8 are read as that. Stations also send file
 * paths, addresses or a lone dash when they have no song to name; those are dropped.
 */
fun songFrom(icyMetadata: ByteArray): String? {
    val raw = StreamTitlePattern.find(decode(icyMetadata))?.groupValues?.get(1) ?: return null
    val title = raw.replace(Prefix, "").trim().trim('-', '|', '~').trim()
    val junk = title.none(Char::isLetter) || "//" in title || '\\' in title || title.endsWith(".txt") || '\uFFFD' in title
    return title.takeUnless { junk }
}

private fun decode(bytes: ByteArray): String = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    String(bytes, Charset.forName("windows-1253"))
}

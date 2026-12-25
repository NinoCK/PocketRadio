package io.github.ninock.pocketradio.playback

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import java.io.ByteArrayOutputStream

private const val SIZE = 320

/**
 * The picture behind the notification and on the lock screen: radio waves on the app's green. Phones write the station's
 * name over it, so it carries no text and stays low in contrast.
 */
val RadioArtwork: ByteArray by lazy {
    val bitmap = createBitmap(SIZE, SIZE)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.rgb(0, 82, 47))
    val wave = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(0, 98, 57)
        style = Paint.Style.STROKE
        strokeWidth = SIZE * 0.045f
    }
    for (ring in 1..6) canvas.drawCircle(SIZE * 0.8f, SIZE * 0.5f, SIZE * 0.13f * ring, wave)
    ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}

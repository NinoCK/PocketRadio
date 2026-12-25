package io.github.ninock.pocketradio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.materialkolor.palettes.TonalPalette

/**
 * The colours of an old valve radio: the green of its magic-eye tuning tube and the amber of its lit dial. They are the
 * app's own on every phone, not the wallpaper's, so the app always looks the same to the person using it. Every colour
 * is a tone of one of these palettes, at the tones Material 3 gives each role, which keeps text contrast high.
 */
private fun radioColors(dark: Boolean): ColorScheme {
    val green = TonalPalette.fromHueAndChroma(152.0, 48.0)
    val paleGreen = TonalPalette.fromHueAndChroma(152.0, 32.0)
    val sage = TonalPalette.fromHueAndChroma(150.0, 18.0)
    val amber = TonalPalette.fromHueAndChroma(68.0, 60.0)
    val neutral = TonalPalette.fromHueAndChroma(155.0, 5.0)
    val neutralVariant = TonalPalette.fromHueAndChroma(155.0, 9.0)
    fun TonalPalette.at(light: Int, darkTone: Int) = Color(tone(if (dark) darkTone else light))
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = green.at(35, 80),
        onPrimary = green.at(100, 15),
        primaryContainer = paleGreen.at(90, 28),
        onPrimaryContainer = paleGreen.at(10, 92),
        inversePrimary = green.at(80, 40),
        secondary = sage.at(35, 80),
        onSecondary = sage.at(100, 15),
        secondaryContainer = sage.at(90, 28),
        onSecondaryContainer = sage.at(10, 92),
        tertiary = amber.at(45, 78),
        onTertiary = amber.at(100, 15),
        tertiaryContainer = amber.at(90, 30),
        onTertiaryContainer = amber.at(10, 92),
        background = neutral.at(98, 6),
        onBackground = neutral.at(10, 92),
        surface = neutral.at(98, 6),
        onSurface = neutral.at(10, 92),
        surfaceVariant = neutralVariant.at(90, 30),
        onSurfaceVariant = neutralVariant.at(28, 82),
        surfaceTint = green.at(35, 80),
        inverseSurface = neutral.at(20, 90),
        inverseOnSurface = neutral.at(96, 15),
        outline = neutralVariant.at(45, 65),
        outlineVariant = neutralVariant.at(78, 35),
        surfaceBright = neutral.at(98, 24),
        surfaceDim = neutral.at(87, 6),
        surfaceContainerLowest = neutral.at(100, 4),
        surfaceContainerLow = neutral.at(96, 10),
        surfaceContainer = neutral.at(94, 12),
        surfaceContainerHigh = neutral.at(92, 17),
        surfaceContainerHighest = neutral.at(90, 22),
    )
}

/** Material's type scale with the emphasized styles, which the app uses for stations and frequencies, extra heavy. */
private val RadioType = Typography().run {
    copy(
        displaySmallEmphasized = displaySmall.copy(fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
        headlineLargeEmphasized = headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp),
        headlineMediumEmphasized = headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.25).sp),
        titleLargeEmphasized = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMediumEmphasized = titleMedium.copy(fontWeight = FontWeight.Bold),
    )
}

@Composable
fun PocketRadioTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = remember(dark) { radioColors(dark) },
        motionScheme = MotionScheme.expressive(),
        typography = RadioType,
        content = content,
    )
}

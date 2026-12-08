package com.vex.motion.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Palet VexMotion: hitam pekat dengan aksen merah. */
object C {
    val Bg = Color(0xFF050506)
    val Surface = Color(0xFF0C0A0B)
    val Card = Color(0xFF151112)
    val CardHi = Color(0xFF21181A)
    val Red = Color(0xFFFF1E36)
    val RedHi = Color(0xFFFF5566)
    val RedDeep = Color(0xFF9A0F1F)
    val Gold = Color(0xFFFFC857)
    val TextHi = Color(0xFFF6F3F3)
    val TextLo = Color(0xFFA39A9C)
    val Danger = Color(0xFFFF7C88)
    val Line = Color(0x22FFFFFF)
    val RedLine = Color(0x66FF2A40)
}

val BrandBrush: Brush get() = Brush.horizontalGradient(listOf(C.RedDeep, C.Red))
val WarmBrush: Brush get() = Brush.horizontalGradient(listOf(C.Red, C.Gold))

@Composable
fun VexTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.Red, secondary = C.RedHi, background = C.Bg, surface = C.Surface,
            onPrimary = Color.White, onBackground = C.TextHi, onSurface = C.TextHi, onSurfaceVariant = C.TextLo
        )
    ) { content() }
}

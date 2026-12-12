// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.concat.editor.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.concat.editor.R
import app.concat.editor.api.ClipKind

/*
 * VEXMOTION "Aurora": deep midnight navy surfaces under a mint-to-violet
 * glow. The tokens keep the names Concat's screens already read
 * (ConcatColors, ConcatTheme) so every screen follows the new look without
 * being rewritten; only the values changed. Mint is the main accent
 * (primary actions, selection, the playhead), violet its partner in
 * gradients and rims. The old black-and-crimson look is gone on purpose.
 */

/** Surfaces, text, accent and status. */
object ConcatColors {
    // Surfaces, darkest to lightest: page, panel, raised, field.
    val page = Color(0xFF060A12)
    val launchPanel = Color(0xFF0C1424)
    val launchRaised = Color(0xFF131D33)
    val launchField = Color(0xFF1A2640)
    val fieldActive = Color(0xFF243456)
    val panel = Color(0xFF0C1424)
    val raised = Color(0xFF131D33)
    val well = Color(0xFF0A101D)
    /** Hairlines: a cool blue-grey. */
    val line = Color(0xFF22304D)
    val lineStrong = Color(0xFF35476B)

    val fg = Color(0xFFEAF2FF)
    val fgMuted = Color(0xFF93A4C2)
    /** Hints and captions; keeps 4.5:1 on the page colour. */
    val fgDim = Color(0xFF7487A8)
    val fgHot = Color(0xFFFFFFFF)

    /** Aurora mint: icons, text, selection, the playhead. */
    val accent = Color(0xFF3DF2C8)
    val accentHover = Color(0xFF7AF7DB)
    val accentSoft = Color(0x333DF2C8)
    /** The partner colour in rims and gradients. */
    val accent2 = Color(0xFF8B7CFF)
    val accent2Soft = Color(0x338B7CFF)
    /** Ink on an accent fill. */
    val onAccent = Color(0xFF04120F)
    /** The fill of a primary button, with [onPrimary] on it. */
    val primary = Color(0xFF14C9A0)
    val primaryPressed = Color(0xFF0FA383)
    val onPrimary = Color(0xFF03110D)

    val green = Color(0xFF4ADE80)
    val warn = Color(0xFFFFB340)
    val danger = Color(0xFFFF5A6E)
    val meterLow = Color(0xFF3DF2C8)
    val meterMid = Color(0xFFFFD60A)
    val meterHigh = Color(0xFFFF5A6E)
}

/** A clip kind's colour and the darker well its body sits in. */
data class KindColor(val color: Color, val well: Color)

object KindColors {
    // Cool, saturated hues so a clip's kind reads at a glance on the dark timeline.
    val video = KindColor(Color(0xFF5E8BFF), Color(0xFF101A36))
    val audio = KindColor(Color(0xFF2DE0B5), Color(0xFF0B2A24))
    val image = KindColor(Color(0xFFF2B35E), Color(0xFF2C2110))
    val text = KindColor(Color(0xFFFF7A8A), Color(0xFF341218))
    val filter = KindColor(Color(0xFFFFD25E), Color(0xFF33290C))
    val effect = KindColor(Color(0xFFB58CFF), Color(0xFF231845))
    val adjustment = KindColor(Color(0xFF4FD0FF), Color(0xFF0E2634))
    val transition = KindColor(Color(0xFFC7D3EA), Color(0xFF1D2638))
    val shape = KindColor(Color(0xFF5CE1E6), Color(0xFF0C2A2E))

    fun of(kind: ClipKind): KindColor = when (kind) {
        ClipKind.Video -> video
        ClipKind.Audio -> audio
        ClipKind.Image -> image
        ClipKind.Text -> text
        ClipKind.Shape -> shape
        ClipKind.Layer -> adjustment
        ClipKind.SoundLayer -> filter
        ClipKind.Transition -> transition
        ClipKind.Other -> shape
    }
}

/** The bundled UI face: Inter (SIL OFL, licence in assets/licenses). */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_regular, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** The type scale. Timecode uses tabular figures so it does not jitter. */
object ConcatType {
    val display = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.4).sp)
    val title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val heading = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp)
    val label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp)
    val badge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
    val timecode = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum",
    )
}

/** Spacing on a 4dp grid. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Corner radii. */
object Radii {
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 20.dp
    val xl = 28.dp
}

/** The editor's fixed measurements. */
object Dimens {
    val topBar = 48.dp
    val transport = 44.dp
    val toolbar = 72.dp
    val mainTrack = 56.dp
    val overlayLane = 32.dp
    val emptyLane = 20.dp
    val ruler = 28.dp
    const val PREVIEW_SHARE = 0.42f
}

/** 200-250ms standard easing; springs for the playhead knob. */
object Motion {
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val SHORT = 200
    const val MEDIUM = 240
    fun <T> tweenShort(): FiniteAnimationSpec<T> = tween(SHORT, easing = standard)
    fun <T> tweenMedium(): FiniteAnimationSpec<T> = tween(MEDIUM, easing = standard)
    fun <T> knob(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
}

private val typography = Typography().let { base ->
    Typography(
        displaySmall = ConcatType.display,
        headlineSmall = ConcatType.title.copy(fontSize = 20.sp),
        titleLarge = ConcatType.title,
        titleMedium = ConcatType.heading,
        titleSmall = ConcatType.label.copy(fontSize = 13.sp),
        bodyLarge = ConcatType.body.copy(fontSize = 15.sp),
        bodyMedium = ConcatType.body,
        bodySmall = ConcatType.label,
        labelLarge = ConcatType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = ConcatType.label,
        labelSmall = ConcatType.caption,
        displayLarge = base.displayLarge.copy(fontFamily = Inter),
        displayMedium = base.displayMedium.copy(fontFamily = Inter),
        headlineLarge = base.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = base.headlineMedium.copy(fontFamily = Inter),
    )
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.xs),
    small = RoundedCornerShape(Radii.sm),
    medium = RoundedCornerShape(Radii.md),
    large = RoundedCornerShape(Radii.lg),
    extraLarge = RoundedCornerShape(Radii.xl),
)

@Composable
fun ConcatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ConcatColors.accent,
            onPrimary = ConcatColors.onAccent,
            primaryContainer = ConcatColors.accentSoft,
            onPrimaryContainer = ConcatColors.accent,
            secondary = ConcatColors.accent,
            onSecondary = ConcatColors.onAccent,
            secondaryContainer = ConcatColors.raised,
            onSecondaryContainer = ConcatColors.fg,
            tertiary = ConcatColors.accent,
            background = ConcatColors.page,
            onBackground = ConcatColors.fg,
            surface = ConcatColors.launchPanel,
            onSurface = ConcatColors.fg,
            surfaceVariant = ConcatColors.raised,
            onSurfaceVariant = ConcatColors.fgMuted,
            surfaceContainerLowest = ConcatColors.page,
            surfaceContainerLow = ConcatColors.launchPanel,
            surfaceContainer = ConcatColors.panel,
            surfaceContainerHigh = ConcatColors.launchRaised,
            surfaceContainerHighest = ConcatColors.raised,
            outline = ConcatColors.lineStrong,
            outlineVariant = ConcatColors.line,
            error = ConcatColors.danger,
        ),
        typography = typography,
        shapes = shapes,
        content = content,
    )
}

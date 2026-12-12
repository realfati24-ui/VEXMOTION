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
 * VEXMOTION's identity on the phone: black, charcoal and crimson, drawn from
 * the brand palette. The tokens keep the names Concat's screens already read
 * (ConcatColors, ConcatTheme) so the 10,000 lines that use them follow the new
 * look without being rewritten; only the values changed. Crimson is the one
 * accent: primary actions, the selection and the playhead. No pink, no purple.
 */

/** Surfaces, text, accent and status. */
object ConcatColors {
    // Surfaces, darkest to lightest: Background, Main, Secondary, Elevated.
    val page = Color(0xFF090909)
    val launchPanel = Color(0xFF121212)
    val launchRaised = Color(0xFF1B1B1B)
    val launchField = Color(0xFF242424)
    val fieldActive = Color(0xFF2E2E2E)
    val panel = Color(0xFF121212)
    val raised = Color(0xFF1B1B1B)
    val well = Color(0xFF0F0F0F)
    /** Hairlines: the brand border, #303030. */
    val line = Color(0xFF303030)
    val lineStrong = Color(0xFF454545)

    val fg = Color(0xFFF5F5F5)
    val fgMuted = Color(0xFFA0A0A0)
    /** Hints and captions; #7C7C7C keeps 4.5:1 on the page colour. */
    val fgDim = Color(0xFF7C7C7C)
    val fgHot = Color(0xFFFFFFFF)

    /** Accent Red: icons, text, selection, the playhead. */
    val accent = Color(0xFFFF3048)
    val accentHover = Color(0xFFFF5468)
    /** Compatibility token for UI components that use the secondary accent. */
    val accent2 = accentHover
    val accentSoft = Color(0x33FF3048)
    /** Ink on an accent fill. */
    val onAccent = Color(0xFFFFFFFF)
    /** Primary Red: the fill of a primary button, with [onPrimary] on it (4.9:1). */
    val primary = Color(0xFFD91F36)
    val primaryPressed = Color(0xFFB4172B)
    val onPrimary = Color(0xFFF5F5F5)

    val green = Color(0xFF30D158)
    val warn = Color(0xFFFFB340)
    val danger = Color(0xFFFF453A)
    val meterLow = Color(0xFF34C759)
    val meterMid = Color(0xFFFFD60A)
    val meterHigh = Color(0xFFFF453A)
}

/** A clip kind's colour and the darker well its body sits in. */
data class KindColor(val color: Color, val well: Color)

object KindColors {
    // Red, black, white and grey lead; the rest are cool or amber so a clip's
    // kind still reads at a glance on the timeline without any pink or purple.
    val video = KindColor(Color(0xFF5B6B7B), Color(0xFF1A2128))
    val audio = KindColor(Color(0xFF2FB8A6), Color(0xFF0F2B27))
    val image = KindColor(Color(0xFFB08A5C), Color(0xFF2B2216))
    val text = KindColor(Color(0xFFD91F36), Color(0xFF3A0E15))
    val filter = KindColor(Color(0xFFE0A030), Color(0xFF33260C))
    val effect = KindColor(Color(0xFFE8743B), Color(0xFF3A1D0E))
    val adjustment = KindColor(Color(0xFF4F8FD8), Color(0xFF14233A))
    val transition = KindColor(Color(0xFFB8B8B8), Color(0xFF262626))
    val shape = KindColor(Color(0xFF2FA6D1), Color(0xFF0F2A35))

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
    val xs = 4.dp
    val sm = 6.dp
    val md = 10.dp
    val lg = 14.dp
    val xl = 20.dp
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

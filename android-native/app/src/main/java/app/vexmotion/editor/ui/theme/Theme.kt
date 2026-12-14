// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.vexmotion.editor.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vexmotion.editor.R
import app.vexmotion.editor.api.ClipKind

/*
 * VEXMOTION colours: four palettes, picked in Settings, one set of names. A
 * palette is a handful of colours (surfaces, text, the accent, and the two
 * ends of the gradient that fills everything chosen, pressed or primary);
 * VexmotionColors reads whichever is in use, and because the choice is Compose
 * state every screen redraws the moment it changes. The tokens keep the
 * names VEXMOTION's screens already read (VexmotionColors, VexmotionTheme).
 *
 *  - Nova: ink-indigo with a violet-to-cyan gradient (the default)
 *  - Ember: ink-black with the reference's red, into orange
 *  - Aurora: midnight navy with mint into sky blue
 *  - Sunset: warm black with rose into amber
 */
class VexPalette(
    val id: String,
    val label: String,
    val page: Color,
    val panel: Color,
    val raised: Color,
    val field: Color,
    val fieldActive: Color,
    val well: Color,
    val line: Color,
    val lineStrong: Color,
    val fg: Color,
    val fgMuted: Color,
    val fgDim: Color,
    val accent: Color,
    val accentHover: Color,
    val gradStart: Color,
    val gradEnd: Color,
    val onAccent: Color,
)

object VexPalettes {
    val Nova = VexPalette(
        "nova", "Nova",
        page = Color(0xFF06060F), panel = Color(0xFF0F0F1C), raised = Color(0xFF181828), field = Color(0xFF222238),
        fieldActive = Color(0xFF2E2E4A), well = Color(0xFF0A0A14), line = Color(0xFF2A2A42), lineStrong = Color(0xFF3E3E5E),
        fg = Color(0xFFF4F4FB), fgMuted = Color(0xFFA5A5C0), fgDim = Color(0xFF8686A3),
        accent = Color(0xFF8B7BFF), accentHover = Color(0xFFAB9FFF), gradStart = Color(0xFF7C5CFF), gradEnd = Color(0xFF22D3EE),
        onAccent = Color(0xFFFFFFFF),
    )
    val Ember = VexPalette(
        "ember", "Ember",
        page = Color(0xFF0B0A0E), panel = Color(0xFF15131A), raised = Color(0xFF1F1C27), field = Color(0xFF2A2634),
        fieldActive = Color(0xFF363245), well = Color(0xFF100E14), line = Color(0xFF2D2937), lineStrong = Color(0xFF433E52),
        fg = Color(0xFFF7F5FA), fgMuted = Color(0xFFA9A3B8), fgDim = Color(0xFF8A8499),
        accent = Color(0xFFFF4E5F), accentHover = Color(0xFFFF7683), gradStart = Color(0xFFFF3D54), gradEnd = Color(0xFFFF8A3D),
        onAccent = Color(0xFFFFFFFF),
    )
    val Aurora = VexPalette(
        "aurora", "Aurora",
        page = Color(0xFF060A12), panel = Color(0xFF0C1424), raised = Color(0xFF131D33), field = Color(0xFF1A2640),
        fieldActive = Color(0xFF243456), well = Color(0xFF0A101D), line = Color(0xFF22304D), lineStrong = Color(0xFF35476B),
        fg = Color(0xFFEAF2FF), fgMuted = Color(0xFF93A4C2), fgDim = Color(0xFF7487A8),
        accent = Color(0xFF3DF2C8), accentHover = Color(0xFF7AF7DB), gradStart = Color(0xFF3DF2C8), gradEnd = Color(0xFF4FA8FF),
        onAccent = Color(0xFF04120F),
    )
    val Sunset = VexPalette(
        "sunset", "Sunset",
        page = Color(0xFF0E0A0C), panel = Color(0xFF1A1215), raised = Color(0xFF251A1E), field = Color(0xFF322329),
        fieldActive = Color(0xFF41303A), well = Color(0xFF130D10), line = Color(0xFF3A2A31), lineStrong = Color(0xFF52404A),
        fg = Color(0xFFFBF3F5), fgMuted = Color(0xFFB5A3AA), fgDim = Color(0xFF94828A),
        accent = Color(0xFFFF6B8B), accentHover = Color(0xFFFF8FA8), gradStart = Color(0xFFFF4D8D), gradEnd = Color(0xFFFFB347),
        onAccent = Color(0xFFFFFFFF),
    )
    val all = listOf(Nova, Ember, Aurora, Sunset)

    private const val PREFS = "app.vexmotion.editor.theme"

    fun byId(id: String?): VexPalette = all.firstOrNull { it.id == id } ?: Nova

    /** The palette picked in Settings, Nova until one is. */
    fun load(context: Context): VexPalette =
        byId(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("palette", null))

    fun save(context: Context, palette: VexPalette) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("palette", palette.id).apply()
    }
}

/** Surfaces, text, accent and status, in the palette in use. */
object VexmotionColors {
    /** The palette in use; setting it redraws every screen that reads a colour. */
    var palette by mutableStateOf(VexPalettes.Nova)

    // Surfaces, darkest to lightest: page, panel, raised, field.
    val page: Color get() = palette.page
    val launchPanel: Color get() = palette.panel
    val launchRaised: Color get() = palette.raised
    val launchField: Color get() = palette.field
    val fieldActive: Color get() = palette.fieldActive
    val panel: Color get() = palette.panel
    val raised: Color get() = palette.raised
    val well: Color get() = palette.well
    /** Hairlines. */
    val line: Color get() = palette.line
    val lineStrong: Color get() = palette.lineStrong

    val fg: Color get() = palette.fg
    val fgMuted: Color get() = palette.fgMuted
    val fgDim: Color get() = palette.fgDim
    val fgHot = Color(0xFFFFFFFF)

    /** Icons, text and selection. */
    val accent: Color get() = palette.accent
    val accentHover: Color get() = palette.accentHover
    val accentSoft: Color get() = palette.accent.copy(alpha = 0.2f)
    /** Ink on an accent fill. */
    val onAccent: Color get() = palette.onAccent
    /** A solid primary fill, with [onPrimary] on it, where a gradient will not do. */
    val primary: Color get() = palette.gradStart
    val primaryPressed: Color get() = palette.gradStart.let { Color(it.red * 0.8f, it.green * 0.8f, it.blue * 0.8f) }
    val onPrimary: Color get() = palette.onAccent

    /** The gradient's two ends, and the gradient itself, left to right: the fill of every primary or chosen thing. */
    val emberStart: Color get() = palette.gradStart
    val emberEnd: Color get() = palette.gradEnd
    val ember: Brush get() = Brush.horizontalGradient(listOf(palette.gradStart, palette.gradEnd))

    val green = Color(0xFF4ADE80)
    val warn = Color(0xFFFFB340)
    val danger = Color(0xFFFF5A6E)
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
    val text = KindColor(Color(0xFFE51E2B), Color(0xFF3A0E15))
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
object VexmotionType {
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
    val xs = 8.dp
    val sm = 12.dp
    val md = 18.dp
    val lg = 24.dp
    val xl = 32.dp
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
        displaySmall = VexmotionType.display,
        headlineSmall = VexmotionType.title.copy(fontSize = 20.sp),
        titleLarge = VexmotionType.title,
        titleMedium = VexmotionType.heading,
        titleSmall = VexmotionType.label.copy(fontSize = 13.sp),
        bodyLarge = VexmotionType.body.copy(fontSize = 15.sp),
        bodyMedium = VexmotionType.body,
        bodySmall = VexmotionType.label,
        labelLarge = VexmotionType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = VexmotionType.label,
        labelSmall = VexmotionType.caption,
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
fun VexmotionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = VexmotionColors.accent,
            onPrimary = VexmotionColors.onAccent,
            primaryContainer = VexmotionColors.accentSoft,
            onPrimaryContainer = VexmotionColors.accent,
            secondary = VexmotionColors.accent,
            onSecondary = VexmotionColors.onAccent,
            secondaryContainer = VexmotionColors.raised,
            onSecondaryContainer = VexmotionColors.fg,
            tertiary = VexmotionColors.accent,
            background = VexmotionColors.page,
            onBackground = VexmotionColors.fg,
            surface = VexmotionColors.launchPanel,
            onSurface = VexmotionColors.fg,
            surfaceVariant = VexmotionColors.raised,
            onSurfaceVariant = VexmotionColors.fgMuted,
            surfaceContainerLowest = VexmotionColors.page,
            surfaceContainerLow = VexmotionColors.launchPanel,
            surfaceContainer = VexmotionColors.panel,
            surfaceContainerHigh = VexmotionColors.launchRaised,
            surfaceContainerHighest = VexmotionColors.raised,
            outline = VexmotionColors.lineStrong,
            outlineVariant = VexmotionColors.line,
            error = VexmotionColors.danger,
        ),
        typography = typography,
        shapes = shapes,
        content = content,
    )
}

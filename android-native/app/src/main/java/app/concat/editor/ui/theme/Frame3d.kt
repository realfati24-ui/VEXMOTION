package app.concat.editor.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/*
 * The VEXMOTION corner frame: a bevelled L-shaped bracket with a square plate
 * and a rivet in each of the four corners of whatever it is put on, drawn over
 * the content so nothing is left out of its corners. It only draws; it takes no
 * touches and changes no layout.
 */

/**
 * Four corner brackets: [arm] long and [thickness] thick, [inset] in from the
 * edge, in [tint] lit towards white on the outer edges and shaded towards
 * black on the inner ones, with a soft drop shadow. Drawn only when the area
 * is large enough to hold them without touching.
 */
fun Modifier.frame3d(
    arm: Dp = 14.dp,
    thickness: Dp = 3.5.dp,
    inset: Dp = 3.dp,
    tint: Color = ConcatColors.accent,
): Modifier = drawWithContent {
    drawContent()
    val a = arm.toPx()
    val t = thickness.toPx()
    val i = inset.toPx()
    if (size.width < (a + i) * 2f + 1f || size.height < (a + i) * 2f + 1f) return@drawWithContent
    for (corner in 0..3) {
        val flipX = corner % 2 == 1
        val flipY = corner >= 2
        withTransform({
            translate(left = if (flipX) size.width - i else i, top = if (flipY) size.height - i else i)
            scale(scaleX = if (flipX) -1f else 1f, scaleY = if (flipY) -1f else 1f, pivot = Offset.Zero)
        }) { bracket(a, t, tint) }
    }
}

/** One bracket in the top-left corner, with its origin at the corner; the caller flips it into the others. */
private fun DrawScope.bracket(a: Float, t: Float, tint: Color) {
    val high = lerp(tint, Color.White, 0.6f)
    val low = lerp(tint, Color.Black, 0.6f)
    val bar = Path().apply {
        moveTo(0f, 0f)
        lineTo(a, 0f)
        lineTo(a, t)
        lineTo(t, t)
        lineTo(t, a)
        lineTo(0f, a)
        close()
    }
    // The drop shadow, a little down and in.
    withTransform({ translate(left = t * 0.35f, top = t * 0.45f) }) {
        drawPath(bar, Color.Black.copy(alpha = 0.45f))
    }
    drawPath(bar, Brush.linearGradient(listOf(high, tint, low), start = Offset.Zero, end = Offset(a, a)))
    // The bevel: a lit line along the outer edges, a dark one along the inner ones.
    val line = max(1f, t * 0.18f)
    val outer = Path().apply {
        moveTo(a, 0f)
        lineTo(0f, 0f)
        lineTo(0f, a)
    }
    val inner = Path().apply {
        moveTo(a, t)
        lineTo(t, t)
        lineTo(t, a)
    }
    drawPath(outer, high, style = Stroke(width = line))
    drawPath(inner, low, style = Stroke(width = line))
    // The corner plate and its rivet.
    val plate = t * 2.1f
    drawRect(
        Brush.linearGradient(listOf(high, tint, low), start = Offset.Zero, end = Offset(plate, plate)),
        size = Size(plate, plate),
    )
    drawRect(low, topLeft = Offset(line * 0.5f, line * 0.5f), size = Size(plate - line, plate - line), style = Stroke(width = line * 0.8f))
    val centre = Offset(plate / 2f, plate / 2f)
    val rivet = t * 0.5f
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.95f), tint, low),
            center = Offset(centre.x - rivet * 0.3f, centre.y - rivet * 0.3f),
            radius = rivet * 1.3f,
        ),
        radius = rivet,
        center = centre,
    )
}

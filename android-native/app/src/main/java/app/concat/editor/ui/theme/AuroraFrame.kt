package app.concat.editor.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The VEXMOTION "Aurora" rim: a thin rounded border that sweeps from mint to
 * blue to violet and back, with a soft halo just outside it and a bright
 * hairline along the top edge, like light catching glass. It replaces the
 * old bevelled corner brackets. It only draws: it takes no touches and
 * changes no layout, and it draws over the content.
 */

/**
 * A gradient rim of [width] at [corner] radius, [inset] in from the edge.
 * [glow] adds the halo. [strength] (0..1) scales how bright all of it is.
 */
fun Modifier.auroraFrame(
    corner: Dp = Radii.lg,
    width: Dp = 1.dp,
    inset: Dp = 0.5.dp,
    glow: Boolean = true,
    strength: Float = 1f,
): Modifier = drawWithContent {
    drawContent()
    val w = width.toPx()
    val i = inset.toPx() + w / 2f
    if (size.width < i * 4f || size.height < i * 4f) return@drawWithContent
    val r = CornerRadius(maxOf(corner.toPx() - i, 0f))
    val topLeft = Offset(i, i)
    val box = Size(size.width - 2f * i, size.height - 2f * i)
    val k = strength.coerceIn(0f, 1f)
    val mint = ConcatColors.accent
    val blue = Color(0xFF4FA8FF)
    val violet = ConcatColors.accent2
    val sweep = Brush.linearGradient(
        colors = listOf(mint.copy(alpha = 0.95f * k), blue.copy(alpha = 0.55f * k), violet.copy(alpha = 0.95f * k)),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    if (glow) {
        // A halo made of three wider, fainter strokes.
        for (step in 1..3) {
            drawRoundRect(
                brush = sweep,
                topLeft = topLeft,
                size = box,
                cornerRadius = r,
                alpha = 0.10f / step,
                style = Stroke(width = w + step * 2.2f),
            )
        }
    }
    drawRoundRect(brush = sweep, topLeft = topLeft, size = box, cornerRadius = r, alpha = 0.85f, style = Stroke(width = w))
    // A bright hairline along the top edge, fading out to both sides.
    val hx0 = size.width * 0.18f
    val hx1 = size.width * 0.82f
    if (hx1 > hx0) {
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f * k), Color.Transparent),
                startX = hx0,
                endX = hx1,
            ),
            start = Offset(hx0, i),
            end = Offset(hx1, i),
            strokeWidth = w,
        )
    }
}

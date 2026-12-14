package app.vexmotion.editor.ui.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.vexmotion.editor.ui.theme.VexmotionColors
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * A ruler for setting a number, as in Alight Motion: a scale of tick marks
 * that slides under a fixed pointer in the middle. Drag the scale and the
 * number under the pointer follows; the finer the ticks, the finer the
 * control, so a value can be set to a hair without a thumb a pixel wide.
 * The whole range is a little over two screen widths of dragging, and the
 * ticks name themselves (1, 2, 5, 10 ...) to suit the range.
 */

/** The nicest step (1, 2 or 5 times a power of ten) at or near [raw]. */
private fun niceStep(raw: Float): Float {
    val safe = max(raw, 1e-9f)
    val exponent = floor(log10(safe.toDouble())).toInt()
    val base = 10.0.pow(exponent.toDouble()).toFloat()
    val fraction = safe / base
    val nice = when {
        fraction < 1.5f -> 1f
        fraction < 3.5f -> 2f
        fraction < 7.5f -> 5f
        else -> 10f
    }
    return nice * base
}

/**
 * A ruler over [range]. [step] above zero snaps the value to it; zero is
 * continuous. [fade] is the colour the scale fades into at both ends: the
 * surface the ruler sits on.
 */
@Composable
fun RulerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    fade: Color = VexmotionColors.launchRaised,
    onValueChangeFinished: () -> Unit = {},
) {
    val low = range.start
    val high = range.endInclusive
    val span = (high - low).coerceAtLeast(1e-6f)
    val current by rememberUpdatedState(value.coerceIn(low, high))
    val changed by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    // Where the finger has taken the value, before snapping, so a drag finer
    // than one step still gets there.
    val raw = remember { floatArrayOf(0f) }
    val label = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(60.dp)
            .pointerInput(low, high, step) {
                detectHorizontalDragGestures(
                    onDragStart = { raw[0] = current },
                    onDragEnd = { finished() },
                    onDragCancel = { finished() },
                ) { change, dragAmount ->
                    change.consume()
                    val pixelsPerUnit = size.width / (span / 2.5f)
                    raw[0] = (raw[0] - dragAmount / pixelsPerUnit).coerceIn(low, high)
                    var next = raw[0]
                    if (step > 0f) next = low + ((next - low) / step).roundToInt() * step
                    changed(next.coerceIn(low, high))
                }
            },
    ) {
        val pixelsPerUnit = size.width / (span / 2.5f)
        val visible = size.width / pixelsPerUnit
        val major = niceStep(visible / 6f)
        val minor = major / 5f
        val centre = size.width / 2f
        val base = size.height - 20.dp.toPx()
        val v = current
        val first = floor((v - visible / 2f) / minor).toInt() - 1
        val last = ceil((v + visible / 2f) / minor).toInt() + 1
        val decimals = max(0, -floor(log10(major.toDouble())).toInt())
        label.textSize = 10.dp.toPx()
        label.color = VexmotionColors.fgDim.toArgb()
        for (i in first..last) {
            val t = i * minor
            val x = centre + (t - v) * pixelsPerUnit
            val isMajor = Math.floorMod(i, 5) == 0
            val inRange = t >= low - minor * 0.01f && t <= high + minor * 0.01f
            val alpha = if (inRange) 1f else 0.2f
            drawLine(
                color = (if (isMajor) VexmotionColors.fgMuted else VexmotionColors.lineStrong).copy(alpha = alpha),
                start = Offset(x, base - (if (isMajor) 22.dp.toPx() else 12.dp.toPx())),
                end = Offset(x, base),
                strokeWidth = (if (isMajor) 1.5.dp else 1.dp).toPx(),
            )
            if (isMajor && inRange && abs(x - centre) > 14.dp.toPx()) {
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawText("%.${decimals}f".format(t), x, size.height - 3.dp.toPx(), label)
                }
            }
        }
        // The ends fade into the surface, so the scale seems to run on.
        val edge = 44.dp.toPx()
        drawRect(
            brush = Brush.horizontalGradient(listOf(fade, Color.Transparent), startX = 0f, endX = edge),
            size = Size(edge, size.height),
        )
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, fade), startX = size.width - edge, endX = size.width),
            topLeft = Offset(size.width - edge, 0f),
            size = Size(edge, size.height),
        )
        // The pointer: the value under it is the value set.
        drawLine(
            brush = Brush.verticalGradient(listOf(VexmotionColors.emberStart, VexmotionColors.emberEnd), startY = 0f, endY = base),
            start = Offset(centre, 6.dp.toPx()),
            end = Offset(centre, base),
            strokeWidth = 2.5.dp.toPx(),
        )
        drawCircle(color = VexmotionColors.emberStart, radius = 5.dp.toPx(), center = Offset(centre, 5.dp.toPx()))
    }
}

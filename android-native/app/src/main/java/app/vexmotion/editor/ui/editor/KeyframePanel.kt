package app.vexmotion.editor.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import kotlin.math.hypot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.vexmotion.editor.R
import app.vexmotion.editor.api.Clip
import app.vexmotion.editor.api.ClipKey
import app.vexmotion.editor.ui.components.ChoiceChip
import app.vexmotion.editor.ui.components.GhostButton
import app.vexmotion.editor.ui.components.PanelLabel
import app.vexmotion.editor.ui.components.ToolPanel
import app.vexmotion.editor.ui.icons.VexmotionIcons
import app.vexmotion.editor.ui.theme.VexmotionColors
import app.vexmotion.editor.ui.theme.Spacing

/*
 * The keyframes of the selected clip: step between them, add or take one off
 * at the playhead, and pick how the keys under the playhead are reached. The
 * curve is a CSS timing function's x1, y1, x2, y2; `setClipKey` takes it as is.
 */

private class EasePreset(val label: Int, val curve: List<Double>)

private val PRESETS = listOf(
    EasePreset(R.string.keyframesPane_linear, ClipKey.LINEAR),
    EasePreset(R.string.keyframesPane_easeIn, listOf(0.42, 0.0, 1.0, 1.0)),
    EasePreset(R.string.keyframesPane_easeOut, listOf(0.0, 0.0, 0.58, 1.0)),
    EasePreset(R.string.keyframesPane_easeInAndOut, listOf(0.42, 0.0, 0.58, 1.0)),
    EasePreset(R.string.keyframe_overshoot, listOf(0.34, 1.56, 0.64, 1.0)),
)

private fun same(a: List<Double>, b: List<Double>) = a.size == 4 && b.size == 4 && a.indices.all { kotlin.math.abs(a[it] - b[it]) < 0.01 }

@Composable
fun KeyframePanel(
    clip: Clip,
    at: Double,
    tolerance: Double,
    onEase: (List<Double>) -> Unit,
    onToggle: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val here = clip.keysNear(at, tolerance)
    // The keys under the playhead share one curve in practice; show the first.
    val ease = here.firstOrNull()?.ease ?: ClipKey.LINEAR
    ToolPanel(stringResource(R.string.keyframe_title), onClose = onClose, onConfirm = onClose) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.keyframesPane_previousKey), onPrev, modifier = Modifier.weight(1f), enabled = clip.keyFrames.isNotEmpty())
            GhostButton(
                stringResource(if (here.isEmpty()) R.string.keyframe_add else R.string.keyframe_remove),
                onToggle,
                modifier = Modifier.weight(1f),
                icon = if (here.isEmpty()) VexmotionIcons.Keyframe else VexmotionIcons.KeyframeFilled,
            )
            GhostButton(stringResource(R.string.keyframesPane_nextKey), onNext, modifier = Modifier.weight(1f), enabled = clip.keyFrames.isNotEmpty())
        }
        PanelLabel(stringResource(R.string.keyframe_ease))
        EaseCurve(ease, active = here.isNotEmpty(), onChange = onEase)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            for (preset in PRESETS) {
                ChoiceChip(stringResource(preset.label), here.isNotEmpty() && same(ease, preset.curve), onClick = { onEase(preset.curve) }, enabled = here.isNotEmpty())
            }
        }
    }
}

private const val CURVE_LOW = -0.3f
private const val CURVE_HIGH = 1.7f

/**
 * The timing curve drawn from (0, 0) to (1, 1), progress running up, with its
 * two control points. When [active] they can be dragged; the curve is sent
 * with [onChange] when a finger lifts (one undo step), not on every move.
 */
@Composable
private fun EaseCurve(ease: List<Double>, active: Boolean, onChange: (List<Double>) -> Unit) {
    // While a handle is held the curve is ours; a new curve from the engine ends that.
    var drag by remember(ease) { mutableStateOf<List<Double>?>(null) }
    val shown = drag ?: ease
    val line = if (active) VexmotionColors.accent else VexmotionColors.lineStrong
    Canvas(
        Modifier.fillMaxWidth().height(140.dp).pointerInput(active, ease) {
            if (!active) return@pointerInput
            val w = size.width.toFloat()
            val h = size.height.toFloat()
            fun px(v: Double) = v.toFloat() * w * 0.5f + w * 0.25f
            fun py(v: Double) = h - ((v.toFloat() - CURVE_LOW) / (CURVE_HIGH - CURVE_LOW)) * h
            var held = -1
            detectDragGestures(
                onDragStart = { at ->
                    val now = drag ?: ease
                    val first = hypot(at.x - px(now[0]), at.y - py(now[1]))
                    val second = hypot(at.x - px(now[2]), at.y - py(now[3]))
                    held = if (minOf(first, second) > 36.dp.toPx()) -1 else if (first <= second) 0 else 1
                },
                onDragEnd = {
                    drag?.let(onChange)
                    held = -1
                },
                onDragCancel = {
                    drag = null
                    held = -1
                },
            ) { change, _ ->
                if (held < 0) return@detectDragGestures
                change.consume()
                val now = (drag ?: ease).toMutableList()
                // Time only runs forward: x stays within 0..1; progress may overshoot.
                val x = ((change.position.x - w * 0.25f) / (w * 0.5f)).toDouble().coerceIn(0.0, 1.0)
                val y = (CURVE_LOW + (1f - change.position.y / h) * (CURVE_HIGH - CURVE_LOW)).toDouble().coerceIn(CURVE_LOW.toDouble(), CURVE_HIGH.toDouble())
                now[held * 2] = x
                now[held * 2 + 1] = y
                drag = now
            }
        },
    ) {
        fun x(v: Double) = v.toFloat() * size.width * 0.5f + size.width * 0.25f
        fun y(v: Double) = size.height - ((v.toFloat() - CURVE_LOW) / (CURVE_HIGH - CURVE_LOW)) * size.height
        val hair = 1.dp.toPx()
        drawLine(VexmotionColors.line, Offset(x(0.0), y(0.0)), Offset(x(1.0), y(0.0)), hair)
        drawLine(VexmotionColors.line, Offset(x(0.0), y(1.0)), Offset(x(1.0), y(1.0)), hair)
        val path = Path().apply {
            moveTo(x(0.0), y(0.0))
            cubicTo(x(shown[0]), y(shown[1]), x(shown[2]), y(shown[3]), x(1.0), y(1.0))
        }
        drawLine(VexmotionColors.fgDim, Offset(x(0.0), y(0.0)), Offset(x(shown[0]), y(shown[1])), hair)
        drawLine(VexmotionColors.fgDim, Offset(x(1.0), y(1.0)), Offset(x(shown[2]), y(shown[3])), hair)
        drawPath(path, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(line, 4.dp.toPx(), Offset(x(0.0), y(0.0)))
        drawCircle(line, 4.dp.toPx(), Offset(x(1.0), y(1.0)))
        // The handles are larger when they can be moved.
        val grip = if (active) 8.dp.toPx() else 4.dp.toPx()
        drawCircle(VexmotionColors.fg, grip, Offset(x(shown[0]), y(shown[1])))
        drawCircle(VexmotionColors.fg, grip, Offset(x(shown[2]), y(shown[3])))
    }
}

package app.vexmotion.editor.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * An opening effect for a thing that appears: it rises a little, grows from
 * 90 % and fades in, after [delayMillis], so a screen's pieces arrive one
 * after another instead of all at once. It plays once, when the thing first
 * comes onto the screen.
 */
fun Modifier.popIn(delayMillis: Int = 0): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMillis.toLong())
        progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        alpha = progress.value
        val scale = 0.9f + 0.1f * progress.value
        scaleX = scale
        scaleY = scale
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}

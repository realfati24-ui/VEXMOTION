// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.vexmotion.editor.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import app.vexmotion.editor.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vexmotion.editor.ui.icons.VexmotionIcons
import app.vexmotion.editor.ui.theme.VexmotionColors
import app.vexmotion.editor.ui.theme.VexmotionType
import app.vexmotion.editor.ui.theme.Radii
import app.vexmotion.editor.ui.theme.Spacing

/** One of the desktop's glyphs, tinted. Icons use three sizes only: 16 (inline), 20 (buttons, fields, menus) and 24 (toolbars, navigation). */
@Composable
fun VexmotionIcon(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = VexmotionColors.fg, size: Dp = 24.dp, label: String? = null) {
    Icon(icon, contentDescription = label, tint = tint, modifier = modifier.size(size))
}

/** A round icon button: 40dp to touch, the glyph at 24. */
@Composable
fun IconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = VexmotionColors.fg,
    size: Dp = 24.dp,
    box: Dp = 40.dp,
) {
    Box(
        modifier
            .size(box)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .alpha(if (enabled) 1f else 0.35f),
        contentAlignment = Alignment.Center,
    ) { VexmotionIcon(icon, tint = tint, size = size, label = label) }
}

/** The primary action: an ember-gradient pill, white ink. */
@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 40.dp,
) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(if (enabled) VexmotionColors.ember else Brush.horizontalGradient(listOf(VexmotionColors.raised, VexmotionColors.raised)))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val ink = if (enabled) VexmotionColors.onAccent else VexmotionColors.fgDim
        if (icon != null) {
            VexmotionIcon(icon, tint = ink, size = 20.dp)
            Spacer(Modifier.width(Spacing.xs + 2.dp))
        }
        Text(text, style = VexmotionType.label.copy(fontSize = 14.sp), color = ink, maxLines = 1)
    }
}

/** A quiet action: raised surface, light text. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, height: Dp = 40.dp) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(VexmotionColors.raised)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg)
            .alpha(if (enabled) 1f else 0.4f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            VexmotionIcon(icon, tint = VexmotionColors.fg, size = 20.dp)
            Spacer(Modifier.width(Spacing.xs + 2.dp))
        }
        Text(text, style = VexmotionType.label.copy(fontSize = 14.sp), color = VexmotionColors.fg, maxLines = 1)
    }
}

/** A choice among a few: a pill, filled with the ember gradient when picked. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) VexmotionColors.ember else Brush.horizontalGradient(listOf(VexmotionColors.raised, VexmotionColors.raised)))
            .border(1.dp, if (selected) Color.Transparent else VexmotionColors.line, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = VexmotionType.label, color = if (selected) VexmotionColors.onAccent else VexmotionColors.fg, maxLines = 1)
    }
}

/**
 * A labelled number with a ruler under it, as in Alight Motion: drag the
 * scale to set it; the value shows on the right. [steps] is the number of
 * stops strictly between the ends, as a Slider's, for a value that snaps.
 */
@Composable
fun ValueSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    describe: (Float) -> String,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    onDone: () -> Unit = {},
) {
    val shape = RoundedCornerShape(Radii.md)
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = VexmotionType.label, color = VexmotionColors.fgMuted, modifier = Modifier.weight(1f))
            Text(describe(value), style = VexmotionType.timecode, color = VexmotionColors.accent)
        }
        Spacer(Modifier.height(4.dp))
        RulerSlider(
            value = value,
            onValueChange = onChange,
            range = range,
            step = if (steps > 0) (range.endInclusive - range.start) / (steps + 1) else 0f,
            onValueChangeFinished = onDone,
            modifier = Modifier.clip(shape).background(VexmotionColors.launchRaised),
        )
    }
}

/**
 * A tool's options: a panel over the bottom of the timeline,
 * above the toolbar, so the preview stays in sight. A title row with a
 * close mark and (when it confirms) a check; the body scrolls when tall.
 */
@Composable
fun ToolPanel(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onConfirm: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scroll: Boolean = true,
    padding: PaddingValues = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.xs),
    content: @Composable ColumnScope.() -> Unit,
) {
    // The opening effect: the panel rises into place and fades in; closing it (the
    // cross or the tick) lets it sink and fade out first, then hands over to the caller.
    val appear = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
    fun leave(then: () -> Unit) {
        if (appear.targetValue == 0f) return
        scope.launch {
            appear.animateTo(0f, tween(200, easing = FastOutLinearInEasing))
            then()
        }
    }
    Column(
        modifier
            .graphicsLayer {
                translationY = (1f - appear.value) * 72.dp.toPx()
                alpha = appear.value
            }
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = Radii.xl, topEnd = Radii.xl))
            .background(VexmotionColors.launchPanel)
            // Taps on the panel stay on the panel, never reaching the timeline below.
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
    ) {
        Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(VexmotionColors.lineStrong))
        }
        Row(
            Modifier.fillMaxWidth().height(44.dp).padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(VexmotionIcons.Close, stringResource(R.string.voiceover_close), { leave(onClose) }, size = 20.dp)
            Text(
                title,
                style = VexmotionType.heading,
                color = VexmotionColors.fg,
                modifier = Modifier.weight(1f).padding(horizontal = Spacing.xs),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            actions()
            if (onConfirm != null) {
                Box(
                    Modifier.padding(end = Spacing.xs).size(36.dp).clip(CircleShape).background(VexmotionColors.ember)
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.phoneCommon_done), onClick = { leave(onConfirm) }),
                    contentAlignment = Alignment.Center,
                ) { VexmotionIcon(VexmotionIcons.Check, tint = VexmotionColors.onAccent, size = 20.dp, label = stringResource(R.string.phoneCommon_done)) }
            }
        }
        // Weighted, so a body taller than the room left scrolls (or clips)
        // inside it rather than pushing the header out.
        val body = Modifier.weight(1f, fill = false).fillMaxWidth().padding(padding)
        Column(
            if (scroll) body.verticalScroll(rememberScrollState()) else body,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            content()
            Spacer(Modifier.height(Spacing.sm))
        }
    }
}

/** One tool of the bottom toolbar: the glyph over its 11sp label. */
@Composable
fun ToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    width: Dp = 64.dp,
) {
    Column(
        modifier
            .widthIn(min = width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(Radii.md))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = VexmotionColors.accent),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .alpha(if (enabled) 1f else 0.35f)
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // The active tool sits on an ember pill; the rest on nothing.
        Box(
            Modifier.size(width = 40.dp, height = 28.dp)
                .clip(RoundedCornerShape(Radii.md))
                .background(if (active) VexmotionColors.ember else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))),
            contentAlignment = Alignment.Center,
        ) { VexmotionIcon(icon, tint = if (active) VexmotionColors.onAccent else VexmotionColors.fg, size = 24.dp) }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = VexmotionType.caption,
            color = if (active) VexmotionColors.accent else VexmotionColors.fgMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A small label in the panels: what the next control is. */
@Composable
fun PanelLabel(text: String, modifier: Modifier = Modifier) =
    Text(text, style = VexmotionType.label, color = VexmotionColors.fgMuted, modifier = modifier)

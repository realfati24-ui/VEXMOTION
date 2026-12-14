// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah
// SPDX-FileCopyrightText: 2026 VEXMOTION contributors

package app.vexmotion.editor.ui.projects

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.vexmotion.editor.R
import app.vexmotion.editor.ui.components.ChoiceChip
import app.vexmotion.editor.ui.components.VexmotionIcon
import app.vexmotion.editor.ui.components.IconAction
import app.vexmotion.editor.ui.icons.VexmotionIcons
import app.vexmotion.editor.ui.theme.VexmotionColors
import app.vexmotion.editor.ui.theme.VexmotionType
import app.vexmotion.editor.ui.theme.Radii
import app.vexmotion.editor.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * New project: a name, an aspect ratio, a resolution and a frame rate. What is
 * chosen is what `project.create` gets (see [FrameSize]): the timeline, the
 * preview and the export all start from it. A custom aspect takes the ratio's
 * two terms; a custom resolution takes the frame's size in pixels and wins over
 * the aspect.
 */
@Composable
fun NewProjectScreen(onBack: () -> Unit, onCreate: (name: String, width: Int, height: Int, fps: Int) -> Unit) {
    BackHandler(onBack = onBack)
    // A name of its own by default: a second "Untitled" would be refused as a folder that exists.
    val initial = stringResource(R.string.phoneProjects_defaultName, SimpleDateFormat("MMM d HH.mm", Locale.getDefault()).format(Date()))
    val untitled = stringResource(R.string.phoneProjects_untitled)
    var name by rememberSaveable { mutableStateOf(initial) }
    // 0 until RATIOS.size are the presets; RATIOS.size is Custom.
    var ratioIndex by rememberSaveable { mutableIntStateOf(0) }
    var customRatioW by rememberSaveable { mutableStateOf("2") }
    var customRatioH by rememberSaveable { mutableStateOf("1") }
    // 0 until RESOLUTIONS.size are the presets (1080p by default); RESOLUTIONS.size is Custom.
    var resolutionIndex by rememberSaveable { mutableIntStateOf(2) }
    var customW by rememberSaveable { mutableStateOf("1920") }
    var customH by rememberSaveable { mutableStateOf("1080") }
    var fps by rememberSaveable { mutableIntStateOf(30) }

    val customResolution = resolutionIndex == FrameSize.RESOLUTIONS.size
    val ratio = FrameSize.RATIOS.getOrNull(ratioIndex)
    val ratioW = ratio?.width ?: (customRatioW.toIntOrNull() ?: 0)
    val ratioH = ratio?.height ?: (customRatioH.toIntOrNull() ?: 0)
    val size = if (customResolution) {
        FrameSize.exact(customW.toIntOrNull() ?: 0, customH.toIntOrNull() ?: 0)
    } else {
        FrameSize.of(ratioW, ratioH, FrameSize.RESOLUTIONS[resolutionIndex].shortSide)
    }

    Column(Modifier.fillMaxSize().background(VexmotionColors.page).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            IconAction(VexmotionIcons.ChevronLeft, stringResource(R.string.phoneCommon_back), onBack)
            Text(stringResource(R.string.start_newProject), style = VexmotionType.title, color = VexmotionColors.fg, modifier = Modifier.padding(start = Spacing.xs))
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Group(stringResource(R.string.common_name)) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = VexmotionType.body.copy(color = VexmotionColors.fg),
                    cursorBrush = SolidColor(VexmotionColors.accent),
                    decorationBox = { field ->
                        Box(
                            Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(Radii.md)).background(VexmotionColors.launchPanel)
                                .border(1.dp, VexmotionColors.line, RoundedCornerShape(Radii.md)).padding(horizontal = Spacing.md),
                            contentAlignment = Alignment.CenterStart,
                        ) { field() }
                    },
                )
            }

            Group(stringResource(R.string.phonePanels_aspectRatio)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    FrameSize.RATIOS.forEachIndexed { index, option ->
                        AspectTile(option.label, option.width.toFloat() / option.height, ratioIndex == index, !customResolution) { ratioIndex = index }
                    }
                    AspectTile(stringResource(R.string.common_custom), null, ratioIndex == FrameSize.RATIOS.size, !customResolution) { ratioIndex = FrameSize.RATIOS.size }
                }
                if (ratio == null && !customResolution) {
                    Row(Modifier.padding(top = Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        NumberField(customRatioW, stringResource(R.string.common_width), { customRatioW = it }, Modifier.weight(1f))
                        NumberField(customRatioH, stringResource(R.string.common_height), { customRatioH = it }, Modifier.weight(1f))
                    }
                    Text(stringResource(R.string.vexNew_ratioHint), style = VexmotionType.caption, color = VexmotionColors.fgDim, modifier = Modifier.padding(top = Spacing.xs))
                }
            }

            Group(stringResource(R.string.export_resolution)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    FrameSize.RESOLUTIONS.forEachIndexed { index, option ->
                        ChoiceChip(option.label, selected = resolutionIndex == index, onClick = { resolutionIndex = index })
                    }
                    ChoiceChip(stringResource(R.string.common_custom), selected = customResolution, onClick = { resolutionIndex = FrameSize.RESOLUTIONS.size })
                }
                if (customResolution) {
                    Row(Modifier.padding(top = Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        NumberField(customW, stringResource(R.string.common_width), { customW = it }, Modifier.weight(1f))
                        NumberField(customH, stringResource(R.string.common_height), { customH = it }, Modifier.weight(1f))
                    }
                    Text(stringResource(R.string.vexNew_pixelHint), style = VexmotionType.caption, color = VexmotionColors.fgDim, modifier = Modifier.padding(top = Spacing.xs))
                }
            }

            Group(stringResource(R.string.common_frameRate)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    for (rate in FrameSize.FRAME_RATES) {
                        ChoiceChip("$rate fps", selected = fps == rate, onClick = { fps = rate })
                    }
                }
            }

            if (size != null) {
                Text(stringResource(R.string.vexNew_frameSize, "${size.first}x${size.second} · $fps fps"), style = VexmotionType.label, color = VexmotionColors.fgMuted)
            } else {
                Text(stringResource(R.string.vexNew_invalidSize, FrameSize.MIN_SIDE, FrameSize.MAX_SIDE), style = VexmotionType.label, color = VexmotionColors.danger)
            }
            Spacer(Modifier.height(Spacing.sm))
        }
        val shape = RoundedCornerShape(Radii.lg)
        Box(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md).height(54.dp).clip(shape)
                .background(if (size != null) VexmotionColors.primary else VexmotionColors.launchField)
                .clickable(enabled = size != null, role = Role.Button) {
                    if (size != null) onCreate(name.ifBlank { untitled }, size.first, size.second, fps)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.start_create),
                style = VexmotionType.title,
                color = if (size != null) VexmotionColors.onPrimary else VexmotionColors.fgDim,
            )
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, style = VexmotionType.label, color = VexmotionColors.fgMuted)
        Column { content() }
    }
}

/** A ratio drawn at its own proportions, so 9:16 and 21:9 are told apart by sight. */
@Composable
private fun AspectTile(label: String, ratio: Float?, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Radii.md)
    val ink = if (selected) VexmotionColors.accent else VexmotionColors.fgMuted
    Column(
        Modifier.width(68.dp).alpha(if (enabled) 1f else 0.4f).clip(shape)
            .background(if (selected) VexmotionColors.accentSoft else VexmotionColors.launchPanel)
            .border(1.dp, if (selected) VexmotionColors.accent else VexmotionColors.line, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
            if (ratio != null) {
                val w = if (ratio >= 1f) 40f else 40f * ratio
                val h = if (ratio >= 1f) 40f / ratio else 40f
                Box(Modifier.size(w.dp, h.dp).border(1.5.dp, ink, RoundedCornerShape(3.dp)))
            } else {
                VexmotionIcon(VexmotionIcons.Sliders, tint = ink, size = 24.dp)
            }
        }
        Text(label, style = VexmotionType.label, color = if (selected) VexmotionColors.accent else VexmotionColors.fg, maxLines = 1)
    }
}

@Composable
private fun NumberField(value: String, label: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(5)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = VexmotionType.body.copy(color = VexmotionColors.fg),
        cursorBrush = SolidColor(VexmotionColors.accent),
        modifier = modifier,
        decorationBox = { field ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(Radii.md)).background(VexmotionColors.launchPanel)
                    .border(1.dp, VexmotionColors.line, RoundedCornerShape(Radii.md)).padding(horizontal = Spacing.md, vertical = Spacing.sm),
            ) {
                Text(label, style = VexmotionType.caption, color = VexmotionColors.fgDim)
                field()
            }
        },
    )
}

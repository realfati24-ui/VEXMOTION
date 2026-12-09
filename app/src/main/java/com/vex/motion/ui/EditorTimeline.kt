package com.vex.motion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.engine.StackItem
import kotlin.math.abs
import kotlin.math.sin

const val TIMELINE_SECONDS = 30f

enum class Tool(val label: String, val icon: Ic) {
    Media("Media", Ic.Video), Audio("Audio", Ic.Music), Text("Text", Ic.TextT),
    Shapes("Shapes", Ic.Shapes), Effects("Effects", Ic.Wand), Transform("Transform", Ic.Transform)
}

fun timecode(t: Float): String {
    val total = (t * 100f).toInt().coerceAtLeast(0)
    val cs = total % 100
    val s = (total / 100) % 60
    val m = (total / 6000) % 60
    val h = total / 360000
    return String.format(java.util.Locale.US, "%02d:%02d:%02d:%02d", h, m, s, cs)
}

// ------------------------------------------------------------------ transport

@Composable
fun TransportBar(
    canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit,
    playing: Boolean, onPlay: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    compareEnabled: Boolean, onCompareHold: (Boolean) -> Unit, onFullscreen: () -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            IconBtn(Ic.Undo, onUndo, enabled = canUndo, size = 40.dp, bg = Color.Transparent, tint = C.TextLo)
            IconBtn(Ic.Redo, onRedo, enabled = canRedo, size = 40.dp, bg = Color.Transparent, tint = C.TextLo)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Ic.Prev, onPrev, size = 40.dp, bg = Color.Transparent, tint = Color.White)
            IconBtn(if (playing) Ic.Pause else Ic.Play, onPlay, size = 48.dp, bg = Color(0x1FFFFFFF), tint = Color.White)
            IconBtn(Ic.Next, onNext, size = 40.dp, bg = Color.Transparent, tint = Color.White)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
            HoldIconBtn(Ic.Compare, onCompareHold, enabled = compareEnabled, size = 40.dp, bg = Color.Transparent, tint = C.TextLo)
            IconBtn(Ic.Expand, onFullscreen, size = 40.dp, bg = Color.Transparent, tint = C.TextLo)
        }
    }
}

// ------------------------------------------------------------------ timeline

private val LANE_H = 34.dp
private val LANE_GAP = 5.dp
private val RULER_H = 46.dp
private val LABEL_W = 80.dp
private val KEY_MARKS = listOf(0.39f, 0.64f, 0.94f)

@Composable
fun TimelineSection(
    time: Float, duration: Float, frame: ImageBitmap?, thumbs: List<ImageBitmap>, isVideo: Boolean,
    trimIn: Float, trimOut: Float, onTrim: (Float, Float) -> Unit,
    audioLabel: String?, audioDim: Boolean,
    stack: List<StackItem>, selected: Long?,
    onSeek: (Float) -> Unit, onSelect: (StackItem, Float) -> Unit,
    onVideo: () -> Unit, onAudio: () -> Unit, onText: () -> Unit, onShapes: () -> Unit, onEffects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fx = stack.filter { !it.isSticker }
    val stickers = stack.filter { it.isSticker }
    val dur = duration.coerceAtLeast(0.1f)
    Row(modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Column(Modifier.width(LABEL_W)) {
            Box(Modifier.height(RULER_H), contentAlignment = Alignment.CenterStart) {
                Text(timecode(time), color = C.TextLo, fontSize = 10.sp, maxLines = 1)
            }
            LaneLabel(Ic.Video, "Video", true, onVideo); Spacer(Modifier.height(LANE_GAP))
            LaneLabel(Ic.Music, "Audio", false, onAudio); Spacer(Modifier.height(LANE_GAP))
            LaneLabel(Ic.TextT, "Text", false, onText); Spacer(Modifier.height(LANE_GAP))
            LaneLabel(Ic.Shapes, "Shapes", false, onShapes); Spacer(Modifier.height(LANE_GAP))
            LaneLabel(Ic.Wand, "Effects", false, onEffects)
        }
        Spacer(Modifier.width(6.dp))
        BoxWithConstraints(Modifier.weight(1f)) {
            val w = maxWidth
            Column {
                Ruler(dur, onSeek)
                VideoLane(isVideo, frame, thumbs, trimIn, trimOut, dur, onTrim, onVideo); Spacer(Modifier.height(LANE_GAP))
                AudioLane(audioLabel, audioDim, onAudio); Spacer(Modifier.height(LANE_GAP))
                DiamondLane(emptyList(), selected, false, listOf(0.34f, 0.70f), onSelect = { _, _ -> }, onTapLane = onText); Spacer(Modifier.height(LANE_GAP))
                DiamondLane(stickers, selected, false, emptyList(), onSelect = onSelect, onTapLane = onShapes); Spacer(Modifier.height(LANE_GAP))
                DiamondLane(fx, selected, true, emptyList(), onSelect = onSelect, onTapLane = onEffects)
            }
            // playhead
            val px = w * (time / dur).coerceIn(0f, 1f)
            Box(Modifier.matchParentSize()) {
                Box(Modifier.offset(x = px - 1.dp).width(2.dp).fillMaxHeight().background(C.Red))
                Box(Modifier.offset(x = px - 4.5.dp).size(9.dp).clip(CircleShape).background(C.Red))
            }
        }
    }
}

@Composable
private fun LaneLabel(icon: Ic, name: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.fillMaxWidth().height(LANE_H).clip(shape).background(Color(0xFF181315))
            .border(1.dp, if (active) Color(0x55FFFFFF) else Color(0x14FFFFFF), shape)
            .clickable(onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon24(icon, tint = Color(0xFFE9E4E4), size = 16.dp)
        Spacer(Modifier.width(7.dp))
        Text(name, color = Color(0xFFE9E4E4), fontSize = 11.sp, maxLines = 1)
    }
}

private fun mmss(sec: Float): String {
    val t = sec.toInt().coerceAtLeast(0)
    return String.format(java.util.Locale.US, "%02d:%02d", t / 60, t % 60)
}

@Composable
private fun Ruler(duration: Float, onSeek: (Float) -> Unit) {
    Column(
        Modifier.fillMaxWidth().height(RULER_H)
            .pointerInput(duration) { detectTapGestures { o -> onSeek((o.x / size.width * duration).coerceIn(0f, duration)) } }
            .pointerInput(duration) { detectHorizontalDragGestures { ch, _ -> ch.consume(); onSeek((ch.position.x / size.width * duration).coerceIn(0f, duration)) } }
    ) {
        Row(Modifier.fillMaxWidth().height(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf(0f, duration / 3f, duration * 2f / 3f, duration).forEach { Text(mmss(it), color = C.TextLo, fontSize = 9.sp, maxLines = 1) }
        }
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val n = 30
            for (i in 0..n) {
                val x = size.width * i / n
                val h = if (i % 5 == 0) size.height else size.height * 0.5f
                drawLine(Color(0x55FFFFFF), Offset(x, size.height), Offset(x, size.height - h), 1f)
            }
        }
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            KEY_MARKS.forEach { f ->
                keyframe(Offset(size.width * f, size.height / 2f), 5.dp.toPx(), fill = Color(0x00000000), outline = Color.White)
            }
        }
    }
}

@Composable
private fun VideoLane(
    isVideo: Boolean, frame: ImageBitmap?, thumbs: List<ImageBitmap>,
    trimIn: Float, trimOut: Float, duration: Float, onTrim: (Float, Float) -> Unit, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val inS by rememberUpdatedState(trimIn)
    val outS by rememberUpdatedState(trimOut)
    val trimS by rememberUpdatedState(onTrim)
    val minGap = (0.5f / duration).coerceIn(0.02f, 0.5f)
    BoxWithConstraints(Modifier.fillMaxWidth().height(LANE_H).clip(shape).background(Color(0xFF120D0E)).clickable(onClick = onClick)) {
        val w = maxWidth
        val wPx = with(LocalDensity.current) { w.toPx() }
        Row(Modifier.fillMaxSize()) {
            if (isVideo && thumbs.isNotEmpty()) {
                thumbs.forEach { t -> Image(t, null, Modifier.weight(1f).fillMaxHeight(), contentScale = ContentScale.Crop) }
            } else {
                repeat(4) {
                    if (frame != null) Image(frame, null, Modifier.weight(1f).fillMaxHeight(), contentScale = ContentScale.Crop)
                    else Box(Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
        if (isVideo) {
            // area di luar trim digelapkan
            Box(Modifier.offset(x = 0.dp).width(w * trimIn).fillMaxHeight().background(Color(0xAA000000)))
            Box(Modifier.offset(x = w * trimOut).width(w * (1f - trimOut)).fillMaxHeight().background(Color(0xAA000000)))
            // bingkai putih area terpilih
            Box(Modifier.offset(x = w * trimIn).width(w * (trimOut - trimIn)).fillMaxHeight().border(1.5.dp, Color.White, shape))
            // pegangan kiri/kanan
            Box(
                Modifier.offset(x = w * trimIn).width(14.dp).fillMaxHeight().background(Color.White, RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                    .pointerInput(wPx) { detectHorizontalDragGestures { ch, dx -> ch.consume(); trimS((inS + dx / wPx).coerceIn(0f, outS - minGap), outS) } }
            )
            Box(
                Modifier.offset(x = w * trimOut - 14.dp).width(14.dp).fillMaxHeight().background(Color.White, RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                    .pointerInput(wPx) { detectHorizontalDragGestures { ch, dx -> ch.consume(); trimS(inS, (outS + dx / wPx).coerceIn(inS + minGap, 1f)) } }
            )
        } else {
            Box(Modifier.fillMaxSize().border(1.5.dp, Color.White, shape))
            Box(Modifier.align(Alignment.CenterStart).width(5.dp).fillMaxHeight().background(Color.White))
        }
    }
}

@Composable
private fun AudioLane(label: String?, dim: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(LANE_H).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1B1517)).clickable(onClick = onClick)) {
        Canvas(Modifier.fillMaxSize().alpha(if (dim) 0.3f else 1f)) {
            val step = 4.dp.toPx()
            val count = (size.width / step).toInt()
            for (i in 0 until count) {
                val a = abs(sin(i * 0.55f) * 0.6f + sin(i * 0.17f + 1f) * 0.4f)
                val h = (size.height * (0.15f + 0.75f * a)).coerceAtMost(size.height - 4f)
                val x = i * step + step / 2f
                drawLine(Color(0xFF8B8386), Offset(x, size.height / 2f - h / 2f), Offset(x, size.height / 2f + h / 2f), 2.dp.toPx())
            }
        }
        if (label != null) Text(label, color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.Center).clip(RoundedCornerShape(50)).background(Color(0xAA000000)).padding(horizontal = 8.dp, vertical = 2.dp))
    }
}

@Composable
private fun DiamondLane(
    items: List<StackItem>, selected: Long?, red: Boolean, decor: List<Float>,
    onSelect: (StackItem, Float) -> Unit, onTapLane: () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    val bg = if (red) Brush.horizontalGradient(listOf(Color(0xFF6E0F1B), Color(0xFF4A0B14))) else Brush.horizontalGradient(listOf(Color(0xFF1B1517), Color(0xFF1B1517)))
    BoxWithConstraints(Modifier.fillMaxWidth().height(LANE_H).clip(shape).background(bg).clickable(onClick = onTapLane)) {
        val w = maxWidth
        decor.forEach { f ->
            Canvas(Modifier.offset(x = w * f - 7.dp, y = (LANE_H - 14.dp) / 2).size(14.dp).alpha(0.35f)) { keyframe(Offset(size.width / 2f, size.height / 2f), 5.dp.toPx()) }
        }
        items.forEachIndexed { i, s ->
            val f = (i + 1f) / (items.size + 1f)
            val sel = s.uid == selected
            Canvas(
                Modifier.offset(x = w * f - 10.dp, y = (LANE_H - 20.dp) / 2).size(20.dp)
                    .alpha(if (s.enabled) 1f else 0.4f).clickable { onSelect(s, f) }
            ) {
                keyframe(Offset(size.width / 2f, size.height / 2f), 6.5.dp.toPx(), fill = if (sel) C.Red else Color.White, outline = if (sel) Color.White else Color(0xFF2A1014))
            }
        }
    }
}

// ------------------------------------------------------------------ toolbar bawah

@Composable
fun ToolBar(active: Tool, onTool: (Tool) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0xF2080506))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
            Tool.values().forEach { t ->
                val on = t == active
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { onTool(t) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                ) {
                    Icon24(t.icon, tint = if (on) C.Red else Color(0xFFD9D2D3), size = 22.dp)
                    Spacer(Modifier.height(3.dp))
                    Text(t.label, color = if (on) C.Red else Color(0xFFD9D2D3), fontSize = 10.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                }
            }
        }
    }
}

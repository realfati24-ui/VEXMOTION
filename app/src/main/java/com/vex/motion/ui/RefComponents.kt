package com.vex.motion.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pengaturan proyek dari layar New Project. */
data class ProjectSettings(
    val name: String = "New Project",
    val resolution: String = "1080p",
    val aspect: String = "16:9",
    val fps: Int = 30
)

/** Chip pilihan (Resolution, Frame Rate, kategori efek). Terpilih = merah pekat, lainnya gelap berbingkai tipis. */
@Composable
fun SelChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 30.dp, fontSize: Int = 12) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.height(height).clip(shape)
            .background(if (selected) Brush.verticalGradient(listOf(Color(0xFFC21A2E), Color(0xFF8E1020))) else Brush.verticalGradient(listOf(Color(0xFF1C1618), Color(0xFF141012))))
            .border(1.dp, if (selected) Color(0x99FF4D61) else Color(0x22FFFFFF), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (selected) Color.White else Color(0xFFD9D2D3), fontSize = fontSize.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
    }
}

/** Tombol merah lebar bergaya referensi (pil dengan gradasi merah gelap dan tepi terang). */
@Composable
fun RedPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 46.dp, enabled: Boolean = true) {
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier.height(height).clip(shape)
            .background(Brush.verticalGradient(if (enabled) listOf(Color(0xFFC91C31), Color(0xFF7E0C1B)) else listOf(Color(0xFF3A2A2D), Color(0xFF2A1F21))))
            .border(1.dp, Color(0x66FF6B7C), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
}

/** Slider referensi: label di kiri atas, nilai di kanan atas, trek tipis, titik merah. */
@Composable
fun RefSlider(
    label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true
) {
    Column(modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color(0xFFE9E4E4), fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = Color(0xFFE9E4E4), fontSize = 12.sp, textAlign = TextAlign.End)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, enabled = enabled,
            modifier = Modifier.height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = C.Red, activeTrackColor = C.Red, inactiveTrackColor = Color(0xFF3A3436),
                disabledThumbColor = C.Red, disabledActiveTrackColor = C.Red, disabledInactiveTrackColor = Color(0xFF3A3436)
            )
        )
    }
}

/** Kotak angka dengan tombol − dan + (Position X / Y). */
@Composable
fun Stepper(value: String, onMinus: () -> Unit, onPlus: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier.height(34.dp).alpha(if (enabled) 1f else 0.4f).clip(shape).background(Color(0xFF191416)).border(1.dp, Color(0x22FFFFFF), shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(32.dp).height(34.dp).clickable(enabled = enabled, onClick = onMinus), contentAlignment = Alignment.Center) { Icon24(Ic.Minus, tint = Color(0xFFE9E4E4), size = 14.dp) }
        Text(value, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        Box(Modifier.width(32.dp).height(34.dp).clickable(enabled = enabled, onClick = onPlus), contentAlignment = Alignment.Center) { Icon24(Ic.Plus, tint = Color(0xFFE9E4E4), size = 14.dp) }
    }
}

/** Panel gelap dengan pendar merah di kiri atas, dipakai semua panel bawah editor. */
fun Modifier.refPanel(radius: Dp = 22.dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(Brush.verticalGradient(listOf(Color(0xFF2A0E14), Color(0xFF120A0C), Color(0xFF0B0809))))
    .border(1.dp, Brush.verticalGradient(listOf(Color(0x66FF2A40), Color(0x14FFFFFF))), RoundedCornerShape(radius))

/** Baris judul panel: panah kembali, judul, aksi di kanan. */
@Composable
fun PanelHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(start = 6.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBtn(Ic.Back, onBack, size = 38.dp, bg = Color.Transparent)
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 4.dp))
        actions()
    }
}

/** Roda warna (hue ring). Titik putih menandai posisi pilihan (-1..1 di kedua sumbu). */
@Composable
fun ColorWheel(px: Float, py: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        if (r < 2f) return@Canvas
        val hues = List(13) { i -> Color.hsv((i * 30f) % 360f, 1f, 1f) }
        drawCircle(Brush.sweepGradient(hues, c), r, c)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color(0x00FFFFFF)), c, r), r, c)
        drawCircle(Color(0x66000000), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
        val k = Offset(c.x + px.coerceIn(-1f, 1f) * r * 0.9f, c.y + py.coerceIn(-1f, 1f) * r * 0.9f)
        drawCircle(Color.White, 7.dp.toPx(), k)
        drawCircle(Color(0xFF222222), 5.dp.toPx(), k)
    }
}

/** Cincin progres merah dengan pendar (layar Export). */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val d = size.minDimension - stroke * 2f
            val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
            drawArc(Color(0xFF2A2124), -90f, 360f, false, tl, androidx.compose.ui.geometry.Size(d, d), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawArc(Color(0x55FF1E36), -90f, 360f * progress.coerceIn(0f, 1f), false, tl, androidx.compose.ui.geometry.Size(d, d),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke + 8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawArc(Color(0xFFFF2A40), -90f, 360f * progress.coerceIn(0f, 1f), false, tl, androidx.compose.ui.geometry.Size(d, d),
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        content()
    }
}

/** Belah ketupat (keyframe) di timeline. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.keyframe(center: Offset, r: Float, fill: Color = Color.White, outline: Color = Color(0xFF2A1014)) {
    val p = Path()
    p.moveTo(center.x, center.y - r); p.lineTo(center.x + r, center.y); p.lineTo(center.x, center.y + r); p.lineTo(center.x - r, center.y); p.close()
    drawPath(p, fill)
    drawPath(p, outline, style = androidx.compose.ui.graphics.drawscope.Stroke(1f))
}

@Composable
fun Dot(color: Color, size: Dp) { Box(Modifier.size(size).clip(CircleShape).background(color)) }

@Composable
fun VGap(h: Dp) { Spacer(Modifier.height(h)) }

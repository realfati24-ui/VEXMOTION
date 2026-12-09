package com.vex.motion.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

val EXPORT_RES = listOf("720p", "1080p", "2K", "4K")
val EXPORT_FORMATS = listOf("JPG", "PNG")
val EXPORT_FORMATS_VIDEO = listOf("MP4")

/** Layar Export: resolusi, frame rate, format, cincin progres, kualitas. stage: 0 siap, 1 berjalan, 2 selesai. */
@Composable
fun ExportScreen(
    res: String, onRes: (String) -> Unit, fps: Int, onFps: (Int) -> Unit,
    formats: List<String>, format: String, onFormat: (String) -> Unit, quality: Float, onQuality: (Float) -> Unit,
    stage: Int, progress: Float, onBack: () -> Unit, onExport: () -> Unit, onShare: () -> Unit
) {
    val p by animateFloatAsState(progress, tween(350), label = "exportProgress")
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            PanelHeader("Export", onBack, Modifier.padding(top = 8.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(10.dp))
                Column(Modifier.fillMaxWidth()) {
                    Text("Format", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EXPORT_RES.forEach { r -> SelChip(r, res == r, { if (stage != 1) onRes(r) }, Modifier.weight(1f), height = 34.dp, fontSize = 12) }
                    }
                    Text("Frame Rates", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(30, 60).forEach { f -> SelChip("$f FPS", fps == f, { if (stage != 1) onFps(f) }, Modifier.weight(1f), height = 34.dp, fontSize = 12) }
                        FormatDropdown(formats, format, onFormat, Modifier.weight(1f), enabled = stage != 1)
                    }
                    Text("Format", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    FormatDropdown(formats, format, onFormat, Modifier.fillMaxWidth(), enabled = stage != 1, label = "Format")
                }
                Spacer(Modifier.height(26.dp))
                ProgressRing(p, Modifier.size(150.dp)) {
                    Text("${(p * 100f).roundToInt()}%", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when (stage) { 1 -> "Exporting…"; 2 -> "Selesai, tersimpan di Galeri"; else -> "Siap diekspor" },
                    color = if (stage == 2) C.RedHi else Color(0xFFE9E4E4), fontSize = 13.sp
                )
                Spacer(Modifier.height(22.dp))
                RefSlider("Quality", "${(quality * 100f).roundToInt()}%", quality, 0.3f..1f, { if (stage != 1) onQuality(it) }, enabled = format != "PNG" && stage != 1)
                if (format == "PNG") Text("PNG tanpa kompresi, kualitas tidak dipakai.", color = C.TextLo, fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp))
                Spacer(Modifier.height(16.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (stage == 2) GhostButton("Share", onShare, Modifier.weight(1f), icon = Ic.Share, height = 48.dp)
                RedPillButton(if (stage == 1) "Exporting…" else if (stage == 2) "Export Lagi" else "Export", onExport, Modifier.weight(1f), height = 48.dp, enabled = stage != 1)
            }
        }
    }
}

@Composable
private fun FormatDropdown(options: List<String>, value: String, onSelect: (String) -> Unit, modifier: Modifier, enabled: Boolean, label: String? = null) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(34.dp).clip(shape).background(Color(0xFF191416)).border(1.dp, Color(0x22FFFFFF), shape)
                .clickable(enabled = enabled) { open = true }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (label != null) Text(label, color = C.TextLo, fontSize = 12.sp, modifier = Modifier.weight(1f))
            else Spacer(Modifier.weight(1f))
            Text(value, color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Icon24(Ic.Down, tint = Color(0xFFE9E4E4), size = 14.dp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.background(C.Card)) {
            options.forEach { f -> DropdownMenuItem(text = { Text(f, color = Color.White, fontSize = 13.sp) }, onClick = { onSelect(f); open = false }) }
        }
    }
}

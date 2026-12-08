package com.vex.motion.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.ui.ExportPrefs.RES_LABELS
import com.vex.motion.ui.ExportPrefs.RES_SIDES

/** Pilihan resolusi ekspor (sisi terpanjang, piksel). 0 = ukuran asli. */
object ExportPrefs {
    val RES_LABELS = listOf("Original", "720p", "1080p", "2K", "4K")
    val RES_SIDES = listOf(0, 1280, 1920, 2560, 3840)
    val RATIO_LABELS = listOf("Original", "1:1", "4:5", "9:16", "16:9")
    val RATIO_VALUES = listOf(0f, 1f, 0.8f, 0.5625f, 1.7778f)
}

@Composable
fun NewProjectScreen(onBack: () -> Unit, onCreate: (ImageSource) -> Unit) {
    var name by remember { mutableStateOf("") }
    var res by remember { mutableIntStateOf(2) }
    var ratio by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onCreate(ImageSource(uri = uri, name = name.trim().ifEmpty { null }, maxSide = RES_SIDES[res], ratio = ExportPrefs.RATIO_VALUES[ratio]))
    }
    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ic.Back, onBack, size = 44.dp, bg = Color.Transparent)
                Text("New Project", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 8.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(10.dp))
                Label("Project Name")
                BasicTextField(
                    value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                    textStyle = TextStyle(color = C.TextHi, fontSize = 15.sp), cursorBrush = SolidColor(C.RedHi),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x12FFFFFF)).padding(horizontal = 16.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (name.isEmpty()) Text("Project Name", color = C.TextLo, fontSize = 15.sp)
                            inner()
                        }
                    }
                )
                Spacer(Modifier.height(24.dp))
                Label("Export Resolution")
                ChipRow(RES_LABELS, res) { res = it }
                Text("Sisi terpanjang: ${if (RES_SIDES[res] == 0) "ukuran asli foto" else "${RES_SIDES[res]} px"}. Bisa diubah lagi saat Export.", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(24.dp))
                Label("Aspect Ratio")
                ChipRow(ExportPrefs.RATIO_LABELS, ratio) { ratio = it }
                Text("Foto dipotong dari tengah mengikuti rasio yang dipilih.", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
            Box(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                GradientButton("Create Project", { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth(), icon = Ic.Image, height = 54.dp)
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, color = C.TextHi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
fun ChipRow(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, l -> item { Chip(l, i == selected, { onSelect(i) }) } }
    }
}

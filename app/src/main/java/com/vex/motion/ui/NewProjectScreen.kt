package com.vex.motion.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Layar New Project: nama, resolusi, rasio, frame rate. "Create Project" membuka galeri untuk memilih media. */
@Composable
fun NewProjectScreen(onBack: () -> Unit, onCreate: (ImageSource) -> Unit) {
    var name by remember { mutableStateOf("") }
    var resolution by remember { mutableStateOf("1080p") }
    var aspect by remember { mutableStateOf("16:9") }
    var fps by remember { mutableStateOf(30) }
    var pending by remember { mutableStateOf(ProjectSettings()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onCreate(ImageSource(uri = uri, settings = pending))
    }

    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ic.Back, onBack, size = 44.dp, bg = Color.Transparent)
                Text("New Project", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp))
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(10.dp))
                Section("Project Name") {
                    BasicTextField(
                        value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp), cursorBrush = SolidColor(C.RedHi),
                        modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF151012))
                            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                if (name.isEmpty()) Text("Project Name", color = C.TextLo, fontSize = 14.sp)
                                inner()
                            }
                        }
                    )
                }
                Section("Resolution") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("1080p", "4K").forEach { r -> SelChip(r, resolution == r, { resolution = r }, Modifier.weight(1f), height = 36.dp, fontSize = 13) }
                    }
                }
                Section("Aspect Ratio") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("9:16", "16:9").forEach { r -> SelChip(r, aspect == r, { aspect = r }, Modifier.weight(1f), height = 36.dp, fontSize = 13) }
                    }
                }
                Section("Frame Rate") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(30, 60).forEach { f -> SelChip("$f FPS", fps == f, { fps = f }, Modifier.weight(1f), height = 36.dp, fontSize = 13) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Media pertama (foto atau video) dipilih dari galeri setelah ini. Resolusi menjadi target ekspor awal; rasio dan frame rate disimpan sebagai info proyek.",
                    color = C.TextLo, fontSize = 12.sp, lineHeight = 17.sp
                )
            }
            RedPillButton(
                "Create Project",
                {
                    pending = ProjectSettings(name.trim().ifBlank { "New Project" }, resolution, aspect, fps)
                    picker.launch(MEDIA_TYPES)
                },
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), height = 48.dp
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 22.dp)) {
        Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
        content()
    }
}

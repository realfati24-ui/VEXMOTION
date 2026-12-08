package com.vex.motion.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.CrashLogger
import com.vex.motion.data.Prefs
import com.vex.motion.data.Project
import com.vex.motion.data.ProjectStore
import com.vex.motion.effects.Library
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HomeTab { Home, Tutorials, Projects, Elements }

@Composable
fun HomeScreen(onPick: (ImageSource) -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val lib by produceState(Library.peek() ?: Library.EMPTY) {
        if (Library.peek() == null) value = withContext(Dispatchers.Default) { runCatching { Library.get(app) }.getOrDefault(Library.EMPTY) }
    }
    val store = remember { ProjectStore(ctx) }
    var projects by remember { mutableStateOf(store.all()) }
    var crash by remember { mutableStateOf(CrashLogger.read(ctx)) }
    var tab by remember { mutableStateOf(HomeTab.Home) }
    var pendingKey by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPick(ImageSource(uri = uri, startKey = pendingKey))
        pendingKey = null
    }
    fun pickPhoto(key: String? = null) { pendingKey = key; picker.launch("image/*") }
    fun openProject(p: Project) { onPick(ImageSource(uri = Uri.parse(p.uri))) }

    BackHandler(enabled = tab != HomeTab.Home) { tab = HomeTab.Home }

    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    HomeTab.Home -> HomeContent(
                        projects = projects, crash = crash,
                        onNew = { pickPhoto() },
                        onTemplates = { tab = HomeTab.Elements },
                        onProjects = { tab = HomeTab.Projects },
                        onTutorials = { tab = HomeTab.Tutorials },
                        onSettings = { showSettings = true },
                        onCrown = { Toast.makeText(ctx, "Semua fitur VexMotion gratis, tanpa langganan.", Toast.LENGTH_SHORT).show() },
                        onOpen = { openProject(it) },
                        onLong = { deleteTarget = it },
                        onHideCrash = { CrashLogger.clear(ctx); crash = null }
                    )
                    HomeTab.Tutorials -> TutorialsContent()
                    HomeTab.Projects -> ProjectsContent(projects, onOpen = { openProject(it) }, onLong = { deleteTarget = it })
                    HomeTab.Elements -> ElementsContent(lib, onPickItem = { pickPhoto(it) })
                }
            }
            BottomNav(tab, onTab = { tab = it }, onAdd = { pickPhoto() })
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Pengaturan", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text("VexMotion 1.1. Editor foto berbasis GPU, tanpa akun dan tanpa internet.", fontSize = 13.sp)
                    Spacer(Modifier.height(14.dp))
                    GhostButton("Hapus riwayat efek terbaru", {
                        Prefs(ctx).clearRecents()
                        Toast.makeText(ctx, "Riwayat efek dihapus", Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.fillMaxWidth(), height = 42.dp)
                    Spacer(Modifier.height(8.dp))
                    GhostButton("Kosongkan daftar proyek", {
                        store.clear(); projects = emptyList()
                        Toast.makeText(ctx, "Daftar proyek dikosongkan (foto di Galeri tetap ada)", Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.fillMaxWidth(), height = 42.dp)
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Tutup", color = C.RedHi) } }
        )
    }
    deleteTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Hapus dari daftar?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("\"${t.name}\" dihapus dari daftar proyek. Fotonya di Galeri tidak ikut terhapus.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { store.remove(t.uri); projects = store.all(); deleteTarget = null }) { Text("Hapus", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal", color = C.TextLo) } }
        )
    }
}

// ------------------------------------------------------------------ Beranda

@Composable
private fun HomeContent(
    projects: List<Project>, crash: String?,
    onNew: () -> Unit, onTemplates: () -> Unit, onProjects: () -> Unit, onTutorials: () -> Unit, onSettings: () -> Unit,
    onCrown: () -> Unit, onOpen: (Project) -> Unit, onLong: (Project) -> Unit, onHideCrash: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            VexWordmark(fontSize = 26, logoSize = 50.dp)
            Spacer(Modifier.weight(1f))
            IconBtn(Ic.Crown, onCrown, tint = Color.White, size = 44.dp, bg = Color.Transparent)
            IconBtn(Ic.Gear, onSettings, tint = Color.White, size = 44.dp, bg = Color.Transparent)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(80.dp).glass(24.dp).clickable(onClick = onNew).padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon24(Ic.Plus, tint = Color.White, size = 40.dp)
            Spacer(Modifier.width(20.dp))
            Text("New Project", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Icon24(Ic.Right, tint = C.TextHi, size = 24.dp)
        }
        Spacer(Modifier.height(8.dp))
        MenuRow(Ic.Templates, "Templates", onTemplates)
        MenuRow(Ic.Folder, "Projects", onProjects)
        MenuRow(Ic.Cap, "Tutorials", onTutorials)
        MenuRow(Ic.Gear, "Settings", onSettings)
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(1.dp).background(C.Line))
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Your Projects", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onProjects).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("See All", color = C.TextHi, fontSize = 14.sp)
                Spacer(Modifier.width(2.dp))
                Icon24(Ic.Right, tint = C.TextHi, size = 16.dp)
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val shown = projects.take(2)
            for (i in 0 until 2) {
                val p = shown.getOrNull(i)
                if (p != null) ProjectCard(p, Modifier.weight(1f), { onOpen(p) }, { onLong(p) })
                else EmptyProjectCard(Modifier.weight(1f), onNew)
            }
        }
        crash?.let { log ->
            Spacer(Modifier.height(20.dp))
            Column(Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF3A1822)).padding(14.dp)) {
                Text("Aplikasi sempat berhenti pada sesi sebelumnya", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(log.lineSequence().firstOrNull { it.startsWith("GPU:") } ?: "", color = Color(0xCCFFFFFF), fontSize = 11.sp)
                Text(log.lineSequence().firstOrNull { it.contains("Exception") || it.contains("Error") } ?: "", color = Color(0xCCFFFFFF), fontSize = 11.sp, maxLines = 3)
                Spacer(Modifier.height(8.dp))
                Text("Sembunyikan", color = C.RedHi, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onHideCrash))
            }
        }
    }
}

@Composable
private fun MenuRow(ic: Ic, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 28.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon24(ic, tint = Color.White, size = 30.dp)
        Spacer(Modifier.width(24.dp))
        Text(label, color = C.TextHi, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Icon24(Ic.Right, tint = C.TextLo, size = 22.dp)
    }
}

private fun subtitle(p: Project): String =
    "${p.w}×${p.h} • " + SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(p.time))

@Composable
private fun ProjectCard(p: Project, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit) {
    Column(modifier.pointerInput(p.uri) { detectTapGestures(onTap = { onClick() }, onLongPress = { onLong() }) }) {
        UriThumb(
            p.uri,
            Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(14.dp)).border(1.dp, C.RedLine, RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.height(8.dp))
        Text(p.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(subtitle(p), color = C.TextLo, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
private fun EmptyProjectCard(modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        SparkleThumb(Modifier.fillMaxWidth().aspectRatio(1.78f).clip(RoundedCornerShape(14.dp)).border(1.dp, C.RedLine, RoundedCornerShape(14.dp)))
        Spacer(Modifier.height(8.dp))
        Text("Belum ada proyek", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text("Ketuk untuk mulai", color = C.TextLo, fontSize = 12.sp, maxLines = 1)
    }
}

// ------------------------------------------------------------------ Tab lain

@Composable
private fun TabTitle(text: String, sub: String? = null) {
    Column(Modifier.padding(start = 24.dp, end = 20.dp, top = 26.dp, bottom = 12.dp)) {
        Text(text, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        if (sub != null) Text(sub, color = C.TextLo, fontSize = 13.sp)
    }
}

private val TIPS = listOf(
    "Mulai dari satu foto" to "Ketuk New Project, pilih foto dari Galeri, lalu ketuk tombol + merah untuk membuka daftar Effects.",
    "Susun lapisan" to "Setiap efek menjadi satu lapisan di timeline. Ketuk ikon mata untuk mematikannya, tombol Prev/Next untuk berpindah lapisan.",
    "Bandingkan dengan aslinya" to "Tekan dan tahan tombol Play di tengah untuk melihat foto asli, lepas untuk kembali ke hasil.",
    "Stiker dan Move & Transform" to "Pilih stiker, lalu geser, cubit, dan putar langsung di preview, atau seret kotak X, Y, Z ke kiri dan kanan.",
    "Simpan dan impor preset" to "Ikon bookmark di bawah preview menyimpan susunan preset. Impor file .xml, .json, .alp, atau .zip lewat Effects, tab Preset Saya."
)

@Composable
private fun TutorialsContent() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
        TabTitle("Tutorials", "Lima langkah singkat memakai VexMotion")
        TIPS.forEachIndexed { i, (title, body) ->
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).glass(20.dp).padding(16.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(C.Red, C.RedDeep))), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(body, color = C.TextLo, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun ProjectsContent(projects: List<Project>, onOpen: (Project) -> Unit, onLong: (Project) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TabTitle("Projects", if (projects.isEmpty()) null else "${projects.size} hasil tersimpan. Tekan lama untuk menghapus dari daftar.")
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 60.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SparkleThumb(Modifier.size(120.dp).clip(RoundedCornerShape(22.dp)).border(1.dp, C.RedLine, RoundedCornerShape(22.dp)))
                    Spacer(Modifier.height(14.dp))
                    Text("Belum ada proyek", color = C.TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Hasil yang kamu simpan akan muncul di sini.", color = C.TextLo, fontSize = 13.sp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                gridItems(projects, key = { it.uri }) { p -> ProjectCard(p, Modifier, { onOpen(p) }, { onLong(p) }) }
            }
        }
    }
}

@Composable
private fun ElementsContent(lib: Library, onPickItem: (String) -> Unit) {
    var sec by remember { mutableIntStateOf(0) }
    var sub by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabTitle("Elements", "Ketuk satu elemen, pilih foto, dan langsung terpasang")
        if (lib.sections.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Memuat pustaka…", color = C.TextLo, fontSize = 13.sp) }
        } else {
            val s = lib.sections[sec.coerceIn(0, lib.sections.size - 1)]
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
                lib.sections.forEachIndexed { i, x -> item { UnderlineTab("${x.title} ${x.count}", i == sec, { sec = i; sub = 0 }) } }
            }
            if (s.subs.size > 1) {
                Spacer(Modifier.height(8.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.subs.forEachIndexed { i, x -> item { Pill(x.title, i == sub, { sub = i }) } }
                }
            }
            Spacer(Modifier.height(10.dp))
            val items = s.subs.getOrNull(sub.coerceIn(0, (s.subs.size - 1).coerceAtLeast(0)))?.items ?: emptyList()
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                gridItems(items.distinctBy { it.key }, key = { it.key }) { it0 ->
                    LibCard(it0, false, onTap = { onPickItem(it0.key) }, onLong = {})
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Navigasi bawah

@Composable
private fun BottomNav(tab: HomeTab, onTab: (HomeTab) -> Unit, onAdd: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth().height(76.dp).glass(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(if (tab == HomeTab.Home) Ic.HomeFill else Ic.Home, "Home", tab == HomeTab.Home, Modifier.weight(1f)) { onTab(HomeTab.Home) }
        NavItem(Ic.Cap, "Tutorials", tab == HomeTab.Tutorials, Modifier.weight(1f)) { onTab(HomeTab.Tutorials) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(54.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(C.Red, C.RedDeep)))
                    .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(16.dp))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) { Icon24(Ic.Plus, tint = Color.White, size = 28.dp) }
        }
        NavItem(Ic.Folder, "Projects", tab == HomeTab.Projects, Modifier.weight(1f)) { onTab(HomeTab.Projects) }
        NavItem(Ic.Elements, "Elements", tab == HomeTab.Elements, Modifier.weight(1f)) { onTab(HomeTab.Elements) }
    }
}

@Composable
private fun NavItem(ic: Ic, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.fillMaxSize().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon24(ic, tint = if (active) C.Red else Color(0xFFEDE8E8), size = 26.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (active) C.Red else Color(0xFFEDE8E8), fontSize = 11.sp, maxLines = 1)
    }
}

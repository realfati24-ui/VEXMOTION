package com.vex.motion.ui

import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vex.motion.CrashLogger
import com.vex.motion.data.Prefs
import com.vex.motion.data.Project
import com.vex.motion.data.ProjectStore
import com.vex.motion.effects.Library
import com.vex.motion.effects.MediaCatalog
import com.vex.motion.effects.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class HomeTab { Home, Audio, Search, Projects, Settings }

@Composable
fun HomeScreen(onNew: () -> Unit, onOpen: (ImageSource) -> Unit) {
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
    var elemSec by remember { mutableIntStateOf(0) }
    var deleteTarget by remember { mutableStateOf<Project?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onOpen(ImageSource(uri = uri, startKey = pendingKey))
        pendingKey = null
    }
    fun pickPhoto(key: String? = null) { pendingKey = key; picker.launch(MEDIA_TYPES) }
    fun openProject(p: Project) { onOpen(ImageSource(uri = Uri.parse(p.uri))) }

    BackHandler(enabled = tab != HomeTab.Home) { tab = HomeTab.Home }

    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    HomeTab.Home -> HomeContent(
                        lib = lib, projects = projects, crash = crash,
                        onNew = onNew,
                        onSearch = { tab = HomeTab.Search },
                        onSettings = { tab = HomeTab.Settings },
                        onViewAll = { tab = HomeTab.Projects },
                        onTemplates = { elemSec = 0; tab = HomeTab.Search },
                        onMediaLibrary = { tab = HomeTab.Projects },
                        onSection = { i -> elemSec = i; tab = HomeTab.Search },
                        onPickItem = { pickPhoto(it) },
                        onOpenProject = { openProject(it) },
                        onLong = { deleteTarget = it },
                        onHideCrash = { CrashLogger.clear(ctx); crash = null }
                    )
                    HomeTab.Audio -> AudioContent()
                    HomeTab.Search -> SearchContent(lib, elemSec, onPickItem = { pickPhoto(it) })
                    HomeTab.Projects -> ProjectsContent(projects, onNew = onNew, onOpen = { openProject(it) }, onLong = { deleteTarget = it })
                    HomeTab.Settings -> SettingsContent(
                        onClearRecents = { Prefs(ctx).clearRecents(); Toast.makeText(ctx, "Riwayat efek dihapus", Toast.LENGTH_SHORT).show() },
                        onClearProjects = { store.clear(); projects = emptyList(); Toast.makeText(ctx, "Daftar proyek dikosongkan (hasil di Galeri tetap ada)", Toast.LENGTH_SHORT).show() }
                    )
                }
            }
            BottomNav(tab) { tab = it }
        }
    }

    deleteTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Hapus dari daftar?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("\"${t.name}\" dihapus dari daftar proyek. Hasilnya di Galeri tidak ikut terhapus.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { store.remove(t.uri); projects = store.all(); deleteTarget = null }) { Text("Hapus", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal", color = C.TextLo) } }
        )
    }
}

// ------------------------------------------------------------------ Home

@Composable
private fun HomeContent(
    lib: Library, projects: List<Project>, crash: String?,
    onNew: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit, onViewAll: () -> Unit,
    onTemplates: () -> Unit, onMediaLibrary: () -> Unit, onSection: (Int) -> Unit, onPickItem: (String) -> Unit,
    onOpenProject: (Project) -> Unit, onLong: (Project) -> Unit, onHideCrash: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
        // logo di tengah, ikon cari & pengaturan di kanan atas
        Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Row(Modifier.align(Alignment.TopEnd).padding(end = 8.dp)) {
                IconBtn(Ic.Search, onSearch, size = 42.dp, bg = Color.Transparent, tint = Color.White)
                IconBtn(Ic.Gear, onSettings, size = 42.dp, bg = Color.Transparent, tint = Color.White)
            }
            Box(Modifier.fillMaxWidth().padding(top = 26.dp), contentAlignment = Alignment.Center) { VexLogo(78.dp) }
        }
        Spacer(Modifier.height(14.dp))
        Text("Greeting, VEXMOTION!", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp))
        Text("Unleash your motion today!", color = C.TextLo, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp))
        Spacer(Modifier.height(16.dp))
        RedPillButton("New Project", onNew, Modifier.padding(horizontal = 20.dp).fillMaxWidth(), height = 50.dp)

        SectionHeader("Recent Projects", "View All", onViewAll)
        val shown = projects.take(4)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in 0 until 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (col in 0 until 2) {
                        val i = row * 2 + col
                        val p = shown.getOrNull(i)
                        RecentTile(p, i == 0, Modifier.weight(1f), onClick = { if (p != null) onOpenProject(p) else onNew() }, onLong = { if (p != null) onLong(p) })
                    }
                }
            }
        }

        SectionHeader("Templates", null, {})
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item { CategoryCard("Templates", null, Ic.Video, Modifier, onTemplates) }
            item { CategoryCard("Media Library", null, Ic.Folder, Modifier, onMediaLibrary) }
            lib.sections.forEachIndexed { i, s ->
                val th = s.subs.firstOrNull()?.items?.firstOrNull { it.thumb != 0 }?.thumb ?: 0
                item { CategoryCard(s.title, th, null, Modifier, { onSection(i) }) }
            }
        }

        SectionHeader("Media Library", null, {})
        val quick = remember(lib) {
            lib.sections.firstOrNull { it.id == "efek" }?.subs?.firstOrNull()?.items?.take(14) ?: emptyList()
        }
        if (quick.isEmpty()) {
            Text("Memuat pustaka…", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp))
        } else {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(quick, key = { it.key }) { it0 ->
                    Column(Modifier.width(84.dp).clickable { onPickItem(it0.key) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (it0.thumb != 0) Image(
                            painterResource(it0.thumb), it0.name,
                            Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        ) else Box(Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).background(BrandBrush))
                        Text(it0.name, color = C.TextHi, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        crash?.let { log ->
            Spacer(Modifier.height(20.dp))
            Column(Modifier.padding(horizontal = 20.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF3A1822)).padding(14.dp)) {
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
private fun SectionHeader(title: String, action: String?, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (action != null) Text(action, color = C.RedHi, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onAction).padding(horizontal = 6.dp, vertical = 4.dp))
    }
}

@Composable
private fun RecentTile(p: Project?, first: Boolean, modifier: Modifier, onClick: () -> Unit, onLong: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier.aspectRatio(1.5f).clip(shape)
            .border(if (first) 1.5.dp else 1.dp, if (first) C.Red else Color(0x22FFFFFF), shape)
            .pointerInput(p?.uri) { detectTapGestures(onTap = { onClick() }, onLongPress = { onLong() }) }
    ) {
        if (p != null) UriThumb(p.uri, Modifier.fillMaxSize()) else SparkleThumb(Modifier.fillMaxSize())
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))).padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
            Text(p?.name ?: "New Project", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CategoryCard(label: String, thumb: Int?, icon: Ic?, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.width(96.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(width = 96.dp, height = 78.dp).clip(shape).border(1.dp, Color(0x22FFFFFF), shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF3A2025), Color(0xFF1A1214)))),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null && thumb != 0) Image(painterResource(thumb), label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else if (icon != null) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Brush.verticalGradient(listOf(C.Red, C.RedDeep))), contentAlignment = Alignment.Center) {
                    Icon24(icon, tint = Color.White, size = 22.dp)
                }
            }
        }
        Text(label, color = C.TextHi, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

// ------------------------------------------------------------------ Audio (efek suara)

@Composable
private fun AudioContent() {
    val ctx = LocalContext.current
    val sounds = remember { runCatching { MediaCatalog.sfx(ctx) }.getOrDefault(emptyList()) }
    var playing by remember { mutableStateOf<String?>(null) }
    val holder = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { runCatching { holder[0]?.release() }; holder[0] = null } }

    fun toggle(m: MediaItem) {
        runCatching { holder[0]?.release() }
        holder[0] = null
        if (playing == m.id) { playing = null; return }
        val res = MediaCatalog.sfxRes(ctx, m.id)
        if (res == 0) { Toast.makeText(ctx, "File suara tidak ditemukan", Toast.LENGTH_SHORT).show(); return }
        val mp = MediaPlayer.create(ctx, res)
        if (mp == null) { Toast.makeText(ctx, "Tidak bisa memutar suara", Toast.LENGTH_SHORT).show(); return }
        mp.setOnCompletionListener { playing = null }
        holder[0] = mp; playing = m.id
        mp.start()
    }

    Column(Modifier.fillMaxSize()) {
        TabTitle("Audio", "${sounds.size} efek suara. Ketuk untuk memutar.")
        LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(sounds, key = { it.id }) { m ->
                val on = playing == m.id
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFF2A1418) else Color(0xFF141012))
                        .border(1.dp, if (on) C.Red else Color(0x14FFFFFF), RoundedCornerShape(14.dp))
                        .clickable { toggle(m) }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(C.Red, C.RedDeep))), contentAlignment = Alignment.Center) {
                        Icon24(if (on) Ic.Pause else Ic.Music, tint = Color.White, size = 20.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = Color.White, fontSize = 14.sp, maxLines = 1)
                        Text(m.group + if (m.duration > 0f) " • ${"%.1f".format(m.duration)} dtk" else "", color = C.TextLo, fontSize = 11.sp)
                    }
                    Icon24(if (on) Ic.Pause else Ic.Play, tint = C.TextHi, size = 20.dp)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Search (pustaka)

@Composable
private fun SearchContent(lib: Library, initialSec: Int, onPickItem: (String) -> Unit) {
    var sec by remember(initialSec) { mutableIntStateOf(initialSec) }
    var sub by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        TabTitle("Search", "Ketuk satu elemen, pilih media, dan langsung terpasang")
        BasicTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            textStyle = TextStyle(color = C.TextHi, fontSize = 14.sp), cursorBrush = SolidColor(C.RedHi),
            modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(42.dp).clip(RoundedCornerShape(21.dp)).background(Color(0x14FFFFFF))
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(21.dp)).padding(horizontal = 16.dp),
            decorationBox = { inner ->
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Icon24(Ic.Search, tint = C.TextLo, size = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text("Cari efek, LUT, stiker…", color = C.TextLo, fontSize = 14.sp)
                        inner()
                    }
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        val q = query.trim()
        if (lib.sections.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Memuat pustaka…", color = C.TextLo, fontSize = 13.sp) }
        } else if (q.isNotEmpty()) {
            val found = remember(q, lib) { lib.all.filter { it.name.contains(q, ignoreCase = true) }.take(400) }
            if (found.isEmpty()) Box(Modifier.fillMaxSize().padding(bottom = 60.dp), contentAlignment = Alignment.Center) { Text("Tidak ada hasil untuk \"$q\"", color = C.TextLo, fontSize = 13.sp) }
            else LibGrid(found, Modifier.weight(1f), onPickItem)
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
            val list = s.subs.getOrNull(sub.coerceIn(0, (s.subs.size - 1).coerceAtLeast(0)))?.items ?: emptyList()
            LibGrid(list, Modifier.weight(1f), onPickItem)
        }
    }
}

@Composable
private fun LibGrid(list: List<com.vex.motion.effects.LibItem>, modifier: Modifier, onPickItem: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        gridItems(list.distinctBy { it.key }, key = { it.key }) { it0 -> LibCard(it0, false, onTap = { onPickItem(it0.key) }, onLong = {}) }
    }
}

// ------------------------------------------------------------------ Projects & Settings

@Composable
private fun TabTitle(text: String, sub: String? = null) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 12.dp)) {
        Text(text, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        if (sub != null) Text(sub, color = C.TextLo, fontSize = 12.sp)
    }
}

@Composable
private fun ProjectsContent(projects: List<Project>, onNew: () -> Unit, onOpen: (Project) -> Unit, onLong: (Project) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TabTitle("Projects", if (projects.isEmpty()) null else "${projects.size} hasil tersimpan. Tekan lama untuk menghapus dari daftar.")
        if (projects.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 60.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SparkleThumb(Modifier.size(120.dp).clip(RoundedCornerShape(22.dp)).border(1.dp, C.RedLine, RoundedCornerShape(22.dp)))
                    Spacer(Modifier.height(14.dp))
                    Text("Belum ada proyek", color = C.TextHi, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Hasil yang kamu simpan akan muncul di sini.", color = C.TextLo, fontSize = 13.sp)
                    Spacer(Modifier.height(16.dp))
                    RedPillButton("New Project", onNew, Modifier.width(180.dp), height = 44.dp)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                gridItems(projects, key = { it.uri }) { p -> RecentTile(p, false, Modifier, { onOpen(p) }, { onLong(p) }) }
            }
        }
    }
}

@Composable
private fun SettingsContent(onClearRecents: () -> Unit, onClearProjects: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TabTitle("Settings")
        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(20.dp).padding(16.dp)) {
            Text("VexMotion 1.1", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Editor efek berbasis GPU. Tanpa akun dan tanpa internet.", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp))
            GhostButton("Hapus riwayat efek terbaru", onClearRecents, modifier = Modifier.fillMaxWidth(), height = 44.dp)
            Spacer(Modifier.height(8.dp))
            GhostButton("Kosongkan daftar proyek", onClearProjects, modifier = Modifier.fillMaxWidth(), height = 44.dp)
        }
        Spacer(Modifier.height(12.dp))
        Text("Semua fitur VexMotion gratis, tanpa langganan.", color = C.TextLo, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
    }
}

// ------------------------------------------------------------------ Navigasi bawah

@Composable
private fun BottomNav(tab: HomeTab, onTab: (HomeTab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0xF2080506))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
        Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(if (tab == HomeTab.Home) Ic.HomeFill else Ic.Home, "Home", tab == HomeTab.Home, Modifier.weight(1f)) { onTab(HomeTab.Home) }
            NavItem(Ic.Music, "Audio", tab == HomeTab.Audio, Modifier.weight(1f)) { onTab(HomeTab.Audio) }
            NavItem(Ic.Search, "Search", tab == HomeTab.Search, Modifier.weight(1f)) { onTab(HomeTab.Search) }
            NavItem(Ic.Folder, "Projects", tab == HomeTab.Projects, Modifier.weight(1f)) { onTab(HomeTab.Projects) }
            NavItem(Ic.Gear, "Settings", tab == HomeTab.Settings, Modifier.weight(1f)) { onTab(HomeTab.Settings) }
        }
    }
}

@Composable
private fun NavItem(ic: Ic, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.fillMaxSize().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Icon24(ic, tint = if (active) C.Red else Color(0xFFD9D2D3), size = 24.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (active) C.Red else Color(0xFFD9D2D3), fontSize = 10.sp, maxLines = 1)
    }
}

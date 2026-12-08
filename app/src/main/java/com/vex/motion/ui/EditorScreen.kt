package com.vex.motion.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.vex.motion.data.Prefs
import com.vex.motion.data.UserPresets
import com.vex.motion.effects.FxPreset
import com.vex.motion.effects.PresetExporter
import com.vex.motion.effects.PresetImporter
import com.vex.motion.engine.UserThumbMaker
import com.vex.motion.effects.LibItem
import com.vex.motion.effects.Library
import com.vex.motion.effects.PresetCatalog
import com.vex.motion.engine.EffectRenderer
import com.vex.motion.engine.Exporter
import com.vex.motion.engine.ImageLoader
import com.vex.motion.engine.StackItem
import com.vex.motion.engine.StackSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.gestures.detectTapGestures
import android.graphics.Bitmap
import com.vex.motion.ui.ExportPrefs
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.vex.motion.data.ProjectStore
import java.util.Locale

/** Sumber gambar: Uri dari galeri atau drawable contoh (res). */
data class ImageSource(
    val uri: Uri? = null, val res: Int = 0, val startKey: String? = null,
    val name: String? = null, val maxSide: Int = 0, val ratio: Float = 0f
)

@Composable
fun EditorScreen(initial: ImageSource, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val prefs = remember { Prefs(ctx) }
    val editor = remember { EditorState() }

    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var hasImage by remember { mutableStateOf(false) }
    var aspect by remember { mutableFloatStateOf(1f) }
    var source by remember { mutableStateOf<ImageSource?>(initial) }
    var comparing by remember { mutableStateOf(false) }
    var frame by remember { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember { mutableStateOf<Triple<Long, String, String>?>(null) }
    var boxW by remember { mutableIntStateOf(1) }
    var boxH by remember { mutableIntStateOf(1) }
    var exportRequest by remember { mutableIntStateOf(0) }          // 0 tidak ada, 1 simpan, 2 simpan + bagikan
    var pendingShare by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(2) }                    // 0 Favorit, 1 Terbaru, 2.. = bagian pustaka
    var subIdx by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var controlsOpen by remember { mutableStateOf(true) }
    var panelOpen by remember { mutableStateOf(false) }
    var fullPreview by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var transformOpen by remember { mutableStateOf(false) }
    var exportRes by remember { mutableIntStateOf(ExportPrefs.RES_SIDES.indexOf(initial.maxSide).coerceAtLeast(0)) }
    var exportPng by remember { mutableStateOf(false) }
    var exportQuality by remember { mutableFloatStateOf(0.95f) }
    var userPresets by remember { mutableStateOf<List<FxPreset>>(emptyList()) }
    var deleteTarget by remember { mutableStateOf<LibItem?>(null) }
    var importReport by remember { mutableStateOf<String?>(null) }
    var thumbTick by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    val favorites = remember { mutableStateListOf<String>().apply { addAll(prefs.favorites()) } }
    val recents = remember { mutableStateListOf<String>().apply { addAll(prefs.recents()) } }

    val renderer = remember {
        EffectRenderer(
            app,
            onError = { error = it },
            onItemFailed = { uid, name, msg -> failed = Triple(uid, name, msg) }
        ).also {
            it.onFrame = { bmp -> frame = bmp.asImageBitmap() }
            it.onQualityReduced = { s ->
                notice = "Preview diturunkan ke ${(s * 100).toInt()}% agar tetap lancar. Hasil ekspor tetap resolusi penuh."
            }
        }
    }

    // ------------------------------------------------------------ pustaka & preset (background thread)
    val library by produceState(Library.peek() ?: Library.EMPTY) {
        if (Library.peek() == null) {
            value = withContext(Dispatchers.Default) {
                runCatching { Library.get(app) }.getOrElse { e -> error = "Gagal memuat pustaka: ${e.message}"; Library.EMPTY }
            }
        }
    }
    LaunchedEffect(Unit) { userPresets = withContext(Dispatchers.IO) { UserPresets.load(app) } }
    LaunchedEffect(userPresets) {                          // buat gambar pratinjau untuk preset impor yang belum punya
        if (userPresets.isNotEmpty() && UserThumbMaker.makeMissing(app, userPresets) > 0) thumbTick++
    }
    LaunchedEffect(library, userPresets) {
        val p = withContext(Dispatchers.Default) { runCatching { PresetCatalog.all(app) }.getOrDefault(emptyList()) }
        renderer.setPresets(p + userPresets)
    }
    LaunchedEffect(Unit) { snapshotFlow { editor.stack.toList() }.collect { renderer.setStack(it) } }
    LaunchedEffect(comparing) { renderer.showOriginal = comparing }
    LaunchedEffect(editor.revision) { delay(350); editor.commit() }              // gabungkan perubahan beruntun jadi satu langkah undo
    LaunchedEffect(notice) { if (notice != null) { delay(3800); notice = null } }
    LaunchedEffect(failed) {
        failed?.let { (uid, name, msg) ->
            editor.update(uid) { it.copy(enabled = false) }
            error = "Efek \"$name\" dimatikan otomatis karena error: $msg"
            failed = null
        }
    }

    // ------------------------------------------------------------ lifecycle GL
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> renderer.paused = true
                Lifecycle.Event.ON_RESUME -> renderer.paused = false
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); renderer.release() }
    }

    // ------------------------------------------------------------ muat gambar
    LaunchedEffect(source) {
        val s = source ?: return@LaunchedEffect
        loading = true
        val u = s.uri
        val bmp = when {
            u != null -> ImageLoader.load(ctx, u)
            s.res != 0 -> ImageLoader.loadRes(ctx, s.res)
            else -> null
        }
        if (bmp == null) error = "Gagal membuka gambar. Coba foto lain."
        else {
            val cb = cropToRatio(bmp, s.ratio)
            renderer.setBitmap(cb)
            aspect = cb.width.toFloat() / cb.height.toFloat()
            hasImage = true
        }
        loading = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) source = ImageSource(uri = uri, ratio = initial.ratio)
    }

    // ------------------------------------------------------------ ekspor
    fun doExport(share: Boolean) {
        exporting = true
        renderer.capture { bmp, err ->
            if (bmp == null) { exporting = false; error = err ?: "Ekspor gagal"; return@capture }
            scope.launch {
                val r = withContext(Dispatchers.IO) {
                    runCatching {
                        val out = scaleLong(bmp, ExportPrefs.RES_SIDES[exportRes])
                        val uri = Exporter.saveToGallery(ctx, out, exportPng, (exportQuality * 100).toInt())
                        val dims = out.width to out.height
                        if (out !== bmp) out.recycle()
                        uri to dims
                    }
                }
                bmp.recycle()
                exporting = false
                r.onSuccess { (uri, dims) ->
                    runCatching { ProjectStore(ctx).add(uri.toString(), dims.first, dims.second, initial.name) }
                    showExport = false
                    notice = "Tersimpan di Galeri › VexMotion"
                    if (share) Exporter.share(ctx, uri)
                }.onFailure { showExport = false; error = "Gagal menyimpan: ${it.message}" }
            }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            exportRequest = if (pendingShare) 2 else 1
        } else {
            error = "Izin penyimpanan ditolak, hasil tidak bisa disimpan ke Galeri."
        }
    }
    LaunchedEffect(exportRequest) {
        if (exportRequest != 0) { val share = exportRequest == 2; exportRequest = 0; doExport(share) }
    }
    fun requestExport(share: Boolean) {
        if (!hasImage) { notice = "Pilih foto dulu"; return }
        if (exporting) return
        if (Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) { pendingShare = share; permLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE); return }
        doExport(share)
    }

    // ------------------------------------------------------------ aksi pustaka
    fun addItem(item: LibItem) {
        if (!hasImage) { notice = "Pilih foto dulu"; return }
        if (!editor.add(item)) { error = "Maksimal ${EditorState.MAX_STACK} lapisan agar tetap lancar. Hapus salah satu dulu."; return }
        recents.remove(item.key); recents.add(0, item.key)
        while (recents.size > 60) recents.removeAt(recents.size - 1)
        prefs.pushRecent(item.key)
        controlsOpen = true
        transformOpen = item.kind == StackItem.Kind.STICKER
    }
    fun toggleFavorite(item: LibItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (favorites.contains(item.key)) { favorites.remove(item.key); notice = "Dihapus dari Favorit" }
        else { favorites.add(0, item.key); notice = "\"${item.name}\" ditambahkan ke Favorit" }
        prefs.saveFavorites(favorites.toList())
    }

    var startApplied by remember { mutableStateOf(false) }
    LaunchedEffect(hasImage, library, startApplied) {
        val k = initial.startKey
        if (!startApplied && k != null && hasImage && library.byKey.isNotEmpty()) {
            startApplied = true
            library.byKey[k]?.let { addItem(it) }
        }
    }

    // ------------------------------------------------------------ daftar item panel
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { PresetImporter.importUris(app, uris) } }
            res.onSuccess { r ->
                if (r.presets.isEmpty()) {
                    error = "Tidak ada preset yang bisa dibaca dari file itu."
                } else {
                    userPresets = withContext(Dispatchers.IO) { UserPresets.add(app, r.presets) }
                    tab = library.sections.size + 2; subIdx = 0; panelOpen = true
                    notice = "${r.presets.size} preset berhasil diimpor"
                }
                if (r.notes.isNotEmpty()) importReport = r.notes.joinToString("\n• ", prefix = "• ")
            }.onFailure { error = "Impor gagal: ${it.message}" }
        }
    }

    val q = query.trim()
    val shown: List<LibItem> = remember(tab, subIdx, q, library, userPresets, thumbTick, favorites.toList(), recents.toList()) {
        when {
            q.isNotEmpty() -> library.all.filter { it.name.contains(q, ignoreCase = true) }.take(400)
            tab == 0 -> favorites.mapNotNull { library.byKey[it] }
            tab == 1 -> recents.mapNotNull { library.byKey[it] }
            tab == library.sections.size + 2 -> userPresets.map { up -> val tf = UserPresets.thumbFile(app, up.id); LibItem(Library.key(StackItem.Kind.PRESET, up.id), StackItem.Kind.PRESET, up.id, up.name, 0, if (tf.exists()) tf.absolutePath else null) }
            else -> {
                val sec = library.sections.getOrNull(tab - 2)
                if (sec == null || sec.subs.isEmpty()) emptyList()
                else sec.subs[subIdx.coerceIn(0, sec.subs.size - 1)].items
            }
        }
    }
    val currentSection = library.sections.getOrNull(tab - 2)

    // ------------------------------------------------------------ UI
    val screenH = LocalConfiguration.current.screenHeightDp
    val stickerSel = editor.selectedItem?.takeIf { it.isSticker }
    val showTransform = transformOpen && stickerSel != null && !panelOpen
    val lowerFrac = if (panelOpen) 0.55f else if (showTransform) 0.38f else 0.30f
    val lowerH by animateDpAsState((screenH * lowerFrac).dp, tween(300), label = "lower")
    val reveal by animateFloatAsState(if (frame != null) 1f else 0f, tween(550), label = "reveal")
    val inStackKeys = editor.stack.map { Library.key(it.kind, it.refId) }.toSet()
    fun thumbOf(it: StackItem): Int = library.byKey[Library.key(it.kind, it.refId)]?.thumb ?: 0

    fun selectRelative(d: Int) {
        if (editor.stack.isEmpty()) { notice = "Belum ada lapisan"; return }
        val i = editor.stack.indexOfFirst { it.uid == editor.selected }
        val j = (if (i < 0) 0 else i + d).coerceIn(0, editor.stack.size - 1)
        editor.selected = editor.stack[j].uid
        controlsOpen = true
    }
    fun duplicateSelected() {
        val sel = editor.selected
        if (sel == null) { notice = "Pilih lapisan dulu"; return }
        if (!editor.duplicate(sel)) error = "Maksimal ${EditorState.MAX_STACK} lapisan."
    }
    fun openSavePreset() {
        if (editor.stack.any { it.kind == StackItem.Kind.PRESET && it.enabled }) { presetName = "Preset ${userPresets.size + 1}"; showSaveDialog = true }
        else notice = "Tambahkan minimal satu preset untuk disimpan"
    }
    fun openSection(id: String) {
        if (!hasImage) { notice = "Pilih foto dulu"; return }
        val i = library.sections.indexOfFirst { it.id == id }
        if (i < 0) { notice = "Pustaka belum siap"; return }
        tab = i + 2; subIdx = 0; searchOpen = false; query = ""; panelOpen = true
    }
    fun randomItem() {
        if (!hasImage) { notice = "Pilih foto dulu"; return }
        library.all.filter { it.kind != StackItem.Kind.STICKER && it.kind != StackItem.Kind.FRAME }.randomOrNull()?.let { addItem(it) }
    }

    BackHandler(enabled = panelOpen || fullPreview) { if (panelOpen) { panelOpen = false; searchOpen = false; query = "" } else fullPreview = false }
    BackHandler(enabled = showExport && !exporting) { showExport = false }

    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            // ---- bilah atas
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ic.Close, onBack, size = 44.dp, bg = Color.Transparent)
                Spacer(Modifier.weight(1f))
                IconBtn(Ic.Undo, { editor.undo() }, enabled = editor.canUndo, size = 44.dp, bg = Color.Transparent)
                IconBtn(Ic.Redo, { editor.redo() }, enabled = editor.canRedo, size = 44.dp, bg = Color.Transparent)
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.height(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2326))
                        .clickable { if (!hasImage) notice = "Pilih foto dulu" else if (!exporting) showExport = true }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) { Text("Save", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
                Spacer(Modifier.width(4.dp))
            }

            // ---- preview
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF030304)).onSizeChanged { boxW = it.width; boxH = it.height }) {
                frame?.let { f ->
                    Image(f, contentDescription = "Pratinjau", modifier = Modifier.fillMaxSize().graphicsLayer(alpha = reveal, scaleX = 1.04f - 0.04f * reveal, scaleY = 1.04f - 0.04f * reveal), contentScale = ContentScale.Fit)
                }
                // kotak pilihan stiker (garis putus-putus + 8 titik)
                if (stickerSel != null && hasImage) {
                    Canvas(Modifier.fillMaxSize()) {
                        val bw = size.width; val bh = size.height
                        val rw: Float; val rh: Float
                        if (bw / bh > aspect) { rh = bh; rw = bh * aspect } else { rw = bw; rh = bw / aspect }
                        val ox = (bw - rw) / 2f; val oy = (bh - rh) / 2f
                        val cx = ox + (stickerSel.posX + 1f) / 2f * rw
                        val cy = oy + (1f - stickerSel.posY) / 2f * rh
                        val half = stickerSel.size * rw / 2f
                        rotate(-stickerSel.rotation * 180f / PI.toFloat(), Offset(cx, cy)) {
                            drawRect(
                                Color.White, Offset(cx - half, cy - half), Size(half * 2f, half * 2f),
                                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                            )
                            val xs = floatArrayOf(cx - half, cx, cx + half)
                            val ys = floatArrayOf(cy - half, cy, cy + half)
                            for (a in 0 until 3) for (b in 0 until 3) {
                                if (a == 1 && b == 1) continue
                                drawCircle(Color.White, 5.dp.toPx(), Offset(xs[a], ys[b]))
                            }
                        }
                    }
                    // geser / cubit / putar stiker yang sedang dipilih
                    Box(
                        Modifier.fillMaxSize().pointerInput(stickerSel.uid, aspect) {
                            detectTransformGestures { _, pan, zoom, rotationDeg ->
                                val bw = boxW.toFloat(); val bh = boxH.toFloat()
                                val rw: Float; val rh: Float
                                if (bw / bh > aspect) { rh = bh; rw = bh * aspect } else { rw = bw; rh = bw / aspect }
                                val dx = pan.x / (rw / 2f); val dy = -pan.y / (rh / 2f)
                                editor.update(stickerSel.uid) {
                                    it.copy(
                                        posX = (it.posX + dx).coerceIn(-1.3f, 1.3f),
                                        posY = (it.posY + dy).coerceIn(-1.3f, 1.3f),
                                        size = (it.size * zoom).coerceIn(0.04f, 1.8f),
                                        rotation = it.rotation - rotationDeg * (PI.toFloat() / 180f)
                                    )
                                }
                            }
                        }
                    )
                }
                // label proyek (kiri atas) dan tombol layar penuh (kanan atas)
                Row(
                    Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xAA000000)).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(C.Red))
                    Spacer(Modifier.width(6.dp))
                    Text(initial.name ?: "Photo", color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xAA000000)).clickable { fullPreview = !fullPreview },
                    contentAlignment = Alignment.Center
                ) { Icon24(Ic.Expand, tint = Color.White, size = 18.dp) }
                if (comparing) Box(Modifier.align(Alignment.TopCenter).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xCC000000)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("ASLI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (!hasImage && !loading) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon24(Ic.Image, tint = C.TextLo, size = 40.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Belum ada foto", color = C.TextLo, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        GradientButton("Pilih Foto", { picker.launch("image/*") }, icon = Ic.Image)
                    }
                }
                if (loading || exporting) {
                    Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(18.dp)).background(Color(0xCC000000)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = C.Red, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(if (exporting) "Menyimpan hasil…" else "Membuka foto…", color = Color.White, fontSize = 12.sp)
                    }
                }
                Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 52.dp)) {
                    error?.let { Banner(it, Color(0xF04A1018), { error = null }) }
                    notice?.let { Banner(it, Color(0xF01A1012), null) }
                }
                // kartu intensitas untuk efek / preset / LUT / overlay / bingkai
                val selC = editor.selectedItem
                SlideVisibility(selC != null && !selC.isSticker && controlsOpen && !fullPreview, Modifier.align(Alignment.BottomCenter)) {
                    selC?.let { sel ->
                        Column(Modifier.fillMaxWidth().padding(10.dp).glass(20.dp, glow = false).padding(horizontal = 14.dp, vertical = 8.dp)) {
                            val opacity = sel.kind == StackItem.Kind.FRAME || sel.kind == StackItem.Kind.OVERLAY
                            LabeledSlider(if (opacity) "Opasitas" else "Intensitas", sel.intensity, { v -> editor.update(sel.uid) { it.copy(intensity = v) } }, 0f..1f, "${(sel.intensity * 100).toInt()}%")
                            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(sel.name, color = C.TextHi, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                IconBtn(Ic.Down, { editor.move(sel.uid, -1) }, size = 34.dp)
                                IconBtn(Ic.Up, { editor.move(sel.uid, +1) }, size = 34.dp)
                                IconBtn(Ic.Power, { editor.update(sel.uid) { it.copy(enabled = !it.enabled) } }, size = 34.dp, tint = if (sel.enabled) C.RedHi else C.TextLo)
                                IconBtn(Ic.Close, { controlsOpen = false }, size = 34.dp)
                            }
                        }
                    }
                }
            }

            if (!fullPreview) {
                // ---- baris kontrol
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconBtn(Ic.Copy, { duplicateSelected() }, size = 42.dp, bg = Color.Transparent, tint = C.TextLo)
                        IconBtn(Ic.Bookmark, { openSavePreset() }, size = 42.dp, bg = Color.Transparent, tint = C.TextLo)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBtn(Ic.Prev, { selectRelative(-1) }, size = 42.dp, bg = Color.Transparent)
                        HoldIconBtn(Ic.Play, { comparing = it }, enabled = hasImage, size = 50.dp, bg = Color.Transparent, tint = Color.White)
                        IconBtn(Ic.Next, { selectRelative(+1) }, size = 42.dp, bg = Color.Transparent)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconBtn(Ic.Dice, { randomItem() }, size = 42.dp, bg = Color.Transparent, tint = C.TextLo)
                        IconBtn(Ic.Trash, { editor.selected?.let { editor.remove(it) } ?: run { notice = "Pilih lapisan dulu" } }, size = 42.dp, bg = Color.Transparent, tint = C.TextLo)
                    }
                }

                // ---- area tengah: timeline berlajur / Effects Library / Move & Transform
                Box(Modifier.padding(horizontal = 8.dp, vertical = 4.dp).fillMaxWidth().height(lowerH).glass(22.dp)) {
                    if (panelOpen) {
                        Column(Modifier.fillMaxSize()) {
                            val libTitle = when {
                                q.isNotEmpty() -> "Search"
                                tab == 0 -> "Favorites"
                                tab == 1 -> "Recent"
                                currentSection != null -> "${currentSection.title} Library"
                                else -> "My Presets"
                            }
                            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconBtn(Ic.Back, { panelOpen = false; searchOpen = false; query = "" }, size = 40.dp, bg = Color.Transparent)
                                Text(libTitle, color = C.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                IconBtn(if (searchOpen) Ic.Close else Ic.Search, { searchOpen = !searchOpen; if (!searchOpen) query = "" }, size = 40.dp, bg = Color.Transparent)
                                IconBtn(if (tab == 0) Ic.BookmarkFill else Ic.Bookmark, { tab = 0; subIdx = 0; searchOpen = false; query = "" }, size = 40.dp, bg = Color.Transparent, tint = if (tab == 0) C.Red else C.TextHi)
                            }
                            if (searchOpen) {
                                BasicTextField(
                                    value = query, onValueChange = { query = it }, singleLine = true,
                                    textStyle = TextStyle(color = C.TextHi, fontSize = 13.sp), cursorBrush = SolidColor(C.RedHi),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF)).padding(horizontal = 14.dp, vertical = 9.dp),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (query.isEmpty()) Text("Cari efek, LUT, stiker…", color = C.TextLo, fontSize = 13.sp)
                                            inner()
                                        }
                                    }
                                )
                            } else {
                                LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item { Chip("Favorit", tab == 0, { tab = 0; subIdx = 0 }) }
                                    item { Chip("Terbaru", tab == 1, { tab = 1; subIdx = 0 }) }
                                    library.sections.forEachIndexed { i, s ->
                                        item { Chip(s.title, tab == i + 2, { tab = i + 2; subIdx = 0 }) }
                                    }
                                    item { Chip("Preset Saya", tab == library.sections.size + 2, { tab = library.sections.size + 2; subIdx = 0 }) }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val subs = currentSection?.subs ?: emptyList()
                                        if (tab >= 2 && subs.size > 1) subs.forEachIndexed { i, sub -> item { Chip(sub.title, subIdx == i, { subIdx = i }) } }
                                        else if (tab == library.sections.size + 2) {
                                            item { GradientButton("＋ Impor preset", { importLauncher.launch(arrayOf("*/*")) }, height = 32.dp) }
                                            item { Text("XML · JSON · ALP · ZIP", color = C.TextLo, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp, top = 8.dp)) }
                                        }
                                        else item { Text(if (tab == 0) "Tekan lama item untuk jadikan favorit" else if (tab == 1) "Item yang terakhir kamu pakai" else "${shown.size} item", color = C.TextLo, fontSize = 11.sp, modifier = Modifier.padding(vertical = 8.dp)) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (library.sections.isEmpty()) {
                                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text("Memuat pustaka…", color = C.TextLo, fontSize = 12.sp) }
                            } else if (shown.isEmpty()) {
                                Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text(if (q.isNotEmpty()) "Tidak ada hasil untuk \"$q\"" else if (tab == 0) "Belum ada favorit" else if (tab == library.sections.size + 2) "Belum ada preset. Ketuk \"Impor preset\" lalu pilih file .xml / .json / .alp" else "Belum ada riwayat", color = C.TextLo, fontSize = 12.sp)
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    gridItems(shown.distinctBy { it.key }, key = { it.key }) { it0 ->
                                        LibCard(it0, favorites.contains(it0.key), onTap = { addItem(it0) }, onLong = { if (tab == library.sections.size + 2) deleteTarget = it0 else toggleFavorite(it0) }, inStack = it0.key in inStackKeys)
                                    }
                                }
                            }
                        }
                    } else if (showTransform && stickerSel != null) {
                        TransformPanel(
                            item = stickerSel, aspect = aspect,
                            onChange = { f -> editor.update(stickerSel.uid, f) },
                            onBack = { transformOpen = false }
                        )
                    } else {
                        LanesPanel(
                            items = editor.stack.toList(), selected = editor.selected, frame = frame,
                            onSelect = { uid ->
                                editor.selected = uid; controlsOpen = true
                                transformOpen = editor.stack.firstOrNull { it.uid == uid }?.isSticker == true
                            }
                        )
                    }
                }

                // ---- tab bawah
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
                    BottomTab("Photo", Ic.Image, false, Modifier.weight(1f)) { picker.launch("image/*") }
                    BottomTab("Effects", Ic.Spark, panelOpen && currentSection?.id == "efek", Modifier.weight(1f)) { openSection("efek") }
                    BottomTab("Filter", Ic.Elements, panelOpen && currentSection?.id == "filter", Modifier.weight(1f)) { openSection("filter") }
                    BottomTab("Overlay", Ic.Templates, panelOpen && currentSection?.id == "overlay", Modifier.weight(1f)) { openSection("overlay") }
                    BottomTab("Sticker", Ic.Star, panelOpen && currentSection?.id == "stiker", Modifier.weight(1f)) { openSection("stiker") }
                    BottomTab("Frame", Ic.Expand, panelOpen && currentSection?.id == "bingkai", Modifier.weight(1f)) { openSection("bingkai") }
                    BottomTab("Transform", Ic.Move, showTransform, Modifier.weight(1f)) {
                        if (stickerSel == null) notice = "Pilih stiker di timeline dulu" else { transformOpen = true; panelOpen = false }
                    }
                }
            }
        }
    }

    // ---- layar Export
    if (showExport) {
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
            VexBackground()
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBtn(Ic.Back, { if (!exporting) showExport = false }, size = 44.dp, bg = Color.Transparent)
                    Text("Export", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 8.dp))
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(8.dp))
                    ExportLabel("Format")
                    ChipRow(listOf("JPG", "PNG"), if (exportPng) 1 else 0) { exportPng = it == 1 }
                    Spacer(Modifier.height(22.dp))
                    ExportLabel("Resolution")
                    ChipRow(ExportPrefs.RES_LABELS, exportRes) { exportRes = it }
                    if (ExportPrefs.RES_SIDES[exportRes] > 1600) {
                        Text("Di atas ukuran kerja foto (maks. 1600 px) hasilnya diperbesar, jadi tidak menambah detail.", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                    if (!exportPng) {
                        Spacer(Modifier.height(22.dp))
                        ExportLabel("Quality")
                        LabeledSlider("JPG", exportQuality, { exportQuality = it }, 0.5f..1f, "${(exportQuality * 100).toInt()}%")
                    }
                    if (exporting) {
                        Spacer(Modifier.height(30.dp))
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                            ExportRing(Modifier.size(110.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Exporting…", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GhostButton("Share", { requestExport(true) }, modifier = Modifier.weight(1f), icon = Ic.Share, height = 54.dp)
                    GradientButton(if (exporting) "Exporting…" else "Export", { requestExport(false) }, modifier = Modifier.weight(1f), icon = Ic.Save, enabled = !exporting, height = 54.dp)
                }
            }
        }
    }

    // ------------------------------------------------------------ dialog hapus preset & catatan impor
    deleteTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Hapus preset?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("\"${t.name}\" akan dihapus dari Preset Saya.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        userPresets = withContext(Dispatchers.IO) { UserPresets.delete(app, t.id) }
                        editor.stack.filter { it.refId == t.id }.forEach { editor.remove(it.uid) }
                        deleteTarget = null
                    }
                }) { Text("Hapus", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal", color = C.TextLo) } }
        )
    }
    if (showSaveDialog) {
        val presetMap = remember(userPresets) { (runCatching { PresetCatalog.all(app) }.getOrDefault(emptyList()) + userPresets).associateBy { it.id } }
        val exported = remember(showSaveDialog) { PresetExporter.layersFromStack(editor.stack.toList(), presetMap) }
        val layers = exported.first.take(PresetImporter.MAX_LAYERS)
        val skippedNames = exported.second
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Simpan sebagai preset", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    BasicTextField(
                        value = presetName, onValueChange = { presetName = it.take(40) }, singleLine = true,
                        textStyle = TextStyle(color = C.TextHi, fontSize = 14.sp), cursorBrush = SolidColor(C.RedHi),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(C.CardHi).padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("${layers.size} layer dari preset di stack" + if (exported.first.size > layers.size) " (dipotong maksimal ${PresetImporter.MAX_LAYERS})" else "", fontSize = 12.sp)
                    Text("Intensitas per lapisan tidak ikut tersimpan.", fontSize = 11.sp)
                    if (skippedNames.isNotEmpty()) Text("Tidak bisa dimasukkan: ${skippedNames.take(6).joinToString(", ")}", fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    GhostButton("Bagikan sebagai XML", {
                        val nm = presetName.trim().ifBlank { "Preset" }
                        if (layers.isEmpty() || !PresetExporter.share(ctx, nm, layers)) error = "Tidak ada layer untuk dibagikan atau gagal membuat file."
                    }, modifier = Modifier.fillMaxWidth(), icon = Ic.Share, height = 42.dp)
                }
            },
            confirmButton = {
                TextButton(enabled = layers.isNotEmpty(), onClick = {
                    val nm = presetName.trim().ifBlank { "Preset" }
                    scope.launch {
                        userPresets = withContext(Dispatchers.IO) { UserPresets.add(app, listOf(FxPreset("", nm, "SAYA", layers))) }
                        notice = "Preset \"$nm\" disimpan di Preset Saya"
                        showSaveDialog = false
                    }
                }) { Text("Simpan", color = C.RedHi) }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Batal", color = C.TextLo) } }
        )
    }
    importReport?.let { rep ->
        AlertDialog(
            onDismissRequest = { importReport = null },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Catatan impor", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) { Text(rep, fontSize = 12.sp) } },
            confirmButton = { TextButton(onClick = { importReport = null }) { Text("OK", color = C.RedHi) } }
        )
    }
}


/** Dipanggil dari fungsi tanpa receiver supaya tidak bentrok dengan ColumnScope/BoxScope di sekitarnya. */
@Composable
private fun SlideVisibility(visible: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible, modifier = modifier,
        enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(200))
    ) { content() }
}

// ------------------------------------------------------------------ Bawah: tab, timeline berlajur, transform, export

@Composable
private fun BottomTab(label: String, ic: Ic, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon24(ic, tint = if (active) C.Red else Color(0xFFE6E0E0), size = 22.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (active) C.Red else Color(0xFFE6E0E0), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun ExportLabel(text: String) {
    Text(text, color = C.TextHi, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun ExportRing(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "ring")
    val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "ringAngle")
    Canvas(modifier) {
        val wd = 9.dp.toPx()
        val d = size.minDimension - wd
        val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
        drawArc(Color(0x33FF1E36), 0f, 360f, false, tl, Size(d, d), style = Stroke(wd, cap = StrokeCap.Round))
        drawArc(C.Red, a, 110f, false, tl, Size(d, d), style = Stroke(wd, cap = StrokeCap.Round))
    }
}

private class Lane(val label: String, val ic: Ic, val kinds: Set<StackItem.Kind>)

private val LANES = listOf(
    Lane("Photo", Ic.Image, emptySet()),
    Lane("Effects", Ic.Spark, setOf(StackItem.Kind.EFFECT, StackItem.Kind.PRESET)),
    Lane("Filter", Ic.Elements, setOf(StackItem.Kind.LUT)),
    Lane("Overlay", Ic.Templates, setOf(StackItem.Kind.OVERLAY)),
    Lane("Sticker", Ic.Star, setOf(StackItem.Kind.STICKER)),
    Lane("Frame", Ic.Expand, setOf(StackItem.Kind.FRAME))
)

/** Timeline berlajur: tiap kategori satu lajur, tiap lapisan satu belah ketupat. */
@Composable
private fun LanesPanel(items: List<StackItem>, selected: Long?, frame: ImageBitmap?, onSelect: (Long) -> Unit) {
    val idx = items.indexOfFirst { it.uid == selected }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(36.dp)) {
                Canvas(Modifier.fillMaxSize().padding(top = 24.dp)) {
                    val step = 12.dp.toPx()
                    var x = 0f
                    var i = 0
                    while (x < size.width) {
                        val h = if (i % 5 == 0) 10.dp.toPx() else 5.dp.toPx()
                        drawLine(Color(0x44FFFFFF), Offset(x, size.height), Offset(x, size.height - h), 1f)
                        x += step; i++
                    }
                }
                Box(
                    Modifier.padding(start = 84.dp, top = 2.dp).align(Alignment.TopStart).clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, C.Red, RoundedCornerShape(8.dp)).background(Color(0xFF120809)).padding(horizontal = 12.dp, vertical = 3.dp)
                ) {
                    Text(if (idx >= 0) "Layer ${idx + 1}/${items.size}" else "${items.size} layer", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 10.dp)) {
                if (items.isEmpty()) {
                    Text("Belum ada lapisan. Pilih tab Effects, Filter, Overlay, Sticker, atau Frame di bawah.", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                }
                LANES.forEachIndexed { li, lane ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(42.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier.width(96.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1B1517)).padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon24(lane.ic, tint = C.TextLo, size = 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(lane.label, color = Color.White, fontSize = 13.sp, maxLines = 1)
                        }
                        Spacer(Modifier.width(6.dp))
                        val laneItems = if (li == 0) emptyList() else items.filter { it.kind in lane.kinds }
                        Box(
                            Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                                .background(if (li == 1 && laneItems.isNotEmpty()) Color(0xFF3A141B) else Color(0xFF1B1517)),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (li == 0) {
                                if (frame != null) Image(frame, null, Modifier.fillMaxSize().border(1.5.dp, Color.White, RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                            } else {
                                Row(Modifier.padding(start = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    laneItems.forEach { it0 ->
                                        val sel = it0.uid == selected
                                        Row(Modifier.alpha(if (it0.enabled) 1f else 0.4f).clickable { onSelect(it0.uid) }, verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                                                Box(
                                                    Modifier.size(15.dp).rotate(45f)
                                                        .background(if (sel) C.Red else Color.White)
                                                        .border(2.dp, if (sel) Color.White else C.Red)
                                                )
                                            }
                                            if (sel) Text(it0.name, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp).width(72.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        // garis playhead merah
        Box(Modifier.padding(start = 112.dp, top = 32.dp).width(2.dp).fillMaxHeight().background(C.Red))
    }
}

/** Move & Transform untuk stiker: posisi X/Y, ukuran, rotasi, opasitas. */
@Composable
private fun TransformPanel(item: StackItem, aspect: Float, onChange: ((StackItem) -> StackItem) -> Unit, onBack: () -> Unit) {
    val w = 1080f
    val hh = w / aspect
    val xv = (item.posX + 1f) / 2f * w
    val yv = (1f - item.posY) / 2f * hh
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Ic.Back, onBack, size = 40.dp, bg = Color.Transparent)
            Text("Move & Transform", color = C.TextHi, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f).padding(start = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text("Position", color = C.TextLo, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Stepper("X", String.format(Locale.US, "%.0f", xv), Modifier.weight(1f),
                    { onChange { it.copy(posX = (it.posX - 10f / (w / 2f)).coerceIn(-1.3f, 1.3f)) } },
                    { onChange { it.copy(posX = (it.posX + 10f / (w / 2f)).coerceIn(-1.3f, 1.3f)) } })
                Stepper("Y", String.format(Locale.US, "%.0f", yv), Modifier.weight(1f),
                    { onChange { it.copy(posY = (it.posY + 10f / (hh / 2f)).coerceIn(-1.3f, 1.3f)) } },
                    { onChange { it.copy(posY = (it.posY - 10f / (hh / 2f)).coerceIn(-1.3f, 1.3f)) } })
            }
            Spacer(Modifier.height(8.dp))
            LabeledSlider("Scale", item.size, { v -> onChange { it.copy(size = v) } }, 0.05f..1.5f, String.format(Locale.US, "%.2f", item.size / 0.30f))
            LabeledSlider("Rotation", item.rotation, { v -> onChange { it.copy(rotation = v) } }, -PI.toFloat()..PI.toFloat(), "${(item.rotation * 180f / PI.toFloat()).toInt()}°")
            LabeledSlider("Opacity", item.intensity, { v -> onChange { it.copy(intensity = v) } }, 0f..1f, "${(item.intensity * 100).toInt()}%")
            Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("Center", { onChange { it.copy(posX = 0f, posY = 0f) } }, modifier = Modifier.weight(1f), height = 38.dp)
                GhostButton("Reset", { onChange { it.copy(size = 0.30f, rotation = 0f, intensity = 1f) } }, modifier = Modifier.weight(1f), height = 38.dp)
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: String, modifier: Modifier, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(modifier.height(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x14FFFFFF)), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clickable(onClick = onMinus), contentAlignment = Alignment.Center) { Text("−", color = Color.White, fontSize = 20.sp) }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(label, color = C.TextLo, fontSize = 9.sp)
        }
        Box(Modifier.size(42.dp).clickable(onClick = onPlus), contentAlignment = Alignment.Center) { Text("+", color = Color.White, fontSize = 20.sp) }
    }
}

private fun cropToRatio(b: Bitmap, r: Float): Bitmap {
    if (r <= 0f) return b
    val cur = b.width.toFloat() / b.height
    if (kotlin.math.abs(cur - r) < 0.01f) return b
    val nw: Int; val nh: Int
    if (cur > r) { nh = b.height; nw = (b.height * r).toInt() } else { nw = b.width; nh = (b.width / r).toInt() }
    val x = ((b.width - nw) / 2).coerceAtLeast(0); val y = ((b.height - nh) / 2).coerceAtLeast(0)
    return Bitmap.createBitmap(b, x, y, nw.coerceIn(1, b.width - x), nh.coerceIn(1, b.height - y))
}

private fun scaleLong(b: Bitmap, target: Int): Bitmap {
    if (target <= 0) return b
    val m = maxOf(b.width, b.height)
    if (m == target) return b
    val s = target.toFloat() / m
    return Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true)
}

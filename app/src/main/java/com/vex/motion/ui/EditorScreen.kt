package com.vex.motion.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.media.MediaPlayer
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.vex.motion.data.Prefs
import com.vex.motion.data.ProjectStore
import com.vex.motion.data.UserPresets
import com.vex.motion.effects.FxPreset
import com.vex.motion.effects.LibItem
import com.vex.motion.effects.Library
import com.vex.motion.effects.PresetCatalog
import com.vex.motion.effects.PresetExporter
import com.vex.motion.effects.PresetImporter
import com.vex.motion.engine.EffectRenderer
import com.vex.motion.engine.Exporter
import com.vex.motion.engine.ImageLoader
import com.vex.motion.engine.StackItem
import com.vex.motion.engine.VideoExporter
import com.vex.motion.engine.VideoSource
import com.vex.motion.engine.UserThumbMaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.max

/** Sumber gambar: Uri dari galeri atau drawable contoh (res), plus pengaturan proyek. */
data class ImageSource(
    val uri: Uri? = null, val res: Int = 0, val startKey: String? = null,
    val settings: ProjectSettings = ProjectSettings()
)

private enum class Panel { None, Effects, Transform, Grade }

val MEDIA_TYPES = arrayOf("image/*", "video/*")

@Composable
fun EditorScreen(initial: ImageSource, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val prefs = remember { Prefs(ctx) }
    val editor = remember { EditorState() }
    val settings = initial.settings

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
    var panel by remember { mutableStateOf(Panel.None) }
    var tool by remember { mutableStateOf(Tool.Media) }
    var fxStart by remember { mutableIntStateOf(0) }
    var controlsOpen by remember { mutableStateOf(true) }
    var fullPreview by remember { mutableStateOf(false) }
    var userPresets by remember { mutableStateOf<List<FxPreset>>(emptyList()) }
    var deleteTarget by remember { mutableStateOf<LibItem?>(null) }
    var importReport by remember { mutableStateOf<String?>(null) }
    var thumbTick by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var timeS by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    var grade by remember { mutableStateOf(FloatArray(6)) }
    var video by remember { mutableStateOf<VideoSource?>(null) }
    var thumbs by remember { mutableStateOf<List<ImageBitmap>>(emptyList()) }
    var trimIn by remember { mutableFloatStateOf(0f) }
    var trimOut by remember { mutableFloatStateOf(1f) }
    var muted by remember { mutableStateOf(false) }
    // ekspor
    var showExport by remember { mutableStateOf(false) }
    var expRes by remember { mutableStateOf(if (settings.resolution in EXPORT_RES) settings.resolution else "1080p") }
    var expFps by remember { mutableIntStateOf(settings.fps) }
    var expFormat by remember { mutableStateOf("JPG") }
    var expQuality by remember { mutableFloatStateOf(0.9f) }
    var expStage by remember { mutableIntStateOf(0) }
    var expProgress by remember { mutableFloatStateOf(0f) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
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

    // ------------------------------------------------------------ pustaka & preset
    val library by produceState(Library.peek() ?: Library.EMPTY) {
        if (Library.peek() == null) {
            value = withContext(Dispatchers.Default) {
                runCatching { Library.get(app) }.getOrElse { e -> error = "Gagal memuat pustaka: ${e.message}"; Library.EMPTY }
            }
        }
    }
    LaunchedEffect(Unit) { userPresets = withContext(Dispatchers.IO) { UserPresets.load(app) } }
    LaunchedEffect(userPresets) {
        if (userPresets.isNotEmpty() && UserThumbMaker.makeMissing(app, userPresets) > 0) thumbTick++
    }
    LaunchedEffect(library, userPresets) {
        val p = withContext(Dispatchers.Default) { runCatching { PresetCatalog.all(app) }.getOrDefault(emptyList()) }
        renderer.setPresets(p + userPresets)
    }
    LaunchedEffect(Unit) { snapshotFlow { editor.stack.toList() }.collect { renderer.setStack(it) } }
    LaunchedEffect(comparing) { renderer.showOriginal = comparing }
    LaunchedEffect(grade) { renderer.setGrade(grade) }
    LaunchedEffect(editor.revision) { delay(350); editor.commit() }
    LaunchedEffect(notice) { if (notice != null) { delay(3800); notice = null } }
    LaunchedEffect(failed) {
        failed?.let { (uid, name, msg) ->
            editor.update(uid) { it.copy(enabled = false) }
            error = "Efek \"$name\" dimatikan otomatis karena error: $msg"
            failed = null
        }
    }
    // pratinjau video: ambil frame saat timeline digeser
    LaunchedEffect(video) {
        val v = video ?: return@LaunchedEffect
        snapshotFlow { timeS }.collectLatest { t ->
            if (!playing && !exporting) {
                delay(35)
                val f = withContext(Dispatchers.IO) { v.frameAt((t * 1000f).toLong(), 960, true) }
                if (f != null && !playing && !exporting) renderer.setBitmap(f)
            }
        }
    }
    // pemutaran: foto = penghitung waktu saja; video = frame asli + audio
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        val v = video
        if (v == null) {
            while (playing) {
                delay(50)
                timeS += 0.05f
                if (timeS >= TIMELINE_SECONDS) { timeS = 0f; playing = false }
            }
            return@LaunchedEffect
        }
        val dur = v.durationMs / 1000f
        val lo = trimIn * dur
        val hi = trimOut * dur
        if (timeS < lo || timeS >= hi - 0.05f) timeS = lo
        val startT = timeS
        var mp: MediaPlayer? = null
        try {
            val uri = source?.uri
            if (uri != null && v.hasAudio) {
                mp = withContext(Dispatchers.IO) { runCatching { MediaPlayer().apply { setDataSource(ctx, uri); prepare() } }.getOrNull() }
                mp?.let { m -> m.seekTo((startT * 1000f).toInt()); val vol = if (muted) 0f else 1f; m.setVolume(vol, vol); m.start() }
            }
            val clock0 = SystemClock.elapsedRealtime()
            while (playing) {
                val t = startT + (SystemClock.elapsedRealtime() - clock0) / 1000f
                if (t >= hi) { timeS = hi; playing = false; break }
                mp?.let { m -> runCatching { val vol = if (muted) 0f else 1f; m.setVolume(vol, vol) } }
                val f = withContext(Dispatchers.IO) { v.frameAt((t * 1000f).toLong(), 640, true) }
                if (f != null && playing) renderer.setBitmap(f)
                timeS = t
            }
        } finally {
            runCatching { mp?.release() }
        }
    }

    // ------------------------------------------------------------ lifecycle GL
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> { renderer.paused = true; playing = false }
                Lifecycle.Event.ON_RESUME -> renderer.paused = false
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); renderer.release(); video?.release() }
    }

    // ------------------------------------------------------------ muat gambar
    LaunchedEffect(source) {
        val s = source ?: return@LaunchedEffect
        loading = true; playing = false
        val u = s.uri
        video?.release(); video = null; thumbs = emptyList()
        if (u != null && withContext(Dispatchers.IO) { VideoSource.isVideo(ctx, u) }) {
            val v = withContext(Dispatchers.IO) { VideoSource.open(ctx, u) }
            val first = if (v != null) withContext(Dispatchers.IO) { v.frameAt(0L, 960, true) } else null
            if (v == null || first == null) {
                v?.release()
                error = "Gagal membuka video. Formatnya mungkin tidak didukung perangkat."
            } else {
                video = v; trimIn = 0f; trimOut = 1f; timeS = 0f; muted = false
                renderer.setBitmap(first)
                aspect = first.width.toFloat() / first.height.toFloat()
                hasImage = true; expFormat = "MP4"
                thumbs = withContext(Dispatchers.IO) { (0 until 6).mapNotNull { i -> v.frameAt(v.durationMs * i / 6, 160, false)?.asImageBitmap() } }
            }
        } else {
            val bmp = when {
                u != null -> ImageLoader.load(ctx, u)
                s.res != 0 -> ImageLoader.loadRes(ctx, s.res)
                else -> null
            }
            if (bmp == null) error = "Gagal membuka gambar. Coba foto lain."
            else {
                renderer.setBitmap(bmp)
                aspect = bmp.width.toFloat() / bmp.height.toFloat()
                hasImage = true; timeS = 0f
                if (expFormat == "MP4") expFormat = "JPG"
            }
        }
        loading = false
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) source = ImageSource(uri = uri, settings = settings)
    }

    // ------------------------------------------------------------ ekspor
    suspend fun renderOne(f: Bitmap): Bitmap? = suspendCancellableCoroutine { cont ->
        renderer.setBitmap(f)
        renderer.capture { bmp, _ -> if (cont.isActive) cont.resume(bmp) else bmp?.recycle() }
    }
    fun doVideoExport(v: VideoSource, share: Boolean) {
        val uri = source?.uri
        if (uri == null) { error = "Sumber video tidak ditemukan"; return }
        exporting = true; expStage = 1; expProgress = 0.02f; playing = false
        val startMs = (trimIn * v.durationMs).toLong()
        val endMs = (trimOut * v.durationMs).toLong().coerceAtLeast(startMs + 200L)
        scope.launch {
            try {
                val longSide = when (expRes) { "720p" -> 1280; "1080p" -> 1920; "2K" -> 2560; else -> 3840 }
                val (ow, oh) = v.sizeFor(longSide)
                val params = VideoExporter.Params(startMs, endMs, longSide, expFps, VideoExporter.bitrateFor(ow, oh, expFps, expQuality), !muted && v.hasAudio)
                val res = VideoExporter.export(ctx, uri, v, params, renderFrame = { f -> renderOne(f) }, onProgress = { expProgress = it })
                expProgress = 0.95f
                val saved = withContext(Dispatchers.IO) { runCatching { Exporter.saveVideoToGallery(ctx, res.file) } }
                runCatching { res.file.delete() }
                saved.onSuccess { out ->
                    expProgress = 1f; expStage = 2; lastUri = out
                    runCatching { ProjectStore(ctx).add(out.toString(), ow, oh, settings.name) }
                    notice = res.note ?: "Video tersimpan di Galeri › Movies/VexMotion"
                    if (share) Exporter.share(ctx, out)
                }.onFailure { expStage = 0; expProgress = 0f; error = "Gagal menyimpan: ${it.message}" }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                expStage = 0; expProgress = 0f
                error = "Ekspor video gagal: ${e.message ?: e.javaClass.simpleName}"
            }
            exporting = false
            val back = withContext(Dispatchers.IO) { v.frameAt((timeS * 1000f).toLong(), 960, true) }
            if (back != null) renderer.setBitmap(back)
        }
    }
    fun doExport(share: Boolean) {
        val vsrc = video
        if (vsrc != null) { doVideoExport(vsrc, share); return }
        exporting = true; expStage = 1; expProgress = 0.08f
        renderer.capture { bmp, err ->
            if (bmp == null) { exporting = false; expStage = 0; expProgress = 0f; error = err ?: "Ekspor gagal"; return@capture }
            expProgress = 0.4f
            scope.launch {
                val r = withContext(Dispatchers.IO) {
                    runCatching {
                        val target = when (expRes) { "720p" -> 1280; "1080p" -> 1920; "2K" -> 2560; else -> 3840 }
                        val longSide = max(bmp.width, bmp.height)
                        var out: Bitmap = bmp
                        if (longSide != target) {
                            val k = target.toFloat() / longSide
                            val nw = max(1, (bmp.width * k).toInt()); val nh = max(1, (bmp.height * k).toInt())
                            if (nw.toLong() * nh <= 16_000_000L) out = Bitmap.createScaledBitmap(bmp, nw, nh, true)
                        }
                        expProgress = 0.7f
                        val w = out.width; val h = out.height
                        val uri = Exporter.saveToGallery(ctx, out, png = expFormat == "PNG", quality = (expQuality * 100f).toInt())
                        if (out !== bmp) out.recycle()
                        Triple(uri, w, h)
                    }
                }
                bmp.recycle()
                exporting = false
                r.onSuccess { (uri, w, h) ->
                    expProgress = 1f; expStage = 2; lastUri = uri
                    runCatching { ProjectStore(ctx).add(uri.toString(), w, h, settings.name) }
                    notice = "Tersimpan di Galeri › VexMotion"
                    if (share) Exporter.share(ctx, uri)
                }.onFailure { expStage = 0; expProgress = 0f; error = "Gagal menyimpan: ${it.message}" }
            }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) exportRequest = if (pendingShare) 2 else 1
        else error = "Izin penyimpanan ditolak, hasil tidak bisa disimpan ke Galeri."
    }
    LaunchedEffect(exportRequest) {
        if (exportRequest != 0) { val share = exportRequest == 2; exportRequest = 0; doExport(share) }
    }
    fun requestExport(share: Boolean) {
        if (!hasImage) { notice = "Pilih media dulu"; return }
        if (exporting) return
        if (Build.VERSION.SDK_INT < 29 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) { pendingShare = share; permLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE); return }
        doExport(share)
    }

    // ------------------------------------------------------------ aksi pustaka
    fun addItem(item: LibItem) {
        if (!hasImage) { notice = "Pilih media dulu"; return }
        if (!editor.add(item)) { error = "Maksimal ${EditorState.MAX_STACK} lapisan agar tetap lancar. Hapus salah satu dulu."; return }
        recents.remove(item.key); recents.add(0, item.key)
        while (recents.size > 60) recents.removeAt(recents.size - 1)
        prefs.pushRecent(item.key)
        controlsOpen = true
    }
    fun toggleFavorite(item: LibItem) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (favorites.contains(item.key)) { favorites.remove(item.key); notice = "Dihapus dari Favorit" }
        else { favorites.add(0, item.key); notice = "\"${item.name}\" ditambahkan ke Favorit" }
        prefs.saveFavorites(favorites.toList())
    }
    fun openEffects(chip: Int) {
        if (!hasImage) { notice = "Pilih media dulu"; return }
        fxStart = chip; panel = Panel.Effects; tool = if (chip == CHIP_STICKERS) Tool.Shapes else Tool.Effects
    }
    fun closePanel() { panel = Panel.None; tool = Tool.Media }

    var startApplied by remember { mutableStateOf(false) }
    LaunchedEffect(hasImage, library, startApplied) {
        val k = initial.startKey
        if (!startApplied && k != null && hasImage && library.byKey.isNotEmpty()) {
            startApplied = true
            library.byKey[k]?.let { addItem(it) }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            val res = withContext(Dispatchers.IO) { runCatching { PresetImporter.importUris(app, uris) } }
            res.onSuccess { r ->
                if (r.presets.isEmpty()) {
                    error = "Tidak ada preset yang bisa dibaca dari file itu."
                } else {
                    userPresets = withContext(Dispatchers.IO) { UserPresets.add(app, r.presets) }
                    fxStart = 14; panel = Panel.Effects
                    notice = "${r.presets.size} preset berhasil diimpor"
                }
                if (r.notes.isNotEmpty()) importReport = r.notes.joinToString("\n• ", prefix = "• ")
            }.onFailure { error = "Impor gagal: ${it.message}" }
        }
    }

    val userItems: List<LibItem> = remember(userPresets, thumbTick) {
        userPresets.map { up ->
            val tf = UserPresets.thumbFile(app, up.id)
            LibItem(Library.key(StackItem.Kind.PRESET, up.id), StackItem.Kind.PRESET, up.id, up.name, 0, if (tf.exists()) tf.absolutePath else null)
        }
    }
    val inStackKeys = editor.stack.map { Library.key(it.kind, it.refId) }.toSet()

    fun selectRelative(d: Int) {
        if (editor.stack.isEmpty()) { notice = "Belum ada lapisan"; return }
        val i = editor.stack.indexOfFirst { it.uid == editor.selected }
        val j = (if (i < 0) 0 else i + d).coerceIn(0, editor.stack.size - 1)
        editor.selected = editor.stack[j].uid
        controlsOpen = true
    }
    fun openSavePreset() {
        if (editor.stack.any { it.kind == StackItem.Kind.PRESET && it.enabled }) { presetName = "Preset ${userPresets.size + 1}"; showSaveDialog = true }
        else notice = "Tambahkan minimal satu preset untuk disimpan"
    }
    fun onTool(t: Tool) {
        when (t) {
            Tool.Media -> { closePanel(); picker.launch(MEDIA_TYPES) }
            Tool.Audio -> {
                val v = video
                if (v == null) notice = "Audio hanya tersedia untuk video. Pratinjau suara ada di tab Audio pada Home."
                else if (!v.hasAudio) notice = "Video ini tidak punya suara."
                else { muted = !muted; notice = if (muted) "Suara dimatikan" else "Suara dinyalakan" }
            }
            Tool.Text -> notice = "Teks belum tersedia di versi ini."
            Tool.Shapes -> openEffects(CHIP_STICKERS)
            Tool.Effects -> openEffects(0)
            Tool.Transform -> {
                if (!hasImage) { notice = "Pilih media dulu"; return }
                if (editor.selectedItem == null) { notice = "Pilih lapisan dulu (ketuk keyframe di timeline)"; return }
                panel = Panel.Transform; tool = Tool.Transform
            }
        }
    }

    BackHandler(enabled = showExport || panel != Panel.None || fullPreview) {
        when {
            showExport -> if (!exporting) { showExport = false; expStage = 0; expProgress = 0f }
            panel != Panel.None -> closePanel()
            else -> fullPreview = false
        }
    }

    // ------------------------------------------------------------ UI
    val screenH = LocalConfiguration.current.screenHeightDp
    val reveal by animateFloatAsState(if (frame != null) 1f else 0f, tween(550), label = "reveal")
    val stickerSel = editor.selectedItem?.takeIf { it.isSticker }

    Box(Modifier.fillMaxSize()) {
        VexBackground()
        Column(Modifier.fillMaxSize()) {
            // ---- bilah atas
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Ic.Close, onBack, size = 42.dp, bg = Color.Transparent, tint = Color.White)
                Spacer(Modifier.weight(1f))
                IconBtn(Ic.Undo, { editor.undo() }, enabled = editor.canUndo, size = 40.dp, bg = Color.Transparent, tint = Color.White)
                IconBtn(Ic.Redo, { editor.redo() }, enabled = editor.canRedo, size = 40.dp, bg = Color.Transparent, tint = Color.White)
                IconBtn(Ic.Floppy, { if (video != null && hasImage) showExport = true else requestExport(false) }, size = 40.dp, bg = Color.Transparent, tint = Color.White)
                Box(
                    Modifier.padding(start = 4.dp, end = 4.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF2B2527))
                        .clickable { if (!hasImage) notice = "Pilih media dulu" else showExport = true }.padding(horizontal = 16.dp, vertical = 8.dp)
                ) { Text("Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
            }

            // ---- preview
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF030304)).onSizeChanged { boxW = it.width; boxH = it.height }
            ) {
                frame?.let { f ->
                    Image(f, contentDescription = "Pratinjau", modifier = Modifier.fillMaxSize().graphicsLayer(alpha = reveal, scaleX = 1.04f - 0.04f * reveal, scaleY = 1.04f - 0.04f * reveal), contentScale = ContentScale.Fit)
                }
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
                            drawRect(Color.White, Offset(cx - half, cy - half), Size(half * 2f, half * 2f), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))))
                            val xs = floatArrayOf(cx - half, cx, cx + half)
                            val ys = floatArrayOf(cy - half, cy, cy + half)
                            for (a in 0 until 3) for (b in 0 until 3) {
                                if (a == 1 && b == 1) continue
                                drawCircle(Color.White, 5.dp.toPx(), Offset(xs[a], ys[b]))
                            }
                        }
                    }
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
                // chip "Video" kiri atas, layar penuh kanan atas
                Row(
                    Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon24(Ic.Video, tint = C.Red, size = 13.dp)
                    Spacer(Modifier.size(5.dp))
                    Text(if (video != null) "Video" else "Photo", color = Color.White, fontSize = 11.sp)
                }
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000)).clickable { fullPreview = !fullPreview },
                    contentAlignment = Alignment.Center
                ) { Icon24(Ic.Expand, tint = Color.White, size = 16.dp) }
                if (comparing) Box(Modifier.align(Alignment.TopCenter).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xCC000000)).padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Text("ASLI", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (!hasImage && !loading) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon24(Ic.Image, tint = C.TextLo, size = 40.dp)
                        Spacer(Modifier.height(10.dp))
                        Text("Belum ada media", color = C.TextLo, fontSize = 13.sp)
                        Spacer(Modifier.height(14.dp))
                        GradientButton("Pilih Media", { picker.launch(MEDIA_TYPES) }, icon = Ic.Image)
                    }
                }
                if (loading || (exporting && !showExport)) {
                    Column(Modifier.align(Alignment.Center).clip(RoundedCornerShape(18.dp)).background(Color(0xCC000000)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = C.Red, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(if (exporting) "Menyimpan hasil…" else "Membuka media…", color = Color.White, fontSize = 12.sp)
                    }
                }
                Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 40.dp)) {
                    error?.let { Banner(it, Color(0xF04A1018), { error = null }) }
                    notice?.let { Banner(it, Color(0xF01A1012), null) }
                }
                val sel = editor.selectedItem
                val cardOn = sel != null && controlsOpen && !fullPreview && panel != Panel.Transform && panel != Panel.Grade
                if (!cardOn) {
                    Box(
                        Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x99000000))
                            .clickable { if (hasImage) showExport = true }.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text(expRes, color = Color.White, fontSize = 11.sp) }
                }
                SlideVisibility(cardOn, Modifier.align(Alignment.BottomCenter)) {
                    sel?.let { s ->
                        Column(Modifier.fillMaxWidth().padding(8.dp).glass(18.dp, glow = false).padding(horizontal = 14.dp, vertical = 8.dp)) {
                            val opacity = s.kind == StackItem.Kind.FRAME || s.kind == StackItem.Kind.OVERLAY || s.isSticker
                            LabeledSlider(if (opacity) "Opacity" else "Intensity", s.intensity, { v -> editor.update(s.uid) { it.copy(intensity = v) } }, 0f..1f, "${(s.intensity * 100).toInt()}%")
                            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, color = C.TextHi, fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                IconBtn(Ic.Down, { editor.move(s.uid, -1) }, size = 32.dp)
                                IconBtn(Ic.Up, { editor.move(s.uid, +1) }, size = 32.dp)
                                IconBtn(Ic.Copy, { if (!editor.duplicate(s.uid)) error = "Maksimal ${EditorState.MAX_STACK} lapisan." }, size = 32.dp)
                                IconBtn(Ic.Power, { editor.update(s.uid) { it.copy(enabled = !it.enabled) } }, size = 32.dp, tint = if (s.enabled) C.RedHi else C.TextLo)
                                IconBtn(Ic.Trash, { editor.remove(s.uid) }, size = 32.dp, tint = C.Danger)
                                IconBtn(Ic.Close, { controlsOpen = false }, size = 32.dp)
                            }
                        }
                    }
                }
            }

            // ---- area bawah
            if (!fullPreview) {
                when (panel) {
                    Panel.None -> {
                        TransportBar(
                            canUndo = editor.canUndo, canRedo = editor.canRedo, onUndo = { editor.undo() }, onRedo = { editor.redo() },
                            playing = playing, onPlay = { if (!hasImage) notice = "Pilih media dulu" else playing = !playing },
                            onPrev = { selectRelative(-1) }, onNext = { selectRelative(+1) },
                            compareEnabled = hasImage, onCompareHold = { comparing = it }, onFullscreen = { fullPreview = true }
                        )
                        val vdur = (video?.durationMs ?: 30000L) / 1000f
                        val hasVid = video != null
                        TimelineSection(
                            time = timeS, duration = vdur, frame = frame, thumbs = thumbs, isVideo = hasVid,
                            trimIn = trimIn, trimOut = trimOut,
                            onTrim = { a, b -> trimIn = a; trimOut = b; timeS = timeS.coerceIn(a * vdur, b * vdur) },
                            audioLabel = when { !hasVid -> null; video?.hasAudio != true -> "No audio"; muted -> "Muted"; else -> null },
                            audioDim = hasVid && (muted || video?.hasAudio != true),
                            stack = editor.stack.toList(), selected = editor.selected,
                            onSeek = { t -> timeS = if (hasVid) t.coerceIn(trimIn * vdur, trimOut * vdur) else t },
                            onSelect = { s, f -> editor.selected = s.uid; controlsOpen = true; timeS = if (hasVid) (f * vdur).coerceIn(trimIn * vdur, trimOut * vdur) else f * vdur },
                            onVideo = { if (hasImage) controlsOpen = false else picker.launch(MEDIA_TYPES) },
                            onAudio = { onTool(Tool.Audio) }, onText = { onTool(Tool.Text) },
                            onShapes = { onTool(Tool.Shapes) }, onEffects = { onTool(Tool.Effects) },
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                        )
                        ToolBar(tool) { onTool(it) }
                    }
                    Panel.Effects -> Box(Modifier.padding(8.dp).fillMaxWidth().height((screenH * 0.46f).dp).refPanel()) {
                        EffectsLibraryPanel(
                            library = library, userItems = userItems, favorites = favorites.toList(), recents = recents.toList(),
                            inStackKeys = inStackKeys, startChip = fxStart, thumbTick = thumbTick,
                            onBack = { closePanel() }, onGrade = { panel = Panel.Grade }, onSavePreset = { openSavePreset() },
                            onImport = { importLauncher.launch(arrayOf("*/*")) },
                            onAdd = { addItem(it) }, onFavorite = { toggleFavorite(it) }, onDeleteUser = { deleteTarget = it }
                        )
                    }
                    Panel.Transform -> Box(Modifier.padding(8.dp).fillMaxWidth().height((screenH * 0.46f).dp).refPanel()) {
                        val s = editor.selectedItem
                        TransformPanel(
                            item = s, onChange = { f -> s?.let { editor.update(it.uid, f) } }, onBack = { closePanel() },
                            onToggle = { s?.let { x -> editor.update(x.uid) { it.copy(enabled = !it.enabled) } } },
                            onDelete = { s?.let { editor.remove(it.uid) }; closePanel() }
                        )
                    }
                    Panel.Grade -> Box(Modifier.padding(8.dp).fillMaxWidth().height((screenH * 0.58f).dp).refPanel()) {
                        GradingPanel(
                            values = grade,
                            onChange = { i, v -> grade = grade.copyOf().also { it[i] = v } },
                            onReset = { grade = FloatArray(6) },
                            onBack = { panel = Panel.Effects; tool = Tool.Effects }
                        )
                    }
                }
            }
        }

        if (showExport) {
            ExportScreen(
                res = expRes, onRes = { expRes = it }, fps = expFps, onFps = { expFps = it },
                formats = if (video != null) EXPORT_FORMATS_VIDEO else EXPORT_FORMATS, format = expFormat, onFormat = { expFormat = it }, quality = expQuality, onQuality = { expQuality = it },
                stage = expStage, progress = expProgress,
                onBack = { if (!exporting) { showExport = false; expStage = 0; expProgress = 0f } },
                onExport = { requestExport(false) },
                onShare = { lastUri?.let { Exporter.share(ctx, it) } }
            )
        }
    }

    // ------------------------------------------------------------ dialog
    deleteTarget?.let { t ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = C.Card, titleContentColor = C.TextHi, textContentColor = C.TextLo,
            title = { Text("Hapus preset?", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("\"${t.name}\" akan dihapus dari Saved.", fontSize = 13.sp) },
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
                        notice = "Preset \"$nm\" disimpan di Saved"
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

@Composable
private fun SlideVisibility(visible: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible, modifier = modifier,
        enter = slideInVertically(tween(300)) { it } + fadeIn(tween(300)),
        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(200))
    ) { content() }
}

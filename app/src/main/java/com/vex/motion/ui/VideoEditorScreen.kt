package com.vex.motion.ui

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

private val VEBlack = Color(0xFF080808)
private val VEPan = Color(0xFF171717)
private val VERed = Color(0xFFC8102E)
private val VEText = Color(0xFFF5F5F5)
private val VEMuted = Color(0xFF8B8B8B)

/** Basic, real video workflow: SAF import, Media3 playback, trim range, mute, and MP4 rendering. */
@Composable
fun VideoEditorScreen(uri: Uri, onBack: () -> Unit) {
    val context = LocalContext.current
    var durationMs by remember { mutableFloatStateOf(0f) }
    var startMs by remember { mutableFloatStateOf(0f) }
    var endMs by remember { mutableFloatStateOf(0f) }
    var muted by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var message by remember { mutableStateOf<String?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    val d = player.duration.takeIf { it > 0 } ?: 0L
                    durationMs = d.toFloat()
                    if (endMs <= 0f || endMs > d) endMs = d.toFloat()
                }
            }
            override fun onPlayerError(error: PlaybackException) { playerError = error.message ?: "Video tidak dapat diputar" }
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }
    LaunchedEffect(player) {
        while (isActive) {
            if (durationMs == 0f && player.duration > 0) {
                durationMs = player.duration.toFloat()
                endMs = player.duration.toFloat()
            }
            delay(250)
        }
    }
    BackHandler(enabled = !exporting, onBack = onBack)

    Column(Modifier.fillMaxSize().background(VEBlack)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = VEText, fontSize = 30.sp, modifier = Modifier.clickable(enabled = !exporting, onClick = onBack).padding(horizontal = 8.dp))
            Column(Modifier.weight(1f)) {
                Text("VEXMOTION", color = VEText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("VIDEO EDITOR · MP4", color = VERed, fontSize = 10.sp, letterSpacing = 1.5.sp)
            }
            Text(
                if (exporting) "RENDERING" else "EXPORT", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(VERed)
                    .clickable(enabled = !exporting && durationMs > 0f) {
                        exportTrim(context, uri, startMs, endMs, muted,
                            { exporting = true; progress = it; message = null },
                            { exporting = false; progress = 1f; message = "Export selesai · tersimpan di Galeri" },
                            { exporting = false; message = it })
                    }.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp).clip(RoundedCornerShape(18.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
            AndroidView(factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            }, update = { it.player = player }, modifier = Modifier.fillMaxSize())
        }

        if (playerError != null) Text(playerError!!, color = Color(0xFFFF7777), fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
        Column(Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(20.dp)).background(VEPan).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("TRIM VIDEO", color = VEText, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${timeLabel(startMs)} — ${timeLabel(endMs)}", color = VERed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Text("Start", color = VEMuted, fontSize = 11.sp)
            Slider(value = startMs.coerceIn(0f, (durationMs - 100f).coerceAtLeast(0f)), onValueChange = { startMs = it; if (endMs <= it) endMs = (it + 500f).coerceAtMost(durationMs); player.seekTo(it.toLong()) }, valueRange = 0f..durationMs.coerceAtLeast(1f), enabled = durationMs > 0f && !exporting)
            Text("End", color = VEMuted, fontSize = 11.sp)
            Slider(value = endMs.coerceIn(startMs, durationMs.coerceAtLeast(startMs + 1f)), onValueChange = { endMs = it.coerceAtLeast(startMs + 100f); }, valueRange = 0f..durationMs.coerceAtLeast(1f), enabled = durationMs > 0f && !exporting)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${timeLabel(durationMs)} total", color = VEMuted, fontSize = 11.sp)
                Text(if (muted) "AUDIO OFF" else "AUDIO ON", color = if (muted) VERed else VEText, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFF252525)).clickable { muted = !muted; player.volume = if (muted) 0f else 1f }.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VideoTool("⟲  Start", Modifier.weight(1f)) { startMs = player.currentPosition.toFloat().coerceIn(0f, durationMs); if (endMs <= startMs) endMs = durationMs }
            VideoTool("End  ⟲", Modifier.weight(1f)) { endMs = player.currentPosition.toFloat().coerceIn(startMs + 100f, durationMs) }
            VideoTool(if (playing) "Pause" else "Play", Modifier.weight(1f)) { if (player.isPlaying) player.pause() else player.play() }
        }
        if (exporting) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = VERed, strokeWidth = 3.dp, modifier = Modifier.height(20.dp).width(20.dp))
                Spacer(Modifier.width(10.dp)); Text("Memproses video…", color = VEText, fontSize = 12.sp)
            }
        }
        message?.let { Text(it, color = if (it.contains("gagal", true)) Color(0xFFFF7777) else VERed, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) }
        Text("VEXMOTION · Video Trim & Export", color = VEMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
    }
}

@Composable
private fun VideoTool(label: String, modifier: Modifier = Modifier, action: () -> Unit) {
    Box(modifier.height(42.dp).clip(RoundedCornerShape(14.dp)).background(VEPan).border(1.dp, Color(0xFF333333), RoundedCornerShape(14.dp)).clickable(onClick = action), contentAlignment = Alignment.Center) {
        Text(label, color = VEText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

private fun timeLabel(ms: Float): String {
    val total = (ms / 1000f).toInt().coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
}

private fun exportTrim(
    context: Context, uri: Uri, start: Float, end: Float, mute: Boolean,
    onStart: (Float) -> Unit, onComplete: () -> Unit, reportError: (String) -> Unit
): Boolean {
    val duration = end.toLong().coerceAtLeast(start.toLong() + 100L)
    val clip = MediaItem.ClippingConfiguration.Builder().setStartPositionMs(start.toLong()).setEndPositionMs(duration).build()
    val mediaItem = MediaItem.Builder().setUri(uri).setClippingConfiguration(clip).build()
    val edited = EditedMediaItem.Builder(mediaItem).setRemoveAudio(mute).build()
    val out = File(context.cacheDir, "vexmotion_${System.currentTimeMillis()}.mp4")
    val transformer = Transformer.Builder(context).addListener(object : Transformer.Listener {
        override fun onCompleted(composition: androidx.media3.transformer.Composition, exportResult: ExportResult) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, out.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/VexMotion")
                }
                val collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                val dest = context.contentResolver.insert(collection, values) ?: throw IllegalStateException("Tidak bisa membuat file Galeri")
                context.contentResolver.openOutputStream(dest)?.use { output -> FileInputStream(out).use { input -> input.copyTo(output) } }
                    ?: throw IllegalStateException("Tidak bisa menulis file Galeri")
                out.delete()
                onComplete()
            } catch (e: Exception) { out.delete(); reportError("Export gagal: ${e.message ?: "kesalahan penyimpanan"}") }
        }
        override fun onError(composition: androidx.media3.transformer.Composition, exportResult: ExportResult, exportException: ExportException) {
            out.delete(); reportError("Export gagal: ${exportException.message ?: "format video tidak didukung"}")
        }
    }).build()
    return try {
        onStart(0f)
        transformer.start(edited, out.absolutePath)
        true
    } catch (e: Exception) { out.delete(); reportError("Tidak bisa memulai export: ${e.message}"); false }
}

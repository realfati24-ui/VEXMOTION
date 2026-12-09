package com.vex.motion.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import kotlin.math.max

/**
 * Ekspor video MP4 (H.264 + AAC). Setiap frame: dibaca dari video asli, diproses EffectRenderer
 * (semua lapisan + color grading), lalu digambar ke Surface encoder. Audio AAC disalin tanpa re-encode.
 * Tidak memakai library tambahan; kecepatan bergantung perangkat (lebih lambat dari waktu nyata untuk 1080p ke atas).
 */
object VideoExporter {
    class Params(val startMs: Long, val endMs: Long, val longSide: Int, val fps: Int, val bitrate: Int, val audio: Boolean)
    class Result(val file: File, val note: String?)

    fun bitrateFor(w: Int, h: Int, fps: Int, quality: Float): Int {
        val bpp = 0.04f + quality.coerceIn(0f, 1f) * 0.10f
        return (w.toLong() * h * fps * bpp).toLong().coerceIn(1_000_000L, 80_000_000L).toInt()
    }

    suspend fun export(
        ctx: Context, uri: Uri, src: VideoSource, p: Params,
        renderFrame: suspend (Bitmap) -> Bitmap?,
        onProgress: (Float) -> Unit
    ): Result = withContext(Dispatchers.IO) {
        val (ow, oh) = src.sizeFor(p.longSide)
        val outFile = File(ctx.cacheDir, "export_${System.currentTimeMillis()}.mp4")
        var enc: MediaCodec? = null
        var surface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var extractor: MediaExtractor? = null
        var started = false
        var ok = false
        var note: String? = null
        try {
            // --- audio (opsional, hanya AAC)
            var aIdx = -1
            var aFmt: MediaFormat? = null
            if (p.audio) {
                val ex = MediaExtractor(); extractor = ex
                ex.setDataSource(ctx, uri, null)
                for (i in 0 until ex.trackCount) {
                    val f = ex.getTrackFormat(i)
                    val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith("audio/")) {
                        if (mime == MediaFormat.MIMETYPE_AUDIO_AAC) { aIdx = i; aFmt = f }
                        else note = "Format audio $mime tidak didukung, video diekspor tanpa suara."
                        break
                    }
                }
            }

            val audioIdx = aIdx
            val audioFmt = aFmt

            // --- encoder video
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, ow, oh).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, p.bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, p.fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            val e = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC); enc = e
            try { e.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE) }
            catch (t: Throwable) { throw IOException("Perangkat tidak mendukung encode ${ow}x$oh. Coba resolusi lebih kecil. (${t.message})") }
            val surf = e.createInputSurface(); surface = surf
            e.start()
            val m = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); muxer = m

            val info = MediaCodec.BufferInfo()
            var vTrack = -1
            var aTrack = -1
            var written = 0L

            // Mengosongkan output encoder. Mengembalikan true bila sudah EOS.
            fun drain(untilEnd: Boolean): Boolean {
                while (true) {
                    val idx = e.dequeueOutputBuffer(info, if (untilEnd) 20_000L else 5_000L)
                    when {
                        idx == MediaCodec.INFO_TRY_AGAIN_LATER -> { if (!untilEnd) return false }
                        idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            vTrack = m.addTrack(e.outputFormat)
                            if (audioIdx >= 0 && audioFmt != null) aTrack = m.addTrack(audioFmt)
                            m.start(); started = true
                        }
                        idx >= 0 -> {
                            val buf = e.getOutputBuffer(idx)
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                            if (info.size > 0 && started && buf != null) {
                                info.presentationTimeUs = written * 1_000_000L / p.fps
                                buf.position(info.offset); buf.limit(info.offset + info.size)
                                m.writeSampleData(vTrack, buf, info)
                                written++
                            }
                            e.releaseOutputBuffer(idx, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return true
                        }
                    }
                }
            }

            val total = max(1, ((p.endMs - p.startMs) * p.fps / 1000L).toInt())
            val dst = Rect(0, 0, ow, oh)
            for (i in 0 until total) {
                currentCoroutineContext().ensureActive()
                val tMs = p.startMs + i * 1000L / p.fps
                val raw = src.frameAt(tMs, ow, oh, exact = true) ?: throw IOException("Gagal membaca frame video pada ${tMs / 1000f} dtk")
                val out = renderFrame(raw)
                raw.recycle()
                if (out == null) throw IOException("Render efek gagal pada frame ${i + 1}")
                val canvas = surf.lockHardwareCanvas()
                try { canvas.drawBitmap(out, null, dst, null) } finally { surf.unlockCanvasAndPost(canvas) }
                out.recycle()
                drain(false)
                onProgress(0.9f * (i + 1) / total)
            }
            e.signalEndOfInputStream()
            drain(true)
            if (!started || written == 0L) throw IOException("Encoder tidak menghasilkan video")

            // --- salin audio AAC pada rentang trim
            val ex = extractor
            if (ex != null && audioIdx >= 0 && aTrack >= 0 && audioFmt != null) {
                ex.selectTrack(audioIdx)
                ex.seekTo(p.startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                val cap = if (audioFmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) audioFmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 0
                val buf = ByteBuffer.allocate(max(cap, 262144))
                val ai = MediaCodec.BufferInfo()
                while (true) {
                    buf.clear()
                    val size = ex.readSampleData(buf, 0)
                    if (size < 0) break
                    val t = ex.sampleTime
                    if (t < 0L || t > p.endMs * 1000L) break
                    buf.position(0); buf.limit(size)
                    val flags = if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                    ai.set(0, size, max(0L, t - p.startMs * 1000L), flags)
                    m.writeSampleData(aTrack, buf, ai)
                    ex.advance()
                }
            }
            onProgress(0.92f)
            m.stop(); started = false
            ok = true
            Result(outFile, note)
        } finally {
            runCatching { enc?.stop() }
            runCatching { enc?.release() }
            runCatching { surface?.release() }
            runCatching { if (started) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor?.release() }
            if (!ok) runCatching { outFile.delete() }
        }
    }
}

package com.vex.motion.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import kotlin.math.max

/**
 * Pembaca frame video (MediaMetadataRetriever). Frame dibaca satu per satu lalu diberikan ke
 * EffectRenderer, jadi semua efek, LUT, overlay, stiker, dan color grading yang sama berlaku untuk video.
 * Semua pemanggilan bersifat blocking: panggil dari Dispatchers.IO.
 */
class VideoSource private constructor(
    private val r: MediaMetadataRetriever,
    val durationMs: Long, val width: Int, val height: Int, val hasAudio: Boolean, val fps: Float
) {
    private val lock = Any()
    @Volatile private var released = false

    val aspect: Float get() = width.toFloat() / height.toFloat()

    /** Ukuran (genap) dengan sisi terpanjang = longSide, mengikuti rasio video. */
    fun sizeFor(longSide: Int): Pair<Int, Int> {
        var w: Int; var h: Int
        if (aspect >= 1f) { w = longSide; h = (longSide / aspect).toInt() } else { h = longSide; w = (longSide * aspect).toInt() }
        w = max(2, w - w % 2); h = max(2, h - h % 2)
        return w to h
    }

    /** Frame pada [ms]. exact=false hanya mengambil keyframe terdekat (cepat, untuk menggeser timeline). */
    fun frameAt(ms: Long, longSide: Int, exact: Boolean): Bitmap? {
        val (w, h) = sizeFor(longSide)
        return frameAt(ms, w, h, exact)
    }

    fun frameAt(ms: Long, w: Int, h: Int, exact: Boolean): Bitmap? = synchronized(lock) {
        if (released) return null
        val us = ms.coerceIn(0L, max(0L, durationMs - 1L)) * 1000L
        val opt = if (exact) MediaMetadataRetriever.OPTION_CLOSEST else MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        runCatching {
            if (Build.VERSION.SDK_INT >= 27) {
                r.getScaledFrameAtTime(us, opt, w, h)
            } else {
                val f = r.getFrameAtTime(us, opt)
                if (f != null && (f.width != w || f.height != h)) {
                    val s = Bitmap.createScaledBitmap(f, w, h, true)
                    if (s !== f) f.recycle()
                    s
                } else f
            }
        }.getOrNull()
    }

    fun release() {
        synchronized(lock) { released = true; runCatching { r.release() } }
    }

    companion object {
        fun open(ctx: Context, uri: Uri): VideoSource? {
            val r = MediaMetadataRetriever()
            return runCatching {
                r.setDataSource(ctx, uri)
                fun md(k: Int) = r.extractMetadata(k)
                val dur = md(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val w0 = md(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val h0 = md(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rot = md(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                val swap = rot == 90 || rot == 270
                val w = if (swap) h0 else w0
                val h = if (swap) w0 else h0
                val audio = md(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                val fps = if (Build.VERSION.SDK_INT >= 23) md(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 30f else 30f
                if (dur <= 0L || w <= 0 || h <= 0) { r.release(); null }
                else VideoSource(r, dur, w, h, audio, if (fps in 5f..120f) fps else 30f)
            }.getOrElse { runCatching { r.release() }; null }
        }

        fun isVideo(ctx: Context, uri: Uri): Boolean =
            runCatching { ctx.contentResolver.getType(uri)?.startsWith("video/") == true }.getOrDefault(false)
    }
}

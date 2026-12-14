// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah
// SPDX-FileCopyrightText: 2026 VEXMOTION contributors

package app.vexmotion.editor.ui.projects

/**
 * What the New project screen turns its choices into: the frame size and rate
 * handed to `project.create`. Pure, so it is tested without a device
 * (src/test/.../FrameSizeTest.kt).
 *
 * A resolution names the frame's SHORT side, the way 1080p portrait is
 * 1080x1920 and 1080p square is 1080x1080: the long side follows from the
 * aspect ratio. "2K" is 2048x1152 in 16:9, so its short side is 1152, and
 * "4K" is 3840x2160, so its short side is 2160.
 */
object FrameSize {
    const val MIN_SIDE = 64

    /** The engine's limit on either side (vexmotion-core, frame.rs MAX_SIDE). */
    const val MAX_SIDE = 8192

    /** A named resolution and its short side in pixels, smallest first. */
    data class Resolution(val label: String, val shortSide: Int)

    val RESOLUTIONS = listOf(
        Resolution("480p", 480),
        Resolution("720p", 720),
        Resolution("1080p", 1080),
        Resolution("2K", 1152),
        Resolution("1440p", 1440),
        Resolution("4K", 2160),
    )

    val FRAME_RATES = listOf(24, 25, 30, 50, 60)

    /** A ratio choice; [width] and [height] are the ratio's terms, not pixels. */
    data class Ratio(val label: String, val width: Int, val height: Int)

    val RATIOS = listOf(
        Ratio("9:16", 9, 16),
        Ratio("16:9", 16, 9),
        Ratio("1:1", 1, 1),
        Ratio("4:5", 4, 5),
        Ratio("3:4", 3, 4),
        Ratio("21:9", 21, 9),
    )

    /** Rounded to the nearest even number: video encoders want even sides. */
    fun even(value: Long): Long = (value + 1) / 2 * 2

    /**
     * The frame for [ratioWidth]:[ratioHeight] at [shortSide], or null when a
     * term is not positive or a side falls outside [MIN_SIDE]..[MAX_SIDE].
     */
    fun of(ratioWidth: Int, ratioHeight: Int, shortSide: Int): Pair<Int, Int>? {
        if (ratioWidth <= 0 || ratioHeight <= 0 || shortSide <= 0) return null
        val small = minOf(ratioWidth, ratioHeight).toLong()
        val large = maxOf(ratioWidth, ratioHeight).toLong()
        val short = even(shortSide.toLong())
        val long = even((shortSide.toLong() * large + small / 2) / small)
        val width = if (ratioWidth >= ratioHeight) long else short
        val height = if (ratioWidth >= ratioHeight) short else long
        return checked(width, height)
    }

    /** An exact size typed in, made even, or null when out of range. */
    fun exact(width: Int, height: Int): Pair<Int, Int>? {
        if (width <= 0 || height <= 0) return null
        return checked(even(width.toLong()), even(height.toLong()))
    }

    private fun checked(width: Long, height: Long): Pair<Int, Int>? =
        if (width in MIN_SIDE..MAX_SIDE && height in MIN_SIDE..MAX_SIDE) width.toInt() to height.toInt() else null
}

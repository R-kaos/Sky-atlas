package com.atlassky.app.vision

import android.graphics.PixelFormat
import android.media.Image

/**
 * Read a small grid directly from each newly available RGBA_8888 frame.
 * Frame pixels never leave this function; only aggregate change metrics are retained.
 */
internal object LuminanceSampler {
    private const val COLUMNS = 16
    private const val ROWS = 9

    fun read(image: Image): IntArray {
        require(image.format == PixelFormat.RGBA_8888) { "Unsupported pixel format" }
        val plane = image.planes.first()
        val buffer = plane.buffer
        val stride = plane.rowStride
        val pixelStride = plane.pixelStride
        require(image.width > 0 && image.height > 0 && pixelStride >= 3)

        val grid = IntArray(COLUMNS * ROWS)
        for (row in 0 until ROWS) {
            val y = ((row + 0.5) * image.height / ROWS).toInt().coerceIn(0, image.height - 1)
            for (col in 0 until COLUMNS) {
                val x = ((col + 0.5) * image.width / COLUMNS).toInt().coerceIn(0, image.width - 1)
                val offset = y * stride + x * pixelStride
                val red = buffer.get(offset).toInt() and 0xFF
                val green = buffer.get(offset + 1).toInt() and 0xFF
                val blue = buffer.get(offset + 2).toInt() and 0xFF
                grid[row * COLUMNS + col] = (red * 299 + green * 587 + blue * 114) / 1000
            }
        }
        return grid
    }
}

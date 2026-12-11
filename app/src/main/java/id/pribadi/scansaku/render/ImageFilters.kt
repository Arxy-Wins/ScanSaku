package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.PageFilter

/** Page filters on ARGB pixels. Plain Kotlin so they can be tested without a phone. */
object ImageFilters {
    private const val OPAQUE = 0xFF shl 24
    private const val BLACK = OPAQUE
    private const val WHITE = -1

    /** Returns a new array. [pixels] is left unchanged. */
    fun apply(pixels: IntArray, width: Int, height: Int, filter: PageFilter): IntArray {
        require(pixels.size == width * height) { "Pixel count does not match the size" }
        return when (filter) {
            PageFilter.ORIGINAL -> pixels.copyOf()
            PageFilter.BRIGHT -> bright(pixels)
            PageFilter.GRAY -> IntArray(pixels.size) { gray(luminance(pixels[it])) }
            PageFilter.BLACK_WHITE -> blackAndWhite(pixels, width, height)
        }
    }

    private fun luminance(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (77 * r + 150 * g + 29 * b) shr 8
    }

    private fun gray(value: Int) = OPAQUE or (value shl 16) or (value shl 8) or value

    /** More contrast around the middle, then lifted so paper turns close to white. */
    private fun bright(pixels: IntArray): IntArray {
        val table = IntArray(256) { (((it - 128) * 1.2f) + 158).toInt().coerceIn(0, 255) }
        return IntArray(pixels.size) {
            val pixel = pixels[it]
            OPAQUE or
                (table[(pixel shr 16) and 0xFF] shl 16) or
                (table[(pixel shr 8) and 0xFF] shl 8) or
                table[pixel and 0xFF]
        }
    }

    /**
     * A pixel is ink if it is clearly darker than its surroundings, so shadows do not turn black.
     * The surrounding average comes from a summed-area table.
     */
    private fun blackAndWhite(pixels: IntArray, width: Int, height: Int): IntArray {
        val values = IntArray(pixels.size) { luminance(pixels[it]) }
        val stride = width + 1
        val sums = IntArray(stride * (height + 1))
        for (y in 0 until height) {
            var row = 0
            for (x in 0 until width) {
                row += values[y * width + x]
                sums[(y + 1) * stride + x + 1] = sums[y * stride + x + 1] + row
            }
        }

        val radius = maxOf(7, maxOf(width, height) / 32)
        return IntArray(pixels.size) { i ->
            val x = i % width
            val y = i / width
            val left = maxOf(0, x - radius)
            val right = minOf(width, x + radius + 1)
            val top = maxOf(0, y - radius)
            val bottom = minOf(height, y + radius + 1)
            val sum = sums[bottom * stride + right] - sums[top * stride + right] -
                sums[bottom * stride + left] + sums[top * stride + left]
            val count = (right - left) * (bottom - top)
            val value = values[i]
            // The fixed floor keeps large solid black areas black.
            val isInk = value < 48 || value.toLong() * count * 100 < sum.toLong() * 85
            if (isInk) BLACK else WHITE
        }
    }
}

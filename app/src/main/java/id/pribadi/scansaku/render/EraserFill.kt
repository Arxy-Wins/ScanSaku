package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.Stroke
import kotlin.math.abs

/**
 * Covers eraser strokes with the color of the paper around them, following shadows.
 * Only pixels outside the strokes are ever read, so what was covered cannot leak through.
 * Plain Kotlin so it can be tested without a phone.
 */
object EraserFill {
    /** Which pixels of a [width] by [height] picture the strokes cover. */
    fun mask(strokes: List<Stroke>, width: Int, height: Int): BooleanArray {
        val mask = BooleanArray(width * height)
        for (stroke in strokes) {
            val radius = maxOf(1f, stroke.width * width / 2)
            val points = stroke.points.map { it.x * width to it.y * height }
            // A single tap is a segment of length zero.
            val segments = if (points.size == 1) listOf(points[0] to points[0]) else points.zipWithNext()
            for ((a, b) in segments) {
                val left = maxOf(0, (minOf(a.first, b.first) - radius).toInt())
                val right = minOf(width - 1, (maxOf(a.first, b.first) + radius).toInt() + 1)
                val top = maxOf(0, (minOf(a.second, b.second) - radius).toInt())
                val bottom = minOf(height - 1, (maxOf(a.second, b.second) + radius).toInt() + 1)
                val dx = b.first - a.first
                val dy = b.second - a.second
                val length = dx * dx + dy * dy
                for (y in top..bottom) {
                    for (x in left..right) {
                        val t = if (length == 0f) 0f else
                            (((x - a.first) * dx + (y - a.second) * dy) / length).coerceIn(0f, 1f)
                        val ex = x - a.first - t * dx
                        val ey = y - a.second - t * dy
                        if (ex * ex + ey * ey <= radius * radius) mask[y * width + x] = true
                    }
                }
            }
        }
        return mask
    }

    /**
     * Replaces the masked pixels of [pixels] (ARGB). The picture is divided into small cells;
     * each cell's paper color comes from the light pixels around it, which skips ink. Cells
     * entirely under a stroke take their color smoothly from their neighbours.
     */
    fun fill(pixels: IntArray, width: Int, height: Int, mask: BooleanArray) {
        require(pixels.size == width * height && mask.size == pixels.size) { "Sizes do not match" }
        if (mask.none { it }) return
        val cell = maxOf(4, maxOf(width, height) / 120)
        val columns = (width + cell - 1) / cell
        val rows = (height + cell - 1) / cell

        val colors = Array(3) { FloatArray(columns * rows) }
        val known = BooleanArray(columns * rows)
        val histograms = Array(3) { IntArray(256) }
        for (row in 0 until rows) {
            for (column in 0 until columns) {
                histograms.forEach { it.fill(0) }
                var count = 0
                // A window one cell wider on each side, so a thin line never fills it all.
                for (y in maxOf(0, (row - 1) * cell) until minOf(height, (row + 2) * cell)) {
                    for (x in maxOf(0, (column - 1) * cell) until minOf(width, (column + 2) * cell)) {
                        val i = y * width + x
                        if (mask[i]) continue
                        val pixel = pixels[i]
                        histograms[0][(pixel shr 16) and 0xFF]++
                        histograms[1][(pixel shr 8) and 0xFF]++
                        histograms[2][pixel and 0xFF]++
                        count++
                    }
                }
                if (count < cell) continue
                val index = row * columns + column
                known[index] = true
                for (c in 0 until 3) colors[c][index] = percentile(histograms[c], count, 0.7f)
            }
        }
        spread(colors, known, columns, rows)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                if (!mask[i]) continue
                // Blends between cell centers so no cell edges show.
                val gx = ((x + 0.5f) / cell - 0.5f).coerceIn(0f, (columns - 1).toFloat())
                val gy = ((y + 0.5f) / cell - 0.5f).coerceIn(0f, (rows - 1).toFloat())
                val x0 = gx.toInt()
                val y0 = gy.toInt()
                val x1 = minOf(columns - 1, x0 + 1)
                val y1 = minOf(rows - 1, y0 + 1)
                val fx = gx - x0
                val fy = gy - y0
                var pixel = 0xFF shl 24
                for (c in 0 until 3) {
                    val top = colors[c][y0 * columns + x0] * (1 - fx) + colors[c][y0 * columns + x1] * fx
                    val bottom = colors[c][y1 * columns + x0] * (1 - fx) + colors[c][y1 * columns + x1] * fx
                    val value = (top * (1 - fy) + bottom * fy + 0.5f).toInt().coerceIn(0, 255)
                    pixel = pixel or (value shl (16 - 8 * c))
                }
                pixels[i] = pixel
            }
        }
    }

    private fun percentile(histogram: IntArray, count: Int, share: Float): Float {
        val wanted = (count * share).toInt()
        var seen = 0
        for (value in histogram.indices) {
            seen += histogram[value]
            if (seen > wanted) return value.toFloat()
        }
        return 255f
    }

    /** Gives unknown cells the average of their neighbours, repeated until it settles. */
    private fun spread(colors: Array<FloatArray>, known: BooleanArray, columns: Int, rows: Int) {
        val unknown = known.indices.filter { !known[it] }
        if (unknown.isEmpty()) return
        // Starts from the overall average, or plain white if the strokes cover everything.
        val found = known.indices.filter { known[it] }
        for (channel in colors) {
            val start = if (found.isEmpty()) 255f else found.sumOf { channel[it].toDouble() }.toFloat() / found.size
            unknown.forEach { channel[it] = start }
        }
        for (round in 0 until 500) {
            var change = 0f
            for (index in unknown) {
                val column = index % columns
                val row = index / columns
                for (channel in colors) {
                    var sum = 0f
                    var n = 0
                    if (column > 0) { sum += channel[index - 1]; n++ }
                    if (column < columns - 1) { sum += channel[index + 1]; n++ }
                    if (row > 0) { sum += channel[index - columns]; n++ }
                    if (row < rows - 1) { sum += channel[index + columns]; n++ }
                    if (n == 0) continue
                    val value = sum / n
                    change = maxOf(change, abs(value - channel[index]))
                    channel[index] = value
                }
            }
            if (change < 0.3f) break
        }
    }
}

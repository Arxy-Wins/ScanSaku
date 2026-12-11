package id.pribadi.scansaku.detect

import kotlin.math.abs

/**
 * Removes from the found object whatever is not colored like most of it, for example the hand
 * holding a sheet, or a dark gap below a table that was taken along with the paper on it.
 */
object PaperColor {
    // OpenCV Lab values, 0..255. Color (a, b) separates skin from paper. Lightness is only
    // limited downwards and loosely, because a page can be partly in shadow or glare.
    private const val RED_GREEN = 8
    private const val BLUE_YELLOW = 15
    private const val DARKER = 60

    /** [mask] has one byte per pixel, zero meaning outside. Returns the pixels that stay. */
    fun keep(lab: LabMap, mask: ByteArray): ByteArray {
        val histograms = Array(3) { IntArray(256) }
        var count = 0
        for (i in mask.indices) {
            if (mask[i].toInt() == 0) continue
            count++
            for (c in 0 until 3) histograms[c][lab.channel(i % lab.width, i / lab.width, c)]++
        }
        if (count == 0) return mask
        val (lightness, redGreen, blueYellow) = histograms.map { median(it, count) }

        return ByteArray(mask.size) { i ->
            val x = i % lab.width
            val y = i / lab.width
            val paperLike = mask[i].toInt() != 0 &&
                lab.channel(x, y, 0) >= lightness - DARKER &&
                abs(lab.channel(x, y, 1) - redGreen) <= RED_GREEN &&
                abs(lab.channel(x, y, 2) - blueYellow) <= BLUE_YELLOW
            if (paperLike) -1 else 0
        }
    }

    private fun median(histogram: IntArray, count: Int): Int {
        var seen = 0
        for (value in histogram.indices) {
            seen += histogram[value]
            if (seen * 2 >= count) return value
        }
        return histogram.lastIndex
    }
}

package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/** How fast each of the three color channels changes, sideways ([x]) and downward ([y]). */
class Gradients(val width: Int, val height: Int, val x: List<FloatArray>, val y: List<FloatArray>)

/**
 * The geometry used to find cards, free of OpenCV so it can be tested without a phone.
 * Corners are in pixels, ordered top-left, top-right, bottom-right, bottom-left.
 */
object CardShape {
    /** An ID card is 85.6 x 53.98 mm. */
    private const val RATIO = 1.586
    private const val RATIO_TOLERANCE = 0.13
    private const val SMALLEST_AREA = 0.045
    private const val LARGEST_AREA = 0.7
    private const val SHARPEST_ALLOWED = 0.4
    private const val EDGE_MARGIN = 0.01
    private const val WEAKEST_SIDE = 0.35
    private const val STRONG_EDGE = 40f
    private const val SAMPLES = 48

    /** How far each end of a side may be nudged onto the real edge, in pixels. */
    private const val SNAP_REACH = 6

    /** Longer side divided by shorter side, averaging opposite sides. */
    fun ratio(corners: List<Pixel>): Double {
        fun length(i: Int) = hypot(corners[(i + 1) % 4].x - corners[i].x, corners[(i + 1) % 4].y - corners[i].y)
        val a = (length(0) + length(2)) / 2
        val b = (length(1) + length(3)) / 2
        return maxOf(a, b) / maxOf(1e-6, minOf(a, b))
    }

    fun area(corners: List<Pixel>): Double =
        abs(corners.indices.sumOf {
            val a = corners[it]
            val b = corners[(it + 1) % 4]
            a.x * b.y - b.x * a.y
        }) / 2

    /** How convincing [corners] are as a card, from 0 to 1, or null if they cannot be one. */
    fun score(gradients: Gradients, corners: List<Pixel>): Double? {
        val width = gradients.width
        val height = gradients.height
        val share = area(corners) / (width * height)
        if (share < SMALLEST_AREA || share > LARGEST_AREA) return null
        if (EdgeFit.sharpestCosine(corners) > SHARPEST_ALLOWED) return null
        if (abs(ratio(corners) / RATIO - 1) > RATIO_TOLERANCE) return null
        // A card cut off by the border of the photo is not the one being scanned.
        val margin = EDGE_MARGIN * maxOf(width, height)
        if (corners.any { it.x < margin || it.y < margin || it.x > width - margin || it.y > height - margin }) {
            return null
        }
        val sides = List(4) { support(gradients, corners[it], corners[(it + 1) % 4], reach = 2) }
        if (sides.min() < WEAKEST_SIDE) return null
        return (sides.average() + sides.min()) / 2
    }

    /** The share of the line from [a] to [b] that has an edge running along it. */
    fun support(gradients: Gradients, a: Pixel, b: Pixel, reach: Int): Double {
        val length = hypot(b.x - a.x, b.y - a.y)
        if (length < 1) return 0.0
        val alongX = (b.x - a.x) / length
        val alongY = (b.y - a.y) / length
        var found = 0
        for (sample in 0 until SAMPLES) {
            // The ends are left out: card corners are round.
            val distance = (0.08 + 0.84 * sample / (SAMPLES - 1)) * length
            var strongest = 0f
            for (offset in -reach..reach) {
                val x = (a.x + alongX * distance - alongY * offset).roundToInt().coerceIn(0, gradients.width - 1)
                val y = (a.y + alongY * distance + alongX * offset).roundToInt().coerceIn(0, gradients.height - 1)
                val index = y * gradients.width + x
                for (channel in 0 until 3) {
                    val gx = gradients.x[channel][index]
                    val gy = gradients.y[channel][index]
                    val across = abs(gx * -alongY + gy * alongX).toFloat()
                    val along = abs(gx * alongX + gy * alongY).toFloat()
                    // Only changes across the line count, not lines that merely cross it.
                    if (across > 1.5f * along && across > strongest) strongest = across
                }
            }
            if (strongest > STRONG_EDGE) found++
        }
        return found.toDouble() / SAMPLES
    }

    /** Nudges each side onto the strongest edge close to it. */
    fun snap(gradients: Gradients, start: List<Pixel>): List<Pixel> {
        var corners = start
        repeat(2) {
            for (side in 0 until 4) {
                val a = corners[side]
                val b = corners[(side + 1) % 4]
                val length = hypot(b.x - a.x, b.y - a.y)
                if (length < 1) continue
                val nx = -(b.y - a.y) / length
                val ny = (b.x - a.x) / length
                var best = support(gradients, a, b, reach = 1)
                var moved: Pair<Pixel, Pixel>? = null
                for (u in -SNAP_REACH..SNAP_REACH) {
                    for (v in -SNAP_REACH..SNAP_REACH) {
                        val from = Pixel(a.x + nx * u, a.y + ny * u)
                        val to = Pixel(b.x + nx * v, b.y + ny * v)
                        val value = support(gradients, from, to, reach = 1) - 0.004 * (abs(u) + abs(v))
                        if (value > best + 0.02) {
                            best = value
                            moved = from to to
                        }
                    }
                }
                val line = moved ?: continue
                val lines = List(4) { if (it == side) line else corners[it] to corners[(it + 1) % 4] }
                corners = List(4) { intersection(lines[(it + 3) % 4], lines[it]) ?: corners[it] }
            }
        }
        return corners
    }

    private fun intersection(first: Pair<Pixel, Pixel>, second: Pair<Pixel, Pixel>): Pixel? {
        val (p, p2) = first
        val (r, r2) = second
        val ax = p2.x - p.x
        val ay = p2.y - p.y
        val bx = r2.x - r.x
        val by = r2.y - r.y
        val cross = ax * by - ay * bx
        if (abs(cross) < 1e-6) return null
        val t = ((r.x - p.x) * by - (r.y - p.y) * bx) / cross
        return Pixel(p.x + ax * t, p.y + ay * t)
    }

    /**
     * Decides between the box found by looking for a card and the one found by looking for
     * paper. Both are fractions of the photo; [paper] may be [Quad.DEFAULT], meaning none.
     * Books and sheets can look like big cards, so for large things the paper answer wins.
     */
    fun choose(card: List<Point>?, paper: List<Point>): List<Point> {
        if (card == null) return paper
        if (paper == Quad.DEFAULT) return card
        val cardArea = Quad.area(card)
        val paperArea = Quad.area(paper)
        // The paper search only caught a piece of the card.
        if (inside(paper, card) && paperArea < 0.85f * cardArea) return card
        val printedOnPaper = paperArea >= 0.2f && inside(card, paper)
        return if (cardArea < 0.18f && !printedOnPaper) card else paper
    }

    /** True if every corner of [small] lies within [big], allowing a little slack. */
    private fun inside(small: List<Point>, big: List<Point>): Boolean {
        val centerX = big.map { it.x }.average().toFloat()
        val centerY = big.map { it.y }.average().toFloat()
        val grown = big.map { Point(centerX + (it.x - centerX) * 1.06f, centerY + (it.y - centerY) * 1.06f) }
        return small.all { point ->
            grown.indices.all { i ->
                val a = grown[i]
                val b = grown[(i + 1) % 4]
                (b.x - a.x) * (point.y - a.y) - (b.y - a.y) * (point.x - a.x) >= 0f
            }
        }
    }
}

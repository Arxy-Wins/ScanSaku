package id.pribadi.scansaku.detect

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** A position in pixels. */
data class Pixel(val x: Double, val y: Double)

/** Where the photo has edges: one byte per pixel, non-zero on an edge. */
class EdgeMap(val width: Int, val height: Int, private val bytes: ByteArray) {
    fun isEdge(x: Int, y: Int): Boolean =
        bytes[y.coerceIn(0, height - 1) * width + x.coerceIn(0, width - 1)] != 0.toByte()
}

/** The photo in Lab color: three bytes per pixel (lightness, green-red, blue-yellow). */
class LabMap(val width: Int, val height: Int, private val bytes: ByteArray) {
    fun contains(x: Int, y: Int) = x in 0 until width && y in 0 until height

    fun channel(x: Int, y: Int, channel: Int): Int =
        bytes[(y.coerceIn(0, height - 1) * width + x.coerceIn(0, width - 1)) * 3 + channel].toInt() and 0xFF
}

/**
 * Judges and fine-tunes a box against the edges actually in the photo.
 * Plain Kotlin so it can be tested without a phone.
 */
object EdgeFit {
    private const val SAMPLES = 80
    private const val REACH = 24
    private const val NEEDED_GAIN = 0.15

    private const val COLOR_SAMPLES = 60
    private const val LIGHTNESS_TOLERANCE = 20
    private const val COLOR_TOLERANCE = 7

    /** How many pixels of another color may be crossed, enough for a printed line. */
    private const val WIDEST_LINE = 6
    private const val SMALLEST_EXTENSION = 10
    private const val LARGEST_EXTENSION_SHARE = 0.3

    /** For each side, the share of its length that lies on an edge. */
    fun support(edges: EdgeMap, corners: List<Pixel>): List<Double> =
        List(4) { lineSupport(edges, corners[it], corners[(it + 1) % 4]) }

    /** Largest absolute cosine of the four angles: 0 for a rectangle, near 1 for a sliver. */
    fun sharpestCosine(corners: List<Pixel>): Double =
        corners.indices.maxOf { i ->
            val here = corners[i]
            val a = corners[(i + 3) % 4]
            val b = corners[(i + 1) % 4]
            val dot = (a.x - here.x) * (b.x - here.x) + (a.y - here.y) * (b.y - here.y)
            val lengths = hypot(a.x - here.x, a.y - here.y) * hypot(b.x - here.x, b.y - here.y)
            abs(dot) / (lengths + 1e-6)
        }

    /**
     * Moves each side onto a clearly better edge nearby, one side at a time.
     * [accept] can refuse a move, for example when the new line belongs to something else.
     */
    fun snap(
        edges: EdgeMap,
        corners: List<Pixel>,
        accept: (before: List<Pixel>, after: List<Pixel>) -> Boolean = { _, _ -> true },
    ): List<Pixel> {
        var current = corners
        for (side in 0 until 4) {
            val a = current[side]
            val b = current[(side + 1) % 4]
            val better = snapSide(edges, a, b)
            if (better == a to b) continue
            val sides = List(4) { if (it == side) better else current[it] to current[(it + 1) % 4] }
            val moved = cornersOf(sides) ?: continue
            if (accept(current, moved)) current = moved
        }
        return current
    }

    /**
     * Fits a straight line to the outline points along each side. Unlike corners picked from
     * the outline itself, the lines are hardly moved by a bump such as a bright patch of floor.
     */
    fun refit(outline: List<Pixel>, corners: List<Pixel>): List<Pixel> {
        var current = corners
        repeat(3) {
            val groups = List(4) { mutableListOf<Pixel>() }
            for (point in outline) {
                var nearest = 0
                var nearestDistance = Double.MAX_VALUE
                var along = 0.0
                for (side in 0 until 4) {
                    val (distance, position) = toSegment(point, current[side], current[(side + 1) % 4])
                    if (distance < nearestDistance) {
                        nearest = side
                        nearestDistance = distance
                        along = position
                    }
                }
                // Points near a corner could belong to either side.
                if (along > 0.05 && along < 0.95) groups[nearest] += point
            }
            val sides = List(4) {
                if (groups[it].size < 10) current[it] to current[(it + 1) % 4] else fitLine(groups[it])
            }
            current = cornersOf(sides) ?: return corners
        }
        return current
    }

    /** Distance from [p] to the side, and how far along the side (0..1) the closest point is. */
    private fun toSegment(p: Pixel, a: Pixel, b: Pixel): Pair<Double, Double> {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / (dx * dx + dy * dy + 1e-9)).coerceIn(0.0, 1.0)
        return hypot(p.x - a.x - t * dx, p.y - a.y - t * dy) to t
    }

    /** A line through the points, giving far away points less weight (Huber). */
    private fun fitLine(points: List<Pixel>): Pair<Pixel, Pixel> {
        val weights = DoubleArray(points.size) { 1.0 }
        var centerX = 0.0
        var centerY = 0.0
        var angle = 0.0
        repeat(15) {
            val total = weights.sum()
            centerX = points.indices.sumOf { weights[it] * points[it].x } / total
            centerY = points.indices.sumOf { weights[it] * points[it].y } / total
            var xx = 0.0
            var xy = 0.0
            var yy = 0.0
            points.forEachIndexed { i, p ->
                val x = p.x - centerX
                val y = p.y - centerY
                xx += weights[i] * x * x
                xy += weights[i] * x * y
                yy += weights[i] * y * y
            }
            // Direction in which the points spread the most.
            angle = 0.5 * atan2(2 * xy, xx - yy)
            points.forEachIndexed { i, p ->
                val away = abs((p.x - centerX) * sin(angle) - (p.y - centerY) * cos(angle))
                weights[i] = if (away <= 1.345) 1.0 else 1.345 / away
            }
        }
        return Pixel(centerX, centerY) to Pixel(centerX + cos(angle) * 100, centerY + sin(angle) * 100)
    }

    /** The corners where neighbouring side lines cross, or null if two are parallel. */
    private fun cornersOf(sides: List<Pair<Pixel, Pixel>>): List<Pixel>? =
        List(4) { intersection(sides[(it + 3) % 4], sides[it]) ?: return null }

    /**
     * Pushes a side outward when the paper color continues past it. This fixes a box that
     * stopped at a printed line, such as the rule under a letterhead, instead of the paper edge.
     * A side only moves if the paper clearly ends further out.
     */
    fun extend(colors: LabMap, corners: List<Pixel>): List<Pixel> {
        val distances = IntArray(4) { distancePastSide(colors, corners, it) }
        if (distances.all { it == 0 }) return corners
        val sides = List(4) { shifted(corners[it], corners[(it + 1) % 4], distances[it]) }
        return cornersOf(sides) ?: corners
    }

    /** The side from [a] to [b] moved [distance] pixels away from the box (corners go clockwise). */
    private fun shifted(a: Pixel, b: Pixel, distance: Int): Pair<Pixel, Pixel> {
        val length = hypot(b.x - a.x, b.y - a.y) + 1e-6
        val dx = (b.y - a.y) / length * distance
        val dy = -(b.x - a.x) / length * distance
        return Pixel(a.x + dx, a.y + dy) to Pixel(b.x + dx, b.y + dy)
    }

    private fun distancePastSide(colors: LabMap, corners: List<Pixel>, side: Int): Int {
        val a = corners[side]
        val b = corners[(side + 1) % 4]
        fun colorAt(distance: Int): IntArray? {
            val (start, end) = shifted(a, b, distance)
            return paperColor(colors, start, end)
        }
        // The color just inside the box is taken as the paper color.
        val inside = (6 until 22 step 3).mapNotNull { colorAt(-it) }
        if (inside.isEmpty()) return 0
        val paper = IntArray(3) { c -> inside.map { it[c] }.sorted()[inside.size / 2] }

        val other = corners[(side + 2) % 4]
        val limit = (hypot(other.x - b.x, other.y - b.y) * LARGEST_EXTENSION_SHARE).toInt()
        var furthest = 0
        var misses = 0
        for (distance in 1..limit) {
            val color = colorAt(distance) ?: return 0
            val same = abs(color[0] - paper[0]) <= LIGHTNESS_TOLERANCE &&
                abs(color[1] - paper[1]) <= COLOR_TOLERANCE &&
                abs(color[2] - paper[2]) <= COLOR_TOLERANCE
            if (same) {
                furthest = distance
                misses = 0
            } else if (++misses > WIDEST_LINE) {
                return if (furthest >= SMALLEST_EXTENSION) furthest + 1 else 0
            }
        }
        // Never saw the paper end, for example white paper on a white table.
        return 0
    }

    /** The color of the paper along a line, ignoring ink. Null if the line leaves the photo. */
    private fun paperColor(colors: LabMap, a: Pixel, b: Pixel): IntArray? {
        var outside = 0
        val samples = List(COLOR_SAMPLES) { i ->
            val t = 0.08 + 0.84 * i / (COLOR_SAMPLES - 1)
            val x = (a.x + (b.x - a.x) * t).roundToInt()
            val y = (a.y + (b.y - a.y) * t).roundToInt()
            if (!colors.contains(x, y)) outside++
            IntArray(3) { colors.channel(x, y, it) }
        }
        if (outside > COLOR_SAMPLES / 5) return null
        // A light sample, because ink and print are darker than the paper.
        return samples.sortedBy { it[0] }[COLOR_SAMPLES * 3 / 4]
    }

    private fun lineSupport(edges: EdgeMap, a: Pixel, b: Pixel): Double {
        var hits = 0
        for (i in 0 until SAMPLES) {
            // The ends are skipped because paper corners are often rounded or covered.
            val t = 0.03 + 0.94 * i / (SAMPLES - 1)
            if (edges.isEdge((a.x + (b.x - a.x) * t).roundToInt(), (a.y + (b.y - a.y) * t).roundToInt())) {
                hits++
            }
        }
        return hits.toDouble() / SAMPLES
    }

    private fun snapSide(edges: EdgeMap, a: Pixel, b: Pixel): Pair<Pixel, Pixel> {
        val length = hypot(b.x - a.x, b.y - a.y)
        if (length < 1) return a to b
        // Unit vector at a right angle to the side.
        val nx = -(b.y - a.y) / length
        val ny = (b.x - a.x) / length
        val current = lineSupport(edges, a, b)
        var bestScore = current
        var best = a to b
        for (u in -REACH..REACH step 2) {
            for (v in -REACH..REACH step 2) {
                val start = Pixel(a.x + nx * u, a.y + ny * u)
                val end = Pixel(b.x + nx * v, b.y + ny * v)
                // Small moves are preferred over large ones.
                val score = lineSupport(edges, start, end) - 0.002 * (abs(u) + abs(v))
                if (score > bestScore && score > current + NEEDED_GAIN) {
                    bestScore = score
                    best = start to end
                }
            }
        }
        return best
    }

    /** Where the two infinite lines cross, or null if they are parallel. */
    private fun intersection(first: Pair<Pixel, Pixel>, second: Pair<Pixel, Pixel>): Pixel? {
        val (p, p2) = first
        val (r, r2) = second
        val dx = p2.x - p.x
        val dy = p2.y - p.y
        val ex = r2.x - r.x
        val ey = r2.y - r.y
        val denominator = dx * ey - dy * ex
        if (abs(denominator) < 1e-6) return null
        val t = ((r.x - p.x) * ey - (r.y - p.y) * ex) / denominator
        return Pixel(p.x + dx * t, p.y + dy * t)
    }
}

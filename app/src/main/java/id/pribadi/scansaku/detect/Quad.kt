package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class Size(val width: Int, val height: Int)

/**
 * Geometry of the four paper corners, as fractions (0..1) of the photo.
 * Kept free of OpenCV so it can be tested without a phone.
 */
object Quad {
    private const val MINIMUM_AREA = 0.2f

    /** Used when no paper is found. */
    val DEFAULT = listOf(
        Point(0.05f, 0.05f),
        Point(0.95f, 0.05f),
        Point(0.95f, 0.95f),
        Point(0.05f, 0.95f),
    )

    /** Top-left, top-right, bottom-right, bottom-left. */
    fun order(points: List<Point>): List<Point> {
        require(points.size == 4) { "Expected 4 points" }
        val centerX = points.map { it.x }.average().toFloat()
        val centerY = points.map { it.y }.average().toFloat()
        // With y pointing down, increasing angle goes clockwise.
        val clockwise = points.sortedBy { atan2(it.y - centerY, it.x - centerX) }
        val first = clockwise.indices.minWith(
            compareBy<Int> { clockwise[it].x + clockwise[it].y }.thenBy { clockwise[it].y },
        )
        return List(4) { clockwise[(first + it) % 4] }
    }

    fun area(points: List<Point>): Float {
        var sum = 0f
        for (i in points.indices) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            sum += a.x * b.y - b.x * a.y
        }
        return abs(sum) / 2
    }

    /** The largest candidate covering at least 20% of the photo, or [DEFAULT]. */
    fun best(candidates: List<List<Point>>): List<Point> =
        candidates.map(::order)
            .filter { isConvex(it) && area(it) >= MINIMUM_AREA }
            .maxByOrNull(::area)
            ?: DEFAULT

    /** True for ordered corners that do not cross or dent inward. */
    fun isConvex(corners: List<Point>): Boolean =
        corners.indices.all { i ->
            val a = corners[i]
            val b = corners[(i + 1) % 4]
            val c = corners[(i + 2) % 4]
            (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x) > 0.0001f
        }

    /** Moves one corner, staying inside the photo. A move that breaks the shape is ignored. */
    fun move(corners: List<Point>, index: Int, to: Point): List<Point> {
        val inside = Point(to.x.coerceIn(0f, 1f), to.y.coerceIn(0f, 1f))
        val moved = corners.toMutableList().also { it[index] = inside }
        return if (isConvex(moved)) moved else corners
    }

    /** Pixel size of the flattened page, shrunk if needed so the long side fits [maxLongSide]. */
    fun outputSize(corners: List<Point>, photoWidth: Int, photoHeight: Int, maxLongSide: Int): Size {
        fun length(a: Int, b: Int) = hypot(
            (corners[b].x - corners[a].x) * photoWidth,
            (corners[b].y - corners[a].y) * photoHeight,
        )
        val width = maxOf(length(0, 1), length(3, 2))
        val height = maxOf(length(0, 3), length(1, 2))
        val scale = minOf(1f, maxLongSide / maxOf(width, height))
        return Size(
            maxOf(1, (width * scale).roundToInt()),
            maxOf(1, (height * scale).roundToInt()),
        )
    }
}

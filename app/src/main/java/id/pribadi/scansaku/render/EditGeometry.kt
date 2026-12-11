package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import kotlin.math.hypot

/**
 * Turning, flipping, and finding the same spot in the photo, the flattened page, and on screen.
 * All positions are fractions (0..1). Plain Kotlin so it can be tested without a phone.
 */
object EditGeometry {
    // The buttons act on what is on screen. The rules come from data-model.md.
    fun rotateRight(page: Page) = page.copy(rotation = (page.rotation + 90) % 360)

    fun rotateLeft(page: Page) = page.copy(rotation = (page.rotation + 270) % 360)

    fun flipHorizontal(page: Page) =
        page.copy(rotation = (360 - page.rotation) % 360, mirrored = !page.mirrored)

    fun flipVertical(page: Page) =
        page.copy(rotation = (540 - page.rotation) % 360, mirrored = !page.mirrored)

    /** Where a point of the page appears: mirrored first, then turned clockwise. */
    fun toShown(point: Point, rotation: Int, mirrored: Boolean): Point {
        val x = if (mirrored) 1 - point.x else point.x
        return turn(Point(x, point.y), rotation)
    }

    /** The reverse of [toShown]. */
    fun fromShown(point: Point, rotation: Int, mirrored: Boolean): Point {
        val unturned = turn(point, (360 - rotation) % 360)
        return if (mirrored) Point(1 - unturned.x, unturned.y) else unturned
    }

    private fun turn(point: Point, degrees: Int): Point = when (degrees) {
        90 -> Point(1 - point.y, point.x)
        180 -> Point(1 - point.x, 1 - point.y)
        270 -> Point(point.y, 1 - point.x)
        else -> point
    }

    /** A box given by two corners on screen, as (top-left, bottom-right) on the page. */
    fun boxOnPage(from: Point, to: Point, rotation: Int, mirrored: Boolean): Pair<Point, Point> {
        val a = fromShown(from, rotation, mirrored)
        val b = fromShown(to, rotation, mirrored)
        return Point(minOf(a.x, b.x), minOf(a.y, b.y)) to Point(maxOf(a.x, b.x), maxOf(a.y, b.y))
    }

    /**
     * The perspective relation between the flattened page and the photo it was cut from.
     * [corners] are the page's corners in the photo, clockwise from the top left.
     */
    class PageMap(corners: List<Point>) {
        private val forward = homography(corners)
        private val backward = invert(forward)

        fun toPhoto(point: Point): Point = apply(forward, point)

        fun toPage(point: Point): Point = apply(backward, point)

        /**
         * A width given as a fraction of the page width, measured around [at], as a fraction of
         * the photo width. [photoAspect] is the photo's height divided by its width.
         */
        fun widthInPhoto(at: Point, pageWidth: Float, photoAspect: Float): Float {
            val left = toPhoto(Point(at.x - pageWidth / 2, at.y))
            val right = toPhoto(Point(at.x + pageWidth / 2, at.y))
            return hypot(right.x - left.x, (right.y - left.y) * photoAspect)
        }
    }

    /** The 3x3 matrix taking the unit square onto the four corners. */
    private fun homography(c: List<Point>): DoubleArray {
        val (x0, y0) = c[0].x.toDouble() to c[0].y.toDouble()
        val (x1, y1) = c[1].x.toDouble() to c[1].y.toDouble()
        val (x2, y2) = c[2].x.toDouble() to c[2].y.toDouble()
        val (x3, y3) = c[3].x.toDouble() to c[3].y.toDouble()
        val dx1 = x1 - x2
        val dx2 = x3 - x2
        val dx3 = x0 - x1 + x2 - x3
        val dy1 = y1 - y2
        val dy2 = y3 - y2
        val dy3 = y0 - y1 + y2 - y3
        val denominator = dx1 * dy2 - dx2 * dy1
        val g = (dx3 * dy2 - dx2 * dy3) / denominator
        val h = (dx1 * dy3 - dx3 * dy1) / denominator
        return doubleArrayOf(
            x1 - x0 + g * x1, x3 - x0 + h * x3, x0,
            y1 - y0 + g * y1, y3 - y0 + h * y3, y0,
            g, h, 1.0,
        )
    }

    /** The adjugate, which is the inverse up to a factor that cancels out. */
    private fun invert(m: DoubleArray) = doubleArrayOf(
        m[4] * m[8] - m[5] * m[7], m[2] * m[7] - m[1] * m[8], m[1] * m[5] - m[2] * m[4],
        m[5] * m[6] - m[3] * m[8], m[0] * m[8] - m[2] * m[6], m[2] * m[3] - m[0] * m[5],
        m[3] * m[7] - m[4] * m[6], m[1] * m[6] - m[0] * m[7], m[0] * m[4] - m[1] * m[3],
    )

    private fun apply(m: DoubleArray, p: Point): Point {
        val w = m[6] * p.x + m[7] * p.y + m[8]
        return Point(
            ((m[0] * p.x + m[1] * p.y + m[2]) / w).toFloat(),
            ((m[3] * p.x + m[4] * p.y + m[5]) / w).toFloat(),
        )
    }
}

package id.pribadi.scansaku.detect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class EdgeFitTest {
    private val rectangle = listOf(Pixel(20.0, 30.0), Pixel(80.0, 30.0), Pixel(80.0, 90.0), Pixel(20.0, 90.0))

    /** An edge map with 3 pixel wide lines along the outline of [corners]. */
    private fun outline(corners: List<Pixel>): EdgeMap {
        val width = 100
        val height = 120
        val bytes = ByteArray(width * height)
        for (i in 0 until 4) {
            val a = corners[i]
            val b = corners[(i + 1) % 4]
            for (step in 0..400) {
                val x = (a.x + (b.x - a.x) * step / 400).roundToInt()
                val y = (a.y + (b.y - a.y) * step / 400).roundToInt()
                for (dy in -1..1) for (dx in -1..1) bytes[(y + dy) * width + x + dx] = -1
            }
        }
        return EdgeMap(width, height, bytes)
    }

    private fun assertNear(expected: List<Pixel>, actual: List<Pixel>) {
        expected.zip(actual).forEach { (e, a) ->
            assertTrue("expected $e but was $a", abs(e.x - a.x) <= 2 && abs(e.y - a.y) <= 2)
        }
    }

    @Test
    fun `a box on the paper edge is fully supported`() {
        EdgeFit.support(outline(rectangle), rectangle).forEach { assertEquals(1.0, it, 0.001) }
    }

    @Test
    fun `a box in the middle of nowhere has no support`() {
        val elsewhere = listOf(Pixel(35.0, 45.0), Pixel(65.0, 45.0), Pixel(65.0, 75.0), Pixel(35.0, 75.0))

        EdgeFit.support(outline(rectangle), elsewhere).forEach { assertEquals(0.0, it, 0.001) }
    }

    @Test
    fun `a corner that landed too high snaps back onto the edge`() {
        val off = listOf(Pixel(20.0, 14.0), rectangle[1], rectangle[2], rectangle[3])

        assertNear(rectangle, EdgeFit.snap(outline(rectangle), off))
    }

    @Test
    fun `corners already on the edge do not move`() {
        assertNear(rectangle, EdgeFit.snap(outline(rectangle), rectangle))
    }

    @Test
    fun `without edges nothing moves`() {
        val empty = EdgeMap(100, 120, ByteArray(100 * 120))

        assertNear(rectangle, EdgeFit.snap(empty, rectangle))
    }

    /** A wall (lightness 219) with a sheet of paper (172) from y=20 to y=200, with a printed line at y=50. */
    private fun sheet(wall: Int = 219): LabMap {
        val width = 100
        val height = 220
        val bytes = ByteArray(width * height * 3) { 128.toByte() }
        for (y in 0 until height) for (x in 0 until width) {
            val onPaper = x in 20..80 && y in 20..200
            val printedLine = onPaper && y in 49..51
            val lightness = if (printedLine) 60 else if (onPaper) 172 else wall
            bytes[(y * width + x) * 3] = lightness.toByte()
        }
        return LabMap(width, height, bytes)
    }

    private fun box(top: Double) =
        listOf(Pixel(20.0, top), Pixel(80.0, top), Pixel(80.0, 200.0), Pixel(20.0, 200.0))

    @Test
    fun `a box that stopped at a printed line grows to the paper edge`() {
        assertNear(box(20.0), EdgeFit.extend(sheet(), box(52.0)))
    }

    @Test
    fun `a box already on the paper edge does not grow`() {
        assertNear(box(20.0), EdgeFit.extend(sheet(), box(20.0)))
    }

    @Test
    fun `nothing grows when the paper cannot be told apart from the wall`() {
        assertNear(box(52.0), EdgeFit.extend(sheet(wall = 172), box(52.0)))
    }

    /** Points one pixel apart along the outline. */
    private fun walk(corners: List<Pixel>): List<Pixel> =
        corners.indices.flatMap { i ->
            val a = corners[i]
            val b = corners[(i + 1) % corners.size]
            val steps = maxOf(abs(b.x - a.x), abs(b.y - a.y)).toInt()
            List(steps) { Pixel(a.x + (b.x - a.x) * it / steps, a.y + (b.y - a.y) * it / steps) }
        }

    @Test
    fun `a pointed bump does not drag a corner with it`() {
        // The outline has a spike sticking up near the top right corner.
        val outline = walk(
            listOf(
                rectangle[0], Pixel(68.0, 30.0), Pixel(72.0, 20.0), Pixel(76.0, 30.0),
                rectangle[1], rectangle[2], rectangle[3],
            ),
        )
        val dragged = listOf(rectangle[0], Pixel(78.0, 20.0), rectangle[2], rectangle[3])

        // The corner was 10 pixels off. A little pull from the bump remains.
        val corner = EdgeFit.refit(outline, dragged)[1]

        assertEquals(rectangle[1].x, corner.x, 1.0)
        assertEquals(rectangle[1].y, corner.y, 3.0)
    }

    @Test
    fun `a refused move leaves the side where it was`() {
        val off = listOf(Pixel(20.0, 14.0), rectangle[1], rectangle[2], rectangle[3])

        assertEquals(off, EdgeFit.snap(outline(rectangle), off) { _, _ -> false })
    }

    @Test
    fun `right angles score zero and sharp angles score high`() {
        assertEquals(0.0, EdgeFit.sharpestCosine(rectangle), 0.001)
        val sliver = listOf(Pixel(0.0, 0.0), Pixel(100.0, 0.0), Pixel(140.0, 20.0), Pixel(40.0, 20.0))
        assertTrue(EdgeFit.sharpestCosine(sliver) > 0.6)
    }
}

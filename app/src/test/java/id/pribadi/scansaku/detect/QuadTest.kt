package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuadTest {
    private val topLeft = Point(0.1f, 0.1f)
    private val topRight = Point(0.9f, 0.15f)
    private val bottomRight = Point(0.85f, 0.9f)
    private val bottomLeft = Point(0.15f, 0.85f)
    private val ordered = listOf(topLeft, topRight, bottomRight, bottomLeft)

    private fun <T> permutations(items: List<T>): List<List<T>> =
        if (items.size <= 1) listOf(items)
        else items.flatMap { first -> permutations(items - first).map { listOf(first) + it } }

    @Test
    fun `corners come out in the same order whatever order they arrive in`() {
        for (input in permutations(ordered)) {
            assertEquals(ordered, Quad.order(input))
        }
    }

    @Test
    fun `paper turned 45 degrees still gets four different corners`() {
        val top = Point(0.5f, 0f)
        val right = Point(1f, 0.5f)
        val bottom = Point(0.5f, 1f)
        val left = Point(0f, 0.5f)

        for (input in permutations(listOf(top, right, bottom, left))) {
            assertEquals(listOf(top, right, bottom, left), Quad.order(input))
        }
    }

    @Test
    fun `area is a fraction of the whole photo`() {
        val half = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 0.5f), Point(0f, 0.5f))

        assertEquals(0.5f, Quad.area(half), 0.0001f)
    }

    @Test
    fun `default corners sit 5 percent inside the edges`() {
        assertEquals(
            listOf(Point(0.05f, 0.05f), Point(0.95f, 0.05f), Point(0.95f, 0.95f), Point(0.05f, 0.95f)),
            Quad.DEFAULT,
        )
    }

    @Test
    fun `largest candidate wins and small ones are ignored`() {
        val tiny = listOf(Point(0f, 0f), Point(0.3f, 0f), Point(0.3f, 0.3f), Point(0f, 0.3f))
        val medium = listOf(Point(0f, 0f), Point(0.5f, 0f), Point(0.5f, 0.5f), Point(0f, 0.5f))

        assertEquals(ordered, Quad.best(listOf(medium, ordered.reversed(), tiny)))
        assertEquals(Quad.DEFAULT, Quad.best(listOf(tiny)))
        assertEquals(Quad.DEFAULT, Quad.best(emptyList()))
    }

    @Test
    fun `a crossed or dented shape is not valid`() {
        assertTrue(Quad.isConvex(ordered))
        assertFalse(Quad.isConvex(listOf(topLeft, bottomRight, topRight, bottomLeft)))
        assertFalse(Quad.isConvex(listOf(topLeft, topRight, Point(0.2f, 0.2f), bottomLeft)))
    }

    @Test
    fun `dragging a corner across the shape is refused`() {
        val moved = Quad.move(ordered, 0, Point(0.2f, 0.05f))
        assertEquals(Point(0.2f, 0.05f), moved[0])

        assertEquals(ordered, Quad.move(ordered, 0, Point(0.95f, 0.95f)))
    }

    @Test
    fun `a corner cannot leave the photo`() {
        assertEquals(Point(0f, 0f), Quad.move(ordered, 0, Point(-1f, -1f))[0])
    }

    @Test
    fun `flattened page size follows the longest edges`() {
        val full = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))

        assertEquals(Size(1000, 2000), Quad.outputSize(full, 1000, 2000, maxLongSide = 4000))
    }

    @Test
    fun `flattened page is shrunk to the limit but never enlarged`() {
        val full = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))

        assertEquals(Size(500, 1000), Quad.outputSize(full, 1000, 2000, maxLongSide = 1000))
        assertEquals(Size(30, 40), Quad.outputSize(full, 30, 40, maxLongSide = 1000))
    }
}

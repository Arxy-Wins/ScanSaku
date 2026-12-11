package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Stroke
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class EraserFillTest {
    private val width = 120
    private val height = 80
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    private fun red(c: Int) = (c shr 16) and 0xFF
    private fun green(c: Int) = (c shr 8) and 0xFF
    private fun blue(c: Int) = c and 0xFF

    private val cream = rgb(235, 225, 195)
    private val ink = rgb(30, 30, 40)

    /** A thick stroke across the middle. */
    private val mask = EraserFill.mask(
        listOf(Stroke(listOf(Point(0.25f, 0.5f), Point(0.75f, 0.5f)), width = 0.2f)),
        width,
        height,
    )

    /** Paper with writing both under the stroke and next to it. */
    private fun paper(background: (x: Int) -> Int) = IntArray(width * height) { i ->
        val x = i % width
        val y = i / width
        if ((y in 38..41 && x in 35..85) || (y in 20..21 && x in 20..100)) ink else background(x)
    }

    @Test
    fun `the stroke covers its path but not far away`() {
        assertTrue(mask[40 * width + 60])
        assertTrue(!mask[5 * width + 60])
        assertTrue(!mask[40 * width + 5])
    }

    @Test
    fun `cream paper is filled with cream, not white`() {
        val result = paper { cream }

        EraserFill.fill(result, width, height, mask)

        for (i in mask.indices.filter { mask[it] }) {
            assertTrue("pixel $i", abs(red(result[i]) - 235) <= 4)
            assertTrue("pixel $i", abs(green(result[i]) - 225) <= 4)
            assertTrue("pixel $i", abs(blue(result[i]) - 195) <= 4)
        }
    }

    @Test
    fun `the fill follows a shadow across the page`() {
        // Darker on the left, brighter on the right.
        val result = paper { x -> rgb(120 + x, 120 + x, 120 + x) }

        EraserFill.fill(result, width, height, mask)

        for (x in 35..85) {
            val value = red(result[40 * width + x])
            assertTrue("column $x is $value", abs(value - (120 + x)) <= 16)
        }
    }

    @Test
    fun `what was under the stroke cannot be recovered from the result`() {
        val first = paper { cream }
        val second = IntArray(first.size) { if (mask[it]) rgb(it % 255, 0, 255 - it % 255) else first[it] }

        EraserFill.fill(first, width, height, mask)
        EraserFill.fill(second, width, height, mask)

        assertArrayEquals(first, second)
    }

    @Test
    fun `pixels outside the stroke are left alone`() {
        val original = paper { cream }
        val result = original.copyOf()

        EraserFill.fill(result, width, height, mask)

        for (i in mask.indices.filter { !mask[it] }) assertEquals(original[i], result[i])
    }
}

package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.PageFilter
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageFiltersTest {
    private fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    private val Int.red get() = (this shr 16) and 0xFF
    private val Int.green get() = (this shr 8) and 0xFF
    private val Int.blue get() = this and 0xFF

    private val colors = intArrayOf(rgb(200, 40, 90), rgb(10, 220, 30), rgb(120, 130, 140), rgb(0, 0, 0))

    @Test
    fun `original leaves every pixel as it was`() {
        assertArrayEquals(colors, ImageFilters.apply(colors, 2, 2, PageFilter.ORIGINAL))
    }

    @Test
    fun `filters never change the input array`() {
        val input = colors.copyOf()

        PageFilter.entries.forEach { ImageFilters.apply(input, 2, 2, it) }

        assertArrayEquals(colors, input)
    }

    @Test
    fun `gray makes red green and blue equal`() {
        for (pixel in ImageFilters.apply(colors, 2, 2, PageFilter.GRAY)) {
            assertEquals(pixel.red, pixel.green)
            assertEquals(pixel.green, pixel.blue)
        }
    }

    @Test
    fun `bright makes a dim page lighter`() {
        val dim = IntArray(4) { rgb(150, 150, 150) }

        val result = ImageFilters.apply(dim, 2, 2, PageFilter.BRIGHT)

        assertTrue(result.all { it.red > 150 })
    }

    @Test
    fun `black and white keeps ink readable on a shaded background`() {
        val width = 200
        val height = 100
        // Paper fades from bright (left) to shadow (right), with dark lines of text across it.
        fun isInk(x: Int, y: Int) = y % 20 in 8..10 && x % 10 < 6
        val page = IntArray(width * height) { i ->
            val x = i % width
            val paper = 240 - x * 150 / width
            val value = if (isInk(x, i / width)) paper / 3 else paper
            rgb(value, value, value)
        }

        val result = ImageFilters.apply(page, width, height, PageFilter.BLACK_WHITE)

        val white = rgb(255, 255, 255)
        val black = rgb(0, 0, 0)
        result.forEachIndexed { i, pixel ->
            val expected = if (isInk(i % width, i / width)) black else white
            assertEquals("pixel ${i % width},${i / width}", expected, pixel)
        }
    }
}

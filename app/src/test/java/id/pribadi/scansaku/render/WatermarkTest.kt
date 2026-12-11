package id.pribadi.scansaku.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkTest {
    @Test
    fun `the text covers every corner of the page`() {
        val positions = Watermark.positions(1000, 1400, textWidth = 500f, textSize = 42f)

        assertTrue(positions.any { it.x <= 0 && it.y <= 0 })
        assertTrue(positions.any { it.x >= 1000 && it.y <= 0 })
        assertTrue(positions.any { it.x <= 0 && it.y >= 1400 })
        assertTrue(positions.any { it.x >= 1000 && it.y >= 1400 })
    }

    @Test
    fun `a page twice as large gets the same pattern twice as large`() {
        val small = Watermark.positions(600, 800, textWidth = 300f, textSize = Watermark.textSize(600))
        val large = Watermark.positions(1200, 1600, textWidth = 600f, textSize = Watermark.textSize(1200))

        assertEquals(small.size, large.size)
        small.zip(large).forEach { (a, b) ->
            assertEquals(a.x * 2, b.x, 0.5f)
            assertEquals(a.y * 2, b.y, 0.5f)
        }
    }
}

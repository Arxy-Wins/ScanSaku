package id.pribadi.scansaku.convert

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SignaturePlacementTest {
    private fun m(rotation: Int, fx: Float = 0.5f, fy: Float = 0.25f, fw: Float = 0.2f, aspect: Float = 0.5f) =
        SignaturePlacement.matrix(rotation, 600f, 800f, fx, fy, fw, aspect)

    /** Where the corners of the unit picture land. */
    private fun corner(m: FloatArray, x: Float, y: Float) = floatArrayOf(m[0] * x + m[2] * y + m[4], m[1] * x + m[3] * y + m[5])

    @Test
    fun `upright page puts the picture at its fraction, y counted from the top`() {
        val matrix = m(0)
        // 0.2 of 600 = 120 wide, 60 high, top-left at (300, 800 - 200).
        assertArrayEquals(floatArrayOf(120f, 0f, 0f, 60f, 300f, 540f), matrix, 0.01f)
    }

    @Test
    fun `a page turned 90 puts the picture sideways in page coordinates`() {
        // Shown page is 800 wide and 600 high; the picture is 160 x 80 at (400, 150) on screen.
        val matrix = m(90)
        val topLeft = corner(matrix, 0f, 1f)
        val bottomRight = corner(matrix, 1f, 0f)
        assertEquals(150f, topLeft[0], 0.01f)   // u = top
        assertEquals(400f, topLeft[1], 0.01f)   // v = left
        assertEquals(230f, bottomRight[0], 0.01f)
        assertEquals(560f, bottomRight[1], 0.01f)
    }

    @Test
    fun `a page turned 180 mirrors the place both ways`() {
        val matrix = m(180)
        val topLeft = corner(matrix, 0f, 1f)
        assertEquals(600f - 300f, topLeft[0], 0.01f)
        assertEquals(200f, topLeft[1], 0.01f)
    }

    @Test
    fun `a page turned 270 turns the place back`() {
        val matrix = m(270)
        val topLeft = corner(matrix, 0f, 1f)
        assertEquals(600f - 150f, topLeft[0], 0.01f)
        assertEquals(800f - 400f, topLeft[1], 0.01f)
    }

    @Test
    fun `the page box offset is added`() {
        val matrix = SignaturePlacement.matrix(0, 600f, 800f, 0f, 0f, 0.1f, 1f, boxX = 10f, boxY = 20f)
        assertEquals(10f, matrix[4], 0.01f)
        assertEquals(20f + 800f - 60f, matrix[5], 0.01f)
    }
}

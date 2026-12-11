package id.pribadi.scansaku.detect

import org.junit.Assert.assertEquals
import org.junit.Test

class PaperColorTest {
    private val paper = Triple(200, 128, 138)
    private val shadedPaper = Triple(150, 128, 140)
    private val ink = Triple(60, 128, 130)
    private val skin = Triple(165, 144, 143)
    private val darkGap = Triple(90, 130, 135)

    /** A one pixel high picture with the given Lab colors, all of them inside the mask. */
    private fun kept(vararg others: Triple<Int, Int, Int>): List<Boolean> {
        // Mostly paper, so that paper is the typical color.
        val pixels = List(10) { paper } + others
        val bytes = pixels.flatMap { listOf(it.first, it.second, it.third) }
            .map { it.toByte() }.toByteArray()
        val result = PaperColor.keep(LabMap(pixels.size, 1, bytes), ByteArray(pixels.size) { -1 })
        return result.drop(10).map { it.toInt() != 0 }
    }

    @Test
    fun `paper stays, also where it is in shadow`() {
        assertEquals(listOf(true, true), kept(paper, shadedPaper))
    }

    @Test
    fun `a hand is removed because it is redder than paper`() {
        assertEquals(listOf(false), kept(skin))
    }

    @Test
    fun `something much darker than the paper is removed`() {
        assertEquals(listOf(false, false), kept(darkGap, ink))
    }

    @Test
    fun `pixels outside the mask stay outside`() {
        val bytes = byteArrayOf(-56, -128, -118, -56, -128, -118)

        val result = PaperColor.keep(LabMap(2, 1, bytes), byteArrayOf(-1, 0))

        assertEquals(listOf<Byte>(-1, 0), result.toList())
    }
}

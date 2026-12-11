package id.pribadi.scansaku.export

import id.pribadi.scansaku.detect.Quad
import id.pribadi.scansaku.detect.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportSizeTest {
    private val whole = Quad.order(
        listOf(
            id.pribadi.scansaku.data.Point(0f, 0f),
            id.pribadi.scansaku.data.Point(1f, 0f),
            id.pribadi.scansaku.data.Point(1f, 1f),
            id.pribadi.scansaku.data.Point(0f, 1f),
        ),
    )

    @Test
    fun `each choice has the agreed resolution and quality`() {
        assertEquals(1169 to 60, ExportSize.SMALL.longSide to ExportSize.SMALL.quality)
        assertEquals(1754 to 75, ExportSize.MEDIUM.longSide to ExportSize.MEDIUM.quality)
        assertEquals(2339 to 90, ExportSize.ORIGINAL.longSide to ExportSize.ORIGINAL.quality)
    }

    @Test
    fun `a large page is shrunk to the chosen size`() {
        assertEquals(Size(877, 1169), Quad.outputSize(whole, 3000, 4000, ExportSize.SMALL.longSide))
    }

    @Test
    fun `a small page is never enlarged`() {
        assertEquals(Size(300, 400), Quad.outputSize(whole, 300, 400, ExportSize.ORIGINAL.longSide))
    }
}

package id.pribadi.scansaku.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportLimitsTest {
    @Test
    fun `a 50 megapixel phone photo is accepted`() {
        assertFalse(ImportLimits.imageTooLarge(8160, 6120))
    }

    @Test
    fun `more than 100 megapixels is refused, without overflowing`() {
        assertTrue(ImportLimits.imageTooLarge(10001, 10000))
        assertTrue(ImportLimits.imageTooLarge(100_000, 100_000))
    }

    @Test
    fun `an A4 PDF page is rendered at 200 dpi`() {
        assertEquals(1653 to 2339, ImportLimits.renderSize(595, 842))
    }

    @Test
    fun `a poster sized page is limited to 4000 pixels, keeping its shape`() {
        assertEquals(2000 to 4000, ImportLimits.renderSize(5000, 10000))
    }

    @Test
    fun `a very thin page still has at least one pixel`() {
        assertEquals(1 to 4000, ImportLimits.renderSize(1, 100_000))
    }

    @Test
    fun `a PDF is recognized by how it starts, not by its name`() {
        assertTrue(ImportLimits.isPdf("%PDF-1.7".toByteArray()))
        assertFalse(ImportLimits.isPdf(byteArrayOf(-1, -40, -1, -32, 0)))
        assertFalse(ImportLimits.isPdf(byteArrayOf()))
    }
}

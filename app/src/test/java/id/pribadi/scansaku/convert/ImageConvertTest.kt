package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageConvertTest {
    @Test
    fun `jpeg is jpg and heif is heic`() {
        assertEquals("jpg", ImageConvert.kind("JPEG"))
        assertEquals("heic", ImageConvert.kind("heif"))
        assertEquals("png", ImageConvert.kind("PNG"))
    }

    @Test
    fun `all three formats are offered and accepted`() {
        assertEquals(listOf("jpg", "png", "heic"), ImageConvert.FORMATS)
        assertEquals(true, ImageConvert.ACCEPTS.containsAll(setOf("heic", "heif", "jpeg")))
    }
}

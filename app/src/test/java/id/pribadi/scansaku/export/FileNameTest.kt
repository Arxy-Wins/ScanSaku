package id.pribadi.scansaku.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNameTest {
    @Test
    fun `ordinary name only gets the extension`() {
        assertEquals("Scan 2026-12-10 14.30.pdf", safeFileName("Scan 2026-12-10 14.30", "pdf"))
    }

    @Test
    fun `forbidden characters become underscores`() {
        assertEquals("a_b_c_d_e_f_g_h_i_.pdf", safeFileName("a/b\\c:d*e?f\"g<h>i|", "pdf"))
    }

    @Test
    fun `name cannot climb out of the folder`() {
        assertEquals(".._.._rahasia.pdf", safeFileName("../../rahasia", "pdf"))
        assertEquals("dokumen.pdf", safeFileName("..", "pdf"))
    }

    @Test
    fun `very long name is shortened so the phone accepts it`() {
        // File systems allow 255 bytes, and one emoji takes 4.
        val name = safeFileName("😀".repeat(200), "pdf")

        assertTrue(name.toByteArray().size <= 205)
        assertTrue(name.endsWith(".pdf"))
        assertTrue(name.none { it.isSurrogate() && name.count { c -> c.isSurrogate() } % 2 != 0 })
    }
}

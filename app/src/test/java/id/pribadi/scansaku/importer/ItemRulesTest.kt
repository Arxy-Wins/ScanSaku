package id.pribadi.scansaku.importer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class ItemRulesTest {
    @Test
    fun `only the listed extensions are kept as they are`() {
        assertEquals("docx", ItemRules.extensionOf("Surat.DOCX"))
        assertEquals("md", ItemRules.extensionOf("catatan.md"))
        assertNull(ItemRules.extensionOf("foto.jpg"))
        assertNull(ItemRules.extensionOf("laporan.pdf"))
        assertNull(ItemRules.extensionOf("virus.exe"))
        assertNull(ItemRules.extensionOf("tanpa-ekstensi"))
    }

    @Test
    fun `the display name is a name, never a path`() {
        assertEquals("Surat", ItemRules.nameOf("Surat.docx"))
        assertEquals("passwd", ItemRules.nameOf("../../etc/passwd.csv"))
        assertEquals("File", ItemRules.nameOf(".docx"))
        assertEquals("a.b", ItemRules.nameOf("a.b.xlsx"))
    }

    @Test
    fun `copying stops when the file is over the limit`() {
        val data = ByteArray(1000) { it.toByte() }
        val out = ByteArrayOutputStream()
        assertEquals(1000L, ItemRules.copyLimited(ByteArrayInputStream(data), out, limit = 1000))
        assertEquals(1000, out.size())
        assertThrows(IOException::class.java) {
            ItemRules.copyLimited(ByteArrayInputStream(data), ByteArrayOutputStream(), limit = 999)
        }
    }
}

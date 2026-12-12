package id.pribadi.scansaku.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    @Test
    fun `finds by name or by text of the pages, ignoring case`() {
        assertTrue(matchesSearch("Scan 2026-12-12", "Surat Usaha Budi", "usaha"))
        assertTrue(matchesSearch("Kontrak", null, "kon"))
        assertFalse(matchesSearch("Kontrak", "isi lain", "usaha"))
        assertFalse(matchesSearch("Kontrak", null, "usaha"))
    }

    @Test
    fun `blank query finds everything`() {
        assertTrue(matchesSearch("Kontrak", "x", "  "))
    }
}

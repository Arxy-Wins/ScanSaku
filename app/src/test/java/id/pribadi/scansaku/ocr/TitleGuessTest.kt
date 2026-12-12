package id.pribadi.scansaku.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TitleGuessTest {
    private fun line(text: String, y: Float, height: Float) =
        TextLine(text.split(" ").mapIndexed { i, w -> Word(w, 0.1f + i * 0.1f, y, 0.08f, height) })

    private fun text(vararg lines: TextLine) = PageText("k", lines.toList())

    @Test
    fun `takes the tallest line near the top`() {
        val page = text(
            line("Kepada Yth Bapak Budi", 0.05f, 0.02f),
            line("SURAT KETERANGAN USAHA", 0.12f, 0.05f),
            line("Nomor 123 Tahun 2026", 0.2f, 0.02f),
        )
        assertEquals("SURAT KETERANGAN USAHA", TitleGuess.of(page))
    }

    @Test
    fun `skips numbers and symbols`() {
        val page = text(line("0812 3456 7890", 0.05f, 0.06f), line("Laporan Bulanan", 0.15f, 0.03f))
        assertEquals("Laporan Bulanan", TitleGuess.of(page))
    }

    @Test
    fun `ignores text far down the page`() {
        assertNull(TitleGuess.of(text(line("Catatan kaki halaman", 0.9f, 0.05f))))
    }

    @Test
    fun `nothing readable gives null`() {
        assertNull(TitleGuess.of(null))
        assertNull(TitleGuess.of(text()))
        assertNull(TitleGuess.of(text(line("12 34", 0.1f, 0.05f))))
    }

    @Test
    fun `characters not allowed in file names are removed and long titles cut`() {
        assertEquals("Faktur A B", TitleGuess.of(text(line("Faktur A/B:", 0.1f, 0.05f))))
        val long = "Kata ".repeat(30).trim()
        assertEquals(true, TitleGuess.of(text(line(long, 0.1f, 0.05f)))!!.length <= 60)
    }
}

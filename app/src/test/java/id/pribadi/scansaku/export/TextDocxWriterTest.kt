package id.pribadi.scansaku.export

import id.pribadi.scansaku.convert.OfficeZip
import id.pribadi.scansaku.convert.elements
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.ocr.Paragraphs
import id.pribadi.scansaku.ocr.TextLine
import id.pribadi.scansaku.ocr.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.FileOutputStream

class TextDocxWriterTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun write(build: TextDocxWriter.() -> Unit): List<String> {
        val file = temp.newFile()
        FileOutputStream(file).use { TextDocxWriter(it).apply(build).finish() }
        OfficeZip(file).use { zip ->
            val doc = zip.xml("word/document.xml")!!
            return doc.elements("w:p").map { p ->
                (if (p.getElementsByTagName("w:pageBreakBefore").length > 0) "|" else "") +
                    (0 until p.getElementsByTagName("w:t").length).joinToString("") { p.getElementsByTagName("w:t").item(it).textContent }
            }
        }
    }

    @Test
    fun `text is written as paragraphs with a page break between pages`() {
        val paragraphs = write {
            addPage(listOf("Satu", "Dua & <tiga>"))
            addPage(listOf("Halaman dua"))
        }
        assertEquals(listOf("Satu", "Dua & <tiga>", "|Halaman dua"), paragraphs)
    }

    @Test
    fun `an empty page keeps its place`() {
        assertEquals(listOf("A", "|", "|C"), write { addPage(listOf("A")); addPage(emptyList()); addPage(listOf("C")) })
    }

    @Test
    fun `no pages is an error`() {
        assertThrows(IllegalStateException::class.java) { TextDocxWriter(java.io.ByteArrayOutputStream()).finish() }
    }

    private fun line(text: String, y: Float) = TextLine(listOf(Word(text, 0.1f, y, 0.5f, 0.02f)))

    @Test
    fun `lines close together are one paragraph and a big gap starts a new one`() {
        val text = PageText("k", listOf(line("baris satu", 0.10f), line("baris dua", 0.125f), line("paragraf baru", 0.30f)))
        assertEquals(listOf("baris satu baris dua", "paragraf baru"), Paragraphs.of(text))
        assertEquals(emptyList<String>(), Paragraphs.of(null))
    }
}

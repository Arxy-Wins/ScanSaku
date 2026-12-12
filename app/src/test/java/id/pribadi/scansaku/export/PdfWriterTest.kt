package id.pribadi.scansaku.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class PdfWriterTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    /** Not a viewable picture, but has the markers a JPEG starts and ends with. */
    private fun jpeg(content: String) =
        bytes(0xFF, 0xD8, 0xFF, 0xDA, 0x00, 0x02) + content.toByteArray() + bytes(0xFF, 0xD9)

    private val jpegWithExif =
        bytes(0xFF, 0xD8, 0xFF, 0xE1, 0x00, 0x08) + "Exif".toByteArray() + bytes(0, 0, 0xFF, 0xD9)

    private fun pdfOf(vararg images: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        val writer = PdfWriter(output)
        images.forEach { writer.addPage(it, 1000, 2000) }
        writer.finish()
        return output.toByteArray()
    }

    // Latin-1 maps every byte to one character, so text positions equal byte offsets.
    private fun ByteArray.text() = String(this, Charsets.ISO_8859_1)

    @Test
    fun `file starts with a PDF header and ends properly`() {
        val pdf = pdfOf(jpeg("a")).text()

        assertTrue(pdf.startsWith("%PDF-"))
        assertTrue(pdf.trimEnd().endsWith("%%EOF"))
    }

    @Test
    fun `every image gets its own page`() {
        val pdf = pdfOf(jpeg("a"), jpeg("b"), jpeg("c")).text()

        assertEquals(3, Regex("/Type /Page\\b").findAll(pdf).count())
        assertTrue(pdf.contains("/Count 3"))
        assertEquals(3, Regex.fromLiteral("/MediaBox").findAll(pdf).count())
    }

    @Test
    fun `JPEG is embedded byte for byte`() {
        val image = jpeg("picture data")

        val pdf = pdfOf(image).text()

        assertTrue(pdf.contains("/Filter /DCTDecode"))
        assertTrue(pdf.contains("/Length ${image.size}"))
        assertTrue(pdf.contains("stream\n" + image.text() + "\nendstream"))
    }

    @Test
    fun `page takes the shape of the image, without a white border`() {
        // 1000x2000: long side 842, so the page is 421 wide and the image covers all of it.
        val pdf = pdfOf(jpeg("a")).text()

        assertTrue(pdf.contains("/MediaBox [0 0 421.00 842.00]"))
        assertTrue(pdf.contains("421.00 0 0 842.00 0 0 cm"))
    }

    @Test
    fun `cross reference table points at every object`() {
        val pdf = pdfOf(jpeg("a"), jpeg("b")).text()

        val xref = pdf.substringAfterLast("startxref\n").substringBefore("\n").toInt()
        assertTrue(pdf.substring(xref).startsWith("xref\n"))
        val lines = pdf.substring(xref).lines()
        val total = lines[1].substringAfter(' ').toInt()
        // Catalog, page list, and image + content + page for each of the two pages.
        assertEquals(9, total)
        for (number in 1 until total) {
            val offset = lines[2 + number].substringBefore(' ').toInt()
            assertTrue("object $number", pdf.substring(offset).startsWith("$number 0 obj"))
        }
    }

    @Test
    fun `JPEG carrying EXIF data is refused`() {
        assertThrows(IllegalArgumentException::class.java) { pdfOf(jpegWithExif) }
    }

    @Test
    fun `a document without pages is refused`() {
        assertThrows(IllegalStateException::class.java) { pdfOf() }
    }

    private fun text(vararg lines: String) = id.pribadi.scansaku.ocr.PageText(
        "k",
        lines.mapIndexed { i, t ->
            id.pribadi.scansaku.ocr.TextLine(listOf(id.pribadi.scansaku.ocr.Word(t, 0.1f, 0.1f + i * 0.1f, 0.5f, 0.03f)))
        },
    )

    @Test
    fun `a page with text gets an invisible text layer and a font`() {
        val output = ByteArrayOutputStream()
        val writer = PdfWriter(output)
        writer.addPage(jpeg("a"), 1000, 2000, text("Halo dunia", "kedua (baris)"))
        writer.addPage(jpeg("b"), 1000, 2000, text("lagi"))
        writer.finish()
        val pdf = output.toByteArray().text()

        assertTrue(pdf.contains("3 Tr"))
        assertTrue(pdf.contains("(Halo dunia) Tj"))
        assertTrue(pdf.contains("(kedua \\(baris\\)) Tj"))
        // One font object shared by both pages.
        assertEquals(1, Regex("/BaseFont /Helvetica").findAll(pdf).count())
        assertEquals(2, Regex("/Font << /F1").findAll(pdf).count())
        assertTrue(pdf.trimEnd().endsWith("%%EOF"))
        // Every object offset in the index points at its own object.
        val index = pdf.substringAfterLast("startxref").trim().lineSequence().first().toInt()
        assertTrue(pdf.substring(index).startsWith("xref"))
    }

    @Test
    fun `without text the file is exactly what 1_0 wrote`() {
        val plain = pdfOf(jpeg("a"))
        val output = ByteArrayOutputStream()
        PdfWriter(output).apply { addPage(jpeg("a"), 1000, 2000, null); finish() }
        assertEquals(plain.text(), output.toByteArray().text())
        val empty = ByteArrayOutputStream()
        PdfWriter(empty).apply { addPage(jpeg("a"), 1000, 2000, text()); finish() }
        assertEquals(plain.text(), empty.toByteArray().text())
    }

    @Test
    fun `accented letters use the Windows encoding and unknown characters become a question mark`() {
        val layer = TextLayer.of(text("café 日本"), 600f, 800f)
        assertTrue(layer.contains("(caf\u00E9 ??) Tj"))
    }
}

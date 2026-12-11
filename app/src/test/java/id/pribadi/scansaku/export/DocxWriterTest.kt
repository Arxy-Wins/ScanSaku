package id.pribadi.scansaku.export

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class DocxWriterTest {
    private val sizes = listOf(600 to 800, 800 to 600, 500 to 1500)
    private val images = sizes.map { testJpeg(it.first, it.second) }

    private fun docx(): ByteArray {
        val output = ByteArrayOutputStream()
        val writer = DocxWriter(output)
        sizes.forEachIndexed { i, (width, height) -> writer.addPage(images[i], width, height) }
        writer.finish()
        return output.toByteArray()
    }

    private fun entries(bytes: ByteArray): Map<String, ByteArray> {
        val zip = ZipInputStream(ByteArrayInputStream(bytes))
        return generateSequence { zip.nextEntry }.associate { it.name to zip.readBytes() }
    }

    private fun xml(bytes: ByteArray): Document =
        DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(ByteArrayInputStream(bytes))

    private fun Document.all(name: String): List<Element> {
        val found = getElementsByTagName(name)
        return List(found.length) { found.item(it) as Element }
    }

    @Test
    fun `every part is there and is valid XML`() {
        val parts = entries(docx())

        for (name in listOf(
            "[Content_Types].xml", "_rels/.rels", "word/document.xml", "word/_rels/document.xml.rels",
        )) {
            xml(parts.getValue(name))
        }
    }

    @Test
    fun `images are stored untouched and shown in page order`() {
        val bytes = docx()
        // Kept so the file can also be opened by hand.
        File("build/sample.docx").writeBytes(bytes)
        val parts = entries(bytes)
        val targets = xml(parts.getValue("word/_rels/document.xml.rels")).all("Relationship")
            .associate { it.getAttribute("Id") to it.getAttribute("Target") }

        val shown = xml(parts.getValue("word/document.xml")).all("a:blip")
            .map { parts.getValue("word/" + targets.getValue(it.getAttribute("r:embed"))) }

        assertEquals(3, shown.size)
        shown.forEachIndexed { i, image -> assertArrayEquals(images[i], image) }
    }

    @Test
    fun `pages are A4 and each image keeps its shape and fits`() {
        val document = xml(entries(docx()).getValue("word/document.xml"))

        val page = document.all("w:pgSz").single()
        assertEquals("11906", page.getAttribute("w:w"))
        assertEquals("16838", page.getAttribute("w:h"))
        document.all("wp:extent").forEachIndexed { i, extent ->
            val width = extent.getAttribute("cx").toDouble()
            val height = extent.getAttribute("cy").toDouble()
            assertEquals(sizes[i].first.toDouble() / sizes[i].second, width / height, 0.01)
            // Inside the margins, in EMU.
            assert(width <= (11906 - 1440) * 635 && height <= (16838 - 1440) * 635)
        }
    }

    @Test
    fun `each page after the first starts on a new page`() {
        val document = xml(entries(docx()).getValue("word/document.xml"))

        assertEquals(2, document.all("w:pageBreakBefore").size)
        assertEquals(3, document.all("wp:docPr").map { it.getAttribute("id") }.toSet().size)
    }

    @Test
    fun `an image with EXIF data is refused`() {
        val writer = DocxWriter(ByteArrayOutputStream())

        assertThrows(IllegalArgumentException::class.java) {
            writer.addPage(withExif(images[0]), 600, 800)
        }
    }
}

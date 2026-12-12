package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PptxReaderTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun sample(): File {
        val file = tmp.newFile("sample.pptx")
        javaClass.getResourceAsStream("/sample.pptx")!!.use { input -> file.outputStream().use { input.copyTo(it) } }
        return file
    }

    @Test
    fun `slides come in order with their titles`() {
        val deck = PptxReader.read(sample())
        assertEquals(3, deck.slides.size)
        assertEquals(listOf("Rapat Warga", "Agenda", "Foto"), deck.slides.map { it.title })
        assertEquals(9144000L, deck.widthEmu)
    }

    @Test
    fun `bullets keep their level`() {
        val agenda = PptxReader.read(sample()).slides[1]
        assertEquals(listOf("Pembukaan", "Laporan kas", "Penutup"), agenda.body.map { it.text })
        assertEquals(listOf(0, 1, 0), agenda.body.map { it.level })
        assertTrue(agenda.body.all { it.bullet })
    }

    @Test
    fun `a subtitle is text without a bullet`() {
        val first = PptxReader.read(sample()).slides[0]
        assertEquals("Januari 2027", first.body.single().text)
    }

    @Test
    fun `pictures and text boxes keep their place and style`() {
        val photo = PptxReader.read(sample()).slides[2]
        val picture = photo.pictures.single()
        assertEquals("png", picture.extension)
        assertEquals(SlideBox(914400, 1828800, 2743200, 1371600), picture.box)
        val bold = photo.body.single()
        assertEquals(listOf("Tebal", " biasa"), bold.runs.map { it.text })
        assertTrue(bold.runs[0].bold && !bold.runs[1].bold)
        assertEquals(20f, bold.sizePt)
        assertNotNull(photo.items.filterIsInstance<SlideItem.Text>().last().box)
    }

    @Test
    fun `a title placeholder takes its place from the layout`() {
        val title = PptxReader.read(sample()).slides[1].items.filterIsInstance<SlideItem.Text>().first { it.title }
        assertNotNull(title.box)
    }

    @Test
    fun `relative targets are resolved without leaving the zip`() {
        assertEquals("ppt/media/image1.png", PptxReader.resolve("ppt/slides/slide1.xml", "../media/image1.png"))
        assertEquals("ppt/slides/slide2.xml", PptxReader.resolve("ppt/presentation.xml", "slides/slide2.xml"))
        assertEquals("media/x.png", PptxReader.resolve("ppt/slides/slide1.xml", "../../../media/x.png"))
        assertEquals("a/b.xml", PptxReader.resolve("x/y.xml", "/a/b.xml"))
    }

    @Test(expected = OfficeFormatException::class)
    fun `a file that is not a presentation is refused`() {
        PptxReader.read(tmp.newFile().apply { writeText("bukan zip") })
    }
}

package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SlideConversionTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun h(level: Int, text: String) = Block.Heading(level, listOf(Run(text)))
    private fun p(text: String) = Block.Para(listOf(Run(text)))

    @Test
    fun `a first level heading starts a slide and the rest becomes bullets`() {
        val slides = SlideConversion.slidesOf(listOf(h(1, "Bab 1"), p("isi satu"), p("isi dua"), h(1, "Bab 2"), Block.ListItem(true, 1, listOf(Run("butir")))))
        assertEquals(listOf("Bab 1", "Bab 2"), slides.map { it.title })
        assertEquals(listOf("isi satu", "isi dua"), slides[0].bullets.map { it.text })
        assertEquals(1, slides[1].bullets.single().level)
    }

    @Test
    fun `text before the first heading gets a slide without a title`() {
        val slides = SlideConversion.slidesOf(listOf(p("pembuka"), h(1, "Bab 1"), p("x")))
        assertEquals(listOf(null, "Bab 1"), slides.map { it.title })
    }

    @Test
    fun `a long chapter continues on the next slide`() {
        val blocks = listOf<Block>(h(1, "Panjang")) + (1..SlideConversion.MAX_BULLETS + 2).map { p("poin $it") }
        val slides = SlideConversion.slidesOf(blocks)
        assertEquals(listOf("Panjang", "Panjang (2)"), slides.map { it.title })
        assertEquals(SlideConversion.MAX_BULLETS, slides[0].bullets.size)
        assertEquals(2, slides[1].bullets.size)
    }

    @Test
    fun `lower headings are bold lines and tables become rows`() {
        val slide = SlideConversion.slidesOf(listOf(h(1, "A"), h(2, "Sub"), Block.Table(listOf(listOf("a", "b"), listOf("1", "2"))))).single()
        assertTrue(slide.bullets[0].runs.single().bold && !slide.bullets[0].bullet)
        assertEquals(listOf("Sub", "a | b", "1 | 2"), slide.bullets.map { it.text })
    }

    @Test
    fun `pictures stay on their slide`() {
        val slide = SlideConversion.slidesOf(listOf(h(1, "Foto"), Block.Image(byteArrayOf(1, 2), "png"))).single()
        assertEquals(1, slide.pictures.size)
    }

    @Test
    fun `an empty document gives no slides`() {
        assertTrue(SlideConversion.slidesOf(emptyList()).isEmpty())
    }

    @Test
    fun `slides become headings, lists, pictures and dividers`() {
        val file: File = tmp.newFile("s.pptx").also { f -> javaClass.getResourceAsStream("/sample.pptx")!!.use { i -> f.outputStream().use { i.copyTo(it) } } }
        val blocks = SlideConversion.blocksOf(PptxReader.read(file))
        assertEquals(3, blocks.filterIsInstance<Block.Heading>().size)
        assertEquals(2, blocks.count { it is Block.Para && it.runs.plain.startsWith("―") })
        assertEquals(listOf(0, 1, 0), blocks.filterIsInstance<Block.ListItem>().map { it.level })
        assertEquals(1, blocks.filterIsInstance<Block.Image>().size)
    }

    @Test
    fun `word with pictures can be written and read back`() {
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 0x49, 0x48, 0x44, 0x52, 0, 0, 0, 64, 0, 0, 0, 32, 8, 2, 0, 0, 0, 0, 0, 0, 0)
        val out = tmp.newFile("w.docx")
        out.outputStream().use { DocxBuilder.write(listOf(h(1, "Judul"), Block.Image(png, "png"), p("setelah")), it) }
        val back = DocxReader.read(out)
        assertEquals(1, back.filterIsInstance<Block.Image>().size)
        assertEquals("setelah", (back.last() as Block.Para).runs.plain)
    }
}

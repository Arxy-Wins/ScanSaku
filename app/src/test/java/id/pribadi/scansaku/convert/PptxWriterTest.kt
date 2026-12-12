package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PptxWriterTest {
    @get:Rule val tmp = TemporaryFolder()

    private val png = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 0x49, 0x48, 0x44, 0x52,
        0, 0, 0, 64, 0, 0, 0, 32, 8, 2, 0, 0, 0, 0, 0, 0, 0,
    )

    private fun write(vararg slides: SlideSpec): File {
        val file = tmp.newFile("out.pptx")
        file.outputStream().use { PptxWriter.write(slides.toList(), it) }
        return file
    }

    @Test
    fun `what is written is read back in the same order`() {
        val file = write(
            SlideSpec("Satu", listOf(SlideParagraph(listOf(Run("Poin A")), 0, true), SlideParagraph(listOf(Run("Poin B", bold = true)), 1, true))),
            SlideSpec("Dua", pictures = listOf(png to "png")),
        )
        // For checking the file with other programs: PPTX_COPY_TO=/some/file.pptx ./gradlew testDebugUnitTest
        System.getenv("PPTX_COPY_TO")?.let { file.copyTo(File(it), overwrite = true) }
        val deck = PptxReader.read(file)
        assertEquals(listOf("Satu", "Dua"), deck.slides.map { it.title })
        assertEquals(listOf("Poin A", "Poin B"), deck.slides[0].body.map { it.text })
        assertEquals(listOf(0, 1), deck.slides[0].body.map { it.level })
        assertTrue(deck.slides[0].body[1].runs.single().bold)
        assertEquals(1, deck.slides[1].pictures.size)
        assertNotNull(deck.slides[1].pictures[0].box)
    }

    @Test
    fun `a full picture fills the slide on its short side and is centred`() {
        val deck = PptxReader.read(write(SlideSpec(pictures = listOf(png to "png"), full = true)))
        // 64 x 32 on a 16:9 slide: full height would be 13716000 wide, so it is as wide as the slide and centred upright.
        val box = deck.slides.single().pictures.single().box!!
        assertEquals(PptxWriter.WIDE_W, box.width)
        assertEquals(PptxWriter.WIDE_W / 2, box.height)
        assertEquals((PptxWriter.WIDE_H - box.height) / 2, box.y)
    }

    @Test
    fun `special characters in text survive`() {
        val text = "A & B < C > \"D\""
        val deck = PptxReader.read(write(SlideSpec(text, listOf(SlideParagraph(listOf(Run(text)))))))
        assertEquals(text, deck.slides.single().title)
    }

    @Test
    fun `image size is read from png and jpeg headers`() {
        assertEquals(64 to 32, ImageSize.of(png))
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 4, 0, 0, 0xFF.toByte(), 0xC0.toByte(), 0, 11, 8, 0, 20, 0, 30, 3)
        assertEquals(30 to 20, ImageSize.of(jpeg))
        assertNull(ImageSize.of(byteArrayOf(1, 2, 3)))
    }
}

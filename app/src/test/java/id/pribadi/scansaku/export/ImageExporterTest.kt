package id.pribadi.scansaku.export

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class ImageExporterTest {
    @Test
    fun `files are numbered in page order`() {
        assertEquals(
            listOf("KK_01.jpg", "KK_02.jpg", "KK_03.jpg"),
            ImageExporter.fileNames("KK", 3, "jpg"),
        )
    }

    @Test
    fun `a hundred pages still sort correctly`() {
        val names = ImageExporter.fileNames("a", 100, "png")

        assertEquals("a_001.png", names.first())
        assertEquals(names, names.sorted())
    }

    @Test
    fun `forbidden characters are replaced`() {
        assertEquals(listOf("a_b_c_01.png"), ImageExporter.fileNames("a/b:c", 1, "png"))
    }

    @Test
    fun `a very long name keeps its number`() {
        val names = ImageExporter.fileNames("x".repeat(400), 2, "jpg")

        assertTrue(names[1].endsWith("_02.jpg"))
        assertTrue(names[1].length <= 220)
    }

    @Test
    fun `a clean image is written as it is`() {
        val jpeg = testJpeg(20, 30)
        val output = ByteArrayOutputStream()

        ImageExporter.write(jpeg, output)

        assertArrayEquals(jpeg, output.toByteArray())
    }

    @Test
    fun `an image with EXIF data is refused`() {
        assertThrows(IllegalArgumentException::class.java) {
            ImageExporter.write(withExif(testJpeg(20, 30)), ByteArrayOutputStream())
        }
    }
}

package id.pribadi.scansaku.convert

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class OfficeShrinkTest {
    @get:Rule val tmp = TemporaryFolder()

    private val document = "<w:document>teks tidak berubah</w:document>".toByteArray()
    private val photo = ByteArray(40_000) { (it * 31 % 251).toByte() }

    private fun docx(vararg media: Pair<String, ByteArray>): File {
        val file = tmp.newFile()
        ZipOutputStream(file.outputStream()).use { z ->
            z.putNextEntry(ZipEntry("word/document.xml")); z.write(document); z.closeEntry()
            for ((name, bytes) in media) { z.putNextEntry(ZipEntry(name)); z.write(bytes); z.closeEntry() }
        }
        return file
    }

    private fun read(file: File, name: String) = ZipFile(file).use { z -> z.getEntry(name)?.let { z.getInputStream(it).readBytes() } }

    @Test
    fun `only pictures change and everything else is copied as it is`() {
        val input = docx("word/media/image1.jpeg" to photo, "word/media/clip.emf" to photo)
        val output = tmp.newFile()
        val shrinker = ImageShrinker { bytes, _ -> bytes.copyOf(bytes.size / 4) }
        assertTrue(OfficeShrink.shrink(input, output, shrinker))
        assertArrayEquals(document, read(output, "word/document.xml"))
        assertEquals(10_000, read(output, "word/media/image1.jpeg")!!.size)
        // Only jpg, jpeg and png are touched.
        assertArrayEquals(photo, read(output, "word/media/clip.emf"))
    }

    @Test
    fun `nothing smaller means no file`() {
        val input = docx("word/media/image1.png" to photo)
        val output = tmp.newFile()
        assertFalse(OfficeShrink.shrink(input, output, ImageShrinker { _, _ -> null }))
        assertFalse(output.exists())
    }

    @Test
    fun `a picture that grows is kept as it was`() {
        val input = docx("word/media/image1.png" to photo)
        val output = tmp.newFile()
        OfficeShrink.shrink(input, output, ImageShrinker { bytes, _ -> bytes + bytes })
        // Not smaller overall, so no output; the original is untouched.
        assertFalse(output.exists())
        assertNotNull(read(input, "word/media/image1.png"))
    }

    @Test
    fun `a broken file is refused`() {
        val bad = tmp.newFile().apply { writeText("bukan zip") }
        val output = tmp.newFile()
        try {
            OfficeShrink.shrink(bad, output, ImageShrinker { _, _ -> null })
            org.junit.Assert.fail()
        } catch (_: OfficeFormatException) {
        }
        assertNull(read(docx(), "tidak-ada"))
    }

    @Test(expected = OfficeFormatException::class)
    fun `too many entries are refused`() {
        val input = docx("word/media/a.png" to photo, "word/media/b.png" to photo)
        OfficeShrink.shrink(input, tmp.newFile(), ImageShrinker { _, _ -> null }, maxEntries = 2)
    }

    @Test(expected = OfficeFormatException::class)
    fun `too much unpacked data is refused`() {
        val input = docx("word/media/a.png" to photo)
        OfficeShrink.shrink(input, tmp.newFile(), ImageShrinker { _, _ -> null }, maxUnpackedBytes = 1000)
    }
}

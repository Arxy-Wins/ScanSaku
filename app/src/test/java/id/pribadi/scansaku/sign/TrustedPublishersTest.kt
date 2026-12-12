package id.pribadi.scansaku.sign

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class TrustedPublishersTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun store() = TrustedPublishers(File(temp.root, "trusted"))

    @Test
    fun `a publisher is added after preview and listed by name`() {
        val root = TestPki.root("Penerbit Contoh")
        val publishers = store()
        assertTrue(publishers.list().isEmpty())
        val entry = publishers.preview(root.certificate.encoded)
        assertEquals("Penerbit Contoh", entry.name)
        // Nothing is kept until the user confirms.
        assertTrue(publishers.list().isEmpty())
        publishers.add(entry)
        assertEquals(listOf("Penerbit Contoh"), publishers.list().map { it.name })
        assertEquals(1, publishers.certificates.size)
    }

    @Test
    fun `the fingerprint is SHA-256 in colon separated capitals`() {
        val fingerprint = TrustedPublishers.fingerprintOf(TestPki.root().certificate)
        assertTrue(Regex("([0-9A-F]{2}:){31}[0-9A-F]{2}").matches(fingerprint))
    }

    @Test
    fun `the same publisher twice is one entry and it can be removed`() {
        val publishers = store()
        val entry = publishers.preview(TestPki.root("A").certificate.encoded)
        publishers.add(entry)
        publishers.add(entry)
        assertEquals(1, publishers.list().size)
        publishers.remove(entry.fingerprint)
        assertTrue(publishers.list().isEmpty())
    }

    @Test
    fun `files that are not certificates are refused`() {
        val publishers = store()
        assertThrows(IOException::class.java) { publishers.preview("hello".toByteArray()) }
        assertThrows(IOException::class.java) { publishers.preview(ByteArray(0)) }
        assertThrows(IOException::class.java) { publishers.preview(ByteArray(30_000) { 1 }) }
    }

    @Test
    fun `a PEM file is read too`() {
        val root = TestPki.root("Dari PEM")
        val pem = "-----BEGIN CERTIFICATE-----\n" +
            java.util.Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(root.certificate.encoded) +
            "\n-----END CERTIFICATE-----\n"
        assertEquals("Dari PEM", store().preview(pem.toByteArray()).name)
    }

    @Test
    fun `unknown files in the folder are ignored and kept`() {
        val publishers = store()
        File(temp.root, "trusted").mkdirs()
        File(temp.root, "trusted/notes.txt").writeText("x")
        File(temp.root, "trusted/broken.cer").writeText("not a certificate")
        assertTrue(publishers.list().isEmpty())
        assertTrue(File(temp.root, "trusted/notes.txt").exists())
    }
}

package id.pribadi.scansaku.sign

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Date

class PdfSigningTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val root = TestPki.root()
    private val trusted = listOf(root.certificate)

    private fun file(name: String) = File(temp.root, name)
    private fun reports(result: CheckResult) = (result as CheckResult.Signatures).reports

    private fun signed(party: TestPki.Party = TestPki.rsaSigner(root), algorithm: String = "SHA256withRSA"): File {
        val input = TestPki.pdf(file("in.pdf"))
        val output = file("out.pdf")
        PdfSigning.sign(input, output, TestPki.key(party, root, algorithm), "Budi Contoh")
        return output
    }

    @Test
    fun `a signed PDF reads as unchanged, with its signer, SHA-256, and a known publisher`() {
        val report = reports(PdfSignatureCheck.check(signed(), trusted)).single()
        assertEquals(Integrity.INTACT, report.integrity)
        assertEquals("Budi Contoh", report.signer)
        assertEquals("Contoh CA", report.issuer)
        assertEquals("SHA-256 · RSA", report.algorithm)
        assertTrue(report.publisherKnown)
        assertTrue(report.signedAt != null)
    }

    @Test
    fun `an unknown publisher is said so`() {
        val report = reports(PdfSignatureCheck.check(signed(), emptyList())).single()
        assertEquals(Integrity.INTACT, report.integrity)
        assertFalse(report.publisherKnown)
        val other = reports(PdfSignatureCheck.check(signed(), listOf(TestPki.root("Lain").certificate))).single()
        assertFalse(other.publisherKnown)
    }

    @Test
    fun `trusting the signer's own certificate also makes it known`() {
        val party = TestPki.rsaSigner(root)
        val output = file("own.pdf")
        PdfSigning.sign(TestPki.pdf(file("in.pdf")), output, TestPki.key(party, root), "Budi Contoh")
        assertTrue(reports(PdfSignatureCheck.check(output, listOf(party.certificate))).single().publisherKnown)
    }

    @Test
    fun `an elliptic curve key signs too`() {
        val report = reports(PdfSignatureCheck.check(signed(TestPki.ecSigner(root), "SHA256withECDSA"), trusted)).single()
        assertEquals(Integrity.INTACT, report.integrity)
        assertEquals("SHA-256 · ECDSA", report.algorithm)
    }

    @Test
    fun `one changed byte inside the signed part makes it changed`() {
        val output = signed()
        val bytes = output.readBytes()
        val text = String(bytes, Charsets.ISO_8859_1)
        val at = text.indexOf("0 0 100 100 re f")
        assertTrue(at > 0)
        bytes[at + 12] = '1'.code.toByte()  // 100 becomes 110
        output.writeBytes(bytes)
        assertEquals(Integrity.CHANGED, reports(PdfSignatureCheck.check(output, trusted)).single().integrity)
    }

    @Test
    fun `anything added after the signature makes it changed`() {
        val output = signed()
        output.appendBytes("\n%added later\n".toByteArray())
        assertEquals(Integrity.CHANGED, reports(PdfSignatureCheck.check(output, trusted)).single().integrity)
    }

    @Test
    fun `a PDF without signature and a broken file are told apart`() {
        assertEquals(CheckResult.NoSignature, PdfSignatureCheck.check(TestPki.pdf(file("plain.pdf")), trusted))
        val broken = file("broken.pdf").apply { writeText("this is not a pdf") }
        assertEquals(CheckResult.Unreadable, PdfSignatureCheck.check(broken, trusted))
        assertEquals(CheckResult.Unreadable, PdfSignatureCheck.check(file("missing.pdf"), trusted))
    }

    @Test
    fun `the input file is not changed`() {
        val input = TestPki.pdf(file("in.pdf"))
        val before = input.readBytes()
        PdfSigning.sign(input, file("out.pdf"), TestPki.key(TestPki.rsaSigner(root), root), "Budi")
        assertTrue(before.contentEquals(input.readBytes()))
        assertNotEquals(before.size, file("out.pdf").length().toInt())
    }

    @Test
    fun `only SHA-256 is allowed`() {
        val party = TestPki.rsaSigner(root)
        val error = runCatching { SigningKey(listOf(party.certificate), "SHA1withRSA") { error("never") } }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}

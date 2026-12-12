package id.pribadi.scansaku.sign

import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.common.PDStream
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.File
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.util.Date

/** Test-only certificates and PDFs. Nothing here is a real person's or a real authority's. */
object TestPki {
    class Party(val keys: KeyPair, val certificate: X509Certificate)

    private fun pair(algorithm: String, size: Int?, curve: String?): KeyPair {
        val generator = KeyPairGenerator.getInstance(algorithm)
        if (curve != null) generator.initialize(ECGenParameterSpec(curve)) else generator.initialize(size!!)
        return generator.generateKeyPair()
    }

    private fun certificate(
        subject: String, subjectKey: KeyPair, issuer: String, issuerKey: KeyPair, days: Long = 365, signatureAlgorithm: String,
    ): X509Certificate {
        val now = System.currentTimeMillis()
        val builder = JcaX509v3CertificateBuilder(
            X500Name("CN=$issuer"), BigInteger.valueOf(now), Date(now - 86_400_000L), Date(now + days * 86_400_000L),
            X500Name("CN=$subject"), subjectKey.public,
        )
        return JcaX509CertificateConverter().getCertificate(builder.build(JcaContentSignerBuilder(signatureAlgorithm).build(issuerKey.private)))
    }

    fun root(name: String = "Contoh CA"): Party {
        val keys = pair("RSA", 2048, null)
        return Party(keys, certificate(name, keys, name, keys, signatureAlgorithm = "SHA256withRSA"))
    }

    fun rsaSigner(root: Party, name: String = "Budi Contoh"): Party {
        val keys = pair("RSA", 2048, null)
        return Party(keys, certificate(name, keys, root.certificate.subjectX500Principal.name.removePrefix("CN="), root.keys, signatureAlgorithm = "SHA256withRSA"))
    }

    fun ecSigner(root: Party, name: String = "Sari Contoh"): Party {
        val keys = pair("EC", null, "secp256r1")
        return Party(keys, certificate(name, keys, root.certificate.subjectX500Principal.name.removePrefix("CN="), root.keys, signatureAlgorithm = "SHA256withRSA"))
    }

    fun key(party: Party, root: Party, algorithm: String = "SHA256withRSA") =
        SigningKey(listOf(party.certificate, root.certificate), algorithm) {
            Signature.getInstance(algorithm).apply { initSign(party.keys.private) }
        }

    /** A one page PDF whose page is the rectangle [height] points tall, with an uncompressed content stream. */
    fun pdf(file: File, height: Int = 100): File {
        PDDocument().use { document ->
            val page = PDPage()
            document.addPage(page)
            val stream = PDStream(document, "0 0 100 $height re f".byteInputStream())
            page.cosObject.setItem(COSName.CONTENTS, stream.cosObject)
            document.save(file)
        }
        return file
    }
}

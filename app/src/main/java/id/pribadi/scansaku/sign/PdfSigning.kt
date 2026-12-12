package id.pribadi.scansaku.sign

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.PDSignature
import com.tom_roush.pdfbox.pdmodel.interactive.digitalsignature.SignatureOptions
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDSignatureField
import org.bouncycastle.asn1.ASN1ObjectIdentifier
import org.bouncycastle.asn1.cms.AttributeTable
import org.bouncycastle.asn1.ess.ESSCertIDv2
import org.bouncycastle.asn1.ess.SigningCertificateV2
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers
import org.bouncycastle.asn1.x509.AlgorithmIdentifier
import org.bouncycastle.cert.jcajce.JcaCertStore
import org.bouncycastle.cms.CMSAttributeTableGenerator
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedDataGenerator
import org.bouncycastle.cms.DefaultSignedAttributeTableGenerator
import org.bouncycastle.cms.SignerInfoGenerator
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.operator.ContentSigner
import org.bouncycastle.operator.DefaultSignatureAlgorithmIdentifierFinder
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.Signature
import java.security.cert.X509Certificate
import java.util.Date

/**
 * The key that signs and its certificate chain (signer first). [newSignature] gives a fresh
 * `java.security.Signature` already initialised for signing, so the private key itself never has to
 * leave Android Keystore (FR-086, security.md rule 17).
 */
class SigningKey(
    val chain: List<X509Certificate>,
    /** JCA name such as `SHA256withRSA` or `SHA256withECDSA`; always SHA-256 (FR-085). */
    val algorithm: String,
    val newSignature: () -> Signature,
) {
    init {
        require(chain.isNotEmpty()) { "A signing key needs its certificate" }
        require(algorithm.startsWith("SHA256with")) { "Only SHA-256 is allowed" }
    }

    val certificate: X509Certificate get() = chain.first()
}

/** Signs PDFs with a detached CAdES signature (FR-085): ETSI.CAdES.detached, SHA-256, no time stamp from a server. */
object PdfSigning {
    /** Room for the signature in the file; a chain of four certificates uses about 8 KB. */
    private const val SIGNATURE_BYTES = 20_000
    private val provider = BouncyCastleProvider()

    /**
     * Writes [output]: [input] signed by [key]. An older digital signature in [input] is dropped first
     * (FR-090, FR-093). [name] is shown by readers as the signer. The text of the PDF stays as it is.
     */
    fun sign(input: File, output: File, key: SigningKey, name: String, now: Date = Date()) {
        val source = withoutSignatures(input)
        try {
            PDDocument.load(source, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                val signature = PDSignature().apply {
                    setFilter(PDSignature.FILTER_ADOBE_PPKLITE)
                    setSubFilter(PDSignature.SUBFILTER_ETSI_CADES_DETACHED)
                    setName(name.take(120))
                    setSignDate(java.util.Calendar.getInstance().also { it.time = now })
                }
                val options = SignatureOptions().apply { preferredSignatureSize = SIGNATURE_BYTES }
                options.use {
                    document.addSignature(signature, options)
                    output.outputStream().buffered().use { out ->
                        val external = document.saveIncrementalForExternalSigning(out)
                        external.setSignature(cms(external.content, key, now))
                    }
                }
            }
        } catch (error: IOException) {
            output.delete()
            throw error
        } finally {
            if (source != input) source.delete()
        }
    }

    /** [input] itself when it has no digital signature, otherwise a copy without them. */
    private fun withoutSignatures(input: File): File {
        val clean = PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
            if (document.signatureDictionaries.isEmpty()) return input
            removeSignatures(document)
            File.createTempFile("unsigned", ".pdf", input.parentFile).also { document.save(it) }
        }
        return clean
    }

    /** The signature bytes (a CMS structure) for the PDF [content] that the reader will check. */
    internal fun cms(content: InputStream, key: SigningKey, signingTime: Date): ByteArray {
        val bytes = content.readBytes()
        val digests = JcaDigestCalculatorProviderBuilder().setProvider(provider).build()
        val signer: ContentSigner = KeySigner(key)
        val generator = JcaSignerInfoGeneratorBuilder(digests)
            .setSignedAttributeGenerator(CadesAttributes(key.certificate))
            .build(signer, key.certificate)
        val signed = CMSSignedDataGenerator().apply {
            addSignerInfoGenerator(generator as SignerInfoGenerator)
            addCertificates(JcaCertStore(key.chain))
        }.generate(CMSProcessableByteArray(bytes), false)
        return signed.encoded
    }

    /** Removes every signature field, so that nothing is left that this edit would break (FR-090). */
    fun removeSignatures(document: PDDocument) {
        val form = document.documentCatalog.acroForm ?: return
        val signatureFields = form.fieldTree.filterIsInstance<PDSignatureField>()
        for (field in signatureFields) {
            field.widgets.forEach { widget -> widget.page?.annotations?.let { it.remove(widget); widget.page.annotations = it } }
        }
        form.fields = form.fields.filterNot { it is PDSignatureField }
    }

    /** Wraps an initialised `Signature` as the BouncyCastle signer. */
    private class KeySigner(private val key: SigningKey) : ContentSigner {
        private val signature = key.newSignature()
        private val buffer = object : OutputStream() {
            override fun write(byte: Int) = signature.update(byte.toByte())
            override fun write(bytes: ByteArray, offset: Int, length: Int) = signature.update(bytes, offset, length)
        }

        override fun getAlgorithmIdentifier(): AlgorithmIdentifier = DefaultSignatureAlgorithmIdentifierFinder().find(key.algorithm)
        override fun getOutputStream(): OutputStream = buffer
        override fun getSignature(): ByteArray = signature.sign()
    }

    /** The default signed attributes plus the signer's certificate hash that CAdES asks for (ESS signing-certificate-v2). */
    private class CadesAttributes(private val certificate: X509Certificate) : CMSAttributeTableGenerator {
        private val defaults = DefaultSignedAttributeTableGenerator()

        override fun getAttributes(parameters: MutableMap<Any?, Any?>): AttributeTable {
            val table = defaults.getAttributes(parameters)
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(certificate.encoded)
            val certId = ESSCertIDv2(AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256), hash)
            return table.add(ASN1ObjectIdentifier("1.2.840.113549.1.9.16.2.47"), SigningCertificateV2(certId))
        }
    }
}

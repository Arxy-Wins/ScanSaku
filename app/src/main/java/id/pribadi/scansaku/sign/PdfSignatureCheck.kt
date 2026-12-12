package id.pribadi.scansaku.sign

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import org.bouncycastle.asn1.x500.style.BCStyle
import org.bouncycastle.asn1.x500.style.IETFUtils
import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.cms.CMSProcessableByteArray
import org.bouncycastle.cms.CMSSignedData
import org.bouncycastle.cms.SignerInformation
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoVerifierBuilder
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.cert.CertPathValidator
import java.security.cert.CertificateFactory
import java.security.cert.PKIXParameters
import java.security.cert.TrustAnchor
import java.security.cert.X509Certificate
import java.util.Date

/** What checking one signature found (FR-091). */
enum class Integrity { INTACT, CHANGED, BROKEN }

class SignatureReport(
    val integrity: Integrity,
    /** Common name of the signer's certificate, null when it cannot be read. */
    val signer: String?,
    val issuer: String?,
    /** The date inside the signature: it comes from the signer's own phone clock, not from a server. */
    val signedAt: Date?,
    /** For example `SHA-256 · RSA`. */
    val algorithm: String?,
    /** Whether the chain ends at a publisher this phone trusts (FR-092). Says nothing about revocation. */
    val publisherKnown: Boolean,
)

sealed interface CheckResult {
    data object NoSignature : CheckResult
    data object Unreadable : CheckResult
    class Signatures(val reports: List<SignatureReport>) : CheckResult
}

/**
 * Checks the digital signatures of a PDF from its real bytes (FR-091, FR-092). Nothing is downloaded,
 * revocation is not checked, and nothing in the PDF is run (security.md rule 17).
 */
object PdfSignatureCheck {
    /** Bigger files are called unreadable rather than loaded into memory. */
    const val MAX_BYTES = 100L * 1024 * 1024
    const val MAX_SIGNATURES = 20
    private val provider = BouncyCastleProvider()

    /** [trusted] are the publishers this phone trusts: the Android list plus the ones the user added (FR-094). */
    fun check(file: File, trusted: Collection<X509Certificate>): CheckResult {
        if (!file.isFile || file.length() > MAX_BYTES) return CheckResult.Unreadable
        val bytes = try { file.readBytes() } catch (_: IOException) { return CheckResult.Unreadable }
        val signatures = try {
            PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { it.signatureDictionaries }
        } catch (_: IOException) {
            return CheckResult.Unreadable
        } catch (_: RuntimeException) {
            return CheckResult.Unreadable
        }
        if (signatures.isEmpty()) return CheckResult.NoSignature
        if (signatures.size > MAX_SIGNATURES) return CheckResult.Unreadable
        // The last signature must reach to the end of the file; anything added after it is a change.
        val ends = signatures.map { sig -> sig.byteRange.let { if (it.size == 4) it[2].toLong() + it[3] else -1L } }
        val last = ends.max()
        val reports = signatures.mapIndexed { index, sig ->
            try {
                val signed = sig.getSignedContent(bytes)
                val cms = CMSSignedData(CMSProcessableByteArray(signed), sig.getContents(bytes))
                report(cms, trusted, reachesEnd = ends[index] != last || last == bytes.size.toLong())
            } catch (_: Exception) {
                SignatureReport(Integrity.BROKEN, null, null, null, null, false)
            }
        }
        return CheckResult.Signatures(reports)
    }

    private fun report(cms: CMSSignedData, trusted: Collection<X509Certificate>, reachesEnd: Boolean): SignatureReport {
        val info: SignerInformation = cms.signerInfos.signers.firstOrNull() ?: return SignatureReport(Integrity.BROKEN, null, null, null, null, false)
        @Suppress("UNCHECKED_CAST")
        val store = cms.certificates as org.bouncycastle.util.Store<X509CertificateHolder>
        @Suppress("UNCHECKED_CAST")
        val holders = store.getMatches(info.sid as org.bouncycastle.util.Selector<X509CertificateHolder>).toList()
        val holder = holders.firstOrNull() as? X509CertificateHolder ?: return SignatureReport(Integrity.BROKEN, null, null, null, null, false)
        val intact = try {
            info.verify(JcaSimpleSignerInfoVerifierBuilder().setProvider(provider).build(holder))
        } catch (_: Exception) {
            false
        }
        val signedAt = (info.signedAttributes?.get(org.bouncycastle.asn1.cms.CMSAttributes.signingTime)?.attrValues?.getObjectAt(0))
            ?.let { org.bouncycastle.asn1.cms.Time.getInstance(it).date }
        val all = store.getMatches(null).toList()
        return SignatureReport(
            integrity = if (intact && reachesEnd) Integrity.INTACT else Integrity.CHANGED,
            signer = commonName(holder.subject),
            issuer = commonName(holder.issuer),
            signedAt = signedAt,
            algorithm = algorithmLabel(info),
            publisherKnown = chainIsKnown(holder, all, trusted, signedAt ?: Date()),
        )
    }

    private fun commonName(name: org.bouncycastle.asn1.x500.X500Name): String? =
        name.getRDNs(BCStyle.CN).firstOrNull()?.first?.value?.let { IETFUtils.valueToString(it) }
            ?: name.getRDNs(BCStyle.O).firstOrNull()?.first?.value?.let { IETFUtils.valueToString(it) }

    private fun algorithmLabel(info: SignerInformation): String {
        val digest = when (info.digestAlgOID) {
            "2.16.840.1.101.3.4.2.1" -> "SHA-256"
            "2.16.840.1.101.3.4.2.2" -> "SHA-384"
            "2.16.840.1.101.3.4.2.3" -> "SHA-512"
            "1.3.14.3.2.26" -> "SHA-1"
            else -> info.digestAlgOID
        }
        val key = when {
            info.encryptionAlgOID.startsWith("1.2.840.10045") -> "ECDSA"
            info.encryptionAlgOID.startsWith("1.2.840.113549.1.1") -> "RSA"
            else -> info.encryptionAlgOID
        }
        return "$digest · $key"
    }

    /** Whether the chain, from the signer upward, ends at a publisher in [trusted] on [date] (no revocation check, nothing downloaded). */
    private fun chainIsKnown(
        signer: X509CertificateHolder,
        pool: List<X509CertificateHolder>,
        trusted: Collection<X509Certificate>,
        date: Date,
    ): Boolean {
        if (trusted.isEmpty()) return false
        val factory = CertificateFactory.getInstance("X.509")
        fun toJava(holder: X509CertificateHolder) = factory.generateCertificate(ByteArrayInputStream(holder.encoded)) as X509Certificate
        return try {
            val anchors = trusted.map { TrustAnchor(it, null) }.toSet()
            // The signer first, then the certificates above it that the PDF carries, never a trusted one itself.
            val path = mutableListOf(toJava(signer))
            var current = signer
            while (path.size < 6) {
                val issuer = pool.firstOrNull { it.subject == current.issuer && it != current } ?: break
                path += toJava(issuer)
                current = issuer
            }
            // A trusted certificate inside the chain is the anchor; what lies above it is not needed.
            val cut = path.indexOfFirst { cert -> trusted.any { it.encoded.contentEquals(cert.encoded) } }
            val toValidate = if (cut >= 0) path.take(cut) else path
            if (cut == 0) return true
            val parameters = PKIXParameters(anchors).apply {
                isRevocationEnabled = false
                this.date = date
            }
            CertPathValidator.getInstance("PKIX").validate(factory.generateCertPath(toValidate), parameters)
            true
        } catch (_: Exception) {
            false
        }
    }
}

package id.pribadi.scansaku.sign

import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.Date

/** A publisher the user chose to trust (FR-094). */
class PublisherEntry(val fingerprint: String, val certificate: X509Certificate) {
    val name: String get() = commonNameOf(certificate)
    val validUntil: Date get() = certificate.notAfter
}

/**
 * The publishers the user added, one `.cer` file each in the app's private folder (FR-094,
 * security.md rule 17). ScanSaku brings no list of its own. Nothing is downloaded and the names are
 * only shown, never logged.
 */
class TrustedPublishers(private val directory: File) {
    fun list(): List<PublisherEntry> =
        directory.listFiles().orEmpty()
            .filter { it.isFile && it.extension == "cer" && it.length() <= MAX_FILE_BYTES }
            .mapNotNull { file -> runCatching { parse(file.readBytes()) }.getOrNull()?.let { PublisherEntry(fingerprintOf(it), it) } }
            .sortedBy { it.name.lowercase() }

    val certificates: List<X509Certificate> get() = list().map { it.certificate }

    /** Reads a certificate from a picked file without keeping it; throws [IOException] when it is not one. */
    fun preview(bytes: ByteArray): PublisherEntry {
        val certificate = parse(bytes)
        return PublisherEntry(fingerprintOf(certificate), certificate)
    }

    /** Keeps the publisher after the user confirmed its fingerprint. */
    fun add(entry: PublisherEntry) {
        if (list().size >= MAX_COUNT && list().none { it.fingerprint == entry.fingerprint }) throw IOException("Too many publishers")
        directory.mkdirs()
        File(directory, fileNameOf(entry.fingerprint)).writeBytes(entry.certificate.encoded)
    }

    fun remove(fingerprint: String) {
        File(directory, fileNameOf(fingerprint)).delete()
    }

    /** Removes every publisher the user added (used when everything is cleared). */
    fun clear() {
        directory.listFiles().orEmpty().filter { it.extension == "cer" }.forEach { it.delete() }
    }

    companion object {
        const val MAX_FILE_BYTES = 20_000L
        const val MAX_COUNT = 50

        /** Reads one X.509 certificate in DER or PEM form. */
        fun parse(bytes: ByteArray): X509Certificate {
            if (bytes.isEmpty() || bytes.size > MAX_FILE_BYTES) throw IOException("Not a certificate")
            return try {
                CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(bytes)) as? X509Certificate
                    ?: throw IOException("Not a certificate")
            } catch (error: CertificateException) {
                throw IOException("Not a certificate", error)
            }
        }

        /** SHA-256 of the certificate as pairs of capital hex digits split by colons, the way readers show it. */
        fun fingerprintOf(certificate: X509Certificate): String =
            MessageDigest.getInstance("SHA-256").digest(certificate.encoded).joinToString(":") { "%02X".format(it) }

        private fun fileNameOf(fingerprint: String) = fingerprint.replace(":", "").lowercase().filter { it.isLetterOrDigit() } + ".cer"
    }
}

/** The common name of a certificate, or its organisation, or a plain dash. Shown only on screen. */
fun commonNameOf(certificate: X509Certificate): String = nameOf(certificate.subjectX500Principal)

/** The same for the one who issued [certificate]. */
fun issuerNameOf(certificate: X509Certificate): String = nameOf(certificate.issuerX500Principal)

private fun nameOf(principal: javax.security.auth.x500.X500Principal): String {
    val parts = principal.getName(javax.security.auth.x500.X500Principal.RFC2253).split(',').map { it.trim() }
    fun value(key: String) = parts.firstOrNull { it.startsWith("$key=", ignoreCase = true) }?.substringAfter('=')
    return value("CN") ?: value("O") ?: "-"
}

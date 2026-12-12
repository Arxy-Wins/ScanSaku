package id.pribadi.scansaku.sign

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.KeyProtection
import java.io.IOException
import java.io.InputStream
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.UnrecoverableKeyException
import java.security.cert.X509Certificate
import java.security.interfaces.ECKey
import java.security.interfaces.RSAKey
import java.util.Date

/** Why a certificate could not be imported or used (FR-087). */
enum class SignProblem { WRONG_PASSWORD, NO_PRIVATE_KEY, UNSUPPORTED_KEY, EXPIRED, NO_SCREEN_LOCK, UNREADABLE, KEY_INVALID, CONFIRM_EXPIRED }

class SignException(val problem: SignProblem) : IOException(problem.name)

/** The active certificate shown on screen. */
class ActiveCertificate(val owner: String, val issuer: String, val validUntil: Date, val expired: Boolean)

/**
 * The one certificate used for signing (FR-086, FR-088). The private key lives only in Android
 * Keystore, cannot be exported, and needs the screen lock before use. The password is a `CharArray`
 * that is wiped after the import; neither it nor any name goes to a log (security.md rule 17).
 */
class CertificateStore(private val context: Context) {
    private val keyguard get() = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager

    val hasScreenLock: Boolean get() = keyguard.isDeviceSecure

    /** The imported certificate, or null when there is none. */
    fun active(now: Date = Date()): ActiveCertificate? {
        val chain = keyStore().getCertificateChain(ALIAS)?.filterIsInstance<X509Certificate>().orEmpty()
        val leaf = chain.firstOrNull() ?: return null
        return ActiveCertificate(commonNameOf(leaf), issuerNameOf(leaf), leaf.notAfter, leaf.notAfter.before(now))
    }

    /**
     * Opens a `.p12` or `.pfx` and moves its key into Keystore, replacing the old one. Throws [SignException]
     * with the reason. [password] is wiped before this returns.
     */
    fun import(file: InputStream, password: CharArray, now: Date = Date()): ActiveCertificate {
        try {
            if (!hasScreenLock) throw SignException(SignProblem.NO_SCREEN_LOCK)
            val source = KeyStore.getInstance("PKCS12")
            try {
                source.load(file, password)
            } catch (error: IOException) {
                val cause = error.cause
                throw SignException(
                    if (cause is UnrecoverableKeyException || error.message.orEmpty().contains("password", ignoreCase = true) ||
                        error.message.orEmpty().contains("mac", ignoreCase = true)
                    ) SignProblem.WRONG_PASSWORD else SignProblem.UNREADABLE,
                )
            } catch (_: java.security.GeneralSecurityException) {
                throw SignException(SignProblem.UNREADABLE)
            }
            val alias = source.aliases().toList().firstOrNull { source.isKeyEntry(it) } ?: throw SignException(SignProblem.NO_PRIVATE_KEY)
            val key = try {
                source.getKey(alias, password) as? PrivateKey ?: throw SignException(SignProblem.NO_PRIVATE_KEY)
            } catch (_: UnrecoverableKeyException) {
                throw SignException(SignProblem.WRONG_PASSWORD)
            }
            val chain = source.getCertificateChain(alias)?.filterIsInstance<X509Certificate>().orEmpty()
            val leaf = chain.firstOrNull() ?: throw SignException(SignProblem.NO_PRIVATE_KEY)
            if (!supported(key)) throw SignException(SignProblem.UNSUPPORTED_KEY)
            if (leaf.notAfter.before(now)) throw SignException(SignProblem.EXPIRED)
            val protection = KeyProtection.Builder(KeyProperties.PURPOSE_SIGN)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .apply { if (key is RSAKey) setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1) }
                .setUserAuthenticationRequired(true)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        setUserAuthenticationParameters(AUTH_SECONDS, KeyProperties.AUTH_DEVICE_CREDENTIAL or KeyProperties.AUTH_BIOMETRIC_STRONG)
                    } else {
                        @Suppress("DEPRECATION")
                        setUserAuthenticationValidityDurationSeconds(AUTH_SECONDS)
                    }
                }
                .build()
            try {
                keyStore().setEntry(ALIAS, KeyStore.PrivateKeyEntry(key, chain.toTypedArray()), protection)
            } catch (_: java.security.GeneralSecurityException) {
                throw SignException(SignProblem.UNSUPPORTED_KEY)
            }
            return ActiveCertificate(commonNameOf(leaf), issuerNameOf(leaf), leaf.notAfter, false)
        } finally {
            password.fill('\u0000')
        }
    }

    fun delete() {
        keyStore().deleteEntry(ALIAS)
    }

    /**
     * The key ready to sign. Call right after the user confirmed the screen lock: the key is open for
     * [AUTH_SECONDS] seconds from then. Throws [SignException] (KEY_INVALID) when the screen lock changed since the import.
     */
    fun signingKey(now: Date = Date()): SigningKey {
        val store = keyStore()
        val chain = store.getCertificateChain(ALIAS)?.filterIsInstance<X509Certificate>().orEmpty()
        if (chain.isEmpty()) throw SignException(SignProblem.NO_PRIVATE_KEY)
        if (chain.first().notAfter.before(now)) throw SignException(SignProblem.EXPIRED)
        val key = try {
            store.getKey(ALIAS, null) as? PrivateKey ?: throw SignException(SignProblem.KEY_INVALID)
        } catch (_: KeyPermanentlyInvalidatedException) {
            throw SignException(SignProblem.KEY_INVALID)
        } catch (_: UnrecoverableKeyException) {
            throw SignException(SignProblem.KEY_INVALID)
        }
        val algorithm = if (key is ECKey) "SHA256withECDSA" else "SHA256withRSA"
        return SigningKey(chain, algorithm) {
            try {
                Signature.getInstance(algorithm).apply { initSign(key) }
            } catch (_: KeyPermanentlyInvalidatedException) {
                throw SignException(SignProblem.KEY_INVALID)
            } catch (_: android.security.keystore.UserNotAuthenticatedException) {
                throw SignException(SignProblem.CONFIRM_EXPIRED)
            } catch (_: java.security.InvalidKeyException) {
                throw SignException(SignProblem.KEY_INVALID)
            }
        }
    }

    /** The system screen that asks for the screen lock, or null when there is no lock. */
    fun confirmIntent(title: String, description: String) =
        keyguard.createConfirmDeviceCredentialIntent(title, description)

    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    companion object {
        const val ALIAS = "scansaku_signing"
        const val AUTH_SECONDS = 30

        /** RSA, or elliptic curve with a P-256, P-384, or P-521 key (FR-087). */
        fun supported(key: PrivateKey): Boolean = when (key) {
            is RSAKey -> true
            is ECKey -> key.params.order.bitLength() in setOf(256, 384, 521)
            else -> false
        }
    }
}

/** The publishers this phone trusts: the Android list and the ones the user added (FR-092, FR-094). */
fun systemRoots(): List<X509Certificate> = try {
    val store = KeyStore.getInstance("AndroidCAStore").apply { load(null) }
    store.aliases().toList().mapNotNull { store.getCertificate(it) as? X509Certificate }
} catch (_: Exception) {
    emptyList()
}

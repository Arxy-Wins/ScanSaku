package id.pribadi.scansaku.sign

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.importer.ItemRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.cert.X509Certificate

/** A certificate file the user picked, waiting for its password. */
class PickedCertificate(val uri: Uri, val name: String, val size: Long)

/** The active certificate and the trusted publishers (FR-086, FR-088, FR-094); shown in the tool and in Settings. */
class SigningViewModel(application: Application) : AndroidViewModel(application) {
    private val store = CertificateStore(application)
    private val publishers = TrustedPublishers(File(application.filesDir, "trusted"))

    var certificate by mutableStateOf<ActiveCertificate?>(null)
        private set
    var publisherList by mutableStateOf<List<PublisherEntry>>(emptyList())
        private set

    /** The certificate file waiting for its password. */
    var picked by mutableStateOf<PickedCertificate?>(null)
        private set
    var importing by mutableStateOf(false)
        private set

    /** What went wrong, shown in place until the user acts on it. */
    var problem by mutableStateOf<SignProblem?>(null)

    /** A publisher certificate waiting for the user to confirm its fingerprint. */
    var candidate by mutableStateOf<PublisherEntry?>(null)
        private set
    var publisherProblem by mutableStateOf(false)

    val hasScreenLock: Boolean get() = store.hasScreenLock

    init {
        refresh()
    }

    fun refresh() {
        certificate = runCatching { store.active() }.getOrNull()
        publisherList = publishers.list()
    }

    /** Publishers for checking signatures: the Android list plus the ones the user added. */
    fun trusted(): List<X509Certificate> = systemRoots() + publishers.certificates

    fun pickCertificate(uri: Uri) {
        problem = null
        val resolver = getApplication<Application>().contentResolver
        val (name, size) = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c -> if (c.moveToFirst()) (c.getString(0) ?: "") to c.getLong(1) else null } ?: ("" to 0L)
        if (name.substringAfterLast('.', "").lowercase() !in setOf("p12", "pfx") || size > MAX_CERTIFICATE_BYTES) {
            problem = SignProblem.UNREADABLE
            return
        }
        picked = PickedCertificate(uri, name.substringAfterLast('/'), size)
    }

    fun cancelImport() {
        picked = null
        problem = null
    }

    /** Opens the file with [password], which is wiped by the store. */
    fun import(password: CharArray) {
        val file = picked ?: return
        if (importing) return
        importing = true
        problem = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = getApplication<Application>().contentResolver.openInputStream(file.uri) ?: throw SignException(SignProblem.UNREADABLE)
                    stream.use { store.import(it, password) }
                }
                picked = null
                refresh()
            } catch (error: SignException) {
                problem = error.problem
            } catch (_: IOException) {
                problem = SignProblem.UNREADABLE
            } finally {
                password.fill('\u0000')
                importing = false
            }
        }
    }

    fun deleteCertificate() {
        store.delete()
        refresh()
    }

    fun pickPublisher(uri: Uri) {
        publisherProblem = false
        viewModelScope.launch {
            try {
                candidate = withContext(Dispatchers.IO) {
                    val out = ByteArrayOutputStream()
                    val stream = getApplication<Application>().contentResolver.openInputStream(uri) ?: throw IOException("Cannot open")
                    stream.use { ItemRules.copyLimited(it, out, TrustedPublishers.MAX_FILE_BYTES) }
                    publishers.preview(out.toByteArray())
                }
            } catch (_: IOException) {
                publisherProblem = true
            }
        }
    }

    fun trustCandidate() {
        val entry = candidate ?: return
        candidate = null
        try {
            publishers.add(entry)
        } catch (_: IOException) {
            publisherProblem = true
        }
        refresh()
    }

    fun dismissCandidate() {
        candidate = null
    }

    fun removePublisher(fingerprint: String) {
        publishers.remove(fingerprint)
        refresh()
    }

    companion object {
        const val MAX_CERTIFICATE_BYTES = 1_000_000L
    }
}

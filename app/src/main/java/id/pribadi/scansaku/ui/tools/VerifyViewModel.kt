package id.pribadi.scansaku.ui.tools

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.sign.CheckResult
import id.pribadi.scansaku.sign.PdfSignatureCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.cert.X509Certificate

/** Periksa tanda tangan (FR-091): reads the real bytes of the picked PDF and reports each signature. */
class VerifyViewModel(application: Application) : AndroidViewModel(application) {
    var running by mutableStateOf(false)
        private set
    var fileName by mutableStateOf("")
        private set
    var result by mutableStateOf<CheckResult?>(null)
        private set

    private fun work() = File(getApplication<Application>().cacheDir, "verify").apply { mkdirs() }

    fun check(uri: Uri, trusted: List<X509Certificate>) {
        if (running) return
        running = true
        result = null
        viewModelScope.launch {
            val app = getApplication<Application>()
            val (name, _) = app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c -> if (c.moveToFirst()) (c.getString(0) ?: "") to c.getLong(1) else null } ?: ("" to 0L)
            fileName = name.substringAfterLast('/')
            result = withContext(Dispatchers.IO) {
                val copy = File(work(), "check.pdf")
                try {
                    val stream = app.contentResolver.openInputStream(uri) ?: return@withContext CheckResult.Unreadable
                    stream.use { input -> copy.outputStream().use { id.pribadi.scansaku.importer.ItemRules.copyLimited(input, it, PdfSignatureCheck.MAX_BYTES) } }
                    PdfSignatureCheck.check(copy, trusted)
                } catch (_: IOException) {
                    CheckResult.Unreadable
                } finally {
                    copy.delete()
                }
            }
            running = false
        }
    }

    fun again() {
        result = null
        fileName = ""
    }
}

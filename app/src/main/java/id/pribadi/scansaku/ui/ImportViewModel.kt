package id.pribadi.scansaku.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.FileItemRepository
import id.pribadi.scansaku.importer.ItemImporter
import id.pribadi.scansaku.importer.FileImporter
import id.pribadi.scansaku.importer.ImportException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An import from storage in progress. */
class ImportViewModel(application: Application) : AndroidViewModel(application) {
    private val importer = FileImporter(application)
    private val itemImporter = ItemImporter(application, FileItemRepository(id.pribadi.scansaku.storage.StorageAccess(application).root))

    /** Document that gets the pages, or null for a new one. Set before opening the picker. */
    var target: String? = null

    /** The page being imported, or null when nothing is running. */
    var page by mutableStateOf<Int?>(null)
        private set

    var error by mutableStateOf<Int?>(null)
        private set

    /** [onDone] gets the new document, or null when only files were kept as they are (they show in the File tab). */
    fun import(files: List<Uri>, onDone: (Document?) -> Unit) {
        if (files.isEmpty() || page != null) return
        page = 1
        error = null
        viewModelScope.launch {
            try {
                val document = withContext(Dispatchers.IO) {
                    val kept = files.filter { itemImporter.accepts(it) }
                    kept.forEach { itemImporter.import(it) }
                    val scans = files - kept.toSet()
                    if (scans.isEmpty()) null else importer.import(scans, target) { page = it }
                }
                onDone(document)
            } catch (problem: ImportException) {
                error = problem.reason
            } catch (_: java.io.IOException) {
                error = R.string.error_import
            } catch (_: RuntimeException) {
                // An odd file must never close the app.
                error = R.string.error_import
            } finally {
                page = null
            }
        }
    }

    fun clearError() {
        error = null
    }
}

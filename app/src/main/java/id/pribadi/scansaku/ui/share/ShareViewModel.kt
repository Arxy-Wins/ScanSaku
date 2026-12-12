package id.pribadi.scansaku.ui.share

import androidx.core.content.ContextCompat
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.export.ExportDelivery
import id.pribadi.scansaku.export.ExportFile
import id.pribadi.scansaku.export.ExportFormat
import id.pribadi.scansaku.export.ExportSize
import id.pribadi.scansaku.export.ShareTarget
import id.pribadi.scansaku.export.WordContent
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.export.ShareTargets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

sealed interface ExportState {
    data object Idle : ExportState
    data class Working(val page: Int, val total: Int) : ExportState

    /** [label] is the file name, or how many images there are. */
    data class Saved(val label: String, val bytes: Long) : ExportState
    data class Send(val intent: Intent) : ExportState
    data object Failed : ExportState
}

/** What the user chose to export. */
class ExportRequest(
    val name: String,
    val format: ExportFormat,
    val size: ExportSize,
    val pages: List<Page>,
    val fileOf: (String) -> File,
    /** Text repeated across every exported page, or null for none. */
    val watermark: String? = null,
    val wordContent: WordContent = WordContent.IMAGES,
    val textOf: (Page) -> PageText? = { null },
)

class ShareViewModel(application: Application) : AndroidViewModel(application) {
    private val delivery = ExportDelivery(application)

    var state by mutableStateOf<ExportState>(ExportState.Idle)
        private set

    /** The apps that can receive what is currently chosen. */
    var targets by mutableStateOf<List<ShareTarget>>(emptyList())
        private set

    private var search: Job? = null

    fun findTargets(format: ExportFormat, pageCount: Int) {
        search?.cancel()
        targets = emptyList()
        search = viewModelScope.launch {
            targets = withContext(Dispatchers.IO) {
                ShareTargets.find(getApplication(), format.mimeType, format.isImage && pageCount > 1)
            }
        }
    }

    fun reset() {
        if (state !is ExportState.Working) state = ExportState.Idle
    }

    fun saveToDownloads(request: ExportRequest) {
        export(request) { files ->
            val bytes = delivery.saveToDownloads(files, request.format.mimeType)
            val label = files.singleOrNull()?.name ?: ContextCompat.getContextForLanguage(getApplication()).getString(
                R.string.image_count,
                files.size,
                request.format.name,
            )
            ExportState.Saved(label, bytes)
        }
    }

    /** [target] null means Android's own share menu. */
    fun send(request: ExportRequest, target: ComponentName?) {
        export(request) { files ->
            val uris = delivery.createShareFiles(files)
            ExportState.Send(ShareTargets.intent(uris, request.format.mimeType, target))
        }
    }

    private fun export(request: ExportRequest, deliver: (List<ExportFile>) -> ExportState) {
        if (state is ExportState.Working) return
        val total = request.pages.size
        state = ExportState.Working(1, total)
        viewModelScope.launch {
            state = withContext(Dispatchers.IO) {
                try {
                    val files = delivery.files(
                        request.name,
                        request.format,
                        request.size,
                        request.pages,
                        request.fileOf,
                        request.watermark,
                        request.wordContent,
                        request.textOf,
                    ) { page -> state = ExportState.Working(page, total) }
                    deliver(files)
                } catch (_: IOException) {
                    ExportState.Failed
                } catch (_: RuntimeException) {
                    ExportState.Failed
                } catch (_: OutOfMemoryError) {
                    ExportState.Failed
                }
            }
        }
    }
}

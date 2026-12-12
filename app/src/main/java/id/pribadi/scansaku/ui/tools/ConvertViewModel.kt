package id.pribadi.scansaku.ui.tools

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.convert.BatchFailure
import id.pribadi.scansaku.convert.BatchInput
import id.pribadi.scansaku.convert.BatchList
import id.pribadi.scansaku.convert.BatchProgress
import id.pribadi.scansaku.convert.BatchSummary
import id.pribadi.scansaku.convert.Converters
import id.pribadi.scansaku.convert.FailReason
import id.pribadi.scansaku.convert.ResultNamer
import id.pribadi.scansaku.convert.runBatch
import id.pribadi.scansaku.data.FileItem
import id.pribadi.scansaku.data.FileItemRepository
import id.pribadi.scansaku.export.ExportDelivery
import id.pribadi.scansaku.export.ExportFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

enum class ConvertPhase { PICK, RUNNING, DONE }

/** The shared tool flow (FR-046, FR-095): choose files, convert one by one, show what happened. */
class ConvertViewModel(application: Application) : AndroidViewModel(application) {
    private val items = FileItemRepository(application.filesDir)
    private val list = BatchList()
    private val uris = mutableMapOf<String, Uri>()
    private var job: Job? = null
    private var currentTool: Tool? = null

    init {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(application)
    }

    var rows by mutableStateOf<List<BatchInput>>(emptyList())
        private set
    var phase by mutableStateOf(ConvertPhase.PICK)
        private set
    var progress by mutableStateOf<BatchProgress?>(null)
        private set
    var summary by mutableStateOf<BatchSummary?>(null)
        private set

    /** A short-lived message for the screen: a string resource and its arguments. */
    var notice by mutableStateOf<Pair<Int, List<Any>>?>(null)

    /** Stored results of the last run, for sharing and saving. */
    private var results: List<FileItem> = emptyList()

    val conversion get() = currentTool?.let { Converters.byTool[it] }

    /** Opens [tool]; coming back to the same tool during a run or on its result keeps that state. */
    fun open(tool: Tool) {
        if (currentTool == tool && phase != ConvertPhase.PICK) return
        if (currentTool != tool) reset()
        currentTool = tool
    }

    fun reset() {
        job?.cancel()
        list.items.forEach { list.remove(it.id) }
        uris.clear()
        rows = emptyList()
        phase = ConvertPhase.PICK
        progress = null
        summary = null
        results = emptyList()
        notice = null
        format = ""
    }

    fun add(picked: List<Uri>) {
        val accepted = conversion?.accepts ?: return
        val resolver = getApplication<Application>().contentResolver
        val fresh = mutableListOf<BatchInput>()
        var wrong = 0
        for (uri in picked) {
            val (name, size) = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c -> if (c.moveToFirst()) (c.getString(0) ?: "") to c.getLong(1) else null } ?: ("" to 0L)
            if (name.substringAfterLast('.', "").lowercase() !in accepted) {
                wrong++
                continue
            }
            val id = uri.toString()
            uris[id] = uri
            fresh += BatchInput(id, name, size)
        }
        val refused = list.add(fresh)
        rows = list.items
        notice = when {
            refused > 0 -> id.pribadi.scansaku.R.string.convert_limit to emptyList()
            wrong > 0 -> id.pribadi.scansaku.R.string.convert_wrong_type to listOf(wrong)
            else -> null
        }
    }

    fun move(id: String, delta: Int) {
        list.move(id, delta)
        rows = list.items
    }

    /** The result format picked by the user, if any; see [chosenFormat] for what is really used. */
    var format by mutableStateOf("")

    /**
     * The formats offered for the files now in the list: for one file every format but its own (FR-084), for
     * several all of them (a file already in the target format is skipped and mentioned in the result).
     */
    val formatsShown: List<String>
        get() {
            val all = conversion?.formats ?: return emptyList()
            val only = rows.singleOrNull()?.name?.substringAfterLast('.', "")?.let(id.pribadi.scansaku.convert.ImageConvert::kind)
            return if (all.size > 1 && only != null) all.filter { it != only } else all
        }

    /** Formats this phone cannot make, shown disabled. */
    val unavailableFormats: Set<String> get() = conversion?.unavailable?.invoke() ?: emptySet()

    val chosenFormat: String
        get() {
            val usable = formatsShown.filter { it !in unavailableFormats }
            return format.takeIf { it in usable } ?: usable.firstOrNull() ?: conversion?.outputExtension.orEmpty()
        }

    fun remove(id: String) {
        list.remove(id)
        uris.remove(id)
        rows = list.items
    }

    val totalBytes get() = list.totalBytes

    /** [resultName] is used for one file, and always for a merged result; otherwise every result keeps its input's name. */
    fun start(resultName: String) {
        val conversion = conversion ?: return
        if (phase == ConvertPhase.RUNNING || rows.size < conversion.minFiles) return
        val merge = conversion.merge
        val all = list.items
        // A merged result is one job for the whole list.
        val inputs = if (merge != null) listOf(BatchInput("merged", resultName.trim(), list.totalBytes)) else all
        val single = inputs.size == 1
        val format = chosenFormat
        phase = ConvertPhase.RUNNING
        job = viewModelScope.launch {
            val app = getApplication<Application>()
            val namer = ResultNamer(format, items.list().map { it.fileName })
            val stored = mutableListOf<FileItem>()
            val outcome = runBatch(inputs, onProgress = { progress = it }) { input ->
                withContext(Dispatchers.IO) {
                    val work = File(app.cacheDir, "convert").apply { mkdirs() }
                    val sources = mutableListOf<File>()
                    val outDir = File(work, "out-${System.nanoTime()}").apply { mkdirs() }
                    try {
                        val picked = if (merge != null) all else listOf(input)
                        for (file in picked) {
                            if (file.size > MAX_INPUT_BYTES) throw BatchFailure(FailReason.TOO_BIG)
                            val source = File(work, "in-${System.nanoTime()}.${file.name.substringAfterLast('.', "tmp")}")
                            sources += source
                            val uri = uris[file.id] ?: throw IOException("Gone")
                            app.contentResolver.openInputStream(uri)?.use { s -> source.outputStream().use { s.copyTo(it) } }
                                ?: throw IOException("Cannot open")
                        }
                        val stem = if ((single || merge != null) && resultName.isNotBlank()) resultName.trim() else input.name.substringBeforeLast('.', input.name)
                        val converted = if (merge != null) listOf(merge.convert(sources, stem, outDir))
                        else conversion.make(format).convert(sources.single(), stem, outDir)
                        converted.map { done ->
                            val full = namer.next(done.name + "." + done.extension)
                            val name = full.removeSuffix("." + done.extension)
                            val item = items.create(name, done.extension, null) { done.file.copyTo(it, overwrite = true) }
                            stored += item
                            item.fileName
                        }
                    } finally {
                        sources.forEach { it.delete() }
                        outDir.deleteRecursively()
                    }
                }
            }
            results = stored
            summary = outcome
            progress = null
            phase = ConvertPhase.DONE
        }
    }

    fun cancel() {
        job?.cancel()
    }

    private fun exportFiles(): List<ExportFile> = results.map { item ->
        ExportFile(item.fileName) { out -> items.content(item.id).inputStream().use { it.copyTo(out) } }
    }

    fun mimeType(): String = when (chosenFormat) {
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        "csv" -> "text/csv"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "md" -> "text/markdown"
        "pdf" -> "application/pdf"
        else -> "application/octet-stream"
    }

    /** Temporary copies other apps may read, for the share menu; null when nothing was saved. */
    suspend fun shareUris(): List<Uri>? {
        if (results.isEmpty()) return null
        return withContext(Dispatchers.IO) {
            ExportDelivery(getApplication()).createShareFiles(exportFiles())
        }
    }

    fun saveToDownloads() {
        if (results.isEmpty()) return
        viewModelScope.launch {
            notice = try {
                withContext(Dispatchers.IO) { ExportDelivery(getApplication()).saveToDownloads(exportFiles(), mimeType()) }
                id.pribadi.scansaku.R.string.convert_saved_download to listOf(results.size)
            } catch (_: IOException) {
                id.pribadi.scansaku.R.string.convert_no_save to emptyList()
            }
        }
    }

    private companion object {
        const val MAX_INPUT_BYTES = 100L * 1024 * 1024
    }
}

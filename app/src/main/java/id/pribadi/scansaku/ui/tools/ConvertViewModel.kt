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
    private val items = FileItemRepository(id.pribadi.scansaku.storage.StorageAccess(application).root)
    private val list = BatchList()
    private val uris = mutableMapOf<String, Uri>()
    private var job: Job? = null
    // Compose state: the screen reads `conversion`, which depends on it, and must redraw when the tool is set.
    private var currentTool by mutableStateOf<Tool?>(null)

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

    /** Pisah PDF: the chosen file's page count, the pages ticked (1-based), and whether it is digitally signed. */
    var pageCount by mutableStateOf(0)
        private set
    var selectedPages by mutableStateOf<Set<Int>>(emptySet())
        private set
    var signed by mutableStateOf(false)
        private set
    var thumbs by mutableStateOf<id.pribadi.scansaku.convert.PageThumbs?>(null)
        private set

    /** Gabung PDF: page count of each listed PDF and which of them are digitally signed (FR-090). */
    var pagesOf by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var signedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    private fun inspect(fresh: List<BatchInput>) {
        // Gabung PDF and Kecilkan file both rewrite PDFs, which would drop a digital signature (FR-090).
        if ((currentTool != Tool.MERGE_PDF && currentTool != Tool.SHRINK_FILE) || fresh.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            for (input in fresh) {
                val uri = uris[input.id] ?: continue
                if (!input.name.endsWith(".pdf", ignoreCase = true)) continue
                val found = withContext(Dispatchers.IO) {
                    val tmp = File(app.cacheDir, "convert/inspect-${System.nanoTime()}.pdf").apply { parentFile?.mkdirs() }
                    try {
                        if (input.size > MAX_INPUT_BYTES) return@withContext null
                        app.contentResolver.openInputStream(uri)?.use { s -> tmp.outputStream().use { s.copyTo(it) } }
                        id.pribadi.scansaku.convert.PdfTools.pageCount(tmp) to id.pribadi.scansaku.convert.PdfTools.isSigned(tmp)
                    } catch (_: Exception) {
                        null
                    } finally {
                        tmp.delete()
                    }
                } ?: continue
                pagesOf = pagesOf + (input.id to found.first)
                if (found.second) signedIds = signedIds + input.id
            }
        }
    }

    /** True when the listed PDFs include one with a digital signature that merging would remove. */
    val anySigned: Boolean get() = rows.any { it.id in signedIds }

    /** Tanda tangan gambar: which step, the chosen page (1-based), and the page as the signature screen sees it. */
    enum class SignStep { PICK_PAGE, SIGNING, NAME }

    var signStep by mutableStateOf(SignStep.PICK_PAGE)
        private set
    /** Tanda tangan digital: whether a signature picture is placed first (null until chosen), and what stopped the signing. */
    var withImage by mutableStateOf<Boolean?>(null)
        private set
    var signProblem by mutableStateOf<id.pribadi.scansaku.sign.SignProblem?>(null)
    var digitalSigner by mutableStateOf("")
        private set

    fun chooseImage() {
        withImage = true
        signStep = SignStep.PICK_PAGE
    }

    fun skipImage() {
        withImage = false
        signPage = null
        signStep = SignStep.NAME
    }

    var signPageNo by mutableStateOf<Int?>(null)
    var signPage by mutableStateOf<id.pribadi.scansaku.data.Page?>(null)
        private set

    private fun signDir() = File(getApplication<Application>().cacheDir, "convert/sign")

    fun signFile(name: String) = File(signDir(), name)

    /** Draws the chosen page into a picture and opens the signature screen on it. */
    fun beginSigning() {
        val number = signPageNo ?: return
        viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    signDir().deleteRecursively()
                    signDir().mkdirs()
                    val side = id.pribadi.scansaku.data.Side(
                        java.util.UUID.randomUUID().toString(),
                        listOf(
                            id.pribadi.scansaku.data.Point(0f, 0f), id.pribadi.scansaku.data.Point(1f, 0f),
                            id.pribadi.scansaku.data.Point(1f, 1f), id.pribadi.scansaku.data.Point(0f, 1f),
                        ),
                    )
                    id.pribadi.scansaku.convert.PdfSign.renderPage(splitCopy(), number - 1, signFile(side.fileName))
                    id.pribadi.scansaku.data.Page(java.util.UUID.randomUUID().toString(), listOf(side))
                }
                signPage = page
                signStep = SignStep.SIGNING
            } catch (e: IOException) {
                notice = id.pribadi.scansaku.R.string.fail_unreadable to emptyList()
            }
        }
    }

    fun signed(page: id.pribadi.scansaku.data.Page) {
        signPage = page
        signStep = SignStep.NAME
    }

    fun backToPagePick() {
        // Without a picture there is no page to choose: go back to the choice of how it looks.
        if (withImage == false) withImage = null
        signStep = SignStep.PICK_PAGE
    }

    private fun splitCopy() = File(getApplication<Application>().cacheDir, "convert/split-view.pdf")

    /** Pisah PDF takes one PDF; this replaces any earlier choice and reads its pages. */
    fun pickSplit(uri: Uri) {
        val app = getApplication<Application>()
        val resolver = app.contentResolver
        val (name, size) = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c -> if (c.moveToFirst()) (c.getString(0) ?: "") to c.getLong(1) else null } ?: ("" to 0L)
        if (name.substringAfterLast('.', "").lowercase() != "pdf") {
            notice = id.pribadi.scansaku.R.string.convert_wrong_type to listOf(1)
            return
        }
        viewModelScope.launch {
            notice = try {
                withContext(Dispatchers.IO) {
                    if (size > MAX_INPUT_BYTES) throw BatchFailure(FailReason.TOO_BIG)
                    val copy = splitCopy().apply { parentFile?.mkdirs() }
                    resolver.openInputStream(uri)?.use { s -> copy.outputStream().use { s.copyTo(it) } } ?: throw IOException("Cannot open")
                    val count = id.pribadi.scansaku.convert.PdfTools.pageCount(copy)
                    val isSigned = id.pribadi.scansaku.convert.PdfTools.isSigned(copy)
                    val view = id.pribadi.scansaku.convert.PageThumbs(copy)
                    withContext(Dispatchers.Main) {
                        thumbs?.close()
                        thumbs = view
                        pageCount = count
                        signed = isSigned
                        selectedPages = emptySet()
                    }
                }
                list.items.forEach { list.remove(it.id) }
                uris.clear()
                val id = uri.toString()
                uris[id] = uri
                list.add(listOf(BatchInput(id, name, size)))
                rows = list.items
                null
            } catch (e: BatchFailure) {
                reasonRes(e.reason) to emptyList()
            } catch (e: IOException) {
                id.pribadi.scansaku.R.string.fail_unreadable to emptyList()
            }
        }
    }

    fun togglePage(page: Int) {
        selectedPages = if (page in selectedPages) selectedPages - page else selectedPages + page
    }

    fun selectAllPages() {
        selectedPages = (1..pageCount).toSet()
    }

    fun clearPages() {
        selectedPages = emptySet()
    }

    private fun reasonRes(reason: FailReason) = when (reason) {
        FailReason.DAMAGED -> id.pribadi.scansaku.R.string.fail_damaged
        FailReason.PASSWORD -> id.pribadi.scansaku.R.string.fail_password
        FailReason.UNREADABLE -> id.pribadi.scansaku.R.string.fail_unreadable
        FailReason.TOO_BIG -> id.pribadi.scansaku.R.string.fail_too_big
        FailReason.OTHER -> id.pribadi.scansaku.R.string.fail_other
    }

    /** A short-lived message for the screen: a string resource and its arguments. */
    var notice by mutableStateOf<Pair<Int, List<Any>>?>(null)

    /** Result size per input id, for "Sebelum" and "Sesudah" (Kecilkan). */
    var afterSizes by mutableStateOf<Map<String, Long>>(emptyMap())
        private set

    /** Stored results of the last run, for sharing and saving. */
    private var results: List<FileItem> = emptyList()

    /** Whether the model has been pointed at [tool], so the screen does not show what an earlier tool left behind. */
    fun isFor(tool: Tool) = currentTool == tool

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
        forgetUndo()
        rows = emptyList()
        phase = ConvertPhase.PICK
        progress = null
        summary = null
        results = emptyList()
        afterSizes = emptyMap()
        notice = null
        format = ""
        pagesOf = emptyMap()
        signedIds = emptySet()
        signDir().deleteRecursively()
        signStep = SignStep.PICK_PAGE
        signPageNo = null
        signPage = null
        withImage = null
        signProblem = null
        thumbs?.close()
        thumbs = null
        pageCount = 0
        signed = false
        selectedPages = emptySet()
        splitCopy().delete()
    }

    fun add(picked: List<Uri>) {
        val accepted = conversion?.accepts ?: return
        val resolver = getApplication<Application>().contentResolver
        val fresh = mutableListOf<BatchInput>()
        var wrong = 0
        var old = 0
        for (uri in picked) {
            val (name, size) = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { c -> if (c.moveToFirst()) (c.getString(0) ?: "") to c.getLong(1) else null } ?: ("" to 0L)
            val extension = name.substringAfterLast('.', "").lowercase()
            if (extension !in accepted) {
                // An older Office format whose newer one the tool takes: say how to get it instead of just skipping.
                if (OLD_FORMATS[extension]?.let { it in accepted } == true) old++ else wrong++
                continue
            }
            val id = uri.toString()
            uris[id] = uri
            fresh += BatchInput(id, name, size)
        }
        val before = list.items.map { it.id }.toSet()
        val refused = list.add(fresh)
        rows = list.items
        inspect(rows.filter { it.id !in before })
        notice = when {
            refused > 0 -> id.pribadi.scansaku.R.string.convert_limit to emptyList()
            old > 0 -> id.pribadi.scansaku.R.string.convert_old_format to emptyList()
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

    private var removed: Triple<Int, BatchInput, Uri?>? = null

    /** The name of the file just taken off the list while it can still be undone; the screen offers "Urungkan" for it. */
    var undoOffer by mutableStateOf<String?>(null)
        private set

    fun remove(id: String) {
        val item = list.items.find { it.id == id }
        val at = list.remove(id)
        val uri = uris.remove(id)
        rows = list.items
        if (item != null && at >= 0) {
            removed = Triple(at, item, uri)
            undoOffer = item.name
        }
    }

    /** Brings the last removed file back where it was. */
    fun undoRemove() {
        val (at, item, uri) = removed ?: return
        removed = null
        undoOffer = null
        if (list.insert(at, item)) {
            if (uri != null) uris[item.id] = uri
            rows = list.items
        }
    }

    /** The offer is over (the message went away); the file stays removed. */
    fun forgetUndo() {
        removed = null
        undoOffer = null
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
        val pages = selectedPages
        val signedPageNo = signPageNo
        val signed = signPage?.signatures.orEmpty()
        val digital = currentTool == Tool.SIGN_DIGITAL
        val placeImage = withImage == true
        var key: id.pribadi.scansaku.sign.SigningKey? = null
        if (digital) {
            // Check the key now, while the screen lock confirmation is fresh, so a problem shows before any work (FR-087).
            val certificates = id.pribadi.scansaku.sign.CertificateStore(getApplication())
            try {
                key = certificates.signingKey().also { it.newSignature() }
                digitalSigner = certificates.active()?.owner.orEmpty()
                signProblem = null
            } catch (error: id.pribadi.scansaku.sign.SignException) {
                signProblem = error.problem
                return
            }
        }
        phase = ConvertPhase.RUNNING
        job = viewModelScope.launch {
            val app = getApplication<Application>()
            val taken = items.list().map { it.fileName }
            val namers = mutableMapOf<String, ResultNamer>()
            val stored = mutableListOf<FileItem>()
            val after = mutableMapOf<String, Long>()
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
                        val stem = if ((single || merge != null) && resultName.isNotBlank()) resultName.trim() else input.name.substringBeforeLast('.', input.name) + conversion.nameSuffix
                        val converted = if (merge != null) listOf(merge.convert(sources, stem, outDir))
                        else if (digital) {
                            val flat = File(outDir, "flat.pdf")
                            if (placeImage) id.pribadi.scansaku.convert.PdfSign.apply(sources.single(), (signedPageNo ?: 1) - 1, signed, ::signFile, flat)
                            else sources.single().copyTo(flat, overwrite = true)
                            val out = File(outDir, "digital.pdf")
                            id.pribadi.scansaku.sign.PdfSigning.sign(flat, out, key!!, digitalSigner)
                            flat.delete()
                            listOf(id.pribadi.scansaku.convert.ConvertedFile(stem, "pdf", out))
                        } else if (currentTool == Tool.SIGN_IMAGE) {
                            val out = File(outDir, "signed.pdf")
                            id.pribadi.scansaku.convert.PdfSign.apply(sources.single(), (signedPageNo ?: 1) - 1, signed, ::signFile, out)
                            listOf(id.pribadi.scansaku.convert.ConvertedFile(stem, "pdf", out))
                        } else if (currentTool == Tool.SPLIT_PDF) listOf(id.pribadi.scansaku.convert.PdfTools.split(sources.single(), pages, stem, outDir))
                        else conversion.make(format).convert(sources.single(), stem, outDir)
                        converted.map { done ->
                            val full = namers.getOrPut(done.extension) { ResultNamer(done.extension, taken) }.next(done.name + "." + done.extension)
                            val name = full.removeSuffix("." + done.extension)
                            val item = items.create(name, done.extension, null) { done.file.copyTo(it, overwrite = true) }
                            stored += item
                            after[input.id] = (after[input.id] ?: 0L) + items.content(item.id).length()
                            item.fileName
                        }
                    } finally {
                        sources.forEach { it.delete() }
                        outDir.deleteRecursively()
                    }
                }
            }
            results = stored
            afterSizes = after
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

    fun mimeType(): String {
        val kinds = results.map { it.extension }.distinct()
        return if (kinds.size == 1) mimeOf(kinds.single()) else "*/*"
    }

    private fun mimeOf(extension: String) = when (extension) {
        "jpg" -> "image/jpeg"
        "png" -> "image/png"
        "csv" -> "text/csv"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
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
        val OLD_FORMATS = mapOf("doc" to "docx", "ppt" to "pptx", "xls" to "xlsx")
        const val MAX_INPUT_BYTES = 100L * 1024 * 1024
    }
}

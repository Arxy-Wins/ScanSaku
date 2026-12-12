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
import id.pribadi.scansaku.data.DocumentRepository
import id.pribadi.scansaku.data.CameraMode
import id.pribadi.scansaku.data.Draft
import id.pribadi.scansaku.data.DraftStore
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import id.pribadi.scansaku.data.addCardSide
import id.pribadi.scansaku.data.card
import id.pribadi.scansaku.data.removeCardSide
import id.pribadi.scansaku.detect.EdgeDetector
import id.pribadi.scansaku.detect.Quad
import id.pribadi.scansaku.importer.GalleryImporter
import id.pribadi.scansaku.importer.ImportException
import id.pribadi.scansaku.render.ImageFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * The scan in progress, shared by the camera and corner screens.
 * Every change is written to the draft at once, so closing the app loses nothing.
 */
class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val drafts = DraftStore(application.filesDir)
    private val documents = DocumentRepository(id.pribadi.scansaku.storage.StorageAccess(application).root)
    private val gallery = GalleryImporter(application)

    var draft by mutableStateOf(drafts.read()?.takeIf { it.pages.isNotEmpty() })
        private set

    var mode by mutableStateOf(draft?.mode ?: CameraMode.SINGLE)

    /** True while a photo is being processed. */
    var busy by mutableStateOf(false)
        private set

    /** String resource of the last problem, until [clearError]. */
    var error by mutableStateOf<Int?>(null)
        private set

    /** Document the next new draft adds pages to, or null for a new document. */
    private var target: String? = null

    /** Document the current draft adds pages to. */
    val draftTarget: String? get() = draft?.targetDocumentId

    /** Document the pages being collected now belong to, or null for a new one. */
    val currentTarget: String? get() = if (draft != null) draftTarget else target

    /** Number of the gallery photo being imported, or null. */
    var importing by mutableStateOf<Int?>(null)
        private set

    /** String resource telling why a gallery photo was not imported. */
    var importError by mutableStateOf<Int?>(null)
        private set

    fun clearImportError() {
        importError = null
    }

    /** Call before opening the camera for a fresh scan. Does not touch an existing draft. */
    fun startFor(documentId: String?) {
        target = documentId
        // Card mode may be left over from a camera visit that ended in a file import.
        if (draft == null && mode == CameraMode.KTP) mode = CameraMode.SINGLE
    }

    /** Position of the page being photographed again, if any. */
    private var retakeIndex: Int? = null
    val isRetaking: Boolean get() = retakeIndex != null

    /** The next photo goes at the end, even if a retake was started and left unfinished. */
    fun addMore() {
        retakeIndex = null
    }

    val pageCount: Int get() = draft?.pages?.size ?: 0

    /** Photos taken so far. A card is one page but two photos. */
    val photoCount: Int get() = draft?.pages?.sumOf { it.sides.size } ?: 0

    /** The photo to open the corner check on: the retaken one, otherwise the first. */
    var pageToCheck = 0
        private set

    /** In card mode: the side photographed last, so it is the one shown for checking. */
    var lastSide = (draft?.card?.sides?.size ?: 1) - 1
        private set

    /** In card mode: whether the next photo is the back of the card. */
    val nextIsBack: Boolean
        get() {
            val card = draft?.card ?: return false
            return retakeIndex?.let { it == 1 } ?: card.sides.isNotEmpty()
        }

    fun imageFile(side: Side): File = drafts.imageFile(side)

    fun clearError() {
        error = null
    }

    fun showError(message: Int) {
        error = message
    }

    /** Stores the captured photo, finds the paper in it, and adds it to the draft. */
    fun addPhoto(captured: File, onAdded: () -> Unit) {
        busy = true
        viewModelScope.launch {
            val side = try {
                withContext(Dispatchers.IO) { readSide(captured) }
            } catch (_: IOException) {
                null
            } finally {
                captured.delete()
            }

            if (side != null && insert(side)) onAdded() else error = R.string.error_save
            busy = false
        }
    }

    /** Adds photos chosen in the gallery, each with its paper found like a camera photo. */
    fun importPhotos(photos: List<Uri>, onAdded: () -> Unit) {
        if (photos.isEmpty() || busy) return
        busy = true
        importError = null
        // A card takes only as many photos as it is missing sides; one more replaces the back.
        val chosen = if (mode == CameraMode.KTP) {
            photos.take(maxOf(1, 2 - (draft?.card?.sides?.size ?: 0)))
        } else {
            if (photos.size > 1) mode = CameraMode.MULTI
            photos
        }
        viewModelScope.launch {
            var added = 0
            chosen.forEachIndexed { index, uri ->
                importing = index + 1
                val copy = File(getApplication<Application>().cacheDir, "import-photo")
                try {
                    val side = withContext(Dispatchers.IO) {
                        gallery.copy(uri, copy)
                        GalleryImporter.checkImage(copy)
                        readSide(copy)
                    }
                    if (insert(side)) added++ else importError = R.string.error_save
                } catch (problem: ImportException) {
                    importError = problem.reason
                } catch (_: IOException) {
                    importError = R.string.error_image
                } catch (_: RuntimeException) {
                    // An odd file must never close the app.
                    importError = R.string.error_image
                } finally {
                    copy.delete()
                }
            }
            importing = null
            busy = false
            if (added > 0) onAdded()
        }
    }

    /** Stores the photo in the draft folder and finds the paper in it. */
    private fun readSide(photo: File): Side {
        val side = Side(UUID.randomUUID().toString(), Quad.DEFAULT)
        val stored = drafts.imageFile(side)
        ImageFiles.saveUpright(photo, stored)
        return side.copy(corners = findCorners(stored))
    }

    /** Detection is a convenience: if it fails the user can still drag the corners. */
    private fun findCorners(photo: File): List<Point> =
        try {
            val bitmap = ImageFiles.load(photo, DETECTION_SIZE)
            try {
                EdgeDetector.detect(bitmap, isCard = mode == CameraMode.KTP)
            } finally {
                bitmap.recycle()
            }
        } catch (_: RuntimeException) {
            Quad.DEFAULT
        }

    private fun insert(side: Side): Boolean {
        val current = (draft ?: Draft(mode, targetDocumentId = target)).copy(mode = mode)
        val retaken = retakeIndex?.coerceIn(0, current.pages.size)
        val updated = if (mode == CameraMode.KTP) {
            current.addCardSide(side, retakeIndex, UUID.randomUUID().toString())
        } else {
            val position = (retakeIndex ?: current.pages.size).coerceIn(0, current.pages.size)
            val page = Page(UUID.randomUUID().toString(), listOf(side), orientationChecked = false)
            current.copy(pages = current.pages.toMutableList().also { it.add(position, page) })
        }
        val saved = store(updated)
        if (saved) {
            updated.card?.let { card -> lastSide = card.sides.indexOfFirst { it.id == side.id } }
            pageToCheck = retaken ?: 0
            retakeIndex = null
            // A replaced side leaves its photo behind.
            val kept = updated.pages.flatMap { it.fileNames }.toSet()
            current.pages.flatMap { it.fileNames }.filter { it !in kept }.forEach { drafts.file(it).delete() }
        }
        return saved
    }

    fun setCorners(sideId: String, corners: List<Point>) {
        val current = draft ?: return
        val pages = current.pages.map { page ->
            page.copy(sides = page.sides.map { if (it.id == sideId) it.copy(corners = corners) else it })
        }
        if (!store(current.copy(pages = pages))) error = R.string.error_save
    }

    /**
     * Removes the photo so the next one takes its place. [index] counts pages,
     * or the sides of a card.
     */
    fun retake(index: Int) {
        val current = draft ?: return
        val card = current.card
        val removed: List<String>
        val remaining: Draft
        if (card != null) {
            removed = listOf(card.sides.getOrNull(index)?.fileName ?: return)
            remaining = current.removeCardSide(index)
        } else {
            val page = current.pages.getOrNull(index) ?: return
            removed = page.fileNames
            remaining = current.copy(pages = current.pages - page)
        }
        if (store(remaining)) {
            removed.forEach { drafts.file(it).delete() }
            retakeIndex = index
        } else {
            error = R.string.error_save
        }
    }

    /** A file of the unsaved scan, such as a photo or a signature. */
    fun file(name: String): File = drafts.file(name)

    fun updatePages(edited: List<Page>) {
        val current = draft ?: return
        val byId = edited.associateBy { it.id }
        val pages = current.pages.map { byId[it.id] ?: it }
        if (!store(current.copy(pages = pages))) {
            error = R.string.error_save
            return
        }
        // A signature that was replaced or removed.
        val used = pages.flatMap { it.fileNames }.toSet()
        current.pages.flatMap { it.fileNames }.filter { it !in used }.forEach { drafts.file(it).delete() }
    }

    /** "Selesai": turns the draft into a saved document. The draft stays if saving fails. */
    fun save(onSaved: (Document) -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            val saved = try {
                withContext(Dispatchers.IO) { documents.saveDraft(drafts) }
            } catch (_: IOException) {
                null
            }
            busy = false
            if (saved == null) {
                error = R.string.error_save
            } else {
                forgetDraft()
                onSaved(saved)
            }
        }
    }

    fun discard() {
        drafts.discard()
        forgetDraft()
    }

    private fun forgetDraft() {
        draft = null
        retakeIndex = null
        pageToCheck = 0
        target = null
        // Card mode is chosen each time, so a later gallery import is not read as a card.
        if (mode == CameraMode.KTP) mode = CameraMode.SINGLE
    }

    private fun store(updated: Draft): Boolean =
        try {
            drafts.save(updated)
            draft = updated
            true
        } catch (_: IOException) {
            false
        }

    private companion object {
        const val DETECTION_SIZE = 1000
    }
}

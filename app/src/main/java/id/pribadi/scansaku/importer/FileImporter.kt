package id.pribadi.scansaku.importer

import android.content.Context
import android.net.Uri
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.CameraMode
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.DocumentRepository
import id.pribadi.scansaku.data.Draft
import id.pribadi.scansaku.data.DraftStore
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import id.pribadi.scansaku.render.ImageFiles
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Turns pictures and PDFs from the phone's storage straight into a document, uncropped.
 * Everything is prepared aside first: if any file fails, no document is created or changed.
 */
class FileImporter(private val context: Context) {
    /** [targetDocumentId] adds the pages to that document, null makes a new one. */
    fun import(files: List<Uri>, targetDocumentId: String?, onPage: (Int) -> Unit): Document {
        // Separate from the camera's draft, so unsaved photos are left alone.
        val workspace = File(context.cacheDir, "import")
        workspace.deleteRecursively()
        val drafts = DraftStore(workspace)
        try {
            var count = 0
            val pages = files.flatMap { uri ->
                workspace.mkdirs()
                val copy = File(workspace, "source")
                GalleryImporter(context).copy(uri, copy)
                if (ImportLimits.isPdf(readStart(copy))) {
                    PdfImporter.import(copy, drafts) { onPage(++count) }
                } else {
                    onPage(++count)
                    GalleryImporter.checkImage(copy)
                    val (page, side) = wholePage()
                    saveImage(copy, drafts.imageFile(side))
                    listOf(page)
                }
            }
            drafts.save(Draft(CameraMode.MULTI, pages, targetDocumentId))
            return DocumentRepository(id.pribadi.scansaku.storage.StorageAccess(context).root).saveDraft(drafts)
        } catch (_: IOException) {
            throw ImportException(R.string.error_import)
        } finally {
            workspace.deleteRecursively()
        }
    }

    private fun saveImage(source: File, target: File) {
        try {
            ImageFiles.saveUpright(source, target)
        } catch (_: IOException) {
            throw ImportException(R.string.error_image)
        }
    }

    private fun readStart(file: File): ByteArray =
        file.inputStream().use { input ->
            val start = ByteArray(5)
            val read = input.read(start)
            start.copyOf(maxOf(0, read))
        }

    companion object {
        private val WHOLE_IMAGE = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))

        /** A new page showing all of its picture. The corners can still be changed later. */
        fun wholePage(): Pair<Page, Side> {
            val side = Side(UUID.randomUUID().toString(), WHOLE_IMAGE)
            return Page(UUID.randomUUID().toString(), listOf(side), orientationChecked = false) to side
        }
    }
}

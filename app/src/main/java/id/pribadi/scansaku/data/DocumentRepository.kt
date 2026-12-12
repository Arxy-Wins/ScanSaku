package id.pribadi.scansaku.data

import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Saved documents, one folder each under `files/documents/`.
 * Folder names are generated ids, never the name the user typed.
 */
class DocumentRepository(
    filesDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
    private val timeZone: TimeZone = TimeZone.getDefault(),
    /** Cached thumbnails, one folder per document. Cleared when something is deleted. */
    private val thumbnails: File? = null,
    private val copy: (File, File) -> Unit = ::copyFile,
    /** Recognised text goes away with its page or document. */
    private val texts: id.pribadi.scansaku.ocr.PageTextStore? = null,
) {
    private val root = File(filesDir, "documents")

    /** Most recently changed first. Documents that cannot be read are left out. */
    fun list(): List<Document> =
        root.listFiles().orEmpty()
            .filter { it.isDirectory && isId(it.name) }
            .mapNotNull { get(it.name) }
            .sortedByDescending { it.updatedAt }

    fun get(id: String): Document? {
        if (!isId(id)) return null
        val metadata = file(id, METADATA)
        // The shared folder can be changed by other apps, so the file is checked before it is read (security.md rule 15).
        if (!metadata.isFile || metadata.length() > MAX_METADATA_BYTES) return null
        return try {
            storageJson.decodeFromString<Document>(metadata.readText()).takeIf { it.id == id }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun file(documentId: String, fileName: String): File = File(File(root, documentId), fileName)

    fun save(document: Document) {
        file(document.id, METADATA).writeAtomically(storageJson.encodeToString(document))
    }

    fun rename(id: String, name: String): Document =
        change(id) { it.copy(name = name.trim(), nameIsDefault = false) }

    /**
     * Gives a document with an automatic name the [title] read from its first page. A name the user
     * chose is never replaced. The document keeps its place in "Terbaru". Returns null when nothing changed.
     */
    fun nameFromTitle(id: String, title: String): Document? {
        val document = get(id)?.takeIf { it.nameIsDefault && title.isNotBlank() } ?: return null
        return document.copy(name = title.trim(), nameIsDefault = false).also(::save)
    }

    fun reorder(id: String, pageIds: List<String>): Document =
        change(id) { document ->
            val byId = document.pages.associateBy { it.id }
            require(pageIds.size == byId.size && pageIds.toSet() == byId.keys) {
                "The new order must contain the same pages"
            }
            document.copy(pages = pageIds.map(byId::getValue))
        }

    /** Puts documents into a folder, or out of any folder. Their place in "Terbaru" stays. */
    fun setFolder(ids: Set<String>, folderId: String?) {
        ids.mapNotNull(::get).forEach { save(it.copy(folderId = folderId)) }
    }

    /** Saves edited pages. A signature that was replaced or removed is deleted. */
    fun updatePages(id: String, edited: List<Page>): Document {
        val byId = edited.associateBy { it.id }
        val unused = mutableListOf<String>()
        val updated = change(id) { document ->
            document.copy(
                pages = document.pages.map { old ->
                    val new = byId[old.id] ?: return@map old
                    unused += old.fileNames - new.fileNames.toSet()
                    new
                },
            )
        }
        unused.forEach { file(id, it).delete() }
        return updated
    }

    /**
     * A new document holding copies of the pages of [ids], in that order, in the folder of the
     * first one. The originals stay as they are. On failure nothing is left behind.
     */
    fun merge(ids: List<String>, name: String): Document {
        require(ids.size >= 2 && ids.toSet().size == ids.size) { "Merging needs different documents" }
        val sources = ids.map { get(it) ?: throw IOException("The document no longer exists") }
        val id = UUID.randomUUID().toString()
        val directory = File(root, id)
        try {
            if (!directory.mkdirs()) throw IOException("Cannot create the document folder")
            fun bring(source: Document, from: String, to: String) =
                copy(file(source.id, from), File(directory, to))
            // Everything gets a new name, so a document can be merged with a copy of itself.
            val pages = sources.flatMap { source ->
                source.pages.map { page ->
                    val sides = page.sides.map { side ->
                        side.copy(id = UUID.randomUUID().toString())
                            .also { bring(source, side.fileName, it.fileName) }
                    }
                    val signatures = page.signatures.map { old ->
                        val fileName = "${UUID.randomUUID()}.${old.fileName.substringAfterLast('.')}"
                        bring(source, old.fileName, fileName)
                        old.copy(fileName = fileName)
                    }
                    page.copy(id = UUID.randomUUID().toString(), sides = sides).withSignatures(signatures)
                }
            }
            val now = clock()
            val merged = Document(id, name.trim(), now, now, pages, sources.first().folderId)
            // Written last: without it the folder does not count as a document.
            save(merged)
            return merged
        } catch (error: Throwable) {
            directory.deleteRecursively()
            throw error
        }
    }

    /** At least one page must remain. To remove the last one, use [delete]. */
    fun deletePages(id: String, pageIds: Set<String>): Document {
        val removed = mutableListOf<Page>()
        val updated = change(id) { document ->
            removed += document.pages.filter { it.id in pageIds }
            document.copy(pages = document.pages.filter { it.id !in pageIds })
        }
        // Files go only after the metadata no longer mentions them.
        removed.flatMap { it.fileNames }.forEach { file(id, it).delete() }
        removed.forEach { texts?.delete(id, it.id) }
        clearThumbnails(id)
        return updated
    }

    /** Removes the document with its photos, signatures, and thumbnails. */
    fun delete(id: String) {
        // Metadata first: if the rest fails, the document is already gone from the list.
        val metadata = file(id, METADATA)
        if (metadata.exists() && !metadata.delete()) throw IOException("Cannot delete the document")
        File(root, id).deleteRecursively()
        texts?.deleteDocument(id)
        clearThumbnails(id)
    }

    private fun change(id: String, edit: (Document) -> Document): Document {
        val document = get(id) ?: throw IOException("The document no longer exists")
        val updated = edit(document).copy(updatedAt = clock())
        save(updated)
        return updated
    }

    private fun clearThumbnails(documentId: String) {
        thumbnails?.let { File(it, documentId).deleteRecursively() }
    }

    /**
     * Turns the draft into a new document, or adds its pages to the draft's target.
     * The draft is removed only after everything is written. On failure nothing changes.
     */
    fun saveDraft(drafts: DraftStore): Document {
        val draft = checkNotNull(drafts.read()) { "No draft to save" }
        check(draft.pages.isNotEmpty()) { "The draft has no pages" }
        check(draft.pages.all { it.isComplete }) { "A page is still missing a side" }

        val target = draft.targetDocumentId?.let(::get)
        val id = target?.id ?: UUID.randomUUID().toString()
        val directory = File(root, id)
        // Pages already there were saved by an earlier run that stopped before removing the draft.
        val existing = target?.pages.orEmpty()
        val added = draft.pages.filter { page -> existing.none { it.id == page.id } }
        val copied = mutableListOf<File>()

        val document: Document
        try {
            if (!directory.isDirectory && !directory.mkdirs()) {
                throw IOException("Cannot create the document folder")
            }
            // Photos and signatures.
            for (name in added.flatMap { it.fileNames }) {
                val destination = File(directory, name)
                copied += destination
                copy(drafts.file(name), destination)
            }
            val now = clock()
            document = target?.copy(pages = existing + added, updatedAt = now)
                ?: Document(id, defaultName(now), now, now, added, nameIsDefault = true)
            save(document)
        } catch (error: Throwable) {
            if (target == null) directory.deleteRecursively() else copied.forEach { it.delete() }
            throw error
        }

        drafts.discard()
        return document
    }

    private fun defaultName(time: Long): String {
        val format = SimpleDateFormat("yyyy-MM-dd HH.mm", Locale.US)
        format.timeZone = timeZone
        return "Scan ${format.format(Date(time))}"
    }

    private companion object {
        const val METADATA = "doc.json"

        /** A document of 200 pages stays far below this; anything bigger is not ours. */
        const val MAX_METADATA_BYTES = 2_000_000L

        fun isId(id: String) = id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' }
    }
}

package id.pribadi.scansaku.data

import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException
import java.util.UUID

/** A file that is not a scanned document: the result of a tool, or a file copied from storage. */
@Serializable
data class FileItem(
    val id: String,
    val name: String,
    val extension: String,
    val createdAt: Long,
    val updatedAt: Long,
    val folderId: String? = null,
) {
    init {
        require(name.isNotBlank()) { "File name must not be empty" }
        require(extension in FileItemRepository.EXTENSIONS) { "Unknown file type" }
    }

    /** The name with its extension, for showing and sharing. */
    val fileName: String get() = "$name.$extension"
}

/**
 * File items, one folder each: `items/<id>/item.json` and `items/<id>/content.<ext>`
 * (data-model.md). Folder names are generated ids, never what the user typed (`security.md` rule 15).
 * Anything in `items/` that does not look like an item is ignored and never deleted.
 */
class FileItemRepository(
    filesDir: File,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val root = File(filesDir, "items")

    /** Most recently changed first. */
    fun list(): List<FileItem> =
        root.listFiles().orEmpty().mapNotNull { get(it.name) }.sortedByDescending { it.updatedAt }

    fun get(id: String): FileItem? {
        if (!isId(id)) return null
        val metadata = File(File(root, id), METADATA)
        if (!metadata.isFile || metadata.length() > MAX_METADATA_BYTES) return null
        return try {
            storageJson.decodeFromString<FileItem>(metadata.readText()).takeIf { it.id == id }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun content(id: String): File {
        val item = get(id) ?: throw IOException("The file no longer exists")
        return File(File(root, id), "content.${item.extension}")
    }

    /**
     * Makes a new item; [write] fills the content file. The item exists only once everything is
     * written; on any failure the half-made folder is removed.
     */
    fun create(name: String, extension: String, folderId: String?, write: (File) -> Unit): FileItem {
        require(extension in EXTENSIONS) { "Unknown file type" }
        val now = clock()
        val item = FileItem(UUID.randomUUID().toString(), name.trim(), extension, now, now, folderId)
        val directory = File(root, item.id)
        try {
            if (!directory.mkdirs()) throw IOException("Cannot create the file folder")
            write(File(directory, "content.$extension"))
            // Written last: without it the folder does not count as an item.
            File(directory, METADATA).writeAtomically(storageJson.encodeToString(item))
            return item
        } catch (error: Throwable) {
            directory.deleteRecursively()
            throw error
        }
    }

    fun rename(id: String, name: String): FileItem {
        require(name.isNotBlank()) { "File name must not be empty" }
        return change(id) { it.copy(name = name.trim()) }
    }

    fun setFolder(ids: Set<String>, folderId: String?) {
        ids.forEach { id -> if (get(id) != null) save(get(id)!!.copy(folderId = folderId)) }
    }

    /** Takes every item of a deleted folder out of it. The files themselves stay. */
    fun removeFromFolder(folderId: String) {
        list().filter { it.folderId == folderId }.forEach { save(it.copy(folderId = null)) }
    }

    fun delete(id: String) {
        if (!isId(id)) return
        val directory = File(root, id)
        val metadata = File(directory, METADATA)
        // Metadata first: if the rest fails, the item is already gone from the list.
        if (metadata.exists() && !metadata.delete()) throw IOException("Cannot delete the file")
        directory.deleteRecursively()
    }

    private fun change(id: String, edit: (FileItem) -> FileItem): FileItem {
        val item = get(id) ?: throw IOException("The file no longer exists")
        return edit(item).copy(updatedAt = clock()).also(::save)
    }

    private fun save(item: FileItem) {
        File(File(root, item.id), METADATA).writeAtomically(storageJson.encodeToString(item))
    }

    private fun isId(id: String) = id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' }

    companion object {
        private const val METADATA = "item.json"
        private const val MAX_METADATA_BYTES = 10_000L
        val EXTENSIONS = setOf("pdf", "jpg", "png", "doc", "docx", "md", "xls", "xlsx", "ppt", "pptx", "csv")
    }
}

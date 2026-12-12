package id.pribadi.scansaku.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import id.pribadi.scansaku.data.FileItem
import id.pribadi.scansaku.data.FileItemRepository
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Pure rules for files copied as they are (security.md rule 14). */
object ItemRules {
    /** Types kept as they are; images and PDFs become documents instead. */
    val EXTENSIONS = setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "md")
    const val MAX_BYTES = 100L * 1024 * 1024

    /** The extension of [displayName] when it is one of [EXTENSIONS], otherwise null. */
    fun extensionOf(displayName: String): String? =
        displayName.substringAfterLast('.', "").lowercase().takeIf { it in EXTENSIONS }

    /** The name without its extension, never empty and never a path. */
    fun nameOf(displayName: String): String {
        val base = displayName.substringBeforeLast('.', displayName).substringAfterLast('/').substringAfterLast('\\').trim()
        return base.ifEmpty { "File" }
    }

    /** Copies at most [MAX_BYTES]; throws when the source is longer. Returns the bytes copied. */
    fun copyLimited(input: InputStream, output: OutputStream, limit: Long = MAX_BYTES): Long {
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) return total
            total += read
            if (total > limit) throw IOException("The file is too big")
            output.write(buffer, 0, read)
        }
    }
}

/** Copies Word, Excel, PowerPoint, CSV, and Markdown files from storage into the File tab, unopened. */
class ItemImporter(private val context: Context, private val items: FileItemRepository) {
    /** Which of [uris] this importer takes, by the extension of their display name. */
    fun accepts(uri: Uri): Boolean = ItemRules.extensionOf(displayName(uri)) != null

    /** Returns the new item, or throws [IOException] when the file is too big or cannot be read. */
    fun import(uri: Uri, folderId: String? = null): FileItem {
        val display = displayName(uri)
        val extension = ItemRules.extensionOf(display) ?: throw IOException("Unknown file type")
        return items.create(ItemRules.nameOf(display), extension, folderId) { target ->
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open the file")
            input.use { source -> target.outputStream().use { ItemRules.copyLimited(source, it) } }
        }
    }

    private fun displayName(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }.orEmpty()
}

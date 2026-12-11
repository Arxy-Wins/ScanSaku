package id.pribadi.scansaku.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import id.pribadi.scansaku.data.Page
import java.io.File
import java.io.IOException

/** Small page pictures for the document list, kept in `cache/thumbs/`. Safe to delete anytime. */
class ThumbnailCache(cacheDir: File) {
    val directory = File(cacheDir, "thumbs")

    fun get(documentId: String, page: Page, fileOf: (String) -> File): Bitmap {
        val folder = File(directory, documentId)
        // The name changes when the page is edited, so an old picture is never reused.
        val file = File(folder, "${page.id}-${page.hashCode()}.jpg")
        if (file.exists()) BitmapFactory.decodeFile(file.path)?.let { return it }

        val bitmap = PageRenderer.render(page, fileOf, SIZE)
        try {
            folder.mkdirs()
            folder.listFiles { old -> old.name.startsWith("${page.id}-") }?.forEach { it.delete() }
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        } catch (_: IOException) {
            // Without storage space the thumbnail is simply rendered again next time.
            file.delete()
        }
        return bitmap
    }

    private companion object {
        const val SIZE = 240
    }
}

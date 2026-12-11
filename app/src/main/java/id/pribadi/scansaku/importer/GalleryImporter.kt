package id.pribadi.scansaku.importer

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import id.pribadi.scansaku.R
import java.io.File
import java.io.IOException

/**
 * Brings a picture chosen in the gallery (or any file picker) into the app. The picker gives
 * access to just the chosen files, so no storage permission is needed.
 */
class GalleryImporter(private val context: Context) {
    /** Copies the chosen file into the app's own storage. */
    fun copy(source: Uri, target: File) {
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw ImportException(R.string.error_image)
            input.use { from -> target.outputStream().use { from.copyTo(it) } }
        } catch (_: SecurityException) {
            throw ImportException(R.string.error_image)
        } catch (_: IOException) {
            // Either the file cannot be read or the storage is full.
            throw ImportException(R.string.error_import)
        }
    }

    companion object {
        /** Reads only the header, so a huge picture is refused before it takes any memory. */
        fun checkImage(file: File) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) {
                throw ImportException(R.string.error_image)
            }
            if (ImportLimits.imageTooLarge(options.outWidth, options.outHeight)) {
                throw ImportException(R.string.error_image_too_large)
            }
        }
    }
}

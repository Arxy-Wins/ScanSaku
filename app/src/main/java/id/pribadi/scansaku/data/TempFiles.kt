package id.pribadi.scansaku.data

import java.io.File

/**
 * Photos that only live in the cache while they are being processed. They are normally deleted
 * right away, but stay behind if the app is stopped in the middle.
 */
fun clearTemporaryPhotos(cacheDir: File) {
    cacheDir.listFiles().orEmpty()
        .filter { it.name.startsWith("capture") && it.extension == "jpg" || it.name in LEFTOVERS }
        .forEach { it.deleteRecursively() }
}

/** The copy of a gallery photo, and the working folder of a file import. */
private val LEFTOVERS = setOf("import-photo", "import")

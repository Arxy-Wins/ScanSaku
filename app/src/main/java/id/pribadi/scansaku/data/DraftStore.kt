package id.pribadi.scansaku.data

import java.io.File
import java.io.IOException

/** The single unfinished scan, kept in `files/draft/` so it survives the app closing. */
class DraftStore(filesDir: File) {
    private val directory = File(filesDir, "draft")
    private val metadata = File(directory, "draft.json")

    /** A file of the draft. The folder is created so it can be written right away. */
    fun file(name: String): File {
        directory.mkdirs()
        return File(directory, name)
    }

    /** Where the photo of [side] belongs. */
    fun imageFile(side: Side): File = file(side.fileName)

    /** Returns null if there is no draft or it cannot be read. */
    fun read(): Draft? {
        if (!metadata.exists()) return null
        return try {
            storageJson.decodeFromString<Draft>(metadata.readText())
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    fun save(draft: Draft) {
        directory.mkdirs()
        metadata.writeAtomically(storageJson.encodeToString(draft))
    }

    fun discard() {
        directory.deleteRecursively()
    }
}

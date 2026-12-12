package id.pribadi.scansaku.ocr

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.storageJson
import id.pribadi.scansaku.data.writeAtomically
import java.io.File
import java.io.IOException

/**
 * Recognised text, one small file per page under `ocr/<document-id>/<page-id>.text.json` in private
 * storage (`security.md` rule 11). Text is never logged. A file that does not match the page's
 * current [editKey], is damaged, or is too large counts as "not read yet".
 */
class PageTextStore(filesDir: File) {
    private val root = File(filesDir, "ocr")

    fun read(documentId: String, page: Page): PageText? {
        val file = file(documentId, page.id)
        if (!file.isFile || file.length() > MAX_BYTES) return null
        return try {
            val stored = storageJson.decodeFromString<PageText>(file.readText())
            if (stored.editKey != editKey(page)) {
                null
            } else {
                stored.copy(lines = stored.lines.map { line -> TextLine(line.words.filter { it.isInsidePage }) }
                    .filter { it.words.isNotEmpty() })
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** Saves [text] for [page] as it is now; the key inside [text] is replaced. */
    fun write(documentId: String, page: Page, text: PageText) {
        val file = file(documentId, page.id)
        file.parentFile?.mkdirs()
        file.writeAtomically(storageJson.encodeToString(text.copy(editKey = editKey(page))))
    }

    fun delete(documentId: String, pageId: String) {
        file(documentId, pageId).delete()
    }

    fun deleteDocument(documentId: String) {
        File(root, safe(documentId)).deleteRecursively()
    }

    private fun file(documentId: String, pageId: String) =
        File(File(root, safe(documentId)), "${safe(pageId)}.text.json")

    /** Ids are generated UUIDs; anything else could point outside the folder. */
    private fun safe(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }) { "Bad id" }
        return id
    }

    companion object {
        const val MAX_BYTES = 2_000_000
    }
}

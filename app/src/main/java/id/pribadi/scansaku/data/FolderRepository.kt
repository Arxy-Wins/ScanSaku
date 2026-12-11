package id.pribadi.scansaku.data

import java.io.File
import java.io.IOException
import java.util.UUID

/** Folders, one level deep, listed in `files/folders.json` with the newest first. */
class FolderRepository(filesDir: File, private val documents: DocumentRepository) {
    private val file = File(filesDir, "folders.json")

    fun list(): List<Folder> {
        if (!file.exists()) return emptyList()
        return try {
            storageJson.decodeFromString<List<Folder>>(file.readText())
        } catch (_: IOException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    fun create(name: String): Folder {
        val folder = Folder(UUID.randomUUID().toString(), name.trim())
        write(listOf(folder) + list())
        return folder
    }

    fun rename(id: String, name: String) {
        write(list().map { if (it.id == id) Folder(id, name.trim()) else it })
    }

    /** The documents inside are moved out first, so none can be lost. */
    fun delete(id: String) {
        val inside = documents.list().filter { it.folderId == id }.map { it.id }.toSet()
        documents.setFolder(inside, null)
        write(list().filter { it.id != id })
    }

    private fun write(folders: List<Folder>) {
        file.writeAtomically(storageJson.encodeToString(folders))
    }
}

/** Whether [name] is found by what was typed in a search field. */
fun matchesSearch(name: String, query: String): Boolean =
    name.contains(query.trim(), ignoreCase = true)

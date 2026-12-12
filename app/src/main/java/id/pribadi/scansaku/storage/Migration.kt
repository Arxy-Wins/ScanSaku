package id.pribadi.scansaku.storage

import id.pribadi.scansaku.data.Folder
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

/**
 * Moves what version 1.0 and the first 1.5 builds kept in the app's private folder into the shared
 * folder (FR-080). Every document and file is copied aside, checked, and only then put in place;
 * the old copies are deleted after everything is in place and checked (security.md rule 15).
 * Anything that is not recognised is left where it is.
 */
class Migration(private val legacy: File, private val shared: File) {
    private val legacyDocuments = File(legacy, "documents")
    private val legacyItems = File(legacy, "items")
    private val legacyFolders = File(legacy, "folders.json")

    /** The folders of documents and files still to move. */
    private fun units(): List<Pair<File, File>> =
        listOf(legacyDocuments to File(shared, "documents"), legacyItems to File(shared, "items"))
            .flatMap { (from, to) -> from.listFiles().orEmpty().filter { it.isDirectory && isId(it.name) }.map { it to File(to, it.name) } }

    /** True when something from the private folder is still waiting to be moved. */
    fun pending(): Boolean = units().isNotEmpty() || legacyFolders.isFile

    /** How many steps [run] reports: one per document or file, plus the folder list. */
    fun total(): Int = units().size + if (legacyFolders.isFile) 1 else 0

    /** Moves everything. [onProgress] gets (steps done, steps in all). Throws [IOException] and then leaves the old copies untouched. */
    fun run(onProgress: (Int, Int) -> Unit = { _, _ -> }) {
        val all = units()
        val steps = all.size + if (legacyFolders.isFile) 1 else 0
        shared.mkdirs()
        var done = 0
        for ((from, to) in all) {
            copyChecked(from, to)
            onProgress(++done, steps)
        }
        if (legacyFolders.isFile) {
            mergeFolders()
            onProgress(++done, steps)
        }
        // Everything is in place and checked: only now the old copies go.
        for ((from, _) in all) from.deleteRecursively()
        legacyFolders.delete()
    }

    private fun copyChecked(from: File, to: File) {
        if (to.exists() && sameContent(from, to)) return
        val aside = File(to.parentFile, "${to.name}.moving")
        aside.deleteRecursively()
        to.parentFile.mkdirs()
        try {
            from.copyRecursively(aside, overwrite = true) { _, error -> throw error }
            if (!sameContent(from, aside)) throw IOException("The copy of ${from.name} is not complete")
            to.deleteRecursively()
            if (!aside.renameTo(to)) throw IOException("Cannot put ${from.name} in place")
        } catch (error: Throwable) {
            aside.deleteRecursively()
            throw if (error is IOException) error else IOException(error)
        }
    }

    /** The folder list of the shared folder wins; folders only the old list has are added. */
    private fun mergeFolders() {
        val json = Json { ignoreUnknownKeys = true }
        val serializer = ListSerializer(Folder.serializer())
        val old = try {
            json.decodeFromString(serializer, legacyFolders.readText())
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
        val target = File(shared, "folders.json")
        val current = if (target.isFile) {
            try { json.decodeFromString(serializer, target.readText()) } catch (_: IllegalArgumentException) { emptyList() }
        } else emptyList()
        val merged = current + old.filter { o -> current.none { it.id == o.id } }
        val aside = File(shared, "folders.json.moving")
        aside.writeText(json.encodeToString(serializer, merged))
        if (json.decodeFromString(serializer, aside.readText()) != merged) throw IOException("The folder list is not complete")
        Files.move(aside, target)
    }

    private object Files {
        fun move(from: File, to: File) {
            java.nio.file.Files.move(
                from.toPath(), to.toPath(),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            )
        }
    }

    companion object {
        private fun isId(name: String) = name.isNotEmpty() && name.all { it.isLetterOrDigit() || it == '-' }

        /** Same files with the same sizes and bytes, nothing more and nothing less. */
        fun sameContent(a: File, b: File): Boolean {
            val left = a.walkTopDown().filter { it.isFile }.associate { it.relativeTo(a).path to it }
            val right = b.walkTopDown().filter { it.isFile }.associate { it.relativeTo(b).path to it }
            if (left.keys != right.keys) return false
            return left.all { (path, file) -> file.length() == right.getValue(path).length() && file.readBytes().contentEquals(right.getValue(path).readBytes()) }
        }
    }
}

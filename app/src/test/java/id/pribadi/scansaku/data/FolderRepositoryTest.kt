package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FolderRepositoryTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private val files: File get() = temporary.root
    private fun documents() = DocumentRepository(files)
    private fun folders() = FolderRepository(files, documents())

    private fun document(id: String, updatedAt: Long = 1, folderId: String? = null): Document {
        val side = Side("side-$id", List(4) { Point(0f, 0f) })
        val document = Document(id, "Dokumen $id", 1, updatedAt, listOf(Page(id, listOf(side))), folderId)
        File(files, "documents/$id").mkdirs()
        documents().save(document)
        return document
    }

    @Test
    fun `new folders come first and are remembered`() {
        folders().create("Kuliah")
        folders().create("  Kantor  ")

        assertEquals(listOf("Kantor", "Kuliah"), folders().list().map { it.name })
    }

    @Test
    fun `an empty name is refused`() {
        val folder = folders().create("Kuliah")

        assertThrows(IllegalArgumentException::class.java) { folders().create("   ") }
        assertThrows(IllegalArgumentException::class.java) { folders().rename(folder.id, "") }
        assertEquals(listOf("Kuliah"), folders().list().map { it.name })
    }

    @Test
    fun `renaming changes only the name`() {
        val folder = folders().create("Kuliah")

        folders().rename(folder.id, "Kampus")

        assertEquals(listOf(Folder(folder.id, "Kampus")), folders().list())
    }

    @Test
    fun `moving documents does not count as changing them`() {
        document("a", updatedAt = 5)
        val folder = folders().create("Kuliah")

        documents().setFolder(setOf("a"), folder.id)

        val moved = documents().get("a")!!
        assertEquals(folder.id, moved.folderId)
        assertEquals(5L, moved.updatedAt)
    }

    @Test
    fun `a document can be taken out of its folder`() {
        val folder = folders().create("Kuliah")
        document("a", folderId = folder.id)

        documents().setFolder(setOf("a"), null)

        assertNull(documents().get("a")!!.folderId)
        assertEquals(listOf(folder), folders().list())
    }

    @Test
    fun `deleting a folder keeps its documents`() {
        val folder = folders().create("Kuliah")
        val other = folders().create("Kantor")
        document("a", folderId = folder.id)
        document("b", folderId = other.id)

        folders().delete(folder.id)

        assertEquals(listOf(other), folders().list())
        assertNull(documents().get("a")!!.folderId)
        assertEquals(other.id, documents().get("b")!!.folderId)
    }

    @Test
    fun `a damaged folder list reads as empty`() {
        File(files, "folders.json").writeText("not json")

        assertTrue(folders().list().isEmpty())
    }

    @Test
    fun `searching ignores capitals and surrounding spaces`() {
        assertTrue(matchesSearch("Berkas KK", " kk "))
        assertTrue(matchesSearch("Berkas KK", "BERKAS"))
        assertTrue(matchesSearch("Berkas KK", ""))
        assertTrue(!matchesSearch("Berkas KK", "paspor"))
    }
}

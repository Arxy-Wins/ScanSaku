package id.pribadi.scansaku.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MigrationTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun legacy() = File(temp.root, "files").apply { mkdirs() }
    private fun shared() = File(temp.root, "Documents/ScanSaku")

    private fun document(root: File, id: String, body: String = "photo") {
        File(root, "documents/$id").apply { mkdirs() }
        File(root, "documents/$id/doc.json").writeText("{\"id\":\"$id\"}")
        File(root, "documents/$id/a.jpg").writeText(body)
    }

    @Test
    fun `nothing is pending when the private folder is empty`() {
        assertFalse(Migration(legacy(), shared()).pending())
    }

    @Test
    fun `documents and files move and the old copies go`() {
        val old = legacy()
        document(old, "d1")
        document(old, "d2")
        File(old, "items/i1").apply { mkdirs() }
        File(old, "items/i1/item.json").writeText("{}")
        File(old, "items/i1/content.csv").writeText("a,b")
        File(old, "folders.json").writeText("""[{"id":"f1","name":"Kuliah"}]""")
        val migration = Migration(old, shared())
        assertTrue(migration.pending())
        assertEquals(4, migration.total())
        val steps = mutableListOf<Pair<Int, Int>>()
        migration.run { done, all -> steps += done to all }
        assertEquals(listOf(1 to 4, 2 to 4, 3 to 4, 4 to 4), steps)
        assertEquals("photo", File(shared(), "documents/d1/a.jpg").readText())
        assertEquals("a,b", File(shared(), "items/i1/content.csv").readText())
        assertTrue(File(shared(), "folders.json").readText().contains("Kuliah"))
        assertFalse(File(old, "documents/d1").exists())
        assertFalse(File(old, "items/i1").exists())
        assertFalse(File(old, "folders.json").exists())
        assertFalse(migration.pending())
    }

    @Test
    fun `a failed check leaves the old copies and no half copy`() {
        val old = legacy()
        document(old, "d1")
        val blocked = shared().apply { mkdirs() }
        // A file where the documents folder should be makes the copy fail.
        File(blocked, "documents").writeText("in the way")
        try {
            Migration(old, shared()).run()
            error("should have failed")
        } catch (_: java.io.IOException) {
        }
        assertTrue(File(old, "documents/d1/a.jpg").exists())
        assertFalse(File(blocked, "documents/d1").exists())
    }

    @Test
    fun `a document already in the shared folder is not copied again`() {
        val old = legacy()
        document(old, "d1", "photo")
        document(shared(), "d1", "photo")
        Migration(old, shared()).run()
        assertEquals("photo", File(shared(), "documents/d1/a.jpg").readText())
        assertFalse(File(old, "documents/d1").exists())
    }

    @Test
    fun `folders of the shared list win and old ones are added`() {
        val old = legacy()
        File(old, "folders.json").writeText("""[{"id":"f1","name":"Lama"},{"id":"f2","name":"Dua"}]""")
        shared().mkdirs()
        File(shared(), "folders.json").writeText("""[{"id":"f1","name":"Baru"}]""")
        Migration(old, shared()).run()
        val text = File(shared(), "folders.json").readText()
        assertTrue(text.contains("Baru") && text.contains("Dua") && !text.contains("Lama"))
    }

    @Test
    fun `things that are not documents are ignored`() {
        val old = legacy()
        File(old, "documents/not a doc!").mkdirs()
        File(old, "documents/not a doc!/x").writeText("x")
        val migration = Migration(old, shared())
        assertFalse(migration.pending())
        migration.run()
        assertTrue(File(old, "documents/not a doc!/x").exists())
    }
}

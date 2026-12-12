package id.pribadi.scansaku.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class FileItemRepositoryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private var now = 1_000L
    private fun repository() = FileItemRepository(temp.root, clock = { now })

    private fun add(name: String = "Laporan", ext: String = "pdf", bytes: ByteArray = byteArrayOf(1, 2, 3), folder: String? = null) =
        repository().create(name, ext, folder) { it.writeBytes(bytes) }

    @Test
    fun `creates an item with its content and reads it back`() {
        val item = add()
        val again = repository().get(item.id)
        assertEquals(item, again)
        assertEquals("Laporan", item.name)
        assertEquals("pdf", item.extension)
        assertArrayEquals(byteArrayOf(1, 2, 3), repository().content(item.id).readBytes())
    }

    @Test
    fun `lists newest first`() {
        val a = add("A")
        now = 2_000
        val b = add("B")
        assertEquals(listOf(b.id, a.id), repository().list().map { it.id })
    }

    @Test
    fun `renaming changes the name only, not the file`() {
        val item = add()
        now = 3_000
        val renamed = repository().rename(item.id, "  Baru  ")
        assertEquals("Baru", renamed.name)
        assertEquals(3_000L, renamed.updatedAt)
        assertEquals(item.createdAt, renamed.createdAt)
        assertTrue(repository().content(item.id).exists())
        assertThrows(IllegalArgumentException::class.java) { repository().rename(item.id, "   ") }
    }

    @Test
    fun `moves into a folder and out again`() {
        val item = add()
        repository().setFolder(setOf(item.id), "f1")
        assertEquals("f1", repository().get(item.id)?.folderId)
        repository().setFolder(setOf(item.id), null)
        assertNull(repository().get(item.id)?.folderId)
    }

    @Test
    fun `delete removes the folder of the item`() {
        val item = add()
        repository().delete(item.id)
        assertNull(repository().get(item.id))
        assertFalse(File(temp.root, "items/${item.id}").exists())
        assertTrue(repository().list().isEmpty())
    }

    @Test
    fun `a failing writer leaves nothing behind`() {
        assertThrows(IOException::class.java) {
            repository().create("X", "pdf", null) { it.writeBytes(byteArrayOf(1)); throw IOException("disk full") }
        }
        assertTrue(repository().list().isEmpty())
        assertTrue(File(temp.root, "items").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `an unknown extension is refused`() {
        assertThrows(IllegalArgumentException::class.java) { add(ext = "exe") }
        assertThrows(IllegalArgumentException::class.java) { add(ext = "../pdf") }
    }

    @Test
    fun `a folder without item json or with a bad one is ignored and kept`() {
        val item = add()
        File(temp.root, "items/stray").mkdirs()
        File(temp.root, "items/stray/content.pdf").writeText("x")
        val broken = add("Rusak")
        File(temp.root, "items/${broken.id}/item.json").writeText("{ nope")
        assertEquals(listOf(item.id), repository().list().map { it.id })
        assertTrue(File(temp.root, "items/stray/content.pdf").exists())
    }

    @Test
    fun `removing a folder takes its items out of it but keeps them`() {
        val inside = add(folder = "f1")
        val outside = add("Lain", folder = "f2")
        repository().removeFromFolder("f1")
        assertNull(repository().get(inside.id)?.folderId)
        assertEquals("f2", repository().get(outside.id)?.folderId)
        assertTrue(repository().content(inside.id).exists())
    }

    @Test
    fun `one conversion can make several items and they stay apart`() {
        val repo = repository()
        val one = repo.create("Hal 1", "jpg", null) { it.writeBytes(byteArrayOf(1)) }
        val two = repo.create("Hal 2", "jpg", null) { it.writeBytes(byteArrayOf(2)) }
        assertEquals(2, repo.list().size)
        assertTrue(one.id != two.id)
    }
}

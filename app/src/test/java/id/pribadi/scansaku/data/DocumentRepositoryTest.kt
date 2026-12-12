package id.pribadi.scansaku.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.TimeZone

class DocumentRepositoryTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var drafts: DraftStore
    private var now = 0L

    @Before
    fun setUp() {
        root = temp.newFolder("files")
        drafts = DraftStore(root)
        // 2026-12-10 14:30 UTC
        now = 1_796_913_000_000L
    }

    private fun repository(thumbnails: File? = null, copy: (File, File) -> Unit = ::copyFile) =
        DocumentRepository(
            root,
            clock = { now },
            timeZone = TimeZone.getTimeZone("UTC"),
            thumbnails = thumbnails,
            copy = copy,
        )

    private val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))

    /** Writes a fake photo into the draft and returns the page pointing at it. */
    private fun photo(id: String): Page {
        val side = Side(id = "side-$id", corners = corners)
        drafts.imageFile(side).writeBytes(id.toByteArray())
        return Page(id = "page-$id", sides = listOf(side))
    }

    private fun draftOf(vararg ids: String, target: String? = null) {
        drafts.save(Draft(CameraMode.MULTI, ids.map(::photo), target))
    }

    @Test
    fun `saving a draft creates a document that can be read again`() {
        draftOf("a", "b")

        val saved = repository().saveDraft(drafts)

        val read = repository().get(saved.id)!!
        assertEquals(saved, read)
        assertEquals(listOf("page-a", "page-b"), read.pages.map { it.id })
        val image = repository().file(read.id, read.pages[1].sides[0].fileName)
        assertArrayEquals("b".toByteArray(), image.readBytes())
        assertNull(drafts.read())
    }

    private fun saved(vararg ids: String): Document {
        draftOf(*ids)
        return repository().saveDraft(drafts)
    }

    private fun filesOf(documentId: String) = File(root, "documents/$documentId").list()!!.toSet()

    @Test
    fun `renaming keeps the pages and moves the document up`() {
        val document = saved("a")
        now += 60_000

        val renamed = repository().rename(document.id, "  Surat izin  ")

        assertEquals("Surat izin", renamed.name)
        assertEquals(now, renamed.updatedAt)
        assertEquals(renamed, repository().get(document.id))
    }

    @Test
    fun `an empty name is refused`() {
        val document = saved("a")

        assertThrows(IllegalArgumentException::class.java) { repository().rename(document.id, "   ") }

        assertEquals(document, repository().get(document.id))
    }

    @Test
    fun `deleting a document removes its photos, signature, and thumbnails`() {
        val document = saved("a", "b")
        val keep = saved("c")
        File(root, "documents/${document.id}/signature.png").writeBytes(byteArrayOf(1))
        val thumbnails = temp.newFolder("thumbs")
        File(thumbnails, "${document.id}/page-a.jpg").apply { parentFile!!.mkdirs() }.writeBytes(byteArrayOf(1))

        repository(thumbnails = thumbnails).delete(document.id)

        assertEquals(listOf(keep.id), repository().list().map { it.id })
        assertTrue(!File(root, "documents/${document.id}").exists())
        assertTrue(!File(thumbnails, document.id).exists())
    }

    @Test
    fun `deleting a page removes its photo, signature, and thumbnails`() {
        val document = saved("a", "b")
        val signature = Signature("sign.png", 0f, 0f, 0.5f)
        File(root, "documents/${document.id}/sign.png").writeBytes(byteArrayOf(1))
        repository().save(
            document.copy(pages = listOf(document.pages[0].copy(signature = signature), document.pages[1])),
        )
        val thumbnails = temp.newFolder("thumbs")
        File(thumbnails, "${document.id}/page-a.jpg").apply { parentFile!!.mkdirs() }.writeBytes(byteArrayOf(1))

        val updated = repository(thumbnails = thumbnails).deletePages(document.id, setOf("page-a"))

        assertEquals(listOf("page-b"), updated.pages.map { it.id })
        assertEquals(setOf("doc.json", "side-b.jpg"), filesOf(document.id))
        assertTrue(!File(thumbnails, document.id).exists())
    }

    @Test
    fun `a signature made before saving is kept`() {
        draftOf("a")
        val draft = drafts.read()!!
        drafts.file("sign.png").writeBytes(byteArrayOf(7))
        drafts.save(draft.copy(pages = listOf(draft.pages[0].copy(signature = Signature("sign.png", 0f, 0f, 0.5f)))))

        val document = repository().saveDraft(drafts)

        assertEquals(setOf("doc.json", "side-a.jpg", "sign.png"), filesOf(document.id))
    }

    @Test
    fun `replacing a signature removes the old one but keeps the photo`() {
        val document = saved("a")
        File(root, "documents/${document.id}/old.png").writeBytes(byteArrayOf(1))
        val signed = document.pages[0].copy(signature = Signature("old.png", 0f, 0f, 0.5f))
        repository().updatePages(document.id, listOf(signed))
        File(root, "documents/${document.id}/new.png").writeBytes(byteArrayOf(2))
        now += 60_000

        val updated = repository().updatePages(
            document.id,
            listOf(signed.copy(signature = Signature("new.png", 0f, 0f, 0.5f))),
        )

        assertEquals(setOf("doc.json", "side-a.jpg", "new.png"), filesOf(document.id))
        assertEquals(now, updated.updatedAt)
        assertEquals(updated, repository().get(document.id))
    }

    @Test
    fun `deleting every page is refused so no empty document is left`() {
        val document = saved("a")

        assertThrows(IllegalArgumentException::class.java) {
            repository().deletePages(document.id, setOf("page-a"))
        }

        assertEquals(setOf("doc.json", "side-a.jpg"), filesOf(document.id))
    }

    @Test
    fun `pages can be put in a new order`() {
        val document = saved("a", "b", "c")

        repository().reorder(document.id, listOf("page-c", "page-a", "page-b"))

        assertEquals(listOf("page-c", "page-a", "page-b"), repository().get(document.id)!!.pages.map { it.id })
    }

    @Test
    fun `a new order must contain exactly the same pages`() {
        val document = saved("a", "b")

        assertThrows(IllegalArgumentException::class.java) {
            repository().reorder(document.id, listOf("page-a", "page-a"))
        }

        assertEquals(document, repository().get(document.id))
    }

    @Test
    fun `new document is named after date and time`() {
        draftOf("a")

        assertEquals("Scan 2026-12-10 14.30", repository().saveDraft(drafts).name)
    }

    @Test
    fun `newest document comes first`() {
        draftOf("a")
        val first = repository().saveDraft(drafts)
        now += 60_000
        draftOf("b")
        val second = repository().saveDraft(drafts)

        assertEquals(listOf(second.id, first.id), repository().list().map { it.id })
    }

    @Test
    fun `draft with a target adds pages at the end of that document`() {
        draftOf("a")
        val first = repository().saveDraft(drafts)
        now += 60_000
        draftOf("b", target = first.id)

        val updated = repository().saveDraft(drafts)

        assertEquals(first.id, updated.id)
        assertEquals(listOf("page-a", "page-b"), updated.pages.map { it.id })
        assertEquals(now, updated.updatedAt)
        assertEquals(1, repository().list().size)
    }

    @Test
    fun `draft whose target is gone becomes a new document`() {
        draftOf("a", target = "deleted")

        val saved = repository().saveDraft(drafts)

        assertTrue(saved.id != "deleted")
        assertEquals(1, repository().list().size)
    }

    @Test
    fun `failed copy leaves no half document and keeps the draft`() {
        draftOf("a", "b")
        var copies = 0
        val failing = repository { from, to ->
            if (++copies == 2) throw IOException("disk full")
            copyFile(from, to)
        }

        assertThrows(IOException::class.java) { failing.saveDraft(drafts) }

        assertTrue(File(root, "documents").listFiles().orEmpty().isEmpty())
        assertEquals(2, drafts.read()!!.pages.size)
    }

    @Test
    fun `failed append leaves the old document untouched`() {
        draftOf("a")
        val first = repository().saveDraft(drafts)
        draftOf("b", "c", target = first.id)
        var copies = 0
        val failing = repository { from, to ->
            if (++copies == 2) throw IOException("disk full")
            copyFile(from, to)
        }

        assertThrows(IOException::class.java) { failing.saveDraft(drafts) }

        assertEquals(first, repository().get(first.id))
        assertEquals(
            setOf("doc.json", "side-a.jpg"),
            File(root, "documents/${first.id}").list()!!.toSet(),
        )
        assertEquals(2, drafts.read()!!.pages.size)
    }

    @Test
    fun `card page with only one side cannot be saved`() {
        val front = photo("a").copy(type = PageType.KTP)
        drafts.save(Draft(CameraMode.KTP, listOf(front)))

        assertThrows(IllegalStateException::class.java) { repository().saveDraft(drafts) }

        assertTrue(repository().list().isEmpty())
        assertEquals(CameraMode.KTP, drafts.read()!!.mode)
    }

    @Test
    fun `discarding a draft creates no document`() {
        draftOf("a")

        drafts.discard()

        assertNull(drafts.read())
        assertTrue(repository().list().isEmpty())
    }

    @Test
    fun `writing leaves no temporary file behind`() {
        draftOf("a")
        val saved = repository().saveDraft(drafts)

        repository().save(saved.copy(name = "Surat"))

        assertEquals("Surat", repository().get(saved.id)!!.name)
        assertEquals(
            setOf("doc.json", "side-a.jpg"),
            File(root, "documents/${saved.id}").list()!!.toSet(),
        )
    }

    @Test
    fun `damaged document is skipped instead of crashing the list`() {
        draftOf("a")
        val good = repository().saveDraft(drafts)
        File(root, "documents/broken").mkdirs()
        File(root, "documents/broken/doc.json").writeText("{ not json")

        assertEquals(listOf(good.id), repository().list().map { it.id })
    }

    @Test
    fun `folder name on disk never comes from the document name`() {
        draftOf("a")
        val saved = repository().saveDraft(drafts)

        repository().save(saved.copy(name = "../../rahasia"))

        assertEquals(listOf(saved.id), File(root, "documents").list()!!.toList())
    }

    @Test
    fun `a title replaces an automatic name once and never a chosen one`() {
        val doc = saved("a")
        assertTrue(doc.nameIsDefault)
        val named = repository().nameFromTitle(doc.id, "Surat Usaha")!!
        assertEquals("Surat Usaha", named.name)
        assertEquals(doc.updatedAt, named.updatedAt)
        assertFalse(named.nameIsDefault)
        // Already replaced: a later title does nothing.
        assertNull(repository().nameFromTitle(doc.id, "Lain"))

        val other = saved("b")
        repository().rename(other.id, "Punyaku")
        assertNull(repository().nameFromTitle(other.id, "Surat Usaha"))
        assertEquals("Punyaku", repository().get(other.id)!!.name)
    }

    @Test
    fun `documents saved before 1_5 keep their name`() {
        val old = Document("old", "Scan lama", 1, 1, listOf(Page("p", listOf(Side("s", corners)))))
        File(root, "documents/old").mkdirs()
        repository().save(old)
        assertFalse(repository().get("old")!!.nameIsDefault)
        assertNull(repository().nameFromTitle("old", "Judul"))
    }
}

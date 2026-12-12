package id.pribadi.scansaku.ocr

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.PageFilter
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import id.pribadi.scansaku.data.Signature
import id.pribadi.scansaku.data.Stroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PageTextStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    private lateinit var root: File
    private lateinit var store: PageTextStore

    private val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))
    private val page = Page("p1", listOf(Side("s1", corners)))
    private val text = PageText(
        editKey = "",
        lines = listOf(
            TextLine(listOf(Word("Halo", 0.1f, 0.1f, 0.2f, 0.05f), Word("dunia", 0.35f, 0.1f, 0.2f, 0.05f))),
        ),
    )

    @Before
    fun setUp() {
        root = temp.newFolder("files")
        store = PageTextStore(root)
    }

    @Test
    fun `saves and reads back the text of an unchanged page`() {
        store.write("doc", page, text)
        val read = store.read("doc", page)
        assertEquals(text.lines, read?.lines)
        assertEquals("Halo dunia", read?.fullText)
    }

    @Test
    fun `nothing is read before something was saved`() {
        assertNull(store.read("doc", page))
    }

    @Test
    fun `the edit key changes with corners, strokes, filter, rotation, flip and signature`() {
        val base = editKey(page)
        val moved = page.copy(sides = listOf(Side("s1", corners.map { Point(it.x * 0.9f, it.y) })))
        val stroked = page.copy(sides = listOf(Side("s1", corners, listOf(Stroke(listOf(Point(0.5f, 0.5f)), 0.1f)))))
        val variants = listOf(
            moved,
            stroked,
            page.copy(filter = PageFilter.GRAY),
            page.copy(rotation = 90),
            page.copy(mirrored = true),
            page.copy(signature = Signature("sig.png", 0.2f, 0.2f, 0.3f)),
        )
        variants.forEach { assertNotEquals(base, editKey(it)) }
        assertEquals(variants.size, variants.map(::editKey).toSet().size)
        assertEquals(base, editKey(page.copy()))
    }

    @Test
    fun `text read before an edit is not returned after it`() {
        store.write("doc", page, text)
        assertNull(store.read("doc", page.copy(rotation = 90)))
        assertNull(store.read("doc", page.copy(filter = PageFilter.BLACK_WHITE)))
    }

    @Test
    fun `deleting a page removes its text`() {
        store.write("doc", page, text)
        store.delete("doc", page.id)
        assertNull(store.read("doc", page))
        assertFalse(File(root, "ocr/doc/p1.text.json").exists())
    }

    @Test
    fun `deleting a document removes all its texts`() {
        store.write("doc", page, text)
        store.write("doc", page.copy(id = "p2"), text)
        store.write("other", page, text)
        store.deleteDocument("doc")
        assertNull(store.read("doc", page))
        assertTrue(store.read("other", page) != null)
    }

    @Test
    fun `a damaged or oversized file counts as no text`() {
        store.write("doc", page, text)
        val file = File(root, "ocr/doc/p1.text.json")
        file.writeText("{ not json")
        assertNull(store.read("doc", page))
        file.writeText("x".repeat(PageTextStore.MAX_BYTES + 1))
        assertNull(store.read("doc", page))
    }

    @Test
    fun `ids that could leave the folder are refused`() {
        assertThrows(IllegalArgumentException::class.java) { store.write("../x", page, text) }
        assertThrows(IllegalArgumentException::class.java) { store.write("doc", page.copy(id = "a/b"), text) }
        assertThrows(IllegalArgumentException::class.java) { store.delete("doc", "..") }
    }

    @Test
    fun `words outside the page are dropped when reading`() {
        val wild = text.copy(lines = listOf(TextLine(listOf(Word("x", 2f, -1f, 0.1f, 0.1f)))))
        store.write("doc", page, wild)
        assertEquals(emptyList<TextLine>(), store.read("doc", page)?.lines)
    }
}

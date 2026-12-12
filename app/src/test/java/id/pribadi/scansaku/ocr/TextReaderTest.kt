package id.pribadi.scansaku.ocr

import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class TextReaderTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))
    private fun page(id: String) = Page(id, listOf(Side("s$id", corners)))
    private val line = TextLine(listOf(Word("Halo", 0.1f, 0.1f, 0.2f, 0.05f)))
    private fun document(vararg pages: Page) = Document("d1", "Dok", 0, 0, pages.toList())
    private val noFiles: (String) -> (String) -> File = { { name -> File(name) } }

    @Test
    fun `pixel boxes become fractions inside the page`() {
        val word = wordOf("Halo", 10, 20, 60, 40, 100, 200)!!
        assertEquals(0.1f, word.x, 1e-6f)
        assertEquals(0.1f, word.y, 1e-6f)
        assertEquals(0.5f, word.width, 1e-6f)
        assertEquals(0.1f, word.height, 1e-6f)
        assertTrue(word.isInsidePage)
    }

    @Test
    fun `boxes spilling over the edge are clamped and blank words dropped`() {
        val word = wordOf("x", -5, -5, 120, 250, 100, 200)!!
        assertEquals(0f, word.x, 0f)
        assertEquals(1f, word.x + word.width, 1e-6f)
        assertNull(wordOf("  ", 0, 0, 1, 1, 10, 10))
        assertNull(wordOf("x", 0, 0, 1, 1, 0, 10))
    }

    @Test
    fun `reads each page once and again only after an edit`() = runBlocking {
        val store = PageTextStore(temp.newFolder("f"))
        var calls = 0
        val reader = TextReader(store) { _, _ -> calls++; listOf(line) }
        val doc = document(page("a"), page("b"))
        reader.readAll(listOf(doc), noFiles)
        assertEquals(2, calls)
        reader.readAll(listOf(doc), noFiles)
        assertEquals(2, calls)
        val edited = document(page("a").copy(rotation = 90), page("b"))
        reader.readAll(listOf(edited), noFiles)
        assertEquals(3, calls)
        assertEquals("Halo", store.read("d1", edited.pages[0])?.fullText)
    }

    @Test
    fun `a page that fails is skipped and tried again next time`() = runBlocking {
        val store = PageTextStore(temp.newFolder("f"))
        var fail = true
        val reader = TextReader(store) { page, _ ->
            if (fail && page.id == "a") throw IOException("boom")
            listOf(line)
        }
        val doc = document(page("a"), page("b"))
        reader.readAll(listOf(doc), noFiles)
        assertNull(store.read("d1", doc.pages[0]))
        assertEquals("Halo", store.read("d1", doc.pages[1])?.fullText)
        fail = false
        reader.readAll(listOf(doc), noFiles)
        assertEquals("Halo", store.read("d1", doc.pages[0])?.fullText)
    }

    @Test
    fun `a page with no text is stored as empty so it is not read again`() = runBlocking {
        val store = PageTextStore(temp.newFolder("f"))
        var calls = 0
        val reader = TextReader(store) { _, _ -> calls++; emptyList() }
        val doc = document(page("a"))
        reader.readAll(listOf(doc), noFiles)
        reader.readAll(listOf(doc), noFiles)
        assertEquals(1, calls)
    }
}

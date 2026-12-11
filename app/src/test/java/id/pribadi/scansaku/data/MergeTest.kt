package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class MergeTest {
    @get:Rule
    val files = TemporaryFolder()

    private val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))

    private fun repository(copy: (File, File) -> Unit = ::copyFile) = DocumentRepository(files.root, copy = copy)

    private fun add(id: String, vararg pages: Page, folderId: String? = null): Document {
        val document = Document(id, id, 1, 1, pages.toList(), folderId)
        File(files.root, "documents/$id").mkdirs()
        repository().save(document)
        pages.flatMap { it.fileNames }.forEach { repository().file(id, it).writeText("$id/$it") }
        return document
    }

    private fun page(id: String) = Page(id, listOf(Side("$id-side", corners)))

    private val card = Page(
        "card",
        listOf(Side("front", corners), Side("back", corners)),
        type = PageType.KTP,
        filter = PageFilter.GRAY,
        rotation = 90,
        mirrored = true,
        signature = Signature("sign.png", 0.1f, 0.2f, 0.3f),
        moreSignatures = listOf(Signature("second.png", 0.5f, 0.5f, 0.2f)),
    )

    @Test
    fun `pages follow the chosen order and keep their edits`() {
        add("first", page("a"), folderId = "school")
        add("second", card, page("b"))

        val merged = repository().merge(listOf("second", "first"), " All ")

        assertEquals("All", merged.name)
        assertEquals(null, merged.folderId)
        assertEquals(3, merged.pages.size)
        val copy = merged.pages.first()
        assertEquals(PageType.KTP, copy.type)
        assertEquals(PageFilter.GRAY, copy.filter)
        assertEquals(90, copy.rotation)
        assertTrue(copy.mirrored)
        assertEquals(0.3f, copy.signature!!.width)
        val contents = merged.pages.flatMap { it.fileNames }.map { repository().file(merged.id, it).readText() }
        assertEquals(
            listOf(
                "second/front.jpg",
                "second/back.jpg",
                "second/sign.png",
                "second/second.png",
                "second/b-side.jpg",
                "first/a-side.jpg",
            ),
            contents,
        )
        assertEquals(merged, repository().get(merged.id))
    }

    @Test
    fun `the result goes into the folder of the first document`() {
        add("first", page("a"), folderId = "school")
        add("second", page("b"))

        assertEquals("school", repository().merge(listOf("first", "second"), "All").folderId)
    }

    @Test
    fun `deleting the originals leaves the merged document whole`() {
        val first = add("first", page("a"))
        add("second", page("b"))
        val merged = repository().merge(listOf("first", "second"), "All")
        assertEquals(first, repository().get("first"))

        repository().delete("first")
        repository().delete("second")

        assertTrue(merged.pages.flatMap { it.fileNames }.all { repository().file(merged.id, it).exists() })
    }

    @Test
    fun `a failed copy leaves nothing behind`() {
        add("first", page("a"))
        add("second", page("b"))
        var copies = 0
        val failing = repository { from, to ->
            if (++copies == 2) throw IOException("Full")
            copyFile(from, to)
        }

        assertThrows(IOException::class.java) { failing.merge(listOf("first", "second"), "All") }

        assertEquals(2, File(files.root, "documents").list()!!.size)
    }
}

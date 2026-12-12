package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryEntryTest {
    private fun document(id: String, at: Long) = Document(
        id, "Doc $id", at, at,
        listOf(Page("p$id", listOf(Side("s$id", listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f)))))),
    )

    private fun item(id: String, at: Long) = FileItem(id, "File $id", "csv", at, at)

    @Test
    fun `documents and files are mixed, newest first`() {
        val entries = libraryEntries(listOf(document("a", 10), document("b", 30)), listOf(item("c", 20)))
        assertEquals(listOf("b", "c", "a"), entries.map { it.id })
    }

    @Test
    fun `a file shows its name with the extension`() {
        val entry = libraryEntries(emptyList(), listOf(item("c", 1))).single()
        assertEquals("File c.csv", entry.name)
    }

    @Test
    fun `known extensions get their MIME type, others stay generic`() {
        assertEquals("text/csv", mimeOfExtension("CSV"))
        assertEquals("application/pdf", mimeOfExtension("pdf"))
        assertEquals("application/octet-stream", mimeOfExtension("xyz"))
    }
}

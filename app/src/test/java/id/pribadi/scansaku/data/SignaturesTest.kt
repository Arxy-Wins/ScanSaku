package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SignaturesTest {
    private val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))
    private val page = Page("p", listOf(Side("s", corners)))
    private fun signature(name: String) = Signature(name, 0.1f, 0.2f, 0.3f)

    @Test
    fun `several signatures keep their order and files`() {
        val signed = page.withSignatures(listOf(signature("a.png"), signature("b.png"), signature("c.png")))

        assertEquals(listOf("a.png", "b.png", "c.png"), signed.signatures.map { it.fileName })
        assertEquals(listOf("s.jpg", "a.png", "b.png", "c.png"), signed.fileNames)
        assertEquals(signed, storageJson.decodeFromString<Page>(storageJson.encodeToString(signed)))
    }

    @Test
    fun `removing all of them leaves a clean page`() {
        val signed = page.withSignatures(listOf(signature("a.png"), signature("b.png")))

        assertEquals(page, signed.withSignatures(emptyList()))
    }

    @Test
    fun `a page saved with the single signature field still opens`() {
        val old = """{"id":"p","sides":[{"id":"s","corners":[{"x":0,"y":0},{"x":1,"y":0},
            {"x":1,"y":1},{"x":0,"y":1}]}],"signature":{"fileName":"a.png","x":0.1,"y":0.2,"width":0.3}}"""

        assertEquals(listOf(signature("a.png")), storageJson.decodeFromString<Page>(old).signatures)
    }
}

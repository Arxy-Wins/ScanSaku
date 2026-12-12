package id.pribadi.scansaku.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextSelectionTest {
    private fun w(text: String, x: Float, y: Float) = Word(text, x, y, 0.1f, 0.05f)

    private val selection = TextSelection(
        PageText(
            "k",
            listOf(
                TextLine(listOf(w("Surat", 0.1f, 0.1f), w("Sewa", 0.3f, 0.1f))),
                TextLine(listOf(w("kamar", 0.1f, 0.2f), w("kos", 0.3f, 0.2f))),
            ),
        ),
    )

    @Test
    fun `a point inside a word finds it`() {
        assertEquals(1, selection.wordAt(0.32f, 0.12f))
        assertEquals(2, selection.wordAt(0.12f, 0.22f))
    }

    @Test
    fun `a point near a word counts and a far point does not`() {
        assertEquals(0, selection.wordAt(0.095f, 0.12f))
        assertNull(selection.wordAt(0.8f, 0.9f))
    }

    @Test
    fun `text joins words by space and lines by new line`() {
        assertEquals("Surat Sewa\nkamar kos", selection.textOf(selection.all()))
        assertEquals("Sewa\nkamar", selection.textOf(1..2))
    }

    @Test
    fun `range works whichever end is dragged first`() {
        assertEquals(1..3, selection.between(3, 1))
    }

    @Test
    fun `an empty page has nothing to choose`() {
        val none = TextSelection(PageText("k", emptyList()))
        assertTrue(none.isEmpty)
        assertEquals("", none.textOf(none.all()))
        assertNull(none.wordAt(0.5f, 0.5f))
    }
}

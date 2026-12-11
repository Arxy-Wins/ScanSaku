package id.pribadi.scansaku.data

import id.pribadi.scansaku.detect.Quad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTest {
    private fun side(id: String) = Side(id, Quad.DEFAULT)
    private val empty = Draft(CameraMode.KTP)
    private fun Draft.sides() = card?.sides?.map { it.id }

    @Test
    fun `front then back make one complete page`() {
        val front = empty.addCardSide(side("front"), null, "page")
        assertFalse(front.card!!.isComplete)

        val both = front.addCardSide(side("back"), null, "other")

        assertEquals(1, both.pages.size)
        assertEquals("page", both.card!!.id)
        assertEquals(listOf("front", "back"), both.sides())
        assertTrue(both.card!!.isComplete)
    }

    @Test
    fun `a retaken front goes back to the front`() {
        val both = empty.addCardSide(side("a"), null, "p").addCardSide(side("b"), null, "p")

        val retaken = both.removeCardSide(0).addCardSide(side("c"), 0, "p")

        assertEquals(listOf("c", "b"), retaken.sides())
    }

    @Test
    fun `one more photo replaces the back`() {
        val both = empty.addCardSide(side("a"), null, "p").addCardSide(side("b"), null, "p")

        assertEquals(listOf("a", "c"), both.addCardSide(side("c"), null, "p").sides())
    }

    @Test
    fun `removing the only side removes the page`() {
        assertTrue(empty.addCardSide(side("a"), null, "p").removeCardSide(0).pages.isEmpty())
    }

    @Test
    fun `editing one side leaves the other alone`() {
        val card = empty.addCardSide(side("a"), null, "p").addCardSide(side("b"), null, "p").card!!

        assertEquals(listOf("b"), card.onlySide(1).sides.map { it.id })
        assertEquals(PageType.NORMAL, card.onlySide(1).type)
        assertEquals(listOf("a", "c"), card.withSide(1, side("c")).sides.map { it.id })
    }
}

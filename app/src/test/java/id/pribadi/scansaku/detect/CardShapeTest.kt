package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.abs

class CardShapeTest {
    private val width = 400
    private val height = 300

    private fun box(left: Double, top: Double, right: Double, bottom: Double) =
        listOf(Pixel(left, top), Pixel(right, top), Pixel(right, bottom), Pixel(left, bottom))

    /** A bright rectangle on a dark surface, as gradients. */
    private fun picture(left: Int, top: Int, right: Int, bottom: Int): Gradients {
        val x = FloatArray(width * height)
        val y = FloatArray(width * height)
        for (row in top..bottom) {
            x[row * width + left] = 200f
            x[row * width + right] = -200f
        }
        for (column in left..right) {
            y[top * width + column] = 200f
            y[bottom * width + column] = -200f
        }
        val none = FloatArray(width * height)
        return Gradients(width, height, listOf(x, none, none), listOf(y, none, none))
    }

    @Test
    fun `a box with clear edges and the shape of a card is accepted`() {
        val score = CardShape.score(picture(100, 100, 259, 200), box(100.0, 100.0, 259.0, 200.0))

        assertNotNull(score)
        assertEquals(1.0, score!!, 0.01)
    }

    @Test
    fun `a square is not a card`() {
        assertNull(CardShape.score(picture(100, 80, 220, 200), box(100.0, 80.0, 220.0, 200.0)))
    }

    @Test
    fun `a box without edges under it is not a card`() {
        assertNull(CardShape.score(picture(100, 100, 259, 200), box(30.0, 30.0, 189.0, 130.0)))
    }

    @Test
    fun `a side that is slightly off is pulled onto the edge`() {
        val snapped = CardShape.snap(picture(100, 100, 259, 200), box(104.0, 100.0, 259.0, 196.0))

        val expected = box(100.0, 100.0, 259.0, 200.0)
        snapped.zip(expected).forEach { (got, want) ->
            assert(abs(got.x - want.x) <= 2 && abs(got.y - want.y) <= 2) { "$got is not near $want" }
        }
    }

    private fun area(left: Float, top: Float, right: Float, bottom: Float) =
        listOf(Point(left, top), Point(right, top), Point(right, bottom), Point(left, bottom))

    private val smallCard = area(0.3f, 0.4f, 0.7f, 0.6f)

    @Test
    fun `a small card wins when the paper search found nothing or something else`() {
        assertEquals(smallCard, CardShape.choose(smallCard, Quad.DEFAULT))
        assertEquals(smallCard, CardShape.choose(smallCard, area(0.2f, 0.65f, 0.7f, 0.95f)))
    }

    @Test
    fun `a card shape printed on a sheet loses to the sheet`() {
        val sheet = area(0.1f, 0.1f, 0.9f, 0.9f)

        assertEquals(sheet, CardShape.choose(smallCard, sheet))
    }

    @Test
    fun `a piece of the card loses to the whole card`() {
        assertEquals(smallCard, CardShape.choose(smallCard, area(0.32f, 0.42f, 0.5f, 0.58f)))
    }

    @Test
    fun `a large card wins over a box that misses its right quarter`() {
        val card = area(0.07f, 0.36f, 0.95f, 0.59f)
        val missingPhoto = area(0.07f, 0.36f, 0.73f, 0.59f)

        assertEquals(card, CardShape.choose(card, missingPhoto))
    }

    @Test
    fun `something large stays with the paper answer`() {
        val book = area(0.1f, 0.2f, 0.9f, 0.7f)
        val found = area(0.11f, 0.21f, 0.89f, 0.69f)

        assertEquals(found, CardShape.choose(book, found))
    }

    @Test
    fun `without a card the paper answer is used`() {
        assertEquals(Quad.DEFAULT, CardShape.choose(null, Quad.DEFAULT))
    }
}

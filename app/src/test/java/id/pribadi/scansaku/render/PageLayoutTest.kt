package id.pribadi.scansaku.render

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageLayoutTest {
    private fun assertFits(imageWidth: Int, imageHeight: Int) {
        val box = PageLayout.fitOnA4(imageWidth, imageHeight)

        // Same proportions.
        assertEquals(imageWidth.toFloat() / imageHeight, box.width / box.height, 0.001f)
        // Centered.
        assertEquals(PageLayout.A4_WIDTH - box.x - box.width, box.x, 0.001f)
        assertEquals(PageLayout.A4_HEIGHT - box.y - box.height, box.y, 0.001f)
        // Not cut off.
        assertTrue(box.x >= -0.001f && box.y >= -0.001f)
        // As large as possible.
        assertTrue(box.x < 0.001f || box.y < 0.001f)
    }

    @Test
    fun `tall image fits on A4`() = assertFits(1000, 3000)

    @Test
    fun `wide image fits on A4`() = assertFits(3000, 1000)

    @Test
    fun `small image is placed the same way`() = assertFits(30, 40)

    @Test
    fun `a wide image gets a wide page`() {
        assertEquals(Box(0f, 0f, 842f, 421f), PageLayout.pageFor(2000, 1000))
    }

    @Test
    fun `A4 is 595 by 842 points`() {
        assertEquals(595f, PageLayout.A4_WIDTH, 0f)
        assertEquals(842f, PageLayout.A4_HEIGHT, 0f)
    }

    @Test
    fun `a card is placed twice at its real size, centered, front on top`() {
        val (front, back) = PageLayout.cardSlots()

        for (slot in listOf(front, back)) {
            assertEquals(242.6f, slot.width, 0.001f)
            assertEquals(153f, slot.height, 0.001f)
            assertEquals(PageLayout.A4_WIDTH - slot.x - slot.width, slot.x, 0.001f)
        }
        // Not on top of each other.
        assertTrue(back.y > front.y + front.height)
        // Centered from top to bottom as a pair.
        assertEquals(PageLayout.A4_HEIGHT - back.y - back.height, front.y, 0.001f)
    }
}

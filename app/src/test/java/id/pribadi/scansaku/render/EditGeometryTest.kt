package id.pribadi.scansaku.render

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class EditGeometryTest {
    private val corners = listOf(Point(0.1f, 0.2f), Point(0.8f, 0.15f), Point(0.9f, 0.85f), Point(0.15f, 0.9f))
    private val page = Page("p", listOf(Side("s", corners)))

    /** Not symmetric in any direction, so a wrong turn or flip cannot go unnoticed. */
    private val probe = Point(0.2f, 0.3f)

    private fun shown(page: Page, point: Point = probe) =
        EditGeometry.toShown(point, page.rotation, page.mirrored)

    private fun assertPoint(expected: Point, actual: Point) {
        assertEquals("x of $actual", expected.x, actual.x, 0.001f)
        assertEquals("y of $actual", expected.y, actual.y, 0.001f)
    }

    /** Every way a page can already be turned and flipped. */
    private val allStates = listOf(0, 90, 180, 270).flatMap { rotation ->
        listOf(page.copy(rotation = rotation), page.copy(rotation = rotation, mirrored = true))
    }

    @Test
    fun `turning right moves the top left corner to the top right`() {
        assertPoint(Point(1f, 0f), shown(EditGeometry.rotateRight(page), Point(0f, 0f)))
    }

    @Test
    fun `turning right turns what is on screen, whatever came before`() {
        for (state in allStates) {
            val before = shown(state)
            // A quarter turn clockwise sends (x, y) to (1 - y, x).
            assertPoint(Point(1 - before.y, before.x), shown(EditGeometry.rotateRight(state)))
        }
    }

    @Test
    fun `turning left undoes turning right`() {
        for (state in allStates) {
            assertEquals(state, EditGeometry.rotateLeft(EditGeometry.rotateRight(state)))
        }
    }

    @Test
    fun `four turns end where they started`() {
        var turned = page
        repeat(4) { turned = EditGeometry.rotateRight(turned) }

        assertEquals(page, turned)
    }

    @Test
    fun `left-right flip mirrors what is on screen, also on a turned page`() {
        for (state in allStates) {
            val before = shown(state)
            assertPoint(Point(1 - before.x, before.y), shown(EditGeometry.flipHorizontal(state)))
        }
    }

    @Test
    fun `top-bottom flip mirrors what is on screen, also on a turned page`() {
        for (state in allStates) {
            val before = shown(state)
            assertPoint(Point(before.x, 1 - before.y), shown(EditGeometry.flipVertical(state)))
        }
    }

    @Test
    fun `flipping twice changes nothing`() {
        for (state in allStates) {
            assertEquals(state, EditGeometry.flipHorizontal(EditGeometry.flipHorizontal(state)))
            assertEquals(state, EditGeometry.flipVertical(EditGeometry.flipVertical(state)))
        }
    }

    @Test
    fun `a point on screen can be traced back to the page`() {
        for (state in allStates) {
            assertPoint(probe, EditGeometry.fromShown(shown(state), state.rotation, state.mirrored))
        }
    }

    @Test
    fun `page corners land on the corners in the photo`() {
        val map = EditGeometry.PageMap(corners)

        listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f)).forEachIndexed { i, onPage ->
            assertPoint(corners[i], map.toPhoto(onPage))
        }
    }

    @Test
    fun `an erased spot stays on the same part of the photo after the corners move`() {
        // Strokes are stored as photo points, so only their place on the page changes.
        val inPhoto = EditGeometry.PageMap(corners).toPhoto(probe)
        val newCorners = listOf(Point(0f, 0f), Point(1f, 0.05f), Point(0.95f, 1f), Point(0.05f, 0.95f))
        val after = EditGeometry.PageMap(newCorners)

        assertPoint(inPhoto, after.toPhoto(after.toPage(inPhoto)))
    }

    @Test
    fun `a signature turns together with the page`() {
        val place = Point(0.7f, 0.9f)

        assertPoint(Point(0.1f, 0.7f), shown(EditGeometry.rotateRight(page), place))
    }

    @Test
    fun `a box drawn on a turned page is found on the unturned page`() {
        // On a page turned right, the box near the screen's top left is near the page's bottom left.
        val box = EditGeometry.boxOnPage(Point(0.1f, 0.2f), Point(0.4f, 0.3f), 90, false)

        assertPoint(Point(0.2f, 0.6f), box.first)
        assertPoint(Point(0.3f, 0.9f), box.second)
    }

    @Test
    fun `brush width is measured in the original photo`() {
        // The page is the middle half of the photo, so half the page width is a quarter of the photo.
        val half = listOf(Point(0.25f, 0.25f), Point(0.75f, 0.25f), Point(0.75f, 0.75f), Point(0.25f, 0.75f))

        val width = EditGeometry.PageMap(half).widthInPhoto(Point(0.5f, 0.5f), 0.5f, photoAspect = 1.5f)

        assertEquals(0.25f, width, 0.001f)
    }
}

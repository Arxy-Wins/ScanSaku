package id.pribadi.scansaku.ocr

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.PageType
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Side
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OrientationTest {
    private fun scores(a: Double, b: Double, c: Double, d: Double) = mapOf(0 to a, 90 to b, 180 to c, 270 to d)

    private fun page(rotation: Int = 0, checked: Boolean = false, type: PageType = PageType.NORMAL): Page {
        val corners = listOf(Point(0f, 0f), Point(1f, 0f), Point(1f, 1f), Point(0f, 1f))
        val sides = List(type.sideCount) { Side("s$it", corners) }
        return Page("p", sides, type, rotation = rotation, orientationChecked = checked)
    }

    @Test
    fun `an upright page is left alone`() {
        assertEquals(0, Orientation.decide(scores(300.0, 10.0, 5.0, 8.0)))
    }

    @Test
    fun `an upside down page is turned 180`() {
        assertEquals(180, Orientation.decide(scores(12.0, 6.0, 280.0, 9.0)))
    }

    @Test
    fun `a page on its side is turned 90 or 270`() {
        assertEquals(90, Orientation.decide(scores(8.0, 250.0, 14.0, 20.0)))
        assertEquals(270, Orientation.decide(scores(8.0, 20.0, 14.0, 250.0)))
    }

    @Test
    fun `little text means no turn`() {
        assertEquals(0, Orientation.decide(scores(0.0, 0.0, 30.0, 0.0)))
        assertEquals(0, Orientation.decide(emptyMap()))
    }

    @Test
    fun `a close call means no turn`() {
        // Another turn is better, but not clearly: a photo of a table, a logo, or a handwritten note.
        assertEquals(0, Orientation.decide(scores(150.0, 60.0, 200.0, 40.0)))
    }

    @Test
    fun `the turn is added to the manual rotation and the page is marked checked`() {
        val turned = Orientation.applied(page(rotation = 90), 270)
        assertEquals(0, turned.rotation)
        assertTrue(turned.orientationChecked)
    }

    @Test
    fun `fixing turns an unchecked page once`() = runBlocking {
        val fixer = OrientationFixer { _, _ -> scores(5.0, 4.0, 300.0, 6.0) }
        val first = fixer.fix(page(), { File("x") })
        assertEquals(180, first.rotation)
        assertTrue(first.orientationChecked)
        // Checked pages are never touched, so a manual rotation back is kept.
        assertEquals(0, fixer.fix(first.copy(rotation = 0), { File("x") }).rotation)
    }

    @Test
    fun `a failed read leaves the page unchecked and unturned`() = runBlocking {
        val fixer = OrientationFixer { _, _ -> throw IllegalStateException("no model") }
        val result = fixer.fix(page(), { File("x") })
        assertFalse(result.orientationChecked)
        assertEquals(0, result.rotation)
    }

    @Test
    fun `card pages are not turned`() = runBlocking {
        val fixer = OrientationFixer { _, _ -> scores(5.0, 4.0, 300.0, 6.0) }
        val result = fixer.fix(page(type = PageType.KTP), { File("x") })
        assertEquals(0, result.rotation)
        assertTrue(result.orientationChecked)
    }
}

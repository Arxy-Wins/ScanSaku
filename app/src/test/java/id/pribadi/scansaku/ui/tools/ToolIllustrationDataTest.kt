package id.pribadi.scansaku.ui.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The drawings in `assets/tool_illustrations.tsv` come from the approved design and must cover every tool (ui.md, Tab Alat). */
class ToolIllustrationDataTest {
    private val all = parseIllustrations(File("src/main/assets/tool_illustrations.tsv").readText())

    @Test
    fun everyToolHasADrawing() {
        Tool.entries.forEach { tool -> assertTrue("no drawing for $tool", all[tool.name].orEmpty().isNotEmpty()) }
        assertEquals(Tool.entries.size, all.size)
    }

    @Test
    fun onlyKnownShapesAreUsed() {
        all.values.flatten().forEach { assertTrue(it.tag, it.tag in setOf("path", "rect", "circle", "text")) }
    }

    @Test
    fun everyShapeHasWhatItNeedsToBeDrawn() {
        all.values.flatten().forEach { shape ->
            val needed = when (shape.tag) {
                "path" -> listOf("d")
                "rect" -> listOf("x", "y", "width", "height")
                "circle" -> listOf("cx", "cy", "r")
                else -> listOf("x", "y", "font-size")
            }
            needed.forEach { assertTrue("${shape.tag} lacks $it", it in shape.attrs) }
        }
    }

    @Test
    fun groupsAreFlattenedAndTextKeepsItsWords() {
        val shapes = parseIllustrations("T\t<g class=\"m in\"><rect x=\"1\" y=\"2\" width=\"3\" height=\"4\" fill=\"#FFFFFF\"/><text x=\"5\" y=\"6\" font-size=\"8\" text-anchor=\"middle\" fill=\"#000000\">PDF</text></g><circle cx=\"1\" cy=\"1\" r=\"1\"/>\n").getValue("T")
        assertEquals(listOf("rect", "text", "circle"), shapes.map { it.tag })
        assertEquals("PDF", shapes[1].text)
        assertEquals("3", shapes[0].attrs["width"])
    }
}

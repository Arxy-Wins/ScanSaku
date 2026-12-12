package id.pribadi.scansaku.tools

import id.pribadi.scansaku.ui.tools.Tool
import id.pribadi.scansaku.ui.tools.ToolGroup
import id.pribadi.scansaku.ui.tools.filterTools
import id.pribadi.scansaku.ui.tools.pushRecent
import id.pribadi.scansaku.ui.tools.recentFrom
import id.pribadi.scansaku.ui.tools.subtitleOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolCatalogTest {
    private val names = mapOf(
        Tool.EXCEL_TO_CSV to "Excel ke CSV",
        Tool.CSV_TO_EXCEL to "CSV ke Excel",
        Tool.MERGE_PDF to "Gabung PDF",
    )
    private fun nameOf(tool: Tool) = names[tool] ?: tool.name

    @Test
    fun `six groups with at most four tools each, every tool once`() {
        assertEquals(6, ToolGroup.entries.size)
        assertTrue(ToolGroup.entries.all { it.tools.size in 1..4 })
        assertEquals(Tool.entries.toSet(), ToolGroup.entries.flatMap { it.tools }.toSet())
        assertEquals(Tool.entries.size, ToolGroup.entries.flatMap { it.tools }.size)
    }

    @Test
    fun `blank search keeps everything`() {
        assertEquals(6, filterTools("  ", ::nameOf).size)
    }

    @Test
    fun `excel shows exactly the two spreadsheet tools`() {
        val found = filterTools("excel", ::nameOf)
        assertEquals(listOf(ToolGroup.TABLES), found.map { it.first })
        assertEquals(listOf(Tool.EXCEL_TO_CSV, Tool.CSV_TO_EXCEL), found.single().second)
    }

    @Test
    fun `no match leaves nothing`() {
        assertTrue(filterTools("paspor", ::nameOf).isEmpty())
    }

    @Test
    fun `a format name finds the tools that work with it`() {
        val heic = filterTools("heic", ::nameOf).flatMap { it.second }
        assertTrue(Tool.CONVERT_IMAGE in heic && Tool.SHRINK_FILE in heic)
        assertTrue(Tool.MERGE_PDF !in heic)
        assertEquals(listOf(Tool.CONVERT_IMAGE), filterTools("heif", ::nameOf).flatMap { it.second })
    }

    @Test
    fun `excel still shows only the two spreadsheet tools`() {
        assertEquals(listOf(Tool.EXCEL_TO_CSV, Tool.CSV_TO_EXCEL), filterTools("excel", ::nameOf).flatMap { it.second })
    }

    @Test
    fun `groups follow how often they are used, signatures last`() {
        assertEquals(
            listOf(ToolGroup.PHOTOS, ToolGroup.WORD, ToolGroup.FILES, ToolGroup.TABLES, ToolGroup.SLIDES, ToolGroup.SIGNATURES),
            ToolGroup.entries.toList(),
        )
    }

    @Test
    fun `the last four tools used come first, no repeats`() {
        assertEquals(listOf(Tool.MERGE_PDF), pushRecent(emptyList(), Tool.MERGE_PDF))
        assertEquals(listOf(Tool.WORD_TO_PDF, Tool.MERGE_PDF), pushRecent(listOf(Tool.MERGE_PDF), Tool.WORD_TO_PDF))
        assertEquals(listOf(Tool.MERGE_PDF, Tool.WORD_TO_PDF), pushRecent(listOf(Tool.WORD_TO_PDF, Tool.MERGE_PDF), Tool.MERGE_PDF))
        val four = listOf(Tool.WORD_TO_PDF, Tool.MERGE_PDF, Tool.SPLIT_PDF, Tool.SHRINK_FILE)
        assertEquals(listOf(Tool.EXCEL_TO_CSV) + four.take(3), pushRecent(four, Tool.EXCEL_TO_CSV))
    }

    @Test
    fun `saved names turn back into tools, unknown ones are dropped`() {
        assertEquals(listOf(Tool.MERGE_PDF, Tool.SPLIT_PDF), recentFrom("MERGE_PDF,GONE,SPLIT_PDF"))
        assertTrue(recentFrom("").isEmpty())
        assertTrue(recentFrom(null).isEmpty())
    }

    @Test
    fun `every tile has a subtitle, so tiles read evenly`() {
        Tool.entries.forEach { assertTrue("${it.name} has no subtitle", subtitleOf(it) != 0) }
    }
}

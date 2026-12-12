package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.FileOutputStream

class MarkdownWordTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun viaWord(blocks: List<Block>): List<Block> {
        val file = temp.newFile()
        FileOutputStream(file).use { DocxBuilder.write(blocks, it) }
        return DocxReader.read(file)
    }

    private val sample = """
        # Judul Besar

        Paragraf dengan **tebal**, *miring*, dan `kode`.

        ## Bagian

        - satu
        - dua
          - dua a

        1. pertama
        2. kedua

        | Nama | Umur |
        | --- | --- |
        | Budi | 30 |
        | Siti | 28 |

        ```
        val x = 1
        ```
    """.trimIndent()

    @Test
    fun `Markdown keeps headings, bold, italic, lists, tables and code`() {
        val blocks = Markdown.parse(sample)
        assertEquals(Block.Heading(1, listOf(Run("Judul Besar"))), blocks[0])
        val paragraph = blocks[1] as Block.Para
        assertEquals(
            listOf(Run("Paragraf dengan "), Run("tebal", bold = true), Run(", "), Run("miring", italic = true), Run(", dan "), Run("kode", code = true), Run(".")),
            paragraph.runs,
        )
        assertTrue(blocks.contains(Block.ListItem(false, 0, listOf(Run("satu")))))
        assertTrue(blocks.contains(Block.ListItem(false, 1, listOf(Run("dua a")))))
        assertTrue(blocks.contains(Block.ListItem(true, 0, listOf(Run("kedua")))))
        assertTrue(blocks.contains(Block.Table(listOf(listOf("Nama", "Umur"), listOf("Budi", "30"), listOf("Siti", "28")))))
        assertTrue(blocks.contains(Block.Code("val x = 1")))
    }

    @Test
    fun `Markdown to Word and back keeps the structure`() {
        val first = Markdown.parse(sample)
        val back = viaWord(first)
        assertEquals(first, back)
    }

    @Test
    fun `Word to Markdown writes headings, emphasis, lists and tables`() {
        val markdown = Markdown.write(viaWord(Markdown.parse(sample)))
        assertTrue(markdown.contains("# Judul Besar"))
        assertTrue(markdown.contains("## Bagian"))
        assertTrue(markdown.contains("**tebal**"))
        assertTrue(markdown.contains("*miring*"))
        assertTrue(markdown.contains("- satu"))
        assertTrue(markdown.contains("  - dua a"))
        assertTrue(markdown.contains("1. kedua"))
        assertTrue(markdown.contains("| Nama | Umur |"))
        assertTrue(markdown.contains("| --- | --- |"))
        assertTrue(markdown.contains("| Budi | 30 |"))
    }

    @Test
    fun `written Markdown reads back as the same blocks`() {
        val blocks = Markdown.parse(sample).filter { it !is Block.Code }
        assertEquals(blocks.map(::normal), Markdown.parse(Markdown.write(blocks)).map(::normal))
    }

    private fun normal(block: Block) = if (block is Block.ListItem && block.ordered) block.copy() else block

    @Test
    fun `pictures and internet links are not fetched, only their words are kept`() {
        val blocks = Markdown.parse("![gambar](http://x/y.png) dan [situs](https://contoh.id) <b>html</b>")
        assertEquals("gambar dan situs (https://contoh.id) <b>html</b>", (blocks.single() as Block.Para).runs.joinToString("") { it.text })
    }

    @Test
    fun `characters that mean something in Markdown are escaped when writing`() {
        val markdown = Markdown.write(listOf(Block.Para(listOf(Run("a*b_c [d] | e")))))
        assertEquals("a\\*b\\_c \\[d\\] \\| e\n", markdown)
        assertEquals("a*b_c [d] | e", (Markdown.parse(markdown).single() as Block.Para).runs.joinToString("") { it.text })
    }

    @Test
    fun `Word with a heading style, numbering and a table is read`() {
        val file = temp.newFile("w.docx")
        val ns = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\""
        java.util.zip.ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun put(n: String, t: String) { zip.putNextEntry(java.util.zip.ZipEntry(n)); zip.write(t.toByteArray()); zip.closeEntry() }
            put(
                "word/document.xml",
                "<w:document $ns><w:body>" +
                    "<w:p><w:pPr><w:pStyle w:val=\"Judul2\"/></w:pPr><w:r><w:t>Bab</w:t></w:r></w:p>" +
                    "<w:p><w:pPr><w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"5\"/></w:numPr></w:pPr><w:r><w:rPr><w:b w:val=\"0\"/><w:i/></w:rPr><w:t>poin</w:t></w:r></w:p>" +
                    "<w:tbl><w:tr><w:tc><w:p><w:r><w:t>A</w:t></w:r></w:p></w:tc><w:tc><w:p><w:r><w:t>B</w:t></w:r></w:p></w:tc></w:tr></w:tbl>" +
                    "</w:body></w:document>",
            )
            put(
                "word/numbering.xml",
                "<w:numbering $ns><w:abstractNum w:abstractNumId=\"2\"><w:lvl w:ilvl=\"0\"><w:numFmt w:val=\"decimal\"/></w:lvl></w:abstractNum>" +
                    "<w:num w:numId=\"5\"><w:abstractNumId w:val=\"2\"/></w:num></w:numbering>",
            )
        }
        val blocks = DocxReader.read(file)
        assertEquals(
            listOf(
                Block.Heading(2, listOf(Run("Bab"))),
                Block.ListItem(true, 0, listOf(Run("poin", italic = true))),
                Block.Table(listOf(listOf("A", "B"))),
            ),
            blocks,
        )
    }
}

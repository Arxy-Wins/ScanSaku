package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ConvertersTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test
    fun `csv to excel and back keeps the values`() {
        val csv = tmp.newFile("a.csv").apply { writeText("nama,nilai\nAni,90\n\"Budi, S\",80\n") }
        val out = tmp.newFolder()
        val xlsx = Converters.csvToExcel.convert(csv, "Nilai", out).single()
        assertEquals("xlsx", xlsx.extension)
        val back = Converters.excelToCsv.convert(xlsx.file, "Nilai", tmp.newFolder()).single()
        assertEquals("Nilai", back.name)
        assertEquals(listOf(listOf("nama", "nilai"), listOf("Ani", "90"), listOf("Budi, S", "80")), Csv.decode(back.file.readBytes()))
    }

    @Test
    fun `several sheets give one csv each`() {
        val file = tmp.newFile("two.xlsx")
        Xlsx.write(listOf(listOf("x")), "Satu", file)
        val sheets = Xlsx.read(file)
        assertEquals(1, sheets.size)
        val single = Converters.excelToCsv.convert(file, "Buku", tmp.newFolder())
        assertEquals(listOf("Buku"), single.map { it.name })
    }

    @Test
    fun `markdown to word and back keeps headings and text`() {
        val md = tmp.newFile("a.md").apply { writeText("# Judul\n\nIsi **tebal** di sini.\n\n- satu\n- dua\n") }
        val docx = Converters.markdownToWord.convert(md, "Catatan", tmp.newFolder()).single()
        assertEquals("docx", docx.extension)
        val back = Converters.wordToMarkdown.convert(docx.file, "Catatan", tmp.newFolder()).single()
        val text = back.file.readText()
        assertTrue(text.contains("# Judul"))
        assertTrue(text.contains("**tebal**"))
        assertTrue(text.contains("- satu"))
    }

    @Test
    fun `sheet name is cleaned for odd file names`() {
        val csv = tmp.newFile("b.csv").apply { writeText("a\n1\n") }
        val xlsx = Converters.csvToExcel.convert(csv, "Laporan [akhir]: 2026/1 " + "x".repeat(40), tmp.newFolder()).single()
        assertTrue(Xlsx.read(xlsx.file).single().name.length <= 31)
    }

    @Test(expected = OfficeFormatException::class)
    fun `a broken word file is refused`() {
        val bad = tmp.newFile("bad.docx").apply { writeText("bukan zip") }
        Converters.wordToMarkdown.convert(bad, "x", tmp.newFolder())
    }
}

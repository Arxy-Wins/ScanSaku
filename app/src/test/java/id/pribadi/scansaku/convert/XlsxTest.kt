package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class XlsxTest {
    @get:Rule
    val temp = TemporaryFolder()

    private fun zip(name: String, parts: Map<String, String>, maker: (ZipOutputStream) -> Unit = {}): File {
        val file = temp.newFile(name)
        ZipOutputStream(FileOutputStream(file)).use { out ->
            parts.forEach { (n, text) -> out.putNextEntry(ZipEntry(n)); out.write(text.toByteArray()); out.closeEntry() }
            maker(out)
        }
        return file
    }

    private val ns = "xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
        "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\""

    private fun workbook(vararg names: String) = "<workbook $ns><sheets>" +
        names.mapIndexed { i, n -> "<sheet name=\"$n\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>" }.joinToString("") +
        "</sheets></workbook>"

    private fun rels(count: Int) = "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
        (1..count).joinToString("") { "<Relationship Id=\"rId$it\" Type=\"x\" Target=\"worksheets/sheet$it.xml\"/>" } +
        "</Relationships>"

    private fun sheetXml(rows: String) = "<worksheet $ns><sheetData>$rows</sheetData></worksheet>"

    @Test
    fun `writing then reading gives the same rows, numbers and leading zeros intact`() {
        val rows = listOf(
            listOf("Nama", "HP", "NIK", "Jumlah", "Catatan"),
            listOf("Budi & <Siti>", "08123456789", "3201010101010001", "12.5", "a \"b\"\nbaris dua"),
            listOf("", "0", "007", "-3", " spasi "),
        )
        val file = temp.newFile("a.xlsx")
        Xlsx.write(rows, "Data", file)
        val sheets = Xlsx.read(file)
        assertEquals(1, sheets.size)
        assertEquals("Data", sheets[0].name)
        assertEquals(rows, sheets[0].rows)
    }

    @Test
    fun `reads several sheets, shared strings, formula results, booleans and dates`() {
        val styles = "<styleSheet $ns><numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy\"/></numFmts>" +
            "<cellXfs count=\"3\"><xf numFmtId=\"0\"/><xf numFmtId=\"14\"/><xf numFmtId=\"164\"/></cellXfs></styleSheet>"
        val shared = "<sst $ns><si><t>Halo</t></si><si><r><t>Du</t></r><r><t>nia</t></r></si></sst>"
        val s1 = sheetXml(
            "<row r=\"1\"><c r=\"A1\" t=\"s\"><v>0</v></c><c r=\"B1\" t=\"s\"><v>1</v></c></row>" +
                "<row r=\"2\"><c r=\"A2\"><f>1+1</f><v>2</v></c><c r=\"B2\" t=\"b\"><v>1</v></c>" +
                "<c r=\"C2\" s=\"1\"><v>46022</v></c><c r=\"D2\" s=\"2\"><v>46022.5</v></c>" +
                "<c r=\"E2\" t=\"str\"><f>A1</f><v>Halo</v></c></row>",
        )
        val s2 = sheetXml("<row r=\"3\"><c r=\"C3\" t=\"inlineStr\"><is><t>x</t></is></c></row>")
        val file = zip(
            "b.xlsx",
            mapOf(
                "xl/workbook.xml" to workbook("Satu", "Dua"),
                "xl/_rels/workbook.xml.rels" to rels(2),
                "xl/sharedStrings.xml" to shared,
                "xl/styles.xml" to styles,
                "xl/worksheets/sheet1.xml" to s1,
                "xl/worksheets/sheet2.xml" to s2,
            ),
        )
        val sheets = Xlsx.read(file)
        assertEquals(listOf("Satu", "Dua"), sheets.map { it.name })
        assertEquals(listOf("Halo", "Dunia", "", "", ""), sheets[0].rows[0])
        assertEquals(listOf("2", "TRUE", "2025-12-31", "2025-12-31 12:00:00", "Halo"), sheets[0].rows[1])
        // A sheet starting at row 3 keeps its empty rows so cells stay where they were.
        assertEquals(listOf(listOf("", "", ""), listOf("", "", ""), listOf("", "", "x")), sheets[1].rows)
    }

    @Test
    fun `Excel dates convert to the real calendar day`() {
        assertEquals("2000-01-01", Xlsx.excelDate("36526"))
        assertEquals("1900-03-01", Xlsx.excelDate("61"))
        assertEquals(null, Xlsx.excelDate("abc"))
    }

    @Test
    fun `a DOCTYPE is refused`() {
        val file = zip(
            "c.xlsx",
            mapOf(
                "xl/workbook.xml" to "<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY a \"b\">]>" + workbook("S"),
                "xl/_rels/workbook.xml.rels" to rels(1),
            ),
        )
        assertThrows(OfficeFormatException::class.java) { Xlsx.read(file) }
    }

    @Test
    fun `a zip that unpacks far larger than its limit is refused`() {
        val file = zip("d.zip", mapOf("big.xml" to "a".repeat(200_000)))
        OfficeZip(file, maxUnpackedBytes = 1_000).use { zip ->
            assertThrows(OfficeFormatException::class.java) { zip.read("big.xml") }
        }
        OfficeZip(file).use { assertEquals(200_000, it.read("big.xml")!!.size) }
    }

    @Test
    fun `too many entries are refused`() {
        val file = zip("e.zip", (1..5).associate { "f$it.xml" to "<a/>" })
        assertThrows(OfficeFormatException::class.java) { OfficeZip(file, maxEntries = 3) }
    }

    @Test
    fun `a file that is not a zip is refused with a clear error`() {
        val file = temp.newFile("f.xlsx").also { it.writeText("not a zip") }
        assertThrows(OfficeFormatException::class.java) { Xlsx.read(file) }
    }

    @Test
    fun `an xlsx without sheets is refused`() {
        val file = zip("g.xlsx", mapOf("other.xml" to "<a/>"))
        assertThrows(OfficeFormatException::class.java) { Xlsx.read(file) }
        assertTrue(true)
    }
}

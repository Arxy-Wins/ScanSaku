package id.pribadi.scansaku.convert

import org.w3c.dom.Element
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One sheet as text: every row has the same number of fields. */
class Sheet(val name: String, val rows: List<List<String>>)

/** Reads and writes .xlsx without any library: only cell values, no styles or formulas. */
object Xlsx {
    private const val MAX_COLUMNS = 1000
    private const val MAX_ROWS = 200_000
    private const val MAX_CELLS = 2_000_000

    /** Every sheet of [file], in the order of the workbook. Formulas give their last result. */
    fun read(file: File): List<Sheet> = OfficeZip(file).use { zip ->
        val workbook = zip.xml("xl/workbook.xml") ?: throw OfficeFormatException("Not an Excel file")
        val relations = zip.xml("xl/_rels/workbook.xml.rels")
            ?.elements("Relationship")?.associate { it.getAttribute("Id") to it.getAttribute("Target") }.orEmpty()
        val strings = zip.xml("xl/sharedStrings.xml")?.elements("si")?.map { it.allText() }.orEmpty()
        val dateStyles = dateStyles(zip)
        workbook.elements("sheet").mapNotNull { sheet ->
            val target = relations[sheet.getAttribute("r:id")] ?: return@mapNotNull null
            val path = if (target.startsWith("/")) target.removePrefix("/") else "xl/$target"
            val xml = zip.xml(path) ?: return@mapNotNull null
            Sheet(sheet.getAttribute("name"), cells(xml.elements("row"), strings, dateStyles))
        }.also { if (it.isEmpty()) throw OfficeFormatException("No sheets") }
    }

    private fun cells(rowElements: List<Element>, strings: List<String>, dateStyles: Set<Int>): List<List<String>> {
        if (rowElements.size > MAX_ROWS) throw OfficeFormatException("Too many rows")
        var total = 0
        val grid = mutableListOf<MutableMap<Int, String>>()
        var width = 0
        var nextRow = 0
        for (row in rowElements) {
            val index = row.getAttribute("r").toIntOrNull()?.minus(1) ?: nextRow
            while (grid.size <= index && grid.size < MAX_ROWS) grid.add(mutableMapOf())
            if (index >= grid.size) throw OfficeFormatException("Too many rows")
            nextRow = index + 1
            var nextColumn = 0
            for (cell in row.children("c")) {
                val column = columnOf(cell.getAttribute("r")) ?: nextColumn
                nextColumn = column + 1
                if (column >= MAX_COLUMNS) throw OfficeFormatException("Too many columns")
                if (++total > MAX_CELLS) throw OfficeFormatException("Too many cells")
                val value = valueOf(cell, strings, dateStyles)
                if (value.isNotEmpty()) grid[index][column] = value
                width = maxOf(width, column + 1)
            }
        }
        return grid.map { row -> List(width) { row[it].orEmpty() } }.dropLastWhile { row -> row.all { it.isEmpty() } }
    }

    private fun valueOf(cell: Element, strings: List<String>, dateStyles: Set<Int>): String {
        val type = cell.getAttribute("t")
        val raw = cell.child("v")?.textContent.orEmpty()
        return when (type) {
            "s" -> raw.toIntOrNull()?.let { strings.getOrNull(it) }.orEmpty()
            "inlineStr" -> cell.child("is")?.allText().orEmpty()
            "b" -> if (raw == "1") "TRUE" else "FALSE"
            "str", "e" -> raw
            else -> {
                val style = cell.getAttribute("s").toIntOrNull()
                if (raw.isNotEmpty() && style != null && style in dateStyles) excelDate(raw) ?: raw else raw
            }
        }
    }

    /** "B3" is column 1. */
    private fun columnOf(reference: String): Int? {
        val letters = reference.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return null
        return letters.fold(0) { acc, c -> acc * 26 + (c - 'A' + 1) } - 1
    }

    /** The cell styles that show a date or time. */
    private fun dateStyles(zip: OfficeZip): Set<Int> {
        val styles = zip.xml("xl/styles.xml") ?: return emptySet()
        val custom = styles.elements("numFmt").associate { it.getAttribute("numFmtId") to it.getAttribute("formatCode") }
        val formats = styles.elements("cellXfs").firstOrNull()?.children("xf").orEmpty()
        return formats.mapIndexedNotNull { index, xf ->
            val id = xf.getAttribute("numFmtId")
            val builtIn = id.toIntOrNull()?.let { it in BUILT_IN_DATE_FORMATS } == true
            val code = custom[id]
            if (builtIn || (code != null && isDateFormat(code))) index else null
        }.toSet()
    }

    private val BUILT_IN_DATE_FORMATS = (14..22) + (27..36) + (45..47) + (50..58)

    private fun isDateFormat(code: String): Boolean {
        // Quoted text and [colors] are not part of the format.
        val stripped = code.replace(Regex("\"[^\"]*\""), "").replace(Regex("\\[[^]]*]"), "").replace("\\", "")
        return stripped.any { it in "dmyhsDMYHS" } && !stripped.contains("General", ignoreCase = true)
    }

    /** An Excel day count (1900 system) as yyyy-MM-dd, with the time when there is one. */
    internal fun excelDate(raw: String): String? {
        val serial = raw.toDoubleOrNull() ?: return null
        if (serial < 1.0 || serial > 2_958_465.0) return null
        val days = serial.toLong()
        // Excel counts 1900 as a leap year; days from 61 on are one too high against the real calendar.
        val epochDay = days - 25569 - (if (days < 61) -1 else 0)
        val date = java.time.LocalDate.ofEpochDay(epochDay)
        val seconds = Math.round((serial - days) * 86400.0).toInt()
        return if (seconds == 0) date.toString()
        else "%s %02d:%02d:%02d".format(date, seconds / 3600, seconds % 3600 / 60, seconds % 60)
    }

    /**
     * Writes [rows] as a one-sheet workbook. A value that is a plain number stays a number; one with a
     * leading zero (phone numbers) or more than 15 digits (NIK) is written as text so it stays intact.
     */
    fun write(rows: List<List<String>>, sheetName: String, out: File) {
        ZipOutputStream(FileOutputStream(out)).use { zip ->
            fun put(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            put("[Content_Types].xml", CONTENT_TYPES)
            put("_rels/.rels", ROOT_RELS)
            put("xl/workbook.xml", workbook(sheetName))
            put("xl/_rels/workbook.xml.rels", WORKBOOK_RELS)
            put("xl/worksheets/sheet1.xml", sheet(rows))
        }
    }

    private fun sheet(rows: List<List<String>>): String {
        val body = StringBuilder()
        rows.forEachIndexed { r, row ->
            body.append("<row r=\"${r + 1}\">")
            row.forEachIndexed { c, value ->
                if (value.isEmpty()) return@forEachIndexed
                val ref = columnName(c) + (r + 1)
                if (isPlainNumber(value)) {
                    body.append("<c r=\"$ref\"><v>$value</v></c>")
                } else {
                    body.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escape(value)}</t></is></c>")
                }
            }
            body.append("</row>")
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>$body</sheetData></worksheet>"
    }

    private val NUMBER = Regex("-?(0|[1-9]\\d{0,14})(\\.\\d{1,15})?")

    private fun isPlainNumber(value: String) = NUMBER.matches(value)

    private fun columnName(index: Int): String {
        var n = index + 1
        val out = StringBuilder()
        while (n > 0) {
            n--
            out.insert(0, 'A' + n % 26)
            n /= 26
        }
        return out.toString()
    }

    private fun escape(text: String): String {
        val out = StringBuilder()
        for (c in text) {
            when {
                c == '&' -> out.append("&amp;")
                c == '<' -> out.append("&lt;")
                c == '>' -> out.append("&gt;")
                c == '"' -> out.append("&quot;")
                // Control characters other than tab and newlines are not allowed in XML.
                c.code < 0x20 && c != '\t' && c != '\n' && c != '\r' -> Unit
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    private fun workbook(name: String): String {
        val safe = escape(name.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().take(31).ifEmpty { "Sheet1" })
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"$safe\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
    }

    private const val CONTENT_TYPES = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
        "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
        "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
        "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
        "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
        "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
        "</Types>"
    private const val ROOT_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
        "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
        "</Relationships>"
    private const val WORKBOOK_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
        "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
        "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>" +
        "</Relationships>"
}

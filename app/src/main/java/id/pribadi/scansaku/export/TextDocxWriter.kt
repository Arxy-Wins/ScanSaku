package id.pribadi.scansaku.export

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * A Word file with only the recognised text, one page break between pages, so it can be edited.
 * The layout of the scan is not kept (FR-065).
 */
class TextDocxWriter(output: OutputStream) {
    private val zip = ZipOutputStream(output)
    private val body = StringBuilder()
    private var pages = 0

    /** A page of paragraphs. A page without text still counts, so page breaks stay where they were. */
    fun addPage(paragraphs: List<String>) {
        pages++
        val breakBefore = if (pages > 1) "<w:pPr><w:pageBreakBefore/></w:pPr>" else ""
        if (paragraphs.isEmpty()) {
            body.append("<w:p>$breakBefore</w:p>")
            return
        }
        paragraphs.forEachIndexed { index, text ->
            val properties = if (index == 0) breakBefore else ""
            body.append("<w:p>$properties<w:r><w:t xml:space=\"preserve\">${escape(text)}</w:t></w:r></w:p>")
        }
    }

    /** Writes the parts. The caller closes the stream. */
    fun finish() {
        check(pages > 0) { "A document needs at least one page" }
        add("[Content_Types].xml", CONTENT_TYPES)
        add("_rels/.rels", ROOT_RELATIONSHIPS)
        add(
            "word/document.xml",
            HEADER + """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$body""" +
                """<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440" """ +
                """w:header="0" w:footer="0" w:gutter="0"/></w:sectPr></w:body></w:document>""",
        )
        zip.finish()
    }

    private fun add(name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray())
        zip.closeEntry()
    }

    private fun escape(text: String): String {
        val out = StringBuilder()
        for (c in text) {
            when {
                c == '&' -> out.append("&amp;")
                c == '<' -> out.append("&lt;")
                c == '>' -> out.append("&gt;")
                c.code < 0x20 -> out.append(' ')
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    private companion object {
        const val HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
        const val OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006"
        const val CONTENT_TYPES = HEADER +
            """<Types xmlns="$PACKAGE/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""" +
            """</Types>"""
        const val ROOT_RELATIONSHIPS = HEADER +
            """<Relationships xmlns="$PACKAGE/relationships">""" +
            """<Relationship Id="rId1" Type="$OFFICE/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""
    }
}

package id.pribadi.scansaku.export

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * A minimal Word file: A4 pages with one JPEG each. Images are written as they arrive to save
 * memory; the text of the document, which only points at them, comes last.
 */
class DocxWriter(output: OutputStream) {
    private val zip = ZipOutputStream(output)
    private val sizes = mutableListOf<Pair<Long, Long>>()

    /** [jpeg] must be freshly encoded from the rendered page, without EXIF data. */
    fun addPage(jpeg: ByteArray, widthPx: Int, heightPx: Int) {
        require(!hasExif(jpeg)) { "Exported images must not carry EXIF data" }
        require(widthPx > 0 && heightPx > 0) { "Image size must be positive" }
        // A little smaller than the space between the margins, or Word adds blank pages.
        val scale = 0.98 * minOf(CONTENT_WIDTH.toDouble() / widthPx, CONTENT_HEIGHT.toDouble() / heightPx)
        sizes += (widthPx * scale).toLong() to (heightPx * scale).toLong()
        add("word/media/image${sizes.size}.jpeg", jpeg)
    }

    /** Writes the remaining parts. The caller closes the stream. */
    fun finish() {
        check(sizes.isNotEmpty()) { "A document needs at least one page" }
        add("[Content_Types].xml", CONTENT_TYPES)
        add("_rels/.rels", ROOT_RELATIONSHIPS)
        add("word/_rels/document.xml.rels", imageRelationships())
        add("word/document.xml", document())
        zip.finish()
    }

    private fun add(name: String, content: String) = add(name, content.toByteArray())

    private fun add(name: String, content: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content)
        zip.closeEntry()
    }

    private fun imageRelationships(): String {
        val all = (1..sizes.size).joinToString("") {
            """<Relationship Id="rId$it" Type="$OFFICE/relationships/image" Target="media/image$it.jpeg"/>"""
        }
        return """$HEADER<Relationships xmlns="$PACKAGE/relationships">$all</Relationships>"""
    }

    private fun document(): String {
        val pages = sizes.mapIndexed { index, (width, height) -> page(index + 1, width, height) }
            .joinToString("")
        return HEADER +
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
            """xmlns:r="$OFFICE/relationships" """ +
            """xmlns:wp="$DRAWING/wordprocessingDrawing" """ +
            """xmlns:a="$DRAWING/main" """ +
            """xmlns:pic="$DRAWING/picture">""" +
            "<w:body>$pages" +
            """<w:sectPr><w:pgSz w:w="$PAGE_WIDTH" w:h="$PAGE_HEIGHT"/>""" +
            """<w:pgMar w:top="$MARGIN" w:right="$MARGIN" w:bottom="$MARGIN" w:left="$MARGIN" """ +
            """w:header="0" w:footer="0" w:gutter="0"/></w:sectPr>""" +
            "</w:body></w:document>"
    }

    private fun page(number: Int, width: Long, height: Long): String {
        val newPage = if (number > 1) "<w:pageBreakBefore/>" else ""
        return """<w:p><w:pPr>$newPage<w:spacing w:before="0" w:after="0" w:line="240" w:lineRule="auto"/><w:jc w:val="center"/></w:pPr>""" +
            """<w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0">""" +
            """<wp:extent cx="$width" cy="$height"/>""" +
            """<wp:docPr id="$number" name="Halaman $number"/>""" +
            """<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect="1"/></wp:cNvGraphicFramePr>""" +
            """<a:graphic><a:graphicData uri="$DRAWING/picture"><pic:pic>""" +
            """<pic:nvPicPr><pic:cNvPr id="$number" name="image$number.jpeg"/><pic:cNvPicPr/></pic:nvPicPr>""" +
            """<pic:blipFill><a:blip r:embed="rId$number"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
            """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$width" cy="$height"/></a:xfrm>""" +
            """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""" +
            """</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
    }

    private companion object {
        /** A4 and half inch margins, in twips (1/20 point). */
        const val PAGE_WIDTH = 11906
        const val PAGE_HEIGHT = 16838
        const val MARGIN = 720

        /** The space between the margins in EMU, the unit pictures are measured in. */
        val CONTENT_WIDTH = (PAGE_WIDTH - 2 * MARGIN) * 635L
        val CONTENT_HEIGHT = (PAGE_HEIGHT - 2 * MARGIN) * 635L

        const val HEADER = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""
        const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
        const val OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006"
        const val DRAWING = "http://schemas.openxmlformats.org/drawingml/2006"

        const val CONTENT_TYPES = HEADER +
            """<Types xmlns="$PACKAGE/content-types">""" +
            """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
            """<Default Extension="jpeg" ContentType="image/jpeg"/>""" +
            """<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""" +
            """</Types>"""

        const val ROOT_RELATIONSHIPS = HEADER +
            """<Relationships xmlns="$PACKAGE/relationships">""" +
            """<Relationship Id="rId1" Type="$OFFICE/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""
    }
}

package id.pribadi.scansaku.convert

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Writes [Block]s as an editable .docx: real heading styles, bullet and numbered lists, tables, and code. */
object DocxBuilder {
    fun write(blocks: List<Block>, output: OutputStream) {
        val body = StringBuilder()
        val images = mutableListOf<Pair<String, ByteArray>>() // media file name to bytes; relationship id = rId(index + 3)
        val numberings = mutableListOf<Int>() // abstract ids of each w:num; numId = index + 1
        var inList: Boolean? = null
        var currentNum = 0
        for ((index, block) in blocks.withIndex()) {
            if (block is Block.ListItem && block.level == 0) {
                val startsNew = inList == null || inList != block.ordered
                if (startsNew) { numberings += if (block.ordered) ORDERED else BULLET; currentNum = numberings.size }
            }
            when (block) {
                is Block.ListItem -> {
                    if (currentNum == 0) { numberings += if (block.ordered) ORDERED else BULLET; currentNum = numberings.size }
                    inList = block.ordered
                    body.append("<w:p><w:pPr><w:pStyle w:val=\"ListParagraph\"/><w:numPr><w:ilvl w:val=\"${block.level.coerceIn(0, 8)}\"/><w:numId w:val=\"$currentNum\"/></w:numPr></w:pPr>${runs(block.runs)}</w:p>")
                }
                else -> {
                    inList = null
                    currentNum = 0
                    when (block) {
                        is Block.Heading -> body.append("<w:p><w:pPr><w:pStyle w:val=\"Heading${block.level}\"/></w:pPr>${runs(block.runs)}</w:p>")
                        is Block.Para -> body.append("<w:p>${runs(block.runs)}</w:p>")
                        is Block.Code -> block.text.split('\n').forEach {
                            body.append("<w:p><w:pPr><w:pStyle w:val=\"Code\"/></w:pPr><w:r><w:t xml:space=\"preserve\">${escape(it)}</w:t></w:r></w:p>")
                        }
                        is Block.Table -> body.append(table(block))
                        is Block.Image -> {
                            val name = "image${images.size + 1}.${if (block.extension == "jpeg") "jpg" else block.extension}"
                            images += name to block.bytes
                            body.append(picture(images.size, block))
                        }
                        is Block.ListItem -> Unit
                    }
                }
            }
            if (index == blocks.lastIndex && block is Block.Table) body.append("<w:p/>")
        }
        if (body.isEmpty()) body.append("<w:p/>")
        ZipOutputStream(output).use { zip ->
            fun put(name: String, text: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val kinds = images.map { it.first.substringAfterLast('.') }.toSet()
            put(
                "[Content_Types].xml",
                CONTENT_TYPES.replace("</Types>", kinds.joinToString("") { "<Default Extension=\"$it\" ContentType=\"image/${if (it == "jpg") "jpeg" else it}\"/>" } + "</Types>"),
            )
            put("_rels/.rels", ROOT_RELS)
            put(
                "word/_rels/document.xml.rels",
                DOCUMENT_RELS.replace(
                    "</Relationships>",
                    images.mapIndexed { i, (name, _) -> "<Relationship Id=\"rId${i + 3}\" Type=\"$OFFICE/relationships/image\" Target=\"media/$name\"/>" }.joinToString("") + "</Relationships>",
                ),
            )
            for ((name, bytes) in images) {
                zip.putNextEntry(ZipEntry("word/media/$name")); zip.write(bytes); zip.closeEntry()
            }
            put("word/styles.xml", STYLES)
            put("word/numbering.xml", numbering(numberings))
            put(
                "word/document.xml",
                "$HEADER<w:document xmlns:w=\"$W\" xmlns:r=\"$OFFICE/relationships\" xmlns:wp=\"$WP\" xmlns:a=\"$A\" xmlns:pic=\"$PIC\"><w:body>$body<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/>" +
                    "<w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"720\" w:footer=\"720\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>",
            )
        }
    }

    /** A picture in its own paragraph, scaled to the text width (6 inches) when wider. */
    private fun picture(number: Int, image: Block.Image): String {
        val (pw, ph) = ImageSize.of(image.bytes) ?: (400 to 300)
        val maxWidth = 5486400L
        var cx = pw * 9525L
        var cy = ph * 9525L
        if (cx > maxWidth) { cy = cy * maxWidth / cx; cx = maxWidth }
        val id = "rId${number + 2}"
        return "<w:p><w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"$cx\" cy=\"$cy\"/>" +
            "<wp:docPr id=\"$number\" name=\"Picture $number\"/><a:graphic><a:graphicData uri=\"$PIC\"><pic:pic>" +
            "<pic:nvPicPr><pic:cNvPr id=\"$number\" name=\"image$number\"/><pic:cNvPicPr/></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"$id\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>" +
            "</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"
    }

    private fun runs(runs: List<Run>): String = runs.joinToString("") { run ->
        val properties = (if (run.bold) "<w:b/>" else "") + (if (run.italic) "<w:i/>" else "") +
            (if (run.code) "<w:rFonts w:ascii=\"Consolas\" w:hAnsi=\"Consolas\"/>" else "")
        val parts = run.text.split('\n').joinToString("<w:br/>") { line ->
            line.split('\t').joinToString("<w:tab/>") { "<w:t xml:space=\"preserve\">${escape(it)}</w:t>" }
        }
        "<w:r>${if (properties.isEmpty()) "" else "<w:rPr>$properties</w:rPr>"}$parts</w:r>"
    }

    private fun table(table: Block.Table): String {
        val rows = table.rows.mapIndexed { index, row ->
            val bold = if (index == 0) "<w:rPr><w:b/></w:rPr>" else ""
            "<w:tr>" + row.joinToString("") { cell ->
                "<w:tc><w:p><w:r>$bold<w:t xml:space=\"preserve\">${escape(cell)}</w:t></w:r></w:p></w:tc>"
            } + "</w:tr>"
        }.joinToString("")
        return "<w:tbl><w:tblPr><w:tblStyle w:val=\"TableGrid\"/><w:tblW w:w=\"0\" w:type=\"auto\"/></w:tblPr>$rows</w:tbl>"
    }

    private fun numbering(numberings: List<Int>): String {
        fun abstractNum(id: Int, format: String, text: (Int) -> String) =
            "<w:abstractNum w:abstractNumId=\"$id\"><w:multiLevelType w:val=\"hybridMultilevel\"/>" +
                (0..8).joinToString("") { level ->
                    "<w:lvl w:ilvl=\"$level\"><w:start w:val=\"1\"/><w:numFmt w:val=\"$format\"/><w:lvlText w:val=\"${text(level)}\"/>" +
                        "<w:lvlJc w:val=\"left\"/><w:pPr><w:ind w:left=\"${720 * (level + 1)}\" w:hanging=\"360\"/></w:pPr></w:lvl>"
                } + "</w:abstractNum>"
        val nums = numberings.mapIndexed { index, abstract ->
            "<w:num w:numId=\"${index + 1}\"><w:abstractNumId w:val=\"$abstract\"/>" +
                (if (abstract == ORDERED) "<w:lvlOverride w:ilvl=\"0\"><w:startOverride w:val=\"1\"/></w:lvlOverride>" else "") + "</w:num>"
        }.joinToString("")
        return "$HEADER<w:numbering xmlns:w=\"$W\">" + abstractNum(BULLET, "bullet") { "•" } +
            abstractNum(ORDERED, "decimal") { "%${it + 1}." } + nums + "</w:numbering>"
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

    private const val BULLET = 0
    private const val ORDERED = 1
    private const val HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
    private const val W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
    private const val PACKAGE = "http://schemas.openxmlformats.org/package/2006"
    private const val WP = "http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
    private const val A = "http://schemas.openxmlformats.org/drawingml/2006/main"
    private const val PIC = "http://schemas.openxmlformats.org/drawingml/2006/picture"
    private const val OFFICE = "http://schemas.openxmlformats.org/officeDocument/2006"

    private val CONTENT_TYPES = HEADER + "<Types xmlns=\"$PACKAGE/content-types\">" +
        "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
        "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
        "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
        "<Override PartName=\"/word/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml\"/>" +
        "<Override PartName=\"/word/numbering.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml\"/>" +
        "</Types>"
    private val ROOT_RELS = HEADER + "<Relationships xmlns=\"$PACKAGE/relationships\">" +
        "<Relationship Id=\"rId1\" Type=\"$OFFICE/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>"
    private val DOCUMENT_RELS = HEADER + "<Relationships xmlns=\"$PACKAGE/relationships\">" +
        "<Relationship Id=\"rId1\" Type=\"$OFFICE/relationships/styles\" Target=\"styles.xml\"/>" +
        "<Relationship Id=\"rId2\" Type=\"$OFFICE/relationships/numbering\" Target=\"numbering.xml\"/></Relationships>"

    private val STYLES = HEADER + "<w:styles xmlns:w=\"$W\">" +
        "<w:style w:type=\"paragraph\" w:default=\"1\" w:styleId=\"Normal\"><w:name w:val=\"Normal\"/><w:pPr><w:spacing w:after=\"120\" w:line=\"264\" w:lineRule=\"auto\"/></w:pPr></w:style>" +
        (1..6).joinToString("") { level ->
            "<w:style w:type=\"paragraph\" w:styleId=\"Heading$level\"><w:name w:val=\"heading $level\"/><w:basedOn w:val=\"Normal\"/><w:next w:val=\"Normal\"/>" +
                "<w:pPr><w:keepNext/><w:spacing w:before=\"240\" w:after=\"120\"/><w:outlineLvl w:val=\"${level - 1}\"/></w:pPr>" +
                "<w:rPr><w:b/><w:sz w:val=\"${listOf(36, 32, 28, 26, 24, 22)[level - 1]}\"/></w:rPr></w:style>"
        } +
        "<w:style w:type=\"paragraph\" w:styleId=\"ListParagraph\"><w:name w:val=\"List Paragraph\"/><w:basedOn w:val=\"Normal\"/><w:pPr><w:spacing w:after=\"60\"/></w:pPr></w:style>" +
        "<w:style w:type=\"paragraph\" w:styleId=\"Code\"><w:name w:val=\"Code\"/><w:basedOn w:val=\"Normal\"/><w:pPr><w:spacing w:after=\"0\"/></w:pPr><w:rPr><w:rFonts w:ascii=\"Consolas\" w:hAnsi=\"Consolas\"/><w:sz w:val=\"20\"/></w:rPr></w:style>" +
        "<w:style w:type=\"table\" w:styleId=\"TableGrid\"><w:name w:val=\"Table Grid\"/><w:tblPr><w:tblBorders>" +
        listOf("top", "left", "bottom", "right", "insideH", "insideV").joinToString("") { "<w:$it w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"808080\"/>" } +
        "</w:tblBorders></w:tblPr></w:style></w:styles>"
}

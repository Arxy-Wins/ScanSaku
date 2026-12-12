package id.pribadi.scansaku.convert

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One slide to write: a title, bullets, and pictures; or [full] for one picture over the whole slide (PDF ke PowerPoint). */
class SlideSpec(
    val title: String? = null,
    val bullets: List<SlideParagraph> = emptyList(),
    val pictures: List<Pair<ByteArray, String>> = emptyList(),
    val full: Boolean = false,
)

/** Writes slides as an editable .pptx: real title and text boxes, bullets with levels, pictures in place (FR-074, FR-076). */
object PptxWriter {
    private const val EMU_PER_INCH = 914400L
    const val WIDE_W = 12192000L
    const val WIDE_H = 6858000L

    fun write(slides: List<SlideSpec>, output: OutputStream, widthEmu: Long = WIDE_W, heightEmu: Long = WIDE_H) {
        require(slides.isNotEmpty()) { "A presentation needs at least one slide" }
        Stream(output, widthEmu, heightEmu).use { stream ->
            slides.forEach(stream::addSlide)
            stream.finish()
        }
    }

    /**
     * Writes one slide at a time, so a long deck (PDF ke PowerPoint, up to 500 pages) never holds all its pictures in memory.
     * Call [addSlide] for each slide, then [finish]; the caller's stream is closed by [close].
     */
    class Stream(output: OutputStream, private val widthEmu: Long = WIDE_W, private val heightEmu: Long = WIDE_H) : AutoCloseable {
        private val zip = ZipOutputStream(output)
        private var count = 0
        private var mediaCount = 0
        private val extensions = mutableSetOf<String>()

        private fun put(name: String, text: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(text.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        fun addSlide(spec: SlideSpec) {
            count++
            val rels = StringBuilder("<Relationship Id=\"rId1\" Type=\"$REL/slideLayout\" Target=\"../slideLayouts/slideLayout1.xml\"/>")
            val ids = spec.pictures.mapIndexed { i, (bytes, extension) ->
                val name = "image${++mediaCount}.$extension"
                extensions += extension
                zip.putNextEntry(ZipEntry("ppt/media/$name")); zip.write(bytes); zip.closeEntry()
                val id = "rId${i + 2}"
                rels.append("<Relationship Id=\"$id\" Type=\"$REL/image\" Target=\"../media/$name\"/>")
                id
            }
            put("ppt/slides/slide$count.xml", slide(spec, ids, widthEmu, heightEmu))
            put("ppt/slides/_rels/slide$count.xml.rels", "$REL_HEADER$rels</Relationships>")
        }

        fun finish() {
            require(count > 0) { "A presentation needs at least one slide" }
            put("[Content_Types].xml", contentTypes(count, extensions))
            put("_rels/.rels", "$REL_HEADER<Relationship Id=\"rId1\" Type=\"$REL/officeDocument\" Target=\"ppt/presentation.xml\"/></Relationships>")
            put("ppt/presentation.xml", presentation(count, widthEmu, heightEmu))
            put("ppt/_rels/presentation.xml.rels", presentationRels(count))
            put("ppt/slideMasters/slideMaster1.xml", MASTER)
            put(
                "ppt/slideMasters/_rels/slideMaster1.xml.rels",
                "$REL_HEADER<Relationship Id=\"rId1\" Type=\"$REL/slideLayout\" Target=\"../slideLayouts/slideLayout1.xml\"/>" +
                    "<Relationship Id=\"rId2\" Type=\"$REL/theme\" Target=\"../theme/theme1.xml\"/></Relationships>",
            )
            put("ppt/slideLayouts/slideLayout1.xml", LAYOUT)
            put(
                "ppt/slideLayouts/_rels/slideLayout1.xml.rels",
                "$REL_HEADER<Relationship Id=\"rId1\" Type=\"$REL/slideMaster\" Target=\"../slideMasters/slideMaster1.xml\"/></Relationships>",
            )
            put("ppt/theme/theme1.xml", THEME)
        }

        override fun close() = zip.close()
    }

    private fun slide(slide: SlideSpec, pictureIds: List<String>, slideW: Long, slideH: Long): String {
        val shapes = StringBuilder()
        var id = 2
        if (slide.full && slide.pictures.isNotEmpty()) {
            val size = ImageSize.of(slide.pictures[0].first)
            val box = if (size == null) SlideBox(0, 0, slideW, slideH) else {
                val scale = minOf(slideW.toDouble() / size.first, slideH.toDouble() / size.second)
                val w = (size.first * scale).toLong()
                val h = (size.second * scale).toLong()
                SlideBox((slideW - w) / 2, (slideH - h) / 2, w, h)
            }
            shapes.append(picture(id++, pictureIds[0], box))
        } else {
            val margin = EMU_PER_INCH / 2
            val titleBox = SlideBox(margin, margin / 2, slideW - 2 * margin, EMU_PER_INCH)
            if (!slide.title.isNullOrBlank()) shapes.append(title(id++, slide.title, titleBox))
            val top = titleBox.y + titleBox.height + margin / 2
            val bodyHeight = slideH - top - margin
            val hasPictures = slide.pictures.isNotEmpty()
            val textWidth = if (hasPictures && slide.bullets.isNotEmpty()) (slideW - 2 * margin) * 55 / 100 else slideW - 2 * margin
            if (slide.bullets.isNotEmpty()) shapes.append(body(id++, slide.bullets, SlideBox(margin, top, textWidth, bodyHeight)))
            if (hasPictures) {
                val left = if (slide.bullets.isNotEmpty()) margin + textWidth + margin / 2 else margin
                val area = SlideBox(left, top, slideW - margin - left, bodyHeight)
                val each = area.height / slide.pictures.size
                slide.pictures.forEachIndexed { i, (bytes, _) ->
                    val size = ImageSize.of(bytes) ?: (4 to 3)
                    val scale = minOf(area.width.toDouble() / size.first, (each - margin / 4).toDouble() / size.second)
                    val w = (size.first * scale).toLong()
                    val h = (size.second * scale).toLong()
                    shapes.append(picture(id++, pictureIds[i], SlideBox(area.x, area.y + i * each, w, h)))
                }
            }
        }
        return "$XML<p:sld xmlns:a=\"$A\" xmlns:r=\"$R\" xmlns:p=\"$P\"><p:cSld><p:spTree>" +
            "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>" +
            "<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/><a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>" +
            "$shapes</p:spTree></p:cSld><p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sld>"
    }

    private fun xfrm(box: SlideBox) =
        "<a:xfrm><a:off x=\"${box.x}\" y=\"${box.y}\"/><a:ext cx=\"${box.width}\" cy=\"${box.height}\"/></a:xfrm>"

    private fun title(id: Int, text: String, box: SlideBox) =
        "<p:sp><p:nvSpPr><p:cNvPr id=\"$id\" name=\"Title $id\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/></p:cNvSpPr><p:nvPr><p:ph type=\"title\"/></p:nvPr></p:nvSpPr>" +
            "<p:spPr>${xfrm(box)}</p:spPr><p:txBody><a:bodyPr anchor=\"ctr\"><a:normAutofit/></a:bodyPr><a:lstStyle/>" +
            "<a:p><a:r><a:rPr lang=\"id-ID\" sz=\"3200\" b=\"1\"/><a:t>${escape(text)}</a:t></a:r></a:p></p:txBody></p:sp>"

    private fun body(id: Int, paragraphs: List<SlideParagraph>, box: SlideBox): String {
        val ps = paragraphs.joinToString("") { p ->
            val level = p.level.coerceIn(0, 8)
            val marL = 342900 + level * 342900
            val bullet = if (p.bullet) "<a:buFont typeface=\"Arial\"/><a:buChar char=\"•\"/>" else "<a:buNone/>"
            val indent = if (p.bullet) -285750 else 0
            val runs = p.runs.joinToString("") { r ->
                val attrs = "lang=\"id-ID\" sz=\"${((p.sizePt ?: 20f) * 100).toInt()}\"" + (if (r.bold) " b=\"1\"" else "") + (if (r.italic) " i=\"1\"" else "")
                "<a:r><a:rPr $attrs/><a:t>${escape(r.text)}</a:t></a:r>"
            }
            "<a:p><a:pPr marL=\"${if (p.bullet) marL else level * 342900}\" indent=\"$indent\" lvl=\"$level\">$bullet</a:pPr>$runs</a:p>"
        }
        return "<p:sp><p:nvSpPr><p:cNvPr id=\"$id\" name=\"Content $id\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/></p:cNvSpPr><p:nvPr><p:ph idx=\"1\"/></p:nvPr></p:nvSpPr>" +
            "<p:spPr>${xfrm(box)}</p:spPr><p:txBody><a:bodyPr><a:normAutofit/></a:bodyPr><a:lstStyle/>$ps</p:txBody></p:sp>"
    }

    private fun picture(id: Int, rId: String, box: SlideBox) =
        "<p:pic><p:nvPicPr><p:cNvPr id=\"$id\" name=\"Picture $id\"/><p:cNvPicPr><a:picLocks noChangeAspect=\"1\"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>" +
            "<p:blipFill><a:blip r:embed=\"$rId\"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>" +
            "<p:spPr>${xfrm(box)}<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></p:spPr></p:pic>"

    private fun presentation(count: Int, w: Long, h: Long): String {
        val ids = (1..count).joinToString("") { "<p:sldId id=\"${255 + it}\" r:id=\"rId${it + 1}\"/>" }
        return "$XML<p:presentation xmlns:a=\"$A\" xmlns:r=\"$R\" xmlns:p=\"$P\"><p:sldMasterIdLst><p:sldMasterId id=\"2147483648\" r:id=\"rId1\"/></p:sldMasterIdLst>" +
            "<p:sldIdLst>$ids</p:sldIdLst><p:sldSz cx=\"$w\" cy=\"$h\"/><p:notesSz cx=\"6858000\" cy=\"9144000\"/></p:presentation>"
    }

    private fun presentationRels(count: Int): String =
        "$REL_HEADER<Relationship Id=\"rId1\" Type=\"$REL/slideMaster\" Target=\"slideMasters/slideMaster1.xml\"/>" +
            (1..count).joinToString("") { "<Relationship Id=\"rId${it + 1}\" Type=\"$REL/slide\" Target=\"slides/slide$it.xml\"/>" } +
            "<Relationship Id=\"rId${count + 2}\" Type=\"$REL/theme\" Target=\"theme/theme1.xml\"/></Relationships>"

    private fun contentTypes(count: Int, extensions: Set<String>): String {
        val defaults = extensions.joinToString("") {
            "<Default Extension=\"$it\" ContentType=\"image/${if (it == "jpg") "jpeg" else it}\"/>"
        }
        val slides = (1..count).joinToString("") {
            "<Override PartName=\"/ppt/slides/slide$it.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slide+xml\"/>"
        }
        return "$XML<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/>$defaults" +
            "<Override PartName=\"/ppt/presentation.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml\"/>" +
            "<Override PartName=\"/ppt/slideMasters/slideMaster1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml\"/>" +
            "<Override PartName=\"/ppt/slideLayouts/slideLayout1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml\"/>" +
            "<Override PartName=\"/ppt/theme/theme1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.theme+xml\"/>$slides</Types>"
    }

    private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .filter { it == '\n' || it == '\t' || it.code >= 0x20 }

    private const val XML = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
    private const val A = "http://schemas.openxmlformats.org/drawingml/2006/main"
    private const val R = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val P = "http://schemas.openxmlformats.org/presentationml/2006/main"
    private const val REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    private const val REL_HEADER = "$XML<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"

    private const val GROUP = "<p:nvGrpSpPr><p:cNvPr id=\"1\" name=\"\"/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>" +
        "<p:grpSpPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"0\" cy=\"0\"/><a:chOff x=\"0\" y=\"0\"/><a:chExt cx=\"0\" cy=\"0\"/></a:xfrm></p:grpSpPr>"

    private fun placeholders(master: Boolean): String {
        val body = if (master) "type=\"body\" idx=\"1\"" else "idx=\"1\""
        fun sp(id: Int, name: String, ph: String, y: Long, h: Long) =
            "<p:sp><p:nvSpPr><p:cNvPr id=\"$id\" name=\"$name\"/><p:cNvSpPr><a:spLocks noGrp=\"1\"/></p:cNvSpPr><p:nvPr><p:ph $ph/></p:nvPr></p:nvSpPr>" +
                "<p:spPr><a:xfrm><a:off x=\"457200\" y=\"$y\"/><a:ext cx=\"11277600\" cy=\"$h\"/></a:xfrm></p:spPr>" +
                "<p:txBody><a:bodyPr/><a:lstStyle/><a:p><a:endParaRPr lang=\"id-ID\"/></a:p></p:txBody></p:sp>"
        return sp(2, "Title", "type=\"title\"", 228600, 914400) + sp(3, "Content", body, 1371600, 4800600)
    }

    private val MASTER get() = "$XML<p:sldMaster xmlns:a=\"$A\" xmlns:r=\"$R\" xmlns:p=\"$P\"><p:cSld><p:bg><p:bgRef idx=\"1001\"><a:schemeClr val=\"bg1\"/></p:bgRef></p:bg>" +
        "<p:spTree>$GROUP${placeholders(true)}</p:spTree></p:cSld>" +
        "<p:clrMap bg1=\"lt1\" tx1=\"dk1\" bg2=\"lt2\" tx2=\"dk2\" accent1=\"accent1\" accent2=\"accent2\" accent3=\"accent3\" accent4=\"accent4\" accent5=\"accent5\" accent6=\"accent6\" hlink=\"hlink\" folHlink=\"folHlink\"/>" +
        "<p:sldLayoutIdLst><p:sldLayoutId id=\"2147483649\" r:id=\"rId1\"/></p:sldLayoutIdLst></p:sldMaster>"

    private val LAYOUT get() = "$XML<p:sldLayout xmlns:a=\"$A\" xmlns:r=\"$R\" xmlns:p=\"$P\" type=\"obj\"><p:cSld name=\"Title and Content\"><p:spTree>$GROUP${placeholders(false)}</p:spTree></p:cSld>" +
        "<p:clrMapOvr><a:masterClrMapping/></p:clrMapOvr></p:sldLayout>"

    private val THEME = "$XML<a:theme xmlns:a=\"$A\" name=\"ScanSaku\"><a:themeElements>" +
        "<a:clrScheme name=\"ScanSaku\"><a:dk1><a:srgbClr val=\"000000\"/></a:dk1><a:lt1><a:srgbClr val=\"FFFFFF\"/></a:lt1><a:dk2><a:srgbClr val=\"1F2937\"/></a:dk2><a:lt2><a:srgbClr val=\"E8F0FE\"/></a:lt2>" +
        "<a:accent1><a:srgbClr val=\"2563EB\"/></a:accent1><a:accent2><a:srgbClr val=\"1D4ED8\"/></a:accent2><a:accent3><a:srgbClr val=\"0F766E\"/></a:accent3><a:accent4><a:srgbClr val=\"B45309\"/></a:accent4>" +
        "<a:accent5><a:srgbClr val=\"7C3AED\"/></a:accent5><a:accent6><a:srgbClr val=\"B42318\"/></a:accent6><a:hlink><a:srgbClr val=\"1D4ED8\"/></a:hlink><a:folHlink><a:srgbClr val=\"7C3AED\"/></a:folHlink></a:clrScheme>" +
        "<a:fontScheme name=\"ScanSaku\"><a:majorFont><a:latin typeface=\"Calibri\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:majorFont><a:minorFont><a:latin typeface=\"Calibri\"/><a:ea typeface=\"\"/><a:cs typeface=\"\"/></a:minorFont></a:fontScheme>" +
        "<a:fmtScheme name=\"ScanSaku\"><a:fillStyleLst><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:fillStyleLst>" +
        "<a:lnStyleLst><a:ln w=\"6350\"><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln><a:ln w=\"12700\"><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln><a:ln w=\"19050\"><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:ln></a:lnStyleLst>" +
        "<a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst>" +
        "<a:bgFillStyleLst><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill><a:solidFill><a:schemeClr val=\"phClr\"/></a:solidFill></a:bgFillStyleLst></a:fmtScheme>" +
        "</a:themeElements></a:theme>"
}

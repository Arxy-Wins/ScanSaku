package id.pribadi.scansaku.convert

import org.w3c.dom.Element
import java.io.File

/**
 * Reads a .pptx (FR-073, FR-075): slides in order, with text, its bullets and levels, tables as lines, and pictures with their
 * places. Animations, charts, SmartArt, themes and notes are ignored. Limits of `security.md` rule 9 apply.
 */
object PptxReader {
    const val MAX_SLIDES = 500
    private const val DEFAULT_SIZE_W = 9144000L
    private const val DEFAULT_SIZE_H = 6858000L

    fun read(file: File): Presentation = OfficeZip(file).use { zip ->
        val presentation = zip.xml("ppt/presentation.xml") ?: throw OfficeFormatException("Not a PowerPoint file")
        val size = presentation.getElementsByTagName("p:sldSz").item(0) as? Element
        val width = size?.getAttribute("cx")?.toLongOrNull() ?: DEFAULT_SIZE_W
        val height = size?.getAttribute("cy")?.toLongOrNull() ?: DEFAULT_SIZE_H
        val rels = relationships(zip, "ppt/presentation.xml")
        val ids = presentation.elements("p:sldId").mapNotNull { it.getAttribute("r:id").takeIf(String::isNotEmpty) }
        if (ids.size > MAX_SLIDES) throw OfficeFormatException("Too many slides")
        val slides = ids.mapNotNull { id -> rels[id]?.let { target -> readSlide(zip, resolve("ppt/presentation.xml", target)) } }
        if (slides.isEmpty() && ids.isNotEmpty()) throw OfficeFormatException("No readable slides")
        Presentation(width, height, slides)
    }

    private fun readSlide(zip: OfficeZip, path: String): Slide? {
        val xml = zip.xml(path) ?: return null
        val rels = relationships(zip, path)
        val layoutPath = rels.entries.firstOrNull { it.key.startsWith("\u0000layout") }?.value?.let { resolve(path, it) }
        val items = mutableListOf<SlideItem>()
        val tree = xml.getElementsByTagName("p:spTree").item(0) as? Element ?: return Slide(emptyList())
        fun walk(parent: Element) {
            for (i in 0 until parent.childNodes.length) {
                val node = parent.childNodes.item(i) as? Element ?: continue
                when (node.tagName) {
                    "p:sp" -> shape(zip, node, layoutPath)?.let(items::add)
                    "p:pic" -> picture(zip, node, rels, path)?.let(items::add)
                    "p:graphicFrame" -> table(node)?.let(items::add)
                    "p:grpSp" -> walk(node)
                }
            }
        }
        walk(tree)
        return Slide(items)
    }

    private fun shape(zip: OfficeZip, sp: Element, layoutPath: String?): SlideItem.Text? {
        val body = sp.child("txBody") ?: return null
        val ph = sp.child("nvSpPr")?.child("nvPr")?.child("ph")
        val type = ph?.getAttribute("type").orEmpty()
        val isTitle = type == "title" || type == "ctrTitle"
        val isBodyPlaceholder = ph != null && !isTitle && type != "sldNum" && type != "dt" && type != "ftr"
        val box = boxOf(sp.child("spPr")?.child("xfrm")) ?: layoutPath?.let { placeholderBox(zip, it, ph) }
        val paragraphs = body.children("p").map { paragraph(it, isBodyPlaceholder && type != "subTitle") }
        if (paragraphs.all { it.text.isBlank() }) return null
        return SlideItem.Text(box, paragraphs, isTitle)
    }

    private fun paragraph(p: Element, bulletByDefault: Boolean): SlideParagraph {
        val properties = p.child("pPr")
        val level = properties?.getAttribute("lvl")?.toIntOrNull()?.coerceIn(0, 8) ?: 0
        val bullet = when {
            properties?.child("buNone") != null -> false
            properties?.child("buChar") != null || properties?.child("buAutoNum") != null -> true
            else -> bulletByDefault
        }
        val runs = mutableListOf<Run>()
        var size: Float? = null
        for (i in 0 until p.childNodes.length) {
            val node = p.childNodes.item(i) as? Element ?: continue
            when (node.tagName) {
                "a:r", "a:fld" -> {
                    val text = node.child("t")?.textContent.orEmpty()
                    val rPr = node.child("rPr")
                    if (size == null) size = rPr?.getAttribute("sz")?.toFloatOrNull()?.div(100f)
                    if (text.isNotEmpty()) runs += Run(text, rPr?.getAttribute("b") == "1", rPr?.getAttribute("i") == "1")
                }
                "a:br" -> runs += Run("\n")
            }
        }
        return SlideParagraph(runs, level, bullet, size)
    }

    private fun picture(zip: OfficeZip, pic: Element, rels: Map<String, String>, slidePath: String): SlideItem.Picture? {
        val embed = pic.child("blipFill")?.child("blip")?.getAttribute("r:embed")?.takeIf { it.isNotEmpty() } ?: return null
        val target = rels[embed] ?: return null
        val path = resolve(slidePath, target)
        val extension = path.substringAfterLast('.', "").lowercase()
        if (extension !in setOf("png", "jpg", "jpeg")) return null
        val bytes = zip.read(path) ?: return null
        return SlideItem.Picture(boxOf(pic.child("spPr")?.child("xfrm")), bytes, if (extension == "jpeg") "jpg" else extension)
    }

    /** A table becomes one line per row, cells joined by " | ". */
    private fun table(frame: Element): SlideItem.Text? {
        val rows = frame.getElementsByTagName("a:tr")
        if (rows.length == 0) return null
        val lines = (0 until rows.length).map { r ->
            val row = rows.item(r) as Element
            row.children("tc").joinToString(" | ") { it.allText() }
        }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return null
        return SlideItem.Text(boxOf(frame.child("xfrm")), lines.map { SlideParagraph(listOf(Run(it))) }, false)
    }

    private fun boxOf(xfrm: Element?): SlideBox? {
        val off = xfrm?.child("off") ?: return null
        val ext = xfrm.child("ext") ?: return null
        val x = off.getAttribute("x").toLongOrNull() ?: return null
        val y = off.getAttribute("y").toLongOrNull() ?: return null
        val w = ext.getAttribute("cx").toLongOrNull() ?: return null
        val h = ext.getAttribute("cy").toLongOrNull() ?: return null
        return SlideBox(x, y, w, h)
    }

    /** A placeholder without its own place takes the one from the layout, then from the master. */
    private fun placeholderBox(zip: OfficeZip, layoutPath: String, ph: Element?): SlideBox? {
        if (ph == null) return null
        val type = ph.getAttribute("type")
        val idx = ph.getAttribute("idx")
        fun find(path: String): SlideBox? {
            val xml = zip.xml(path) ?: return null
            for (sp in xml.elements("p:sp")) {
                val other = sp.child("nvSpPr")?.child("nvPr")?.child("ph") ?: continue
                val same = (idx.isNotEmpty() && other.getAttribute("idx") == idx) || (type.isNotEmpty() && other.getAttribute("type") == type)
                if (same) boxOf(sp.child("spPr")?.child("xfrm"))?.let { return it }
            }
            return null
        }
        find(layoutPath)?.let { return it }
        val master = relationships(zip, layoutPath).values.firstOrNull { it.contains("slideMaster") }?.let { resolve(layoutPath, it) } ?: return null
        return find(master)
    }

    /** Relationship id to target; the layout of a slide is also stored under a key that starts with "\u0000layout". */
    private fun relationships(zip: OfficeZip, part: String): Map<String, String> {
        val relsPath = part.substringBeforeLast('/') + "/_rels/" + part.substringAfterLast('/') + ".rels"
        val xml = zip.xml(relsPath) ?: return emptyMap()
        val map = linkedMapOf<String, String>()
        for (rel in xml.elements("Relationship")) {
            val id = rel.getAttribute("Id")
            val target = rel.getAttribute("Target")
            if (id.isEmpty() || target.isEmpty() || rel.getAttribute("TargetMode") == "External") continue
            map[id] = target
            if (rel.getAttribute("Type").endsWith("/slideLayout")) map["\u0000layout$id"] = target
        }
        return map
    }

    /** Names inside the zip are keys only; this never touches the disk. */
    internal fun resolve(base: String, target: String): String {
        if (target.startsWith("/")) return target.removePrefix("/")
        val parts = base.substringBeforeLast('/', "").split('/').filter { it.isNotEmpty() }.toMutableList()
        for (piece in target.split('/')) {
            when (piece) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts += piece
            }
        }
        return parts.joinToString("/")
    }
}

package id.pribadi.scansaku.convert

import org.w3c.dom.Element
import java.io.File

/**
 * Reads a .docx into [Block]s: headings, paragraphs with bold and italic, lists, simple tables, and
 * pictures. Everything else (fields, text boxes, comments) is left out. Limits follow `security.md` rule 9.
 */
object DocxReader {
    private const val MAX_IMAGE_BYTES = 20L * 1024 * 1024
    private const val MAX_BLOCKS = 100_000
    private val MONOSPACE = setOf("consolas", "courier new", "courier", "lucida console", "menlo", "monaco")

    fun read(file: File): List<Block> = OfficeZip(file).use { zip ->
        val document = zip.xml("word/document.xml") ?: throw OfficeFormatException("Not a Word file")
        val body = document.elements("w:body").firstOrNull() ?: throw OfficeFormatException("Not a Word file")
        val context = Context(
            relations = zip.xml("word/_rels/document.xml.rels")?.elements("Relationship")
                ?.associate { it.getAttribute("Id") to it.getAttribute("Target") }.orEmpty(),
            ordered = orderedLists(zip),
            zip = zip,
        )
        val blocks = mutableListOf<Block>()
        for (node in body.childNodes.let { list -> (0 until list.length).mapNotNull { list.item(it) as? Element } }) {
            when (node.tagName) {
                "w:p" -> paragraph(node, context, blocks)
                "w:tbl" -> table(node)?.let(blocks::add)
            }
            if (blocks.size > MAX_BLOCKS) throw OfficeFormatException("Too many blocks")
        }
        blocks
    }

    private class Context(val relations: Map<String, String>, val ordered: Map<String, Boolean>, val zip: OfficeZip?) {
        var imageBytes = 0L
    }

    /** For each numId and level: is the list numbered (true) or bulleted (false). Key is "numId:level". */
    private fun orderedLists(zip: OfficeZip): Map<String, Boolean> {
        val numbering = zip.xml("word/numbering.xml") ?: return emptyMap()
        val abstractFormats = mutableMapOf<String, String>()
        for (abstract in numbering.elements("w:abstractNum")) {
            for (level in abstract.children("w:lvl")) {
                val format = level.child("w:numFmt")?.getAttribute("w:val").orEmpty()
                abstractFormats[abstract.getAttribute("w:abstractNumId") + ":" + level.getAttribute("w:ilvl")] = format
            }
        }
        val result = mutableMapOf<String, Boolean>()
        for (num in numbering.elements("w:num")) {
            val abstractId = num.child("w:abstractNumId")?.getAttribute("w:val") ?: continue
            for ((key, format) in abstractFormats) {
                val (id, level) = key.split(":")
                if (id == abstractId) result[num.getAttribute("w:numId") + ":" + level] = format != "bullet" && format != "none"
            }
        }
        return result
    }

    private fun paragraph(p: Element, context: Context, out: MutableList<Block>) {
        val properties = p.child("w:pPr")
        val style = properties?.child("w:pStyle")?.getAttribute("w:val").orEmpty()
        val runs = runsOf(p, context, out)
        val number = properties?.child("w:numPr")
        val heading = headingLevel(style)
        when {
            style.lowercase() == "code" -> {
                // Lines of a code style belong together.
                val line = runs.plain
                val last = out.lastOrNull()
                if (last is Block.Code) out[out.size - 1] = Block.Code(last.text + "\n" + line) else out.add(Block.Code(line))
            }
            runs.isEmpty() || runs.all { it.text.isBlank() } -> Unit
            heading != null -> out.add(Block.Heading(heading, runs))
            number != null -> {
                val level = number.child("w:ilvl")?.getAttribute("w:val")?.toIntOrNull()?.coerceIn(0, 8) ?: 0
                val numId = number.child("w:numId")?.getAttribute("w:val").orEmpty()
                out.add(Block.ListItem(context.ordered["$numId:$level"] == true, level, runs))
            }
            style.lowercase().contains("listparagraph") -> out.add(Block.ListItem(false, 0, runs))
            else -> out.add(Block.Para(runs))
        }
    }

    /** "Heading1", "heading 2", "Judul1", "Title" give 1 to 6 (Title is 1). */
    private fun headingLevel(style: String): Int? {
        val lower = style.lowercase().replace(" ", "")
        if (lower == "title") return 1
        for (prefix in listOf("heading", "judul")) {
            if (lower.startsWith(prefix)) lower.removePrefix(prefix).toIntOrNull()?.let { return it.coerceIn(1, 6) }
        }
        return null
    }

    /** Runs of the paragraph; pictures found inside go to [images] right after (before the paragraph's own block). */
    private fun runsOf(p: Element, context: Context, images: MutableList<Block>): List<Run> {
        val runs = mutableListOf<Run>()
        fun visit(parent: Element) {
            for (i in 0 until parent.childNodes.length) {
                val node = parent.childNodes.item(i) as? Element ?: continue
                when (node.tagName) {
                    "w:r" -> run(node, context, images)?.let(runs::add)
                    "w:hyperlink", "w:smartTag", "w:ins" -> visit(node)
                }
            }
        }
        visit(p)
        return merge(runs)
    }

    private fun run(r: Element, context: Context, images: MutableList<Block>): Run? {
        val properties = r.child("w:rPr")
        fun on(tag: String): Boolean {
            val element = properties?.child(tag) ?: return false
            val value = element.getAttribute("w:val")
            return value != "0" && value != "false" && value != "off"
        }
        val text = StringBuilder()
        for (i in 0 until r.childNodes.length) {
            val node = r.childNodes.item(i) as? Element ?: continue
            when (node.tagName) {
                "w:t" -> text.append(node.textContent)
                "w:tab" -> text.append('\t')
                "w:br", "w:cr" -> text.append('\n')
                "w:drawing", "w:pict" -> image(node, context)?.let(images::add)
            }
        }
        if (text.isEmpty()) return null
        val font = properties?.child("w:rFonts")?.getAttribute("w:ascii").orEmpty().lowercase()
        val code = font in MONOSPACE
        return Run(text.toString(), on("w:b"), on("w:i"), code)
    }

    private fun image(node: Element, context: Context): Block.Image? {
        val blip = node.getElementsByTagName("a:blip").item(0) as? Element ?: return null
        val target = context.relations[blip.getAttribute("r:embed")] ?: return null
        val path = if (target.startsWith("/")) target.removePrefix("/") else "word/$target"
        val extension = path.substringAfterLast('.', "").lowercase().let { if (it == "jpg") "jpeg" else it }
        if (extension != "jpeg" && extension != "png") return null
        val bytes = context.zip?.read(path) ?: return null
        context.imageBytes += bytes.size
        if (context.imageBytes > MAX_IMAGE_BYTES) throw OfficeFormatException("Too many pictures")
        return Block.Image(bytes, extension)
    }

    /** Neighbouring runs with the same look become one. */
    private fun merge(runs: List<Run>): List<Run> {
        val merged = mutableListOf<Run>()
        for (run in runs) {
            val last = merged.lastOrNull()
            if (last != null && last.bold == run.bold && last.italic == run.italic && last.code == run.code) {
                merged[merged.size - 1] = last.copy(text = last.text + run.text)
            } else {
                merged += run
            }
        }
        return merged
    }

    private fun table(tbl: Element): Block.Table? {
        val rows = tbl.children("w:tr").map { row ->
            row.children("w:tc").map { cell ->
                cell.children("w:p").joinToString(" ") { p ->
                    val ignored = mutableListOf<Block>()
                    runsOf(p, Context(emptyMap(), emptyMap(), null), ignored).plain.replace('\n', ' ')
                }.trim()
            }
        }.filter { it.isNotEmpty() }
        if (rows.isEmpty()) return null
        val width = rows.maxOf { it.size }
        return Block.Table(rows.map { it + List(width - it.size) { "" } })
    }
}

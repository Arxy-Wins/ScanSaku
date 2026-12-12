package id.pribadi.scansaku.convert

import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.parser.Parser

/**
 * Markdown to [Block]s and back. Pictures and links to the internet are never fetched; HTML is plain
 * text; a link shows its words followed by the address (`security.md` rule 10).
 */
object Markdown {
    private val parser = Parser.builder().extensions(listOf(TablesExtension.create())).build()

    fun parse(bytes: ByteArray): List<Block> {
        if (bytes.size > OfficeLimits.MAX_TEXT_FILE_BYTES) throw OfficeFormatException("File too large")
        return parse(String(bytes, Charsets.UTF_8).removePrefix("﻿"))
    }

    fun parse(text: String): List<Block> {
        val blocks = mutableListOf<Block>()
        blockChildren(parser.parse(text), 0, blocks)
        return blocks
    }

    private fun blockChildren(parent: Node, level: Int, out: MutableList<Block>) {
        var node = parent.firstChild
        while (node != null) {
            when (node) {
                is Heading -> out += Block.Heading(node.level.coerceIn(1, 6), inline(node))
                is Paragraph -> if (parent is ListItem) out += Block.ListItem(parentIsOrdered(parent), level - 1, inline(node)) else out += Block.Para(inline(node))
                is BulletList, is OrderedList -> listItems(node, level, out)
                is FencedCodeBlock -> out += Block.Code(node.literal.trimEnd('\n'))
                is IndentedCodeBlock -> out += Block.Code(node.literal.trimEnd('\n'))
                is HtmlBlock -> out += Block.Para(listOf(Run(node.literal.trim())))
                is TableBlock -> table(node)?.let(out::add)
                else -> blockChildren(node, level, out)
            }
            node = node.next
        }
    }

    private fun parentIsOrdered(item: ListItem) = item.parent is OrderedList

    private fun listItems(list: Node, level: Int, out: MutableList<Block>) {
        var item = list.firstChild
        while (item != null) {
            blockChildren(item, level + 1, out)
            item = item.next
        }
    }

    private fun table(table: TableBlock): Block.Table? {
        val rows = mutableListOf<List<String>>()
        var section = table.firstChild
        while (section != null) {
            if (section is TableHead || section is TableBody) {
                var row = section.firstChild
                while (row is TableRow) {
                    val cells = mutableListOf<String>()
                    var cell = row.firstChild
                    while (cell is TableCell) {
                        cells += inline(cell).plain
                        cell = cell.next
                    }
                    rows += cells
                    row = row.next
                }
            }
            section = section.next
        }
        if (rows.isEmpty()) return null
        val width = rows.maxOf { it.size }
        return Block.Table(rows.map { it + List(width - it.size) { "" } })
    }

    private fun inline(parent: Node): List<Run> {
        val runs = mutableListOf<Run>()
        fun walk(node: Node, bold: Boolean, italic: Boolean) {
            var child = node.firstChild
            while (child != null) {
                when (child) {
                    is Text -> runs += Run(child.literal, bold, italic)
                    is Code -> runs += Run(child.literal, bold, italic, code = true)
                    is StrongEmphasis -> walk(child, true, italic)
                    is Emphasis -> walk(child, bold, true)
                    is SoftLineBreak -> runs += Run(" ", bold, italic)
                    is HardLineBreak -> runs += Run("\n", bold, italic)
                    is HtmlInline -> runs += Run(child.literal, bold, italic)
                    is Image -> runs += Run(alternative(child), bold, italic)
                    is Link -> {
                        walk(child, bold, italic)
                        if (child.destination.isNotBlank()) runs += Run(" (${child.destination})", bold, italic)
                    }
                    else -> walk(child, bold, italic)
                }
                child = child.next
            }
        }
        walk(parent, false, false)
        return merge(runs)
    }

    private fun alternative(image: Image): String {
        val out = StringBuilder()
        var child = image.firstChild
        while (child != null) {
            if (child is Text) out.append(child.literal)
            child = child.next
        }
        return out.toString()
    }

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

    /** The blocks as Markdown text (Word to Markdown). Pictures are left out. */
    fun write(blocks: List<Block>): String {
        val out = StringBuilder()
        var previous: Block? = null
        for (block in blocks) {
            if (block is Block.Image) continue
            if (previous != null && !(previous is Block.ListItem && block is Block.ListItem)) out.append('\n')
            when (block) {
                is Block.Heading -> out.append("#".repeat(block.level)).append(' ').append(inline(block.runs)).append('\n')
                is Block.Para -> out.append(inline(block.runs)).append('\n')
                is Block.ListItem -> out.append("  ".repeat(block.level))
                    .append(if (block.ordered) "1. " else "- ").append(inline(block.runs)).append('\n')
                is Block.Table -> out.append(table(block.rows))
                is Block.Code -> out.append("```\n").append(block.text).append("\n```\n")
                is Block.Image -> Unit
            }
            previous = block
        }
        return out.toString()
    }

    private fun inline(runs: List<Run>): String = runs.joinToString("") { run ->
        val text = escape(run.text).replace("\n", "  \n").replace("\t", " ")
        when {
            run.text.isBlank() -> text
            run.code -> "`${run.text}`"
            run.bold && run.italic -> wrap(text, "***")
            run.bold -> wrap(text, "**")
            run.italic -> wrap(text, "*")
            else -> text
        }
    }

    /** Markers go around the words only; spaces stay outside, or the Markdown would not format. */
    private fun wrap(text: String, marker: String): String {
        val lead = text.takeWhile { it == ' ' }
        val trail = text.takeLastWhile { it == ' ' }
        val core = text.trim(' ')
        return if (core.isEmpty()) text else "$lead$marker$core$marker$trail"
    }

    private fun escape(text: String): String =
        text.replace("\\", "\\\\").replace("*", "\\*").replace("_", "\\_").replace("`", "\\`")
            .replace("[", "\\[").replace("]", "\\]").replace("<", "\\<").replace("|", "\\|")
            .replace(Regex("(?m)^(#{1,6} |[-+] |\\d+\\. |> )")) { "\\" + it.value }

    private fun table(rows: List<List<String>>): String {
        val width = rows.maxOf { it.size }
        fun line(cells: List<String>) =
            "| " + (cells + List(width - cells.size) { "" }).joinToString(" | ") { escape(it).replace("\n", " ") } + " |\n"
        val out = StringBuilder(line(rows.first()))
        out.append("|").append(" --- |".repeat(width)).append('\n')
        rows.drop(1).forEach { out.append(line(it)) }
        return out.toString()
    }
}

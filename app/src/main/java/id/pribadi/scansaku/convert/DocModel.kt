package id.pribadi.scansaku.convert

/** A piece of text inside a paragraph with the same look. */
data class Run(val text: String, val bold: Boolean = false, val italic: Boolean = false, val code: Boolean = false)

/** What Word and Markdown conversions have in common: headings, paragraphs, lists, tables, code. */
sealed interface Block {
    data class Heading(val level: Int, val runs: List<Run>) : Block {
        init { require(level in 1..6) }
    }

    data class Para(val runs: List<Run>) : Block

    /** [level] 0 is the first level; [ordered] numbers the item. */
    data class ListItem(val ordered: Boolean, val level: Int, val runs: List<Run>) : Block

    /** Rows of plain text cells; the first row is the header. */
    data class Table(val rows: List<List<String>>) : Block

    data class Code(val text: String) : Block

    /** A picture inside the file, as stored (jpeg or png). */
    class Image(val bytes: ByteArray, val extension: String) : Block
}

internal val List<Run>.plain: String get() = joinToString("") { it.text }

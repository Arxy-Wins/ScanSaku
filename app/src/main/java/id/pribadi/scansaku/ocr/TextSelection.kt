package id.pribadi.scansaku.ocr

/** A word with the line it belongs to, in reading order. */
data class PlacedWord(val line: Int, val word: Word)

/**
 * Choosing words on a page (FR-063). Words are numbered in reading order; a selection is a range of those
 * numbers, so it follows lines and never needs the pixels. Points are fractions (0..1) of the page.
 */
class TextSelection(text: PageText) {
    val words: List<PlacedWord> = text.lines.flatMapIndexed { line, l -> l.words.map { PlacedWord(line, it) } }

    val isEmpty: Boolean get() = words.isEmpty()

    /** The word under the point, or the closest word within [slop] (a fraction of the page); null if none is near. */
    fun wordAt(x: Float, y: Float, slop: Float = 0.02f): Int? {
        var best: Int? = null
        var bestDistance = Float.MAX_VALUE
        for ((index, placed) in words.withIndex()) {
            val w = placed.word
            val dx = maxOf(w.x - x, 0f, x - (w.x + w.width))
            val dy = maxOf(w.y - y, 0f, y - (w.y + w.height))
            val distance = dx * dx + dy * dy
            if (distance < bestDistance) {
                bestDistance = distance
                best = index
            }
        }
        return best?.takeIf { bestDistance <= slop * slop }
    }

    fun all(): IntRange = if (words.isEmpty()) IntRange.EMPTY else 0..words.lastIndex

    /** Words of [range] joined by spaces, with a new line where the line changes. */
    fun textOf(range: IntRange): String {
        if (range.isEmpty()) return ""
        val builder = StringBuilder()
        var previous: PlacedWord? = null
        for (index in range.first.coerceAtLeast(0)..range.last.coerceAtMost(words.lastIndex)) {
            val placed = words[index]
            if (previous != null) builder.append(if (placed.line != previous.line) '\n' else ' ')
            builder.append(placed.word.text)
            previous = placed
        }
        return builder.toString()
    }

    /** The range between two chosen words, whichever comes first. */
    fun between(a: Int, b: Int): IntRange = minOf(a, b)..maxOf(a, b)
}

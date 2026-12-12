package id.pribadi.scansaku.ocr

/** Groups the lines of a page into paragraphs for the editable Word file (FR-065). */
object Paragraphs {
    /** A gap taller than this many line heights starts a new paragraph. */
    private const val GAP = 1.0f

    fun of(text: PageText?): List<String> {
        val lines = text?.lines.orEmpty().filter { it.words.isNotEmpty() }.sortedBy { line -> line.words.minOf { it.y } }
        val paragraphs = mutableListOf<String>()
        var current = StringBuilder()
        var previousBottom = 0f
        var previousHeight = 0f
        for (line in lines) {
            val top = line.words.minOf { it.y }
            val bottom = line.words.maxOf { it.y + it.height }
            val height = bottom - top
            if (current.isNotEmpty() && top - previousBottom > GAP * maxOf(previousHeight, height)) {
                paragraphs += current.toString()
                current = StringBuilder()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(line.text)
            previousBottom = bottom
            previousHeight = height
        }
        if (current.isNotEmpty()) paragraphs += current.toString()
        return paragraphs
    }
}

package id.pribadi.scansaku.ocr

/** Guesses a document title from the text of its first page (FR-066). */
object TitleGuess {
    private const val MIN_LETTERS = 4
    private const val MAX_LENGTH = 60

    /**
     * The tallest line near the top that looks like words, or null when nothing looks like a title.
     * Lines that are mostly digits or symbols (phone numbers, dates, page numbers) are skipped.
     */
    fun of(text: PageText?): String? {
        val lines = text?.lines.orEmpty().filter { it.words.isNotEmpty() }
        val candidates = lines.filter { it.words.minOf { word -> word.y } < TOP_PART }
            .filter { looksLikeWords(it.text) }
        val best = candidates.maxByOrNull { line -> line.words.map { it.height }.average() } ?: return null
        return clean(best.text)
    }

    private fun looksLikeWords(text: String): Boolean {
        val letters = text.count { it.isLetter() }
        val visible = text.count { !it.isWhitespace() }
        return letters >= MIN_LETTERS && letters * 2 >= visible
    }

    private fun clean(text: String): String? {
        val flat = text.replace(Regex("[\\\\/:*?\"<>|]"), " ").replace(Regex("\\s+"), " ").trim()
        if (flat.isEmpty()) return null
        return if (flat.length <= MAX_LENGTH) flat else flat.take(MAX_LENGTH).trimEnd()
    }

    private const val TOP_PART = 0.4f
}

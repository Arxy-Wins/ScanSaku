package id.pribadi.scansaku.convert

/** Word and PowerPoint into each other (FR-075, FR-076). Pure, so the splitting rules are tested on the JVM. */
object SlideConversion {
    /** Most bullets on one slide before it continues on the next. */
    const val MAX_BULLETS = 7

    /**
     * Word to slides: a Heading 1 starts a slide and is its title, what follows is bullets, pictures go on the slide. Longer
     * content continues on a slide titled "<title> (2)". Other headings become bold lines inside the slide.
     */
    fun slidesOf(blocks: List<Block>): List<SlideSpec> {
        val slides = mutableListOf<SlideSpec>()
        var title: String? = null
        var bullets = mutableListOf<SlideParagraph>()
        var pictures = mutableListOf<Pair<ByteArray, String>>()
        var part = 1
        var hasContent = false

        fun flush() {
            if (!hasContent && title == null) return
            val name = title?.let { if (part > 1) "$it ($part)" else it }
            slides += SlideSpec(name, bullets.toList(), pictures.toList())
            bullets = mutableListOf()
            pictures = mutableListOf()
            hasContent = false
        }

        fun add(paragraph: SlideParagraph) {
            if (bullets.size >= MAX_BULLETS) { flush(); part++ }
            bullets += paragraph
            hasContent = true
        }

        for (block in blocks) {
            when (block) {
                is Block.Heading -> if (block.level == 1) {
                    flush()
                    title = block.runs.plain.trim().ifEmpty { null }
                    part = 1
                } else {
                    add(SlideParagraph(block.runs.map { it.copy(bold = true) }, 0, false))
                }
                is Block.Para -> if (block.runs.plain.isNotBlank()) add(SlideParagraph(block.runs, 0, true))
                is Block.ListItem -> if (block.runs.plain.isNotBlank()) add(SlideParagraph(block.runs, block.level, true))
                is Block.Table -> block.rows.forEach { row -> add(SlideParagraph(listOf(Run(row.joinToString(" | "))), 0, true)) }
                is Block.Code -> add(SlideParagraph(listOf(Run(block.text, code = true)), 0, true))
                is Block.Image -> { pictures += block.bytes to block.extension; hasContent = true }
            }
        }
        flush()
        return slides
    }

    /** PowerPoint to Word: each slide's title as a heading, its text as paragraphs and bullets, its pictures, then a divider. */
    fun blocksOf(deck: Presentation): List<Block> {
        val blocks = mutableListOf<Block>()
        for ((index, slide) in deck.slides.withIndex()) {
            if (index > 0) blocks += Block.Para(listOf(Run("―――――――――")))
            blocks += Block.Heading(1, listOf(Run(slide.title ?: "Slide ${index + 1}")))
            for (paragraph in slide.body) {
                blocks += if (paragraph.bullet) Block.ListItem(false, paragraph.level, paragraph.runs)
                else Block.Para(paragraph.runs)
            }
            for (picture in slide.pictures) blocks += Block.Image(picture.bytes, picture.extension)
        }
        return blocks
    }
}

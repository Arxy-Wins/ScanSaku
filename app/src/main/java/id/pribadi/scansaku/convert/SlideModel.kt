package id.pribadi.scansaku.convert

/** A rectangle on a slide, in EMU (914400 per inch). */
data class SlideBox(val x: Long, val y: Long, val width: Long, val height: Long)

/** One paragraph of slide text; [level] 0 is the first indent level. */
data class SlideParagraph(val runs: List<Run>, val level: Int = 0, val bullet: Boolean = false, val sizePt: Float? = null) {
    val text: String get() = runs.plain
}

sealed interface SlideItem {
    val box: SlideBox?

    /** [title] is true for the slide's title placeholder. */
    data class Text(override val box: SlideBox?, val paragraphs: List<SlideParagraph>, val title: Boolean) : SlideItem

    class Picture(override val box: SlideBox?, val bytes: ByteArray, val extension: String) : SlideItem
}

class Slide(val items: List<SlideItem>) {
    val title: String? get() = items.filterIsInstance<SlideItem.Text>().firstOrNull { it.title }?.paragraphs?.joinToString(" ") { it.text }?.trim()?.takeIf { it.isNotEmpty() }

    /** Text other than the title, in the order it appears. */
    val body: List<SlideParagraph> get() = items.filterIsInstance<SlideItem.Text>().filter { !it.title }.flatMap { it.paragraphs }.filter { it.text.isNotBlank() }

    val pictures: List<SlideItem.Picture> get() = items.filterIsInstance<SlideItem.Picture>()
}

class Presentation(val widthEmu: Long, val heightEmu: Long, val slides: List<Slide>)

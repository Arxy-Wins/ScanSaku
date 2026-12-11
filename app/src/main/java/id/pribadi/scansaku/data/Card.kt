package id.pribadi.scansaku.data

/** One side of a card shown as an ordinary page, so the tools can work on it alone. */
fun Page.onlySide(index: Int): Page = Page(id, listOf(sides[index]), filter = filter)

fun Page.withSide(index: Int, side: Side): Page =
    copy(sides = sides.mapIndexed { i, old -> if (i == index) side else old })

/** The card being scanned. A card scan holds exactly this one page. */
val Draft.card: Page? get() = pages.firstOrNull()?.takeIf { it.type == PageType.KTP }

/**
 * Adds a photo as a side of the card, at [position] when a side is being retaken.
 * On a card that already has both sides, the photo replaces the back.
 */
fun Draft.addCardSide(side: Side, position: Int?, newPageId: String): Draft {
    val card = card ?: return copy(pages = listOf(Page(newPageId, listOf(side), PageType.KTP)))
    val sides = if (card.isComplete) {
        card.withSide(position?.coerceIn(0, 1) ?: 1, side).sides
    } else {
        card.sides.toMutableList().apply { add((position ?: size).coerceIn(0, size), side) }
    }
    return copy(pages = listOf(card.copy(sides = sides)))
}

/** Takes one side off the card; without any side left there is no page. */
fun Draft.removeCardSide(index: Int): Draft {
    val card = card ?: return this
    val sides = card.sides.filterIndexed { i, _ -> i != index }
    return copy(pages = if (sides.isEmpty()) emptyList() else listOf(card.copy(sides = sides)))
}

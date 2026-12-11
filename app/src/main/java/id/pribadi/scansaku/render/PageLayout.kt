package id.pribadi.scansaku.render

/** A rectangle on a page, in points, measured from the top-left corner. */
data class Box(val x: Float, val y: Float, val width: Float, val height: Float)

object PageLayout {
    const val A4_WIDTH = 595f
    const val A4_HEIGHT = 842f

    /** An ID card (85.6 x 53.98 mm) in points. */
    const val CARD_WIDTH = 242.6f
    const val CARD_HEIGHT = 153f
    private const val CARD_GAP = 40f

    /** Where the front and the back of a card go on A4, at their real size. */
    fun cardSlots(): List<Box> {
        val x = (A4_WIDTH - CARD_WIDTH) / 2
        val top = (A4_HEIGHT - 2 * CARD_HEIGHT - CARD_GAP) / 2
        return List(2) { Box(x, top + it * (CARD_HEIGHT + CARD_GAP), CARD_WIDTH, CARD_HEIGHT) }
    }

    /**
     * A page with the same shape as the image, so there is no white border. Its long side is
     * that of A4: a straight photo of an A4 sheet comes out as an A4 page.
     */
    fun pageFor(imageWidth: Int, imageHeight: Int): Box {
        require(imageWidth > 0 && imageHeight > 0) { "Image size must be positive" }
        val scale = A4_HEIGHT / maxOf(imageWidth, imageHeight)
        return Box(0f, 0f, imageWidth * scale, imageHeight * scale)
    }

    /** The largest centered box on A4 with the same proportions as the image. */
    fun fitOnA4(imageWidth: Int, imageHeight: Int): Box {
        require(imageWidth > 0 && imageHeight > 0) { "Image size must be positive" }
        val scale = minOf(A4_WIDTH / imageWidth, A4_HEIGHT / imageHeight)
        val width = imageWidth * scale
        val height = imageHeight * scale
        return Box((A4_WIDTH - width) / 2, (A4_HEIGHT - height) / 2, width, height)
    }
}

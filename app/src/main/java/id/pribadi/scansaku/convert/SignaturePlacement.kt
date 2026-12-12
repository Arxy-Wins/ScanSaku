package id.pribadi.scansaku.convert

/**
 * Where a picture shown on a PDF page goes in the page's own coordinates (FR-054). The page may be turned by its /Rotate
 * value, so a place seen on screen (fractions from the top-left of the shown page) must be turned back. Plain Kotlin, tested on the JVM.
 */
object SignaturePlacement {
    /**
     * The matrix [a, b, c, d, e, f] that draws a unit-square picture where it was placed: [fx], [fy] are the top-left of the
     * picture and [fw] its width as fractions of the shown page, [aspect] is picture height divided by width. The page box is
     * [boxX], [boxY], [width] x [height] before turning; [rotation] is clockwise degrees, 0, 90, 180 or 270.
     */
    fun matrix(
        rotation: Int,
        width: Float,
        height: Float,
        fx: Float,
        fy: Float,
        fw: Float,
        aspect: Float,
        boxX: Float = 0f,
        boxY: Float = 0f,
    ): FloatArray {
        require(rotation in setOf(0, 90, 180, 270)) { "Rotation must be 0, 90, 180, or 270" }
        val shownW = if (rotation == 90 || rotation == 270) height else width
        val shownH = if (rotation == 90 || rotation == 270) width else height
        val dw = fw * shownW
        val dh = dw * aspect
        val left = fx * shownW
        val top = fy * shownH

        // A point of the shown page (from the top-left) in the unturned page (from the bottom-left).
        fun toPage(dx: Float, dyTop: Float): Pair<Float, Float> = when (rotation) {
            0 -> dx to height - dyTop
            90 -> dyTop to dx
            180 -> width - dx to dyTop
            else -> width - dyTop to height - dx
        }

        // The picture's own axes: x to the right, y up.
        val origin = toPage(left, top + dh)
        val right = toPage(left + dw, top + dh)
        val up = toPage(left, top)
        return floatArrayOf(
            right.first - origin.first, right.second - origin.second,
            up.first - origin.first, up.second - origin.second,
            origin.first + boxX, origin.second + boxY,
        )
    }
}

package id.pribadi.scansaku.importer

import kotlin.math.roundToInt

/** Imported files are not trusted: these keep an odd file from using up all memory. */
object ImportLimits {
    private const val MAXIMUM_PIXELS = 100_000_000L
    private const val PDF_DPI = 200f

    /** PDF sizes are measured in points, 72 to an inch. */
    private const val POINTS_PER_INCH = 72f
    private const val MAXIMUM_LONG_SIDE = 4000

    const val MAXIMUM_PDF_PAGES = 100

    fun imageTooLarge(width: Int, height: Int): Boolean = width.toLong() * height > MAXIMUM_PIXELS

    /** Pixel size for a PDF page of the given size in points. */
    fun renderSize(widthPoints: Int, heightPoints: Int): Pair<Int, Int> {
        val longSide = maxOf(widthPoints, heightPoints, 1)
        val scale = minOf(PDF_DPI / POINTS_PER_INCH, MAXIMUM_LONG_SIDE.toFloat() / longSide)
        return maxOf(1, (widthPoints * scale).roundToInt()) to maxOf(1, (heightPoints * scale).roundToInt())
    }

    fun isPdf(start: ByteArray): Boolean =
        start.size >= 5 && String(start, 0, 5, Charsets.US_ASCII) == "%PDF-"
}

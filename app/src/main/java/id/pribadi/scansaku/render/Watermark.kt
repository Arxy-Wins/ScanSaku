package id.pribadi.scansaku.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import id.pribadi.scansaku.data.Point
import kotlin.math.ceil
import kotlin.math.hypot

/** Repeats a line of text slantwise across a page, so a shared copy shows what it is for. */
object Watermark {
    private const val ANGLE = -30f

    /** The text size follows the page width, so every export size looks the same. */
    fun textSize(pageWidth: Int): Float = pageWidth / 24f

    /**
     * Where each copy of the text starts, before the page is turned around its middle. The area
     * covered is as wide as the page's diagonal, so no corner stays empty after turning.
     */
    fun positions(width: Int, height: Int, textWidth: Float, textSize: Float): List<Point> {
        val reach = hypot(width.toFloat(), height.toFloat()) / 2
        val stepX = textWidth + textSize * 3
        val stepY = textSize * 5
        val rows = ceil(reach / stepY).toInt()
        val columns = ceil(reach / stepX).toInt() + 1
        return (-rows..rows).flatMap { row ->
            // Every other row is shifted, so gaps do not line up.
            val shift = if (row % 2 == 0) 0f else stepX / 2
            (-columns..columns).map { column ->
                Point(width / 2f + column * stepX + shift, height / 2f + row * stepY)
            }
        }
    }

    /** Returns [page] with the watermark, reusing it when it can be drawn on. */
    fun draw(page: Bitmap, text: String): Bitmap {
        val result = if (page.isMutable) page else page.copy(Bitmap.Config.ARGB_8888, true)
        if (result !== page) page.recycle()
        val size = textSize(result.width)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = Typeface.DEFAULT_BOLD
            color = Color.argb(95, 40, 40, 40)
            // A light edge keeps it readable on dark parts of a photo.
            setShadowLayer(size / 10, 0f, 0f, Color.argb(120, 255, 255, 255))
        }
        val canvas = Canvas(result)
        canvas.rotate(ANGLE, result.width / 2f, result.height / 2f)
        positions(result.width, result.height, paint.measureText(text), size).forEach {
            canvas.drawText(text, it.x, it.y, paint)
        }
        return result
    }
}

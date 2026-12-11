package id.pribadi.scansaku.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

object ImageFiles {
    /** Long side of a stored original photo. */
    const val ORIGINAL_LONG_SIDE = 4000

    /**
     * Reads an image no larger than [maxLongSide], turned upright according to its EXIF data.
     * Shrinking while decoding keeps large photos from running out of memory.
     */
    fun load(file: File, maxLongSide: Int): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            val longSide = maxOf(info.size.width, info.size.height)
            if (longSide > maxLongSide) {
                val scale = maxLongSide.toFloat() / longSide
                decoder.setTargetSize(
                    maxOf(1, (info.size.width * scale).roundToInt()),
                    maxOf(1, (info.size.height * scale).roundToInt()),
                )
            }
        }

    /**
     * Stores [source] as an upright JPEG without any EXIF data (no location, no phone model).
     * Corners and eraser strokes always refer to this upright picture.
     */
    fun saveUpright(source: File, target: File) {
        val bitmap = onWhite(load(source, ORIGINAL_LONG_SIDE))
        try {
            target.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)) {
                    throw IOException("Cannot write the photo")
                }
            }
        } catch (error: Throwable) {
            target.delete()
            throw error
        } finally {
            bitmap.recycle()
        }
    }

    /** JPEG has no transparency: without this, see-through parts of a PNG would turn black. */
    private fun onWhite(bitmap: Bitmap): Bitmap {
        if (!bitmap.hasAlpha()) return bitmap
        val result = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        Canvas(result).apply {
            drawColor(Color.WHITE)
            drawBitmap(bitmap, 0f, 0f, null)
        }
        bitmap.recycle()
        return result
    }
}

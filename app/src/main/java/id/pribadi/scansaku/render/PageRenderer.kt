package id.pribadi.scansaku.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.PageFilter
import id.pribadi.scansaku.data.PageType
import id.pribadi.scansaku.data.Side
import id.pribadi.scansaku.data.Signature
import id.pribadi.scansaku.data.Stroke
import id.pribadi.scansaku.detect.Perspective
import java.io.File
import kotlin.math.roundToInt

/**
 * Builds what a page looks like from its original photo and edit data.
 * The order of steps is fixed by research.md number 4.
 */
object PageRenderer {
    fun render(page: Page, fileOf: (String) -> File, maxLongSide: Int): Bitmap {
        // Small previews decode a small photo. Some headroom is kept because cropping shrinks it.
        val loadSize = minOf(ImageFiles.ORIGINAL_LONG_SIDE, maxLongSide * 2)
        val sheet = when (page.type) {
            PageType.NORMAL -> side(page.sides.first(), page.filter, fileOf, loadSize, maxLongSide)
            PageType.KTP -> card(page, fileOf, loadSize, maxLongSide)
        }
        val signed = page.signatures.fold(sheet) { result, it -> sign(result, it, fileOf(it.fileName)) }
        return orient(signed, page.mirrored, page.rotation)
    }

    /** One photo, cleaned up, flattened, and filtered. */
    private fun side(side: Side, filter: PageFilter, fileOf: (String) -> File, loadSize: Int, longSide: Int): Bitmap {
        var photo = ImageFiles.load(fileOf(side.fileName), loadSize)
        photo = erase(photo, side.strokes)
        val flat = Perspective.flatten(photo, side.corners, longSide)
        photo.recycle()
        return filter(flat, filter)
    }

    /** A white A4 sheet with the front of the card above the back, each at its real size. */
    private fun card(page: Page, fileOf: (String) -> File, loadSize: Int, longSide: Int): Bitmap {
        val scale = longSide / PageLayout.A4_HEIGHT
        val sheet = Bitmap.createBitmap(
            maxOf(1, (PageLayout.A4_WIDTH * scale).roundToInt()),
            longSide,
            Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(sheet)
        canvas.drawColor(Color.WHITE)
        page.sides.zip(PageLayout.cardSlots()).forEach { (side, slot) ->
            var picture = side(side, page.filter, fileOf, loadSize, maxOf(1, (slot.width * scale).roundToInt()))
            // A card photographed standing up is laid down.
            if (picture.height > picture.width) picture = orient(picture, mirrored = false, rotation = 270)
            val target = RectF(
                slot.x * scale,
                slot.y * scale,
                (slot.x + slot.width) * scale,
                (slot.y + slot.height) * scale,
            )
            canvas.drawBitmap(picture, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
            picture.recycle()
        }
        return sheet
    }

    /** Eraser strokes are applied to the original photo, so they stay put when corners move. */
    private fun erase(photo: Bitmap, strokes: List<Stroke>): Bitmap {
        if (strokes.isEmpty()) return photo
        val width = photo.width
        val height = photo.height
        val mask = EraserFill.mask(strokes, width, height)

        // Only the area around the strokes is processed, to save time and memory.
        var left = width
        var top = height
        var right = -1
        var bottom = -1
        for (i in mask.indices) {
            if (!mask[i]) continue
            left = minOf(left, i % width)
            right = maxOf(right, i % width)
            top = minOf(top, i / width)
            bottom = maxOf(bottom, i / width)
        }
        if (right < 0) return photo
        val margin = maxOf(24, maxOf(width, height) / 40)
        left = maxOf(0, left - margin)
        top = maxOf(0, top - margin)
        val areaWidth = minOf(width, right + margin + 1) - left
        val areaHeight = minOf(height, bottom + margin + 1) - top

        val pixels = IntArray(areaWidth * areaHeight)
        photo.getPixels(pixels, 0, areaWidth, left, top, areaWidth, areaHeight)
        val areaMask = BooleanArray(pixels.size) {
            mask[(top + it / areaWidth) * width + left + it % areaWidth]
        }
        EraserFill.fill(pixels, areaWidth, areaHeight, areaMask)

        val result = photo.copy(Bitmap.Config.ARGB_8888, true)
        photo.recycle()
        result.setPixels(pixels, 0, areaWidth, left, top, areaWidth, areaHeight)
        return result
    }

    private fun sign(page: Bitmap, signature: Signature, file: File): Bitmap {
        val image = BitmapFactory.decodeFile(file.path) ?: return page
        // A page that already carries a signature can be drawn on as it is.
        val result = if (page.isMutable) page else page.copy(Bitmap.Config.ARGB_8888, true)
        if (result !== page) page.recycle()
        val width = signature.width * result.width
        val height = width * image.height / image.width
        val left = signature.x * result.width
        val top = signature.y * result.height
        Canvas(result).drawBitmap(
            image,
            null,
            RectF(left, top, left + width, top + height),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        image.recycle()
        return result
    }

    private fun filter(bitmap: Bitmap, filter: PageFilter): Bitmap {
        if (filter == PageFilter.ORIGINAL) return bitmap
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val result = ImageFilters.apply(pixels, width, height, filter)
        bitmap.recycle()
        return Bitmap.createBitmap(result, width, height, Bitmap.Config.ARGB_8888)
    }

    /** Mirrors left to right first, then turns clockwise. */
    private fun orient(bitmap: Bitmap, mirrored: Boolean, rotation: Int): Bitmap {
        if (!mirrored && rotation == 0) return bitmap
        val matrix = Matrix()
        if (mirrored) matrix.postScale(-1f, 1f)
        matrix.postRotate(rotation.toFloat())
        val result = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        bitmap.recycle()
        return result
    }
}

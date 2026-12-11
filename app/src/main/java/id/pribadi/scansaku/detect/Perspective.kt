package id.pribadi.scansaku.detect

import android.graphics.Bitmap
import id.pribadi.scansaku.data.Point
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import org.opencv.core.Point as CvPoint
import org.opencv.core.Size as CvSize

/** Cuts the paper out of a photo and flattens it into a rectangle. */
object Perspective {
    fun flatten(photo: Bitmap, corners: List<Point>, maxLongSide: Int): Bitmap {
        OpenCv.ensureLoaded()
        val size = Quad.outputSize(corners, photo.width, photo.height, maxLongSide)
        val right = size.width.toDouble()
        val bottom = size.height.toDouble()

        val from = MatOfPoint2f(
            *corners.map { CvPoint(it.x * photo.width.toDouble(), it.y * photo.height.toDouble()) }
                .toTypedArray(),
        )
        val to = MatOfPoint2f(
            CvPoint(0.0, 0.0),
            CvPoint(right, 0.0),
            CvPoint(right, bottom),
            CvPoint(0.0, bottom),
        )
        val source = Mat()
        val result = Mat()
        var transform: Mat? = null
        try {
            Utils.bitmapToMat(photo, source)
            transform = Geometry.getPerspectiveTransform(from, to)
            Imgproc.warpPerspective(source, result, transform, CvSize(right, bottom), Imgproc.INTER_LINEAR)
            val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(result, bitmap)
            return bitmap
        } finally {
            listOf(from, to, source, result).forEach { it.release() }
            transform?.release()
        }
    }
}

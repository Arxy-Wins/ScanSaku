package id.pribadi.scansaku.detect

import android.graphics.Bitmap
import id.pribadi.scansaku.data.Point
import org.opencv.android.Utils
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc

/**
 * Finds the paper in a photo. Steps are in research.md number 1.
 * [ObjectDetector] handles busy backgrounds; the outline search below is the fallback,
 * mainly for paper that fills almost the whole picture.
 */
object EdgeDetector {
    private const val WORKING_SIZE = 800.0

    /**
     * Ordered corners as fractions of the photo, or [Quad.DEFAULT] if nothing is found.
     * [isCard] is set when the user said they are scanning a card.
     */
    fun detect(photo: Bitmap, isCard: Boolean = false): List<Point> {
        OpenCv.ensureLoaded()
        val source = Mat()
        try {
            Utils.bitmapToMat(photo, source)
            val card = CardDetector.detect(source)
            if (isCard && card != null) return card
            return CardShape.choose(card, paper(source))
        } finally {
            source.release()
        }
    }

    private fun paper(source: Mat): List<Point> {
        val small = Mat()
        val edges = Mat()
        val hierarchy = Mat()
        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(3.0, 3.0))
        val contours = mutableListOf<MatOfPoint>()
        try {
            ObjectDetector.detect(source)?.let { return it }
            val scale = minOf(1.0, WORKING_SIZE / maxOf(source.cols(), source.rows()))
            Imgproc.resize(source, small, Size(), scale, scale, Imgproc.INTER_AREA)
            Imgproc.cvtColor(small, edges, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.GaussianBlur(edges, edges, Size(5.0, 5.0), 0.0)
            Imgproc.Canny(edges, edges, 50.0, 150.0)
            // Closes small gaps in the paper outline.
            Imgproc.dilate(edges, edges, kernel)
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)

            val candidates = contours.mapNotNull { toQuad(it, small.cols(), small.rows()) }
            return Quad.best(candidates)
        } finally {
            contours.forEach { it.release() }
            listOf(small, edges, hierarchy, kernel).forEach { it.release() }
        }
    }

    /** The contour as four points if it simplifies to a convex quadrilateral. */
    private fun toQuad(contour: MatOfPoint, width: Int, height: Int): List<Point>? {
        val curve = MatOfPoint2f(*contour.toArray())
        val simple = MatOfPoint2f()
        var polygon: MatOfPoint? = null
        try {
            Geometry.approxPolyDP(curve, simple, 0.02 * Geometry.arcLength(curve, true), true)
            if (simple.total() != 4L) return null
            val points = simple.toArray()
            polygon = MatOfPoint(*points)
            if (!Geometry.isContourConvex(polygon)) return null
            return points.map { Point((it.x / width).toFloat(), (it.y / height).toFloat()) }
        } finally {
            curve.release()
            simple.release()
            polygon?.release()
        }
    }
}

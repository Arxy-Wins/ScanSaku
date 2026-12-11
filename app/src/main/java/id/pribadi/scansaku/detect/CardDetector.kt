package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import org.opencv.core.Point as CvPoint

/**
 * Finds an ID card, bank card, or the like. Cards have several colors and glare, which defeats
 * the paper search, but their shape is always the same: so every four-cornered outline in the
 * photo is tried, and the one with a card's proportions and clear edges wins.
 */
internal object CardDetector {
    private const val WORKING_SIZE = 400.0

    /** Boxes scoring this close to the best compete on size: smaller ones are printed on the card. */
    private const val CLOSE_ENOUGH = 0.12
    private val CANNY = listOf(5.0 to 15.0, 15.0 to 45.0, 40.0 to 120.0)
    private val CLOSINGS = listOf(3, 7)

    private class Candidate(val corners: List<Pixel>, val score: Double)

    /** [source] is the RGBA photo. Returns corners as fractions of it, or null if no card is seen. */
    fun detect(source: Mat): List<Point>? {
        val mats = mutableListOf<Mat>()
        fun mat() = Mat().also { mats += it }
        try {
            val scale = WORKING_SIZE / maxOf(source.cols(), source.rows())
            val small = mat()
            Imgproc.resize(source, small, Size(), scale, scale, Imgproc.INTER_AREA)
            val rgb = mat()
            Imgproc.cvtColor(small, rgb, Imgproc.COLOR_RGBA2RGB)
            val lab = mat()
            Imgproc.cvtColor(rgb, lab, Imgproc.COLOR_RGB2Lab)
            val gradients = gradients(lab, ::mat)

            val candidates = mutableListOf<Candidate>()
            val channels = mutableListOf<Mat>()
            Core.split(lab, channels)
            mats += channels
            for (channel in channels) {
                val blurred = mat()
                Imgproc.GaussianBlur(channel, blurred, Size(5.0, 5.0), 0.0)
                for ((low, high) in CANNY) {
                    val edges = mat()
                    Imgproc.Canny(blurred, edges, low, high)
                    for (size in CLOSINGS) {
                        val closed = mat()
                        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(size.toDouble(), size.toDouble()))
                        mats += kernel
                        Imgproc.morphologyEx(edges, closed, Imgproc.MORPH_CLOSE, kernel)
                        for (corners in quads(closed)) {
                            val score = CardShape.score(gradients, corners) ?: continue
                            candidates += Candidate(corners, score)
                        }
                    }
                }
            }

            val top = candidates.maxOfOrNull { it.score } ?: return null
            val chosen = candidates.filter { it.score >= top - CLOSE_ENOUGH }
                .maxByOrNull { CardShape.area(it.corners) * it.score * it.score }
                ?: return null
            val corners = CardShape.snap(gradients, chosen.corners).map {
                Point(
                    (it.x / small.cols()).toFloat().coerceIn(0f, 1f),
                    (it.y / small.rows()).toFloat().coerceIn(0f, 1f),
                )
            }
            return Quad.order(corners).takeIf(Quad::isConvex)
        } finally {
            mats.forEach { it.release() }
        }
    }

    private fun gradients(lab: Mat, mat: () -> Mat): Gradients {
        val blurred = mat()
        Imgproc.GaussianBlur(lab, blurred, Size(3.0, 3.0), 0.0)
        val channels = mutableListOf<Mat>()
        Core.split(blurred, channels)
        fun derivative(channel: Mat, dx: Int, dy: Int): FloatArray {
            val result = mat()
            Imgproc.Sobel(channel, result, CvType.CV_32F, dx, dy)
            return FloatArray(result.total().toInt()).also { result.get(0, 0, it) }
        }
        try {
            return Gradients(
                lab.cols(),
                lab.rows(),
                channels.map { derivative(it, 1, 0) },
                channels.map { derivative(it, 0, 1) },
            )
        } finally {
            channels.forEach { it.release() }
        }
    }

    /** Four-cornered readings of every sizeable outline in [edges]. */
    private fun quads(edges: Mat): List<List<Pixel>> {
        val contours = mutableListOf<MatOfPoint>()
        val hierarchy = Mat()
        val found = mutableListOf<List<Pixel>>()
        try {
            Imgproc.findContours(edges, contours, hierarchy, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
            val smallest = 0.02 * edges.total()
            for (contour in contours) {
                // Quick rejection of the many tiny outlines.
                val bounds = Geometry.boundingRect(contour)
                if (bounds.area() < smallest) continue
                val indices = MatOfInt()
                val hull = MatOfPoint2f()
                val outline = MatOfPoint()
                val simple = MatOfPoint2f()
                try {
                    Geometry.convexHull(contour, indices, false)
                    val points = contour.toArray()
                    val around = indices.toArray().map { points[it] }.toTypedArray()
                    hull.fromArray(*around)
                    outline.fromArray(*around)
                    val area = Geometry.contourArea(outline)
                    if (area < smallest) continue
                    val length = Geometry.arcLength(hull, true)
                    for (tolerance in listOf(0.02, 0.035, 0.05, 0.08)) {
                        Geometry.approxPolyDP(hull, simple, tolerance * length, true)
                        if (simple.total() == 4L) {
                            found += ordered(simple.toArray())
                            break
                        }
                    }
                    // Round corners can leave more than four points; a tight rectangle covers that.
                    val box = Geometry.minAreaRect(hull)
                    if (area > 0.85 * box.size.area()) {
                        val corners = arrayOf(CvPoint(), CvPoint(), CvPoint(), CvPoint())
                        box.points(corners)
                        found += ordered(corners)
                    }
                } finally {
                    listOf(indices, hull, outline, simple).forEach { it.release() }
                }
            }
        } finally {
            contours.forEach { it.release() }
            hierarchy.release()
        }
        return found
    }

    private fun ordered(points: Array<CvPoint>): List<Pixel> =
        Quad.order(points.map { Point(it.x.toFloat(), it.y.toFloat()) })
            .map { Pixel(it.x.toDouble(), it.y.toDouble()) }
}

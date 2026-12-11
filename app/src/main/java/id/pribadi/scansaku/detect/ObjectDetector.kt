package id.pribadi.scansaku.detect

import id.pribadi.scansaku.data.Point
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.geometry.Geometry
import org.opencv.imgproc.Imgproc
import kotlin.math.pow
import org.opencv.core.Point as CvPoint

/**
 * Finds the object in the middle of a busy photo, for example a book held in front of a room.
 * It separates foreground from background (GrabCut), keeps the paper-colored part of the
 * foreground, then fits four corners to it.
 */
internal object ObjectDetector {
    private const val WORKING_SIZE = 400.0
    private const val BORDER = 0.08
    private const val MINIMUM_AREA = 0.12
    private const val SHARPEST_ALLOWED = 0.6
    private const val MINIMUM_SCORE = 0.3

    /** How much worse a side move may make the box match the object. */
    private const val ALLOWED_OVERLAP_LOSS = 0.03

    /** Opening sizes tried in turn. Larger ones cut off thicker attachments such as an arm. */
    private val OPENINGS = listOf(15, 23, 31, 41, 51)

    private class Candidate(val corners: List<Pixel>, val mask: Mat, val score: Double)

    /** [source] is the RGBA photo. Returns null when no convincing box is found. */
    fun detect(source: Mat): List<Point>? {
        val mats = mutableListOf<Mat>()
        fun mat() = Mat().also { mats += it }
        fun kernel(size: Int) =
            Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(size.toDouble(), size.toDouble()))
                .also { mats += it }
        try {
            val scale = WORKING_SIZE / maxOf(source.cols(), source.rows())
            val small = mat()
            Imgproc.resize(source, small, Size(), scale, scale, Imgproc.INTER_AREA)
            val color = mat()
            Imgproc.cvtColor(small, color, Imgproc.COLOR_RGBA2RGB)
            val width = color.cols()
            val height = color.rows()

            val lab = mat()
            Imgproc.cvtColor(color, lab, Imgproc.COLOR_RGB2Lab)
            val bytes = ByteArray(width * height * 3)
            lab.get(0, 0, bytes)
            val colors = LabMap(width, height, bytes)

            val foreground = foreground(color, mat(), mat(), mat(), mat())
            keepPaper(foreground, colors)

            val gray = mat()
            Imgproc.cvtColor(small, gray, Imgproc.COLOR_RGBA2GRAY)
            Imgproc.GaussianBlur(gray, gray, Size(3.0, 3.0), 0.0)
            val canny = mat()
            Imgproc.Canny(gray, canny, 30.0, 90.0)
            val wide = mat()
            Imgproc.dilate(canny, wide, kernel(5))
            val narrow = mat()
            Imgproc.dilate(canny, narrow, kernel(3))
            val wideEdges = wide.toEdgeMap()

            var best: Candidate? = null
            for (size in OPENINGS) {
                val opened = mat()
                Imgproc.morphologyEx(foreground, opened, Imgproc.MORPH_OPEN, kernel(size))
                val shape = fitCorners(opened) ?: continue
                // Two readings of the same shape: its extreme points, and straight lines.
                for (corners in listOf(shape.corners, EdgeFit.refit(shape.outline, shape.corners))) {
                    val area = Quad.area(corners.map { it.normalized(width, height) })
                    if (area < MINIMUM_AREA || EdgeFit.sharpestCosine(corners) > SHARPEST_ALLOWED) continue
                    // A good box covers the same pixels as the object and follows real edges.
                    val support = EdgeFit.support(wideEdges, corners)
                    val score = (support.average() + support.min()) * overlap(opened, corners).pow(6)
                    if (score > (best?.score ?: 0.0)) best = Candidate(corners, opened, score)
                }
            }

            val chosen = best?.takeIf { it.score >= MINIMUM_SCORE } ?: return null
            val snapped = EdgeFit.snap(narrow.toEdgeMap(), chosen.corners) { before, after ->
                overlap(chosen.mask, after) >= overlap(chosen.mask, before) - ALLOWED_OVERLAP_LOSS
            }
            val corners = EdgeFit.extend(colors, snapped)
                .map { it.normalized(width, height) }
            return Quad.order(corners).takeIf(Quad::isConvex)
        } finally {
            mats.forEach { it.release() }
        }
    }

    private fun Pixel.normalized(width: Int, height: Int) = Point(
        (x / width).toFloat().coerceIn(0f, 1f),
        (y / height).toFloat().coerceIn(0f, 1f),
    )

    /** White where GrabCut thinks the object is, assuming it sits inside the middle area. */
    private fun foreground(color: Mat, mask: Mat, background: Mat, model: Mat, result: Mat): Mat {
        val left = (color.cols() * BORDER).toInt()
        val top = (color.rows() * BORDER).toInt()
        val middle = Rect(left, top, color.cols() - 2 * left, color.rows() - 2 * top)
        // GrabCut starts from random colors. A fixed seed gives the same answer every time.
        Core.setRNGSeed(0)
        Imgproc.grabCut(color, mask, middle, background, model, 5, Imgproc.GC_INIT_WITH_RECT)
        val labels = ByteArray(mask.total().toInt())
        mask.get(0, 0, labels)
        // Labels 1 and 3 mean "object" and "probably object".
        val white = ByteArray(labels.size) { if (labels[it].toInt() and 1 == 1) -1 else 0 }
        result.create(mask.rows(), mask.cols(), CvType.CV_8UC1)
        result.put(0, 0, white)
        return result
    }

    /**
     * Narrows [mask] to the paper-colored part, closes the gaps left by text and ruled lines,
     * and keeps only the largest piece.
     */
    private fun keepPaper(mask: Mat, colors: LabMap) {
        val pixels = ByteArray(mask.total().toInt())
        mask.get(0, 0, pixels)
        mask.put(0, 0, PaperColor.keep(colors, pixels))

        val round = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(9.0, 9.0))
        val contours = mutableListOf<MatOfPoint>()
        val hierarchy = Mat()
        try {
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, round)
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
            val largest = contours.maxByOrNull { Geometry.contourArea(it) }
            mask.setTo(Scalar(0.0))
            if (largest != null) Imgproc.drawContours(mask, listOf(largest), 0, Scalar(255.0), -1)
        } finally {
            contours.forEach { it.release() }
            hierarchy.release()
            round.release()
        }
    }

    private class Shape(val corners: List<Pixel>, val outline: List<Pixel>)

    /** Simplifies the outline of the largest blob until exactly four points remain. */
    private fun fitCorners(mask: Mat): Shape? {
        val contours = mutableListOf<MatOfPoint>()
        val hierarchy = Mat()
        val indices = MatOfInt()
        val hull = MatOfPoint2f()
        val simple = MatOfPoint2f()
        try {
            Imgproc.findContours(mask, contours, hierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_NONE)
            val largest = contours.maxByOrNull { Geometry.contourArea(it) } ?: return null
            Geometry.convexHull(largest, indices, false)
            val outline = largest.toArray()
            hull.fromArray(*indices.toArray().map { outline[it] }.toTypedArray())
            val length = Geometry.arcLength(hull, true)
            for (step in 0 until 30) {
                val tolerance = (0.01 + 0.09 * step / 29) * length
                Geometry.approxPolyDP(hull, simple, tolerance, true)
                if (simple.total() == 4L) {
                    val points = simple.toArray().map { Point(it.x.toFloat(), it.y.toFloat()) }
                    return Shape(
                        corners = Quad.order(points).map { Pixel(it.x.toDouble(), it.y.toDouble()) },
                        outline = outline.map { Pixel(it.x, it.y) },
                    )
                }
            }
            return null
        } finally {
            contours.forEach { it.release() }
            listOf(hierarchy, indices, hull, simple).forEach { it.release() }
        }
    }

    /** Shared area divided by combined area of the box and the blob. */
    private fun overlap(mask: Mat, corners: List<Pixel>): Double {
        val box = Mat.zeros(mask.size(), CvType.CV_8UC1)
        val polygon = MatOfPoint(*corners.map { CvPoint(it.x, it.y) }.toTypedArray())
        val both = Mat()
        val either = Mat()
        try {
            Imgproc.fillConvexPoly(box, polygon, Scalar(255.0))
            Core.bitwise_and(box, mask, both)
            Core.bitwise_or(box, mask, either)
            return Core.countNonZero(both).toDouble() / maxOf(1, Core.countNonZero(either))
        } finally {
            listOf(box, polygon, both, either).forEach { it.release() }
        }
    }

    private fun Mat.toEdgeMap(): EdgeMap {
        val bytes = ByteArray(total().toInt())
        get(0, 0, bytes)
        return EdgeMap(cols(), rows(), bytes)
    }
}

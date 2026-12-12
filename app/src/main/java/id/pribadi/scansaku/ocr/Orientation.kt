package id.pribadi.scansaku.ocr

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.render.PageRenderer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Decides whether a page is turned on its side or upside down from how much readable text is found
 * at each turn (FR-067). When in doubt the answer is 0: a page is never turned on a guess.
 */
object Orientation {
    /** At least this much readable text (letters and digits weighted by confidence) must be found. */
    const val MIN_SCORE = 40.0

    /** The turn found must read at least this many times better than the page as it is. */
    const val MIN_RATIO = 2.0

    /** [scores] maps a clockwise turn (0, 90, 180, 270) to how readable the text is after it. Returns the turn to apply, 0 for none. */
    fun decide(scores: Map<Int, Double>): Int {
        val base = scores[0] ?: 0.0
        val best = scores.filterKeys { it in TURNS }.maxByOrNull { it.value } ?: return 0
        if (best.key == 0) return 0
        if (best.value < MIN_SCORE) return 0
        if (best.value < MIN_RATIO * base + MIN_SCORE / 2) return 0
        return best.key
    }

    val TURNS = listOf(0, 90, 180, 270)

    /** A page with the turn found added to its rotation and marked as checked. */
    fun applied(page: Page, turn: Int): Page =
        page.copy(rotation = (page.rotation + turn) % 360, orientationChecked = true)
}

/** Measures how readable a page is at each turn. Fakes stand in for ML Kit in tests. */
fun interface OrientationProbe {
    suspend fun scores(page: Page, fileOf: (String) -> File): Map<Int, Double>
}

private const val PROBE_SIDE = 1400

/** Reads the page four times, once per turn, with the bundled on-device model. */
class MlKitOrientationProbe : OrientationProbe {
    private val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun scores(page: Page, fileOf: (String) -> File): Map<Int, Double> {
        val bitmap = PageRenderer.render(page, fileOf, PROBE_SIDE)
        try {
            return Orientation.TURNS.associateWith { turn -> score(bitmap, turn) }
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun score(bitmap: android.graphics.Bitmap, turn: Int): Double =
        suspendCancellableCoroutine { continuation ->
            client.process(InputImage.fromBitmap(bitmap, turn))
                .addOnSuccessListener { text ->
                    continuation.resume(
                        text.textBlocks.flatMap { it.lines }.sumOf { line ->
                            line.confidence.toDouble() * line.text.count { it.isLetterOrDigit() }
                        },
                    )
                }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
}

/** Turns pages that were just made upright when their text lies on its side or upside down. */
class OrientationFixer(private val probe: OrientationProbe) {
    /** The page, turned if needed and marked as checked; a failed read leaves it unchecked to try again. */
    suspend fun fix(page: Page, fileOf: (String) -> File): Page {
        if (page.orientationChecked || page.type != id.pribadi.scansaku.data.PageType.NORMAL) {
            return page.copy(orientationChecked = true)
        }
        val turn = try {
            Orientation.decide(probe.scores(page, fileOf))
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            return page
        }
        return Orientation.applied(page, turn)
    }
}

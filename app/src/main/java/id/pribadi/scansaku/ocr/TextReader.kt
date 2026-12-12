package id.pribadi.scansaku.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.render.PageRenderer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val MAX_LONG_SIDE = 2000

/** Reads the lines of text of a page as it looks now. Fakes stand in for ML Kit in tests. */
fun interface PageReader {
    suspend fun read(page: Page, fileOf: (String) -> File): List<TextLine>
}

/** Renders the finished page and reads it with on-device ML Kit (bundled model, no network). */
class MlKitPageReader : PageReader {
    private val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun read(page: Page, fileOf: (String) -> File): List<TextLine> {
        val bitmap = PageRenderer.render(page, fileOf, MAX_LONG_SIDE)
        try {
            return recognize(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private suspend fun recognize(bitmap: Bitmap): List<TextLine> =
        suspendCancellableCoroutine { continuation ->
            client.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { continuation.resume(it.toLines(bitmap.width, bitmap.height)) }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }
}

private fun Text.toLines(width: Int, height: Int): List<TextLine> =
    textBlocks.flatMap { it.lines }.mapNotNull { line ->
        val words = line.elements.mapNotNull { element ->
            val box = element.boundingBox ?: return@mapNotNull null
            wordOf(element.text, box.left, box.top, box.right, box.bottom, width, height)
        }
        if (words.isEmpty()) null else TextLine(words)
    }

/** A pixel box on a [width] by [height] picture as a word with fractional coordinates. */
internal fun wordOf(text: String, left: Int, top: Int, right: Int, bottom: Int, width: Int, height: Int): Word? {
    if (text.isBlank() || width <= 0 || height <= 0) return null
    val x = (left.toFloat() / width).coerceIn(0f, 1f)
    val y = (top.toFloat() / height).coerceIn(0f, 1f)
    val right = (right.toFloat() / width).coerceIn(x, 1f)
    val bottom = (bottom.toFloat() / height).coerceIn(y, 1f)
    return Word(text, x, y, right - x, bottom - y)
}

/**
 * Reads the text of pages in the background, one page at a time (the queue is the lock), skipping
 * pages whose saved text still matches. Used for new scans and for documents saved before 1.5.
 */
class TextReader(
    private val store: PageTextStore,
    private val reader: PageReader,
) {
    private val queue = Mutex()

    /** Pages of [document] with no valid text yet. */
    fun pending(document: Document): List<Page> =
        document.pages.filter { store.read(document.id, it) == null }

    /** Reads every page of [documents] that needs it. A failed page is skipped; cancelling stops at once. */
    suspend fun readAll(documents: List<Document>, fileOf: (documentId: String) -> (String) -> File) {
        for (document in documents) {
            for (page in pending(document)) readPage(document.id, page, fileOf(document.id))
        }
    }

    suspend fun readPage(documentId: String, page: Page, fileOf: (String) -> File) {
        queue.withLock {
            // Another run may have read it while this one waited.
            if (store.read(documentId, page) != null) return
            try {
                store.write(documentId, page, PageText(editKey(page), reader.read(page, fileOf)))
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The page stays unread and is tried again next time; nothing about it is logged.
            }
        }
    }
}

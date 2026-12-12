package id.pribadi.scansaku.ocr

import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.storageJson
import kotlinx.serialization.Serializable
import java.security.MessageDigest

/** One recognised word with its box as fractions (0..1) of the finished page. */
@Serializable
data class Word(val text: String, val x: Float, val y: Float, val width: Float, val height: Float) {
    val isInsidePage: Boolean
        get() = x in 0f..1f && y in 0f..1f && width >= 0f && height >= 0f && x + width <= 1.001f && y + height <= 1.001f
}

@Serializable
data class TextLine(val words: List<Word>) {
    val text: String get() = words.joinToString(" ") { it.text }
}

/** The text of one page, valid only while [editKey] still matches the page. */
@Serializable
data class PageText(val editKey: String, val lines: List<TextLine>) {
    val fullText: String get() = lines.joinToString("\n") { it.text }
}

/**
 * Changes whenever anything that changes the finished page changes: corners, strokes, filter,
 * rotation, flip, signatures, or the photos themselves (data-model.md, PageText).
 */
fun editKey(page: Page): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(storageJson.encodeToString(page).toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

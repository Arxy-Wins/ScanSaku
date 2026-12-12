package id.pribadi.scansaku.export

import id.pribadi.scansaku.ocr.PageText
import java.util.Locale

/**
 * The invisible text of a page as PDF drawing commands (render mode 3: not painted, but selectable
 * and searchable). Each line is one run, stretched to the width the line has on the page.
 */
object TextLayer {
    fun of(text: PageText, pageWidth: Float, pageHeight: Float): String {
        val out = StringBuilder()
        for (line in text.lines) {
            if (line.words.isEmpty()) continue
            val shown = line.text
            val encoded = encode(shown)
            if (encoded.isEmpty()) continue
            val left = line.words.minOf { it.x }
            val right = line.words.maxOf { it.x + it.width }
            val top = line.words.minOf { it.y }
            val bottom = line.words.maxOf { it.y + it.height }
            val fontSize = ((bottom - top) * pageHeight).coerceAtLeast(MIN_FONT)
            val natural = estimatedWidth(shown) * fontSize
            val stretch = if (natural > 0f) ((right - left) * pageWidth / natural * 100f).coerceIn(10f, 400f) else 100f
            val baseline = pageHeight - (top * pageHeight + 0.8f * (bottom - top) * pageHeight)
            out.append(
                String.format(
                    Locale.US,
                    "BT 3 Tr /F1 %.2f Tf %.1f Tz %.2f %.2f Td (%s) Tj ET\n",
                    fontSize, stretch, left * pageWidth, baseline, encoded,
                ),
            )
        }
        return out.toString().trimEnd('\n')
    }

    /** Windows-1252 bytes as Latin-1 characters, with ( ) and \ escaped; other characters become '?'. */
    private fun encode(text: String): String {
        val bytes = text.toByteArray(charset("windows-1252"))
        val out = StringBuilder()
        for (b in bytes) {
            val c = (b.toInt() and 0xFF).toChar()
            when {
                c == '(' || c == ')' || c == '\\' -> out.append('\\').append(c)
                c.code < 0x20 -> out.append(' ')
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    /** Helvetica is not measured exactly; only the size of the selection box depends on this. */
    private fun estimatedWidth(text: String): Float = text.sumOf { c ->
        when (c) {
            'i', 'l', 'j', '.', ',', ':', ';', '\'', '!', '|', ' ', 'I', 't', 'f', 'r' -> 0.28
            'm', 'w', 'M', 'W' -> 0.85
            in 'A'..'Z', in '0'..'9' -> 0.62
            else -> 0.53
        }
    }.toFloat()

    private const val MIN_FONT = 1f
}

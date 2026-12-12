package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import java.io.OutputStream

/** Numbers shown before list items: "1.", "2." for an ordered run, "•" otherwise. Pure, so it is tested on the JVM. */
object ListLabels {
    fun of(blocks: List<Block>): Map<Int, String> {
        val labels = mutableMapOf<Int, String>()
        val counters = IntArray(10)
        for ((index, block) in blocks.withIndex()) {
            if (block !is Block.ListItem) {
                counters.fill(0)
                continue
            }
            val level = block.level.coerceIn(0, counters.lastIndex)
            // Deeper levels start again when a shallower item comes.
            for (deeper in level + 1..counters.lastIndex) counters[deeper] = 0
            labels[index] = if (block.ordered) "${++counters[level]}." else "•"
        }
        return labels
    }
}

/**
 * Word and Markdown content as a PDF with real, selectable text (FR-055, FR-057). Pages are A4; text flows over
 * pages by line, a table row stays whole, and pictures are scaled to the text width.
 */
object DocumentToPdf {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 56
    private const val BODY = 11f
    private const val GAP = 8f
    private const val MAX_PAGES = 500

    fun write(blocks: List<Block>, output: OutputStream) {
        val pdf = PdfDocument()
        try {
            Writer(pdf).render(blocks)
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private class Writer(val pdf: PdfDocument) {
        private val width = PAGE_W - 2 * MARGIN
        private var pageNumber = 0
        private var page: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var y = MARGIN.toFloat()

        fun render(blocks: List<Block>) {
            val labels = ListLabels.of(blocks)
            newPage()
            for ((index, block) in blocks.withIndex()) {
                when (block) {
                    is Block.Heading -> text(block.runs, size = HEADING[block.level - 1], bold = true, before = 6f)
                    is Block.Para -> text(block.runs)
                    is Block.ListItem -> listItem(block, labels[index].orEmpty())
                    is Block.Code -> code(block.text)
                    is Block.Table -> table(block.rows)
                    is Block.Image -> image(block)
                }
            }
            finishPage()
        }

        private fun newPage() {
            finishPage()
            if (pageNumber >= MAX_PAGES) throw BatchFailure(FailReason.TOO_BIG, "More than $MAX_PAGES pages")
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            canvas = page!!.canvas
            y = MARGIN.toFloat()
        }

        private fun finishPage() {
            page?.let { pdf.finishPage(it) }
            page = null
        }

        private val bottom get() = (PAGE_H - MARGIN).toFloat()

        private fun spanned(runs: List<Run>, bold: Boolean): SpannableStringBuilder {
            val out = SpannableStringBuilder()
            for (run in runs) {
                val start = out.length
                out.append(run.text)
                if (out.length == start) continue
                val style = when {
                    (run.bold || bold) && run.italic -> Typeface.BOLD_ITALIC
                    run.bold || bold -> Typeface.BOLD
                    run.italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                if (style != Typeface.NORMAL) out.setSpan(StyleSpan(style), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (run.code) out.setSpan(TypefaceSpan("monospace"), start, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            return out
        }

        private fun layoutOf(text: CharSequence, size: Float, wide: Int): StaticLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; color = 0xFF000000.toInt() }
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, wide)
                .setLineSpacing(0f, 1.15f).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
        }

        private fun text(runs: List<Run>, size: Float = BODY, bold: Boolean = false, before: Float = 0f, indent: Int = 0) {
            if (runs.isEmpty() || runs.all { it.text.isBlank() }) { y += GAP; return }
            y += before
            flow(layoutOf(spanned(runs, bold), size, width - indent), indent)
            y += GAP
        }

        /** Draws a layout line by line over as many pages as it needs. */
        private fun flow(layout: StaticLayout, indent: Int) {
            var line = 0
            while (line < layout.lineCount) {
                if (bottom - y < layout.getLineBottom(line) - layout.getLineTop(line)) { newPage(); continue }
                val first = line
                val top = layout.getLineTop(first)
                while (line < layout.lineCount && layout.getLineBottom(line) - top <= bottom - y) line++
                val height = layout.getLineBottom(line - 1) - top
                val c = canvas!!
                c.save()
                c.translate((MARGIN + indent).toFloat(), y - top)
                c.clipRect(0f, top.toFloat(), width.toFloat(), (top + height).toFloat())
                layout.draw(c)
                c.restore()
                y += height
                if (line < layout.lineCount) newPage()
            }
        }

        private fun listItem(item: Block.ListItem, label: String) {
            val indent = 18 + item.level * 18
            val mark = layoutOf(label, BODY, indent)
            val before = y
            if (bottom - y < mark.height) newPage()
            val c = canvas!!
            c.save(); c.translate((MARGIN + indent - 16).toFloat(), y); mark.draw(c); c.restore()
            text(item.runs, indent = indent)
            if (y < before) y = before
        }

        private fun code(source: String) {
            val layout = layoutOf(spanned(listOf(Run(source, code = true)), false), 9.5f, width - 12)
            val paint = Paint().apply { color = 0xFFF1F3F5.toInt() }
            var line = 0
            while (line < layout.lineCount) {
                if (bottom - y < 20) { newPage(); continue }
                val top = layout.getLineTop(line)
                var end = line
                while (end < layout.lineCount && layout.getLineBottom(end) - top <= bottom - y - 8) end++
                if (end == line) { newPage(); continue }
                val height = layout.getLineBottom(end - 1) - top
                val c = canvas!!
                c.drawRect(MARGIN.toFloat(), y, (MARGIN + width).toFloat(), y + height + 8, paint)
                c.save()
                c.translate((MARGIN + 6).toFloat(), y + 4 - top)
                c.clipRect(0f, top.toFloat(), (width - 12).toFloat(), (top + height).toFloat())
                layout.draw(c)
                c.restore()
                y += height + 8
                line = end
                if (line < layout.lineCount) newPage()
            }
            y += GAP
        }

        private fun table(rows: List<List<String>>) {
            val columns = rows.maxOfOrNull { it.size } ?: return
            if (columns == 0) return
            val cellW = width / columns
            val line = Paint().apply { color = 0xFF888888.toInt(); style = Paint.Style.STROKE; strokeWidth = 0.7f }
            for ((r, row) in rows.withIndex()) {
                val layouts = (0 until columns).map { c ->
                    layoutOf(spanned(listOf(Run(row.getOrElse(c) { "" }, bold = r == 0)), false), 10f, cellW - 8)
                }
                val height = (layouts.maxOf { it.height } + 8).toFloat()
                if (bottom - y < height) newPage()
                val canvas = canvas!!
                for ((c, layout) in layouts.withIndex()) {
                    val x = (MARGIN + c * cellW).toFloat()
                    canvas.drawRect(x, y, x + cellW, y + height, line)
                    canvas.save(); canvas.translate(x + 4, y + 4); layout.draw(canvas); canvas.restore()
                }
                y += height
            }
            y += GAP
        }

        private fun image(block: Block.Image) {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(block.bytes, 0, block.bytes.size, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) return
            // Decoded smaller when the picture is far larger than the page needs.
            var sample = 1
            while (options.outWidth / (sample * 2) >= width * 2) sample *= 2
            val bitmap: Bitmap = BitmapFactory.decodeByteArray(
                block.bytes, 0, block.bytes.size, BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return
            try {
                val maxH = bottom - MARGIN
                val scale = minOf(width.toFloat() / bitmap.width, maxH / bitmap.height, 1f)
                val w = bitmap.width * scale
                val h = bitmap.height * scale
                if (bottom - y < h) newPage()
                canvas!!.drawBitmap(bitmap, null, android.graphics.RectF(MARGIN.toFloat(), y, MARGIN + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
                y += h + GAP
            } finally {
                bitmap.recycle()
            }
        }
    }

    private val HEADING = floatArrayOf(22f, 18f, 15f, 13f, 12f, 11f)
}

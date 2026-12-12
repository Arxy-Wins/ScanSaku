package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import java.io.File
import java.io.IOException

/** Slides as PDF pages, one per slide in the same order, with text and pictures where they were (FR-073). */
object SlidesToPdf {
    private const val EMU_PER_POINT = 12700f
    private const val TITLE_SIZE = 32f
    private const val BODY_SIZE = 18f

    fun write(deck: Presentation, output: java.io.OutputStream) {
        val pdf = PdfDocument()
        try {
            val pageW = (deck.widthEmu / EMU_PER_POINT).toInt().coerceAtLeast(1)
            val pageH = (deck.heightEmu / EMU_PER_POINT).toInt().coerceAtLeast(1)
            for ((index, slide) in deck.slides.withIndex()) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create())
                try {
                    draw(page.canvas, slide, pageW, pageH)
                } finally {
                    pdf.finishPage(page)
                }
            }
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }

    private fun draw(canvas: Canvas, slide: Slide, pageW: Int, pageH: Int) {
        canvas.drawColor(Color.WHITE)
        for (item in slide.items) {
            when (item) {
                is SlideItem.Picture -> picture(canvas, item, pageW, pageH)
                is SlideItem.Text -> text(canvas, item, pageW, pageH)
            }
        }
    }

    private fun rect(box: SlideBox?, fallback: RectF): RectF =
        if (box == null) fallback else RectF(
            box.x / EMU_PER_POINT, box.y / EMU_PER_POINT, (box.x + box.width) / EMU_PER_POINT, (box.y + box.height) / EMU_PER_POINT,
        )

    private fun picture(canvas: Canvas, item: SlideItem.Picture, pageW: Int, pageH: Int) {
        val bitmap = BitmapFactory.decodeByteArray(item.bytes, 0, item.bytes.size) ?: return
        try {
            val target = rect(item.box, RectF(pageW * 0.1f, pageH * 0.25f, pageW * 0.9f, pageH * 0.9f))
            canvas.drawBitmap(bitmap, null, target, Paint(Paint.FILTER_BITMAP_FLAG))
        } finally {
            bitmap.recycle()
        }
    }

    private fun text(canvas: Canvas, item: SlideItem.Text, pageW: Int, pageH: Int) {
        val fallback = if (item.title) RectF(pageW * 0.05f, pageH * 0.04f, pageW * 0.95f, pageH * 0.2f)
        else RectF(pageW * 0.05f, pageH * 0.25f, pageW * 0.95f, pageH * 0.92f)
        val area = rect(item.box, fallback)
        var y = area.top
        for (paragraph in item.paragraphs) {
            val size = paragraph.sizePt ?: if (item.title) TITLE_SIZE else BODY_SIZE
            val indent = if (paragraph.bullet) 18f + paragraph.level * 18f else paragraph.level * 18f
            val text = SpannableStringBuilder()
            if (paragraph.bullet) text.append("• ")
            for (run in paragraph.runs) {
                val start = text.length
                text.append(run.text)
                val style = when {
                    (run.bold || item.title) && run.italic -> Typeface.BOLD_ITALIC
                    run.bold || item.title -> Typeface.BOLD
                    run.italic -> Typeface.ITALIC
                    else -> Typeface.NORMAL
                }
                if (text.length > start && style != Typeface.NORMAL) text.setSpan(StyleSpan(style), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (text.length > start && run.code) text.setSpan(TypefaceSpan("monospace"), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (text.isBlank()) { y += size * 0.6f; continue }
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; color = Color.BLACK }
            val width = (area.width() - indent).toInt().coerceAtLeast(20)
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(0f, 1.1f).build()
            canvas.save()
            canvas.translate(area.left + indent, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + size * 0.3f
        }
    }
}

/** PDF pages as slides (FR-074): one picture of each page per slide, up to 500; the text on the slides cannot be edited. */
object PdfToPptx {
    const val MAX_PAGES = 500
    private const val MAX_SIDE = 1920
    private const val QUALITY = 85

    val converter = FileConverter { input, stem, outDir ->
        val descriptor = try {
            ParcelFileDescriptor.open(input, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (e: IOException) {
            throw BatchFailure(FailReason.UNREADABLE)
        }
        val out = File(outDir, "slides.pptx")
        descriptor.use {
            val renderer = try {
                PdfRenderer(it)
            } catch (e: SecurityException) {
                throw BatchFailure(FailReason.PASSWORD)
            }
            renderer.use { pdf ->
                if (pdf.pageCount == 0) throw BatchFailure(FailReason.DAMAGED)
                if (pdf.pageCount > MAX_PAGES) throw BatchFailure(FailReason.TOO_BIG, "More than $MAX_PAGES pages")
                out.outputStream().buffered().use { stream ->
                    // Slides take the shape of the first page; the others are fitted inside it.
                    val first = pdf.openPage(0).use { page -> page.width.toDouble() / page.height }
                    val height = PptxWriter.WIDE_H
                    val width = (height * first).toLong().coerceIn(height / 2, height * 3)
                    PptxWriter.Stream(stream, width, height).use { writer ->
                        for (index in 0 until pdf.pageCount) {
                            pdf.openPage(index).use { page ->
                                val scale = MAX_SIDE.toFloat() / maxOf(page.width, page.height)
                                val bitmap = Bitmap.createBitmap(
                                    (page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888,
                                )
                                try {
                                    bitmap.eraseColor(Color.WHITE)
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    val bytes = java.io.ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }.toByteArray()
                                    writer.addSlide(SlideSpec(pictures = listOf(bytes to "jpg"), full = true))
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                        writer.finish()
                    }
                }
            }
        }
        listOf(ConvertedFile(stem, "pptx", out))
    }
}

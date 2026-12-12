package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.util.Matrix
import id.pribadi.scansaku.data.Signature
import java.io.File
import java.io.IOException

/** Signature pictures on one page of a PDF (FR-054). The page's own text stays: the pictures are added on top of it. */
object PdfSign {
    private const val MAX_SIDE = 1600

    /** The page as a picture for the signature screen, turned the way it is shown; [index] is 0-based. */
    fun renderPage(pdf: File, index: Int, out: File) {
        val descriptor = ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)
        descriptor.use {
            PdfRenderer(it).use { renderer ->
                renderer.openPage(index).use { page ->
                    val scale = MAX_SIDE.toFloat() / maxOf(page.width, page.height)
                    val bitmap = Bitmap.createBitmap(
                        (page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888,
                    )
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        out.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
        }
    }

    /** Writes [output]: [input] with [signatures] on page [index] (0-based). */
    fun apply(input: File, index: Int, signatures: List<Signature>, fileOf: (String) -> File, output: File) {
        try {
            PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                val page = document.getPage(index)
                val box = page.cropBox ?: page.mediaBox
                val rotation = ((page.rotation % 360) + 360) % 360
                PDPageContentStream(document, page, PDPageContentStream.AppendMode.APPEND, true, true).use { content ->
                    for (signature in signatures) {
                        val bitmap = BitmapFactory.decodeFile(fileOf(signature.fileName).path) ?: continue
                        try {
                            val image = LosslessFactory.createFromImage(document, bitmap)
                            val m = SignaturePlacement.matrix(
                                rotation, box.width, box.height, signature.x, signature.y, signature.width,
                                bitmap.height.toFloat() / bitmap.width, box.lowerLeftX, box.lowerLeftY,
                            )
                            content.drawImage(image, Matrix(m[0], m[1], m[2], m[3], m[4], m[5]))
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                document.save(output)
            }
        } catch (e: InvalidPasswordException) {
            throw BatchFailure(FailReason.PASSWORD)
        } catch (e: IOException) {
            throw BatchFailure(FailReason.DAMAGED, e.message)
        }
    }
}

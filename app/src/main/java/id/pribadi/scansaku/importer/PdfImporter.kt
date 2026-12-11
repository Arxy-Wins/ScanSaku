package id.pribadi.scansaku.importer

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.DraftStore
import id.pribadi.scansaku.data.Page
import java.io.File
import java.io.IOException

/** Turns every page of a PDF into a picture, in order. */
object PdfImporter {
    fun import(pdf: File, drafts: DraftStore, onPage: () -> Unit): List<Page> {
        val renderer = open(pdf)
        return renderer.use {
            if (renderer.pageCount == 0) throw ImportException(R.string.error_pdf)
            if (renderer.pageCount > ImportLimits.MAXIMUM_PDF_PAGES) {
                throw ImportException(R.string.error_pdf_too_long)
            }
            List(renderer.pageCount) { index ->
                onPage()
                val (page, side) = FileImporter.wholePage()
                render(renderer, index, drafts.imageFile(side))
                page
            }
        }
    }

    private fun open(pdf: File): PdfRenderer {
        val file = ParcelFileDescriptor.open(pdf, ParcelFileDescriptor.MODE_READ_ONLY)
        return try {
            PdfRenderer(file)
        } catch (_: IOException) {
            file.close()
            throw ImportException(R.string.error_pdf)
        } catch (_: SecurityException) {
            // The PDF needs a password.
            file.close()
            throw ImportException(R.string.error_pdf)
        }
    }

    private fun render(renderer: PdfRenderer, index: Int, target: File) {
        val bitmap = try {
            renderer.openPage(index).use { page ->
                val (width, height) = ImportLimits.renderSize(page.width, page.height)
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                    // Pages are transparent where nothing is drawn.
                    it.eraseColor(Color.WHITE)
                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                }
            }
        } catch (_: RuntimeException) {
            throw ImportException(R.string.error_pdf)
        }
        try {
            target.outputStream().use {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)) {
                    throw IOException("Cannot write the page")
                }
            }
        } finally {
            bitmap.recycle()
        }
    }
}

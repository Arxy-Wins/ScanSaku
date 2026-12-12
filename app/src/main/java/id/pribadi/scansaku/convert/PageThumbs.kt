package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/** Small pictures of the pages of one PDF, for choosing pages. PdfRenderer shows one page at a time, so access is serialised. */
class PageThumbs(file: File, private val width: Int = 240) : AutoCloseable {
    private val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(descriptor)
    private val lock = Mutex()
    private val cache = LruCache<Int, Bitmap>(24)

    val pageCount: Int get() = renderer.pageCount

    /** [index] is 0-based. */
    suspend fun thumb(index: Int): Bitmap = lock.withLock {
        cache.get(index) ?: renderer.openPage(index).use { page ->
            val height = (width.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(Color.WHITE)
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                cache.put(index, it)
            }
        }
    }

    override fun close() {
        renderer.close()
        descriptor.close()
    }
}

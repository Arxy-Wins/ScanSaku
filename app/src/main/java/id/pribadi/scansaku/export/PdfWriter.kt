package id.pribadi.scansaku.export

import id.pribadi.scansaku.render.PageLayout
import java.io.OutputStream
import java.util.Locale

/**
 * A minimal PDF with one JPEG per page, each page shaped like its image. The JPEG bytes are stored as they are, so the file
 * size follows the chosen JPEG quality. Pages are written one at a time to save memory.
 */
class PdfWriter(private val output: OutputStream) {
    private var position = 0
    private val offsets = mutableMapOf<Int, Int>()
    private val pageNumbers = mutableListOf<Int>()
    private var nextNumber = FIRST_FREE_NUMBER

    init {
        // The second line has high bytes so tools treat the file as binary.
        write("%PDF-1.4\n%âãÏÓ\n")
    }

    /** [jpeg] must be freshly encoded from the rendered page, without EXIF data. */
    fun addPage(jpeg: ByteArray, widthPx: Int, heightPx: Int) {
        require(!hasExif(jpeg)) { "Exported images must not carry EXIF data" }
        val image = nextNumber++
        val content = nextNumber++
        val page = nextNumber++

        startObject(image)
        write(
            "<< /Type /XObject /Subtype /Image /Width $widthPx /Height $heightPx " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode " +
                "/Length ${jpeg.size} >>\nstream\n",
        )
        write(jpeg)
        write("\nendstream\nendobj\n")

        val size = PageLayout.pageFor(widthPx, heightPx)
        val width = String.format(Locale.US, "%.2f", size.width)
        val height = String.format(Locale.US, "%.2f", size.height)
        val draw = "q $width 0 0 $height 0 0 cm /Im0 Do Q"
        startObject(content)
        write("<< /Length ${draw.length} >>\nstream\n$draw\nendstream\nendobj\n")

        startObject(page)
        write(
            "<< /Type /Page /Parent $PAGES 0 R " +
                "/MediaBox [0 0 $width $height] " +
                "/Resources << /XObject << /Im0 $image 0 R >> >> /Contents $content 0 R >>\nendobj\n",
        )
        pageNumbers += page
    }

    /** Writes the page list and index. The caller closes the stream. */
    fun finish() {
        check(pageNumbers.isNotEmpty()) { "A PDF needs at least one page" }
        startObject(CATALOG)
        write("<< /Type /Catalog /Pages $PAGES 0 R >>\nendobj\n")
        startObject(PAGES)
        val kids = pageNumbers.joinToString(" ") { "$it 0 R" }
        write("<< /Type /Pages /Kids [$kids] /Count ${pageNumbers.size} >>\nendobj\n")

        val indexStart = position
        write("xref\n0 $nextNumber\n0000000000 65535 f \n")
        for (number in 1 until nextNumber) {
            write(String.format(Locale.US, "%010d 00000 n \n", offsets.getValue(number)))
        }
        write("trailer\n<< /Size $nextNumber /Root $CATALOG 0 R >>\nstartxref\n$indexStart\n%%EOF\n")
        output.flush()
    }

    private fun startObject(number: Int) {
        offsets[number] = position
        write("$number 0 obj\n")
    }

    private fun write(text: String) = write(text.toByteArray(Charsets.ISO_8859_1))

    private fun write(bytes: ByteArray) {
        output.write(bytes)
        position += bytes.size
    }

    private companion object {
        const val CATALOG = 1
        const val PAGES = 2
        const val FIRST_FREE_NUMBER = 3
    }
}

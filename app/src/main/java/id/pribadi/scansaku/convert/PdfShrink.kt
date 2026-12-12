package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.File
import java.io.IOException

/** Kecilkan for PDF (FR-053): pictures inside are compressed, text and layout stay, so text is still searchable. */
object PdfShrink {
    private const val QUALITY = 0.7f
    private const val MAX_SIDE = 2000

    val converter = FileConverter { input, stem, outDir ->
        val out = File(outDir, "small.pdf")
        try {
            PDDocument.load(input, MemoryUsageSetting.setupTempFileOnly()).use { document ->
                for (page in document.pages) {
                    val resources = page.resources ?: continue
                    for (name in resources.xObjectNames.toList()) {
                        val image = resources.getXObject(name) as? PDImageXObject ?: continue
                        // Pictures with transparency or used as masks would change how the page looks.
                        if (image.isStencil || image.softMask != null) continue
                        val before = image.cosObject.let { (it as? com.tom_roush.pdfbox.cos.COSStream)?.length ?: 0L }
                        val small = try {
                            recompress(document, image)
                        } catch (_: OutOfMemoryError) {
                            null
                        } catch (_: RuntimeException) {
                            null
                        } ?: continue
                        val after = (small.cosObject as? com.tom_roush.pdfbox.cos.COSStream)?.length ?: Long.MAX_VALUE
                        if (after < before) resources.put(name, small)
                    }
                }
                document.save(out)
            }
        } catch (e: InvalidPasswordException) {
            throw BatchFailure(FailReason.PASSWORD)
        } catch (e: IOException) {
            throw BatchFailure(FailReason.DAMAGED, e.message)
        }
        if (out.length() >= input.length()) emptyList() else listOf(ConvertedFile(stem, "pdf", out))
    }

    private fun recompress(document: PDDocument, image: PDImageXObject): PDImageXObject {
        val source = image.image
        val longest = maxOf(source.width, source.height)
        val bitmap = if (longest > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / longest
            Bitmap.createScaledBitmap(source, (source.width * scale).toInt().coerceAtLeast(1), (source.height * scale).toInt().coerceAtLeast(1), true)
                .also { source.recycle() }
        } else source
        return try {
            JPEGFactory.createFromImage(document, bitmap, QUALITY)
        } finally {
            bitmap.recycle()
        }
    }
}

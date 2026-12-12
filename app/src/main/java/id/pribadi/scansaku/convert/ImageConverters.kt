package id.pribadi.scansaku.convert

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import id.pribadi.scansaku.export.ImageExporter
import id.pribadi.scansaku.export.PdfWriter
import java.io.File
import java.io.IOException

/** Longest side of any bitmap these tools make; keeps memory in check on big photos and pages. */
private const val MAX_SIDE = 4000

private const val JPEG_QUALITY = 90

/** Foto ke PDF (FR-047): every photo becomes one page, in list order, nothing cropped. */
object PhotoPdf {
    val ACCEPTS = setOf("jpg", "jpeg", "png", "heic", "heif", "webp")

    /** Photos are decoded with their orientation applied; re-encoding drops EXIF and location. */
    val merge = MergeConverter { inputs, stem, outDir ->
        val out = File(outDir, "photos.pdf")
        out.outputStream().buffered().use { stream ->
            val writer = PdfWriter(stream)
            for (input in inputs) {
                val bitmap = decode(input)
                try {
                    val bytes = java.io.ByteArrayOutputStream().also {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it)
                    }.toByteArray()
                    writer.addPage(bytes, bitmap.width, bitmap.height)
                } finally {
                    bitmap.recycle()
                }
            }
            writer.finish()
        }
        ConvertedFile(stem, "pdf", out)
    }

    /** One photo as a PDF of its own is the same as merging a list of one. */
    val single = FileConverter { input, stem, outDir -> listOf(merge.convert(listOf(input), stem, outDir)) }

    /** Transparent parts of a PNG become white, because the page is JPEG inside. */
    internal fun decode(file: File): Bitmap {
        try {
            val source = ImageDecoder.createSource(file)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SIDE) {
                    val scale = MAX_SIDE.toFloat() / longest
                    decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
                }
            }
            val flat = Bitmap.createBitmap(decoded.width, decoded.height, Bitmap.Config.ARGB_8888)
            Canvas(flat).apply { drawColor(Color.WHITE); drawBitmap(decoded, 0f, 0f, null) }
            decoded.recycle()
            return flat
        } catch (e: ImageDecoder.DecodeException) {
            throw BatchFailure(FailReason.UNREADABLE, e.message)
        }
    }
}

/** PDF ke Gambar (FR-048): one numbered JPG or PNG per page. */
object PdfImages {
    fun converter(format: String) = FileConverter { input, stem, outDir ->
        val descriptor = try {
            ParcelFileDescriptor.open(input, ParcelFileDescriptor.MODE_READ_ONLY)
        } catch (e: IOException) {
            throw BatchFailure(FailReason.UNREADABLE)
        }
        descriptor.use {
            val renderer = try {
                PdfRenderer(it)
            } catch (e: SecurityException) {
                throw BatchFailure(FailReason.PASSWORD)
            }
            renderer.use { pdf ->
                val count = pdf.pageCount
                if (count == 0) throw BatchFailure(FailReason.DAMAGED)
                val names = ImageExporter.fileNames(stem, count, format)
                (0 until count).map { index ->
                    pdf.openPage(index).use { page ->
                        val scale = minOf(PAGE_SCALE, MAX_SIDE.toFloat() / maxOf(page.width, page.height))
                        val bitmap = Bitmap.createBitmap(
                            (page.width * scale).toInt().coerceAtLeast(1), (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888,
                        )
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val file = File(outDir, "page-$index.$format")
                        file.outputStream().buffered().use { out ->
                            if (format == "png") bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                            else bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                        }
                        bitmap.recycle()
                        ConvertedFile(names[index].removeSuffix(".$format"), format, file)
                    }
                }
            }
        }
    }

    /** About 200 dpi: a PDF page is 72 points per inch. */
    private const val PAGE_SCALE = 200f / 72f
}

/** Whether this phone can create HEIC: it needs a hardware HEVC encoder (FR-084). Reading HEIC does not need one. */
object HeicSupport {
    val canCreate: Boolean by lazy {
        android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS).codecInfos.any { info ->
            info.isEncoder && info.isHardwareAccelerated && info.supportedTypes.any { it.equals("video/hevc", ignoreCase = true) }
        }
    }
}

/** Ubah gambar (FR-084): JPG, PNG and HEIC into each other. The result carries no EXIF or location. */
object ImageConvert {
    val ACCEPTS = setOf("jpg", "jpeg", "png", "heic", "heif")
    val FORMATS = listOf("jpg", "png", "heic")

    /** "jpeg" is a jpg and "heif" a heic. */
    fun kind(extension: String): String = when (extension.lowercase()) {
        "jpeg" -> "jpg"
        "heif" -> "heic"
        else -> extension.lowercase()
    }

    fun converter(format: String) = FileConverter { input, stem, outDir ->
        // The input keeps its extension, so a file already in the target format is left alone.
        if (kind(input.extension) == format) return@FileConverter emptyList()
        if (format == "heic" && !HeicSupport.canCreate) throw BatchFailure(FailReason.OTHER, "No HEIC encoder")
        // Orientation is applied by the decoder and the result is encoded fresh: no EXIF, no location.
        val bitmap = if (format == "png") decodeKeepingAlpha(input) else PhotoPdf.decode(input)
        try {
            val out = File(outDir, "image.$format")
            when (format) {
                "png" -> out.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                "jpg" -> out.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
                else -> writeHeic(bitmap, out)
            }
            listOf(ConvertedFile(stem, format, out))
        } finally {
            bitmap.recycle()
        }
    }

    internal fun decodeKeepingAlpha(file: File): Bitmap = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = maxOf(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / longest
                decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
            }
        }
    } catch (e: ImageDecoder.DecodeException) {
        throw BatchFailure(FailReason.UNREADABLE, e.message)
    }

    private fun writeHeic(bitmap: Bitmap, out: File) {
        val writer = androidx.heifwriter.HeifWriter.Builder(
            out.absolutePath, bitmap.width, bitmap.height, androidx.heifwriter.HeifWriter.INPUT_MODE_BITMAP,
        ).setQuality(JPEG_QUALITY).build()
        try {
            writer.start()
            writer.addBitmap(bitmap)
            writer.stop(HEIC_TIMEOUT_MS)
        } finally {
            writer.close()
        }
    }

    private const val HEIC_TIMEOUT_MS = 20_000L
}

/** Kecilkan for pictures (FR-053): same pixel size, JPG compressed harder, PNG stays PNG with its transparency. */
object ImageShrink : ImageShrinker {
    private const val SHRINK_QUALITY = 70

    /** For pictures inside Word and PowerPoint. Returns null when the result would not be smaller. */
    override fun shrink(bytes: ByteArray, extension: String): ByteArray? = try {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        try {
            val out = java.io.ByteArrayOutputStream()
            if (extension == "png") bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            else bitmap.compress(Bitmap.CompressFormat.JPEG, SHRINK_QUALITY, out)
            out.toByteArray().takeIf { it.size < bytes.size }
        } finally {
            bitmap.recycle()
        }
    } catch (_: OutOfMemoryError) {
        null
    }

    /** A picture file; an empty list means it cannot get smaller, so no file is made. */
    val converter = FileConverter { input, stem, outDir ->
        val kind = ImageConvert.kind(input.extension)
        val bitmap = if (kind == "png") ImageConvert.decodeKeepingAlpha(input) else PhotoPdf.decode(input)
        try {
            val out = File(outDir, "small.$kind")
            out.outputStream().buffered().use {
                if (kind == "png") bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                else bitmap.compress(Bitmap.CompressFormat.JPEG, SHRINK_QUALITY, it)
            }
            if (out.length() >= input.length()) emptyList() else listOf(ConvertedFile(stem, kind, out))
        } finally {
            bitmap.recycle()
        }
    }
}

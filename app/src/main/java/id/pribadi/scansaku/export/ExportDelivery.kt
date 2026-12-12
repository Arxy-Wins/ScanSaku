package id.pribadi.scansaku.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.ocr.Paragraphs
import id.pribadi.scansaku.render.PageRenderer
import id.pribadi.scansaku.render.Watermark
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterOutputStream
import java.io.IOException
import java.io.OutputStream

/** One file of an export and how to fill it. */
class ExportFile(val name: String, val write: (OutputStream) -> Unit)

/** Builds the exported files and hands them to Download or to another app. */
class ExportDelivery(private val context: Context) {
    /**
     * The files for [pages]. Nothing is rendered until a file is written, and then one page at a
     * time. [onPage] reports the page being made.
     */
    fun files(
        name: String,
        format: ExportFormat,
        size: ExportSize,
        pages: List<Page>,
        fileOf: (String) -> File,
        watermark: String?,
        wordContent: WordContent = WordContent.IMAGES,
        textOf: (Page) -> PageText? = { null },
        onPage: (Int) -> Unit,
    ): List<ExportFile> {
        val names = format.fileNames(name, pages.size)
        fun render(index: Int): Encoded {
            onPage(index + 1)
            return encode(pages[index], fileOf, format, size, watermark)
        }
        if (format.isImage) {
            return names.mapIndexed { index, fileName ->
                ExportFile(fileName) { ImageExporter.write(render(index).bytes, it) }
            }
        }
        return listOf(
            ExportFile(names.single()) { output ->
                if (format == ExportFormat.PDF) {
                    val pdf = PdfWriter(output)
                    for (index in pages.indices) {
                        render(index).let { pdf.addPage(it.bytes, it.width, it.height, textOf(pages[index])) }
                    }
                    pdf.finish()
                } else if (wordContent == WordContent.TEXT) {
                    val docx = TextDocxWriter(output)
                    for (index in pages.indices) {
                        onPage(index + 1)
                        docx.addPage(Paragraphs.of(textOf(pages[index])))
                    }
                    docx.finish()
                } else {
                    val docx = DocxWriter(output)
                    for (index in pages.indices) {
                        render(index).let { docx.addPage(it.bytes, it.width, it.height) }
                    }
                    docx.finish()
                }
            },
        )
    }

    private class Encoded(val bytes: ByteArray, val width: Int, val height: Int)

    /**
     * Encoded fresh from the rendered page, so nothing from the original photo's EXIF data or
     * the cropped-away parts ends up in the file.
     */
    private fun encode(
        page: Page,
        fileOf: (String) -> File,
        format: ExportFormat,
        size: ExportSize,
        watermark: String?,
    ): Encoded {
        val rendered = PageRenderer.render(page, fileOf, size.longSide)
        val bitmap = if (watermark != null) Watermark.draw(rendered, watermark) else rendered
        try {
            val output = ByteArrayOutputStream()
            // PNG has no quality setting; its size only follows the resolution.
            val type = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            if (!bitmap.compress(type, size.quality, output)) throw IOException("Cannot encode the page")
            return Encoded(output.toByteArray(), bitmap.width, bitmap.height)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Saves into the Download folder and returns the total size. The files appear only when all
     * of them are complete; a failure leaves none behind.
     */
    fun saveToDownloads(files: List<ExportFile>, mimeType: String): Long {
        val resolver = context.contentResolver
        val created = mutableListOf<Uri>()
        var total = 0L
        try {
            for (file in files) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Cannot create the file")
                created += uri
                val stream = resolver.openOutputStream(uri) ?: throw IOException("Cannot open the file")
                stream.use {
                    val counted = CountingStream(it)
                    file.write(counted)
                    total += counted.count
                }
            }
            val ready = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
            created.forEach { resolver.update(it, ready, null, null) }
        } catch (error: Throwable) {
            created.forEach { resolver.delete(it, null, null) }
            throw error
        }
        return total
    }

    /** Writes temporary copies that one other app may be allowed to read. */
    fun createShareFiles(files: List<ExportFile>): List<Uri> {
        val directory = shareDirectory(context).apply { mkdirs() }
        val written = mutableListOf<File>()
        try {
            return files.map { file ->
                val target = File(directory, file.name)
                written += target
                target.outputStream().use(file.write)
                FileProvider.getUriForFile(context, "${context.packageName}.files", target)
            }
        } catch (error: Throwable) {
            written.forEach { it.delete() }
            throw error
        }
    }

    companion object {
        /** The only folder FileProvider exposes (res/xml/file_paths.xml). */
        private fun shareDirectory(context: Context) = File(context.cacheDir, "share")

        /** Removes copies left from earlier sharing. */
        fun clearSharedFiles(context: Context) {
            shareDirectory(context).deleteRecursively()
        }
    }
}

/** Passes everything on and remembers how much went through, to show the file size. */
private class CountingStream(output: OutputStream) : FilterOutputStream(output) {
    var count = 0L
        private set

    override fun write(byte: Int) {
        out.write(byte)
        count++
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        out.write(bytes, offset, length)
        count += length
    }
}

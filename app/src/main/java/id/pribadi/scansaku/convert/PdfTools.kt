package id.pribadi.scansaku.convert

import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import java.io.File
import java.io.IOException

/** PDF tools that keep the original text selectable (FR-071): Gabung PDF and Pisah PDF. */
object PdfTools {
    /** Gabung PDF (FR-051): the PDFs of the list, in list order, as one file. */
    val merge = MergeConverter { inputs, stem, outDir ->
        require(inputs.size >= 2) { "Merging needs at least two PDFs" }
        val out = File(outDir, "merged.pdf")
        try {
            val merger = PDFMergerUtility()
            inputs.forEach { merger.addSource(it) }
            merger.destinationFileName = out.absolutePath
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())
        } catch (e: InvalidPasswordException) {
            throw BatchFailure(FailReason.PASSWORD)
        } catch (e: IOException) {
            throw BatchFailure(FailReason.DAMAGED, e.message)
        }
        ConvertedFile(stem, "pdf", out)
    }

    /** Never used for a single file: Gabung PDF needs two. */
    val single = FileConverter { _, _, _ -> throw BatchFailure(FailReason.OTHER, "Needs two PDFs") }

    /** The number of pages, or a [BatchFailure] when the file cannot be read. */
    fun pageCount(file: File): Int = open(file).use { it.numberOfPages }

    /** Pisah PDF (FR-052): a new PDF of the [pages] (1-based), in the original page order. */
    fun split(input: File, pages: Set<Int>, stem: String, outDir: File): ConvertedFile {
        val out = File(outDir, "part.pdf")
        open(input).use { document ->
            val count = document.numberOfPages
            if (pages.isEmpty() || pages.any { it !in 1..count }) throw BatchFailure(FailReason.OTHER, "Pages out of range")
            for (index in count downTo 1) if (index !in pages) document.removePage(index - 1)
            document.save(out)
        }
        return ConvertedFile(stem, "pdf", out)
    }

    /** Whether the PDF carries a digital signature, which merging or splitting would break (FR-090). */
    fun isSigned(file: File): Boolean = open(file).use { document ->
        document.signatureDictionaries.isNotEmpty()
    }

    private fun open(file: File): PDDocument = try {
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly())
    } catch (e: InvalidPasswordException) {
        throw BatchFailure(FailReason.PASSWORD)
    } catch (e: IOException) {
        throw BatchFailure(FailReason.DAMAGED, e.message)
    }
}

/** The page numbers a user types for Pisah PDF: "1-3, 5, 8-9" (1-based). */
object PageRange {
    /** Null when the text is not a valid selection of pages within 1..[pageCount]. Blank or reversed ranges are refused. */
    fun parse(text: String, pageCount: Int): Set<Int>? {
        val parts = text.split(',', ';').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val pages = sortedSetOf<Int>()
        for (part in parts) {
            val ends = part.split('-', '–').map { it.trim() }
            val numbers = ends.map { it.toIntOrNull() ?: return null }
            val (from, to) = when (numbers.size) {
                1 -> numbers[0] to numbers[0]
                2 -> numbers[0] to numbers[1]
                else -> return null
            }
            if (from < 1 || to < from || to > pageCount) return null
            (from..to).forEach(pages::add)
        }
        return pages
    }
}

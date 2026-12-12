package id.pribadi.scansaku.convert

import id.pribadi.scansaku.export.safeFileName
import java.io.File

/** One result file a converter wrote: its stored name (no extension) and the file on disk. */
class ConvertedFile(val name: String, val extension: String, val file: File)

/**
 * A conversion that works on one input file and writes its results into [outDir] (FR-046).
 * [stem] is the name wanted for the result, without extension.
 */
fun interface FileConverter {
    fun convert(input: File, stem: String, outDir: File): List<ConvertedFile>
}

/** Many input files that become one result (Foto ke PDF); [inputs] are in the order the user chose. */
fun interface MergeConverter {
    fun convert(inputs: List<File>, stem: String, outDir: File): ConvertedFile
}

/**
 * What a tool accepts and produces, for the shared flow. [formats] are the result formats the user can choose
 * between (one entry: no choice); [make] gives the converter for the chosen one. A [merge] tool turns the whole list
 * into one file and lets the user reorder the list.
 */
class Conversion(
    val accepts: Set<String>,
    val formats: List<String>,
    val make: (format: String) -> FileConverter,
    val merge: MergeConverter? = null,
    /** Formats this phone cannot make right now; the screen shows them disabled with a reason. */
    val unavailable: () -> Set<String> = { emptySet() },
    /** Fewest files that make sense: a merge needs two. */
    val minFiles: Int = 1,
    /** Added to the default result name ("Scan rapor" becomes "Scan rapor kecil"). */
    val nameSuffix: String = "",
    /** Show "Sebelum" and "Sesudah" sizes in the result (Kecilkan). */
    val showSizes: Boolean = false,
    /** A line shown before starting, e.g. that page layout may differ (string resource). */
    val note: Int? = null,
) {
    constructor(accepts: Set<String>, format: String, converter: FileConverter, note: Int? = null) :
        this(accepts, listOf(format), { converter }, note = note)

    val outputExtension: String get() = formats.first()
}

/** Converters that run entirely in the app code: tables and Word/Markdown. */
object Converters {
    val excelToCsv = FileConverter { input, stem, outDir ->
        val sheets = Xlsx.read(input)
        if (sheets.isEmpty()) throw BatchFailure(FailReason.DAMAGED, "No sheet")
        sheets.mapIndexed { index, sheet ->
            val name = if (sheets.size == 1) stem else "$stem - ${sheet.name.ifBlank { "Sheet ${index + 1}" }}"
            val out = File(outDir, "csv-$index.csv")
            out.writeBytes(Csv.encode(sheet.rows))
            ConvertedFile(name, "csv", out)
        }
    }

    val csvToExcel = FileConverter { input, stem, outDir ->
        val rows = Csv.decode(input.readBytes())
        val out = File(outDir, "table.xlsx")
        Xlsx.write(rows, safeSheetName(stem), out)
        listOf(ConvertedFile(stem, "xlsx", out))
    }

    val wordToMarkdown = FileConverter { input, stem, outDir ->
        val text = Markdown.write(DocxReader.read(input))
        val out = File(outDir, "text.md")
        out.writeText(text)
        listOf(ConvertedFile(stem, "md", out))
    }

    val wordToPdf = FileConverter { input, stem, outDir ->
        val out = File(outDir, "word.pdf")
        out.outputStream().buffered().use { DocumentToPdf.write(DocxReader.read(input), it) }
        listOf(ConvertedFile(stem, "pdf", out))
    }

    val markdownToPdf = FileConverter { input, stem, outDir ->
        val out = File(outDir, "markdown.pdf")
        out.outputStream().buffered().use { DocumentToPdf.write(Markdown.parse(input.readBytes()), it) }
        listOf(ConvertedFile(stem, "pdf", out))
    }

    /** Kecilkan file: chooses by the kind of the input. An empty result means it cannot get smaller. */
    val shrink = FileConverter { input, stem, outDir ->
        when (input.extension.lowercase()) {
            "pdf" -> PdfShrink.converter.convert(input, stem, outDir)
            "jpg", "jpeg", "png" -> ImageShrink.converter.convert(input, stem, outDir)
            "docx", "pptx" -> {
                val ext = input.extension.lowercase()
                val out = File(outDir, "small.$ext")
                if (OfficeShrink.shrink(input, out, ImageShrink)) listOf(ConvertedFile(stem, ext, out)) else emptyList()
            }
            else -> throw BatchFailure(FailReason.OTHER, "Unsupported type")
        }
    }

    val pptxToPdf = FileConverter { input, stem, outDir ->
        val out = File(outDir, "slides.pdf")
        out.outputStream().buffered().use { SlidesToPdf.write(PptxReader.read(input), it) }
        listOf(ConvertedFile(stem, "pdf", out))
    }

    val pptxToWord = FileConverter { input, stem, outDir ->
        val out = File(outDir, "slides.docx")
        out.outputStream().buffered().use { DocxBuilder.write(SlideConversion.blocksOf(PptxReader.read(input)), it) }
        listOf(ConvertedFile(stem, "docx", out))
    }

    val wordToPptx = FileConverter { input, stem, outDir ->
        val slides = SlideConversion.slidesOf(DocxReader.read(input))
        if (slides.isEmpty()) throw BatchFailure(FailReason.DAMAGED, "Nothing to put on slides")
        val out = File(outDir, "word.pptx")
        out.outputStream().buffered().use { PptxWriter.write(slides, it) }
        listOf(ConvertedFile(stem, "pptx", out))
    }

    val markdownToWord = FileConverter { input, stem, outDir ->
        val out = File(outDir, "text.docx")
        out.outputStream().use { DocxBuilder.write(Markdown.parse(input.readBytes()), it) }
        listOf(ConvertedFile(stem, "docx", out))
    }

    /** The tools that work without PDF or image code; the screen opens only these. */
    val byTool: Map<id.pribadi.scansaku.ui.tools.Tool, Conversion> = mapOf(
        id.pribadi.scansaku.ui.tools.Tool.EXCEL_TO_CSV to Conversion(setOf("xlsx"), "csv", excelToCsv),
        id.pribadi.scansaku.ui.tools.Tool.CSV_TO_EXCEL to Conversion(setOf("csv"), "xlsx", csvToExcel),
        id.pribadi.scansaku.ui.tools.Tool.WORD_TO_MD to Conversion(setOf("docx"), "md", wordToMarkdown),
        id.pribadi.scansaku.ui.tools.Tool.MD_TO_WORD to Conversion(setOf("md", "txt"), "docx", markdownToWord),
        id.pribadi.scansaku.ui.tools.Tool.PHOTO_TO_PDF to Conversion(
            PhotoPdf.ACCEPTS, listOf("pdf"), { PhotoPdf.single }, PhotoPdf.merge,
        ),
        id.pribadi.scansaku.ui.tools.Tool.CONVERT_IMAGE to Conversion(
            ImageConvert.ACCEPTS, ImageConvert.FORMATS, { ImageConvert.converter(it) },
            unavailable = { if (HeicSupport.canCreate) emptySet() else setOf("heic") },
        ),
        id.pribadi.scansaku.ui.tools.Tool.WORD_TO_PDF to Conversion(setOf("docx"), "pdf", wordToPdf, note = id.pribadi.scansaku.R.string.convert_note_layout),
        id.pribadi.scansaku.ui.tools.Tool.MD_TO_PDF to Conversion(setOf("md", "txt"), "pdf", markdownToPdf),
        id.pribadi.scansaku.ui.tools.Tool.SHRINK_FILE to Conversion(
            setOf("pdf", "jpg", "jpeg", "png", "docx", "pptx"), listOf("same"), { shrink },
            nameSuffix = " kecil", showSizes = true,
        ),
        id.pribadi.scansaku.ui.tools.Tool.PPT_TO_PDF to Conversion(setOf("pptx"), "pdf", pptxToPdf, note = id.pribadi.scansaku.R.string.convert_note_ppt_pdf),
        id.pribadi.scansaku.ui.tools.Tool.PDF_TO_PPT to Conversion(setOf("pdf"), "pptx", PdfToPptx.converter, note = id.pribadi.scansaku.R.string.convert_note_pdf_ppt),
        id.pribadi.scansaku.ui.tools.Tool.PPT_TO_WORD to Conversion(setOf("pptx"), "docx", pptxToWord),
        id.pribadi.scansaku.ui.tools.Tool.WORD_TO_PPT to Conversion(setOf("docx"), "pptx", wordToPptx, note = id.pribadi.scansaku.R.string.convert_note_word_ppt),
        id.pribadi.scansaku.ui.tools.Tool.MERGE_PDF to Conversion(
            setOf("pdf"), listOf("pdf"), { PdfTools.single }, PdfTools.merge, minFiles = 2,
        ),
        // Pisah PDF has its own page-choosing screen; the converter is built from the chosen pages in the flow.
        id.pribadi.scansaku.ui.tools.Tool.SPLIT_PDF to Conversion(setOf("pdf"), "pdf", PdfTools.single),
        // Tanda tangan gambar has its own steps; the converter is built from the placed signatures in the flow.
        id.pribadi.scansaku.ui.tools.Tool.SIGN_IMAGE to Conversion(setOf("pdf"), listOf("pdf"), { PdfTools.single }, nameSuffix = " ditandatangani"),
        // Tanda tangan digital has its own steps too; the signing happens in the flow, with the certificate from Keystore.
        id.pribadi.scansaku.ui.tools.Tool.SIGN_DIGITAL to Conversion(setOf("pdf"), listOf("pdf"), { PdfTools.single }, nameSuffix = " ditandatangani"),
        id.pribadi.scansaku.ui.tools.Tool.PDF_TO_IMAGES to Conversion(
            setOf("pdf"), listOf("jpg", "png"), { PdfImages.converter(it) },
        ),
    )

    /** Excel sheet names: at most 31 characters, none of `\ / ? * [ ] :`. */
    private fun safeSheetName(stem: String): String =
        safeFileName(stem, "x").removeSuffix(".x").replace(Regex("[\\[\\]]"), "_").take(31).ifBlank { "Sheet1" }
}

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

/** What a tool accepts and produces, for the shared flow. */
class Conversion(
    val accepts: Set<String>,
    val outputExtension: String,
    val converter: FileConverter,
)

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
    )

    /** Excel sheet names: at most 31 characters, none of `\ / ? * [ ] :`. */
    private fun safeSheetName(stem: String): String =
        safeFileName(stem, "x").removeSuffix(".x").replace(Regex("[\\[\\]]"), "_").take(31).ifBlank { "Sheet1" }
}

package id.pribadi.scansaku.ui.tools

import androidx.annotation.StringRes
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.matchesToolSearch

/** Every tool of the Alat tab; [keywords] are the file formats it works with, so "heic" finds it. Tools not built yet are shown but cannot be opened. */
enum class Tool(@StringRes val label: Int, val keywords: String) {
    PHOTO_TO_PDF(R.string.tool_photo_to_pdf, "jpg png heic foto pdf"),
    PDF_TO_IMAGES(R.string.tool_pdf_to_images, "pdf jpg png"),
    CONVERT_IMAGE(R.string.tool_convert_image, "jpg jpeg png heic heif gambar foto"),
    WORD_TO_PDF(R.string.tool_word_to_pdf, "word docx doc pdf"),
    WORD_TO_MD(R.string.tool_word_to_md, "word docx markdown md"),
    MD_TO_PDF(R.string.tool_md_to_pdf, "markdown md txt pdf"),
    MD_TO_WORD(R.string.tool_md_to_word, "markdown md txt word docx"),
    EXCEL_TO_CSV(R.string.tool_excel_to_csv, "excel xlsx csv"),
    CSV_TO_EXCEL(R.string.tool_csv_to_excel, "excel xlsx csv"),
    PPT_TO_PDF(R.string.tool_ppt_to_pdf, "ppt pptx powerpoint pdf"),
    PDF_TO_PPT(R.string.tool_pdf_to_ppt, "ppt pptx powerpoint pdf"),
    PPT_TO_WORD(R.string.tool_ppt_to_word, "ppt pptx powerpoint word docx"),
    WORD_TO_PPT(R.string.tool_word_to_ppt, "word docx ppt pptx powerpoint"),
    MERGE_PDF(R.string.tool_merge_pdf, "pdf"),
    SPLIT_PDF(R.string.tool_split_pdf, "pdf"),
    SHRINK_FILE(R.string.tool_shrink_file, "pdf jpg png heic word docx ppt pptx powerpoint ukuran kompres"),
    SIGN_IMAGE(R.string.tool_sign_image, "pdf ttd"),
    SIGN_DIGITAL(R.string.tool_sign_digital, "pdf ttd sertifikat p12"),
    VERIFY_SIGNATURE(R.string.tool_verify_signature, "pdf ttd sertifikat"),
}

/** The six groups of the Alat tab (FR-045), at most four tools each, in the order people use them; signatures are last. */
enum class ToolGroup(@StringRes val title: Int, val tools: List<Tool>) {
    PHOTOS(R.string.group_photos, listOf(Tool.PHOTO_TO_PDF, Tool.PDF_TO_IMAGES, Tool.CONVERT_IMAGE)),
    WORD(R.string.group_word, listOf(Tool.WORD_TO_PDF, Tool.WORD_TO_MD, Tool.MD_TO_PDF, Tool.MD_TO_WORD)),
    FILES(R.string.group_files, listOf(Tool.MERGE_PDF, Tool.SPLIT_PDF, Tool.SHRINK_FILE)),
    TABLES(R.string.group_tables, listOf(Tool.EXCEL_TO_CSV, Tool.CSV_TO_EXCEL)),
    SLIDES(R.string.group_slides, listOf(Tool.PPT_TO_PDF, Tool.PDF_TO_PPT, Tool.PPT_TO_WORD, Tool.WORD_TO_PPT)),
    SIGNATURES(R.string.group_sign, listOf(Tool.SIGN_IMAGE, Tool.SIGN_DIGITAL, Tool.VERIFY_SIGNATURE)),
}

/** The one line under every tile's name: what the tool takes in, so tiles read evenly and similar tools can be told apart. */
@StringRes
fun subtitleOf(tool: Tool): Int = when (tool) {
    Tool.PHOTO_TO_PDF -> R.string.tool_sub_photo_to_pdf
    Tool.PDF_TO_IMAGES -> R.string.tool_sub_pdf_to_images
    Tool.CONVERT_IMAGE -> R.string.tool_sub_convert_image
    Tool.WORD_TO_PDF, Tool.WORD_TO_MD, Tool.WORD_TO_PPT -> R.string.tool_sub_docx
    Tool.MD_TO_PDF, Tool.MD_TO_WORD -> R.string.tool_sub_md
    Tool.EXCEL_TO_CSV -> R.string.tool_sub_xlsx
    Tool.CSV_TO_EXCEL -> R.string.tool_sub_csv
    Tool.PPT_TO_PDF, Tool.PPT_TO_WORD -> R.string.tool_sub_pptx
    Tool.PDF_TO_PPT -> R.string.tool_sub_pdf
    Tool.MERGE_PDF -> R.string.tool_sub_merge_pdf
    Tool.SPLIT_PDF -> R.string.tool_sub_split_pdf
    Tool.SHRINK_FILE -> R.string.tool_sub_shrink_file
    Tool.SIGN_IMAGE -> R.string.tool_sub_sign_image
    Tool.SIGN_DIGITAL -> R.string.tool_sub_sign_digital
    Tool.VERIFY_SIGNATURE -> R.string.tool_sub_verify_signature
}

private const val RECENT_COUNT = 4

/** [tool] goes first in the recently used list; the list keeps the last four different tools. */
fun pushRecent(recent: List<Tool>, tool: Tool): List<Tool> = (listOf(tool) + recent.filter { it != tool }).take(RECENT_COUNT)

/** Reads the saved list (names joined by commas); names that are no longer tools are dropped. */
fun recentFrom(saved: String?): List<Tool> =
    saved.orEmpty().split(',').mapNotNull { name -> Tool.entries.find { it.name == name } }.take(RECENT_COUNT)

/**
 * The groups that still have a tool after searching by tool name or by file format (FR-045); empty groups are left out.
 * A blank [query] keeps everything.
 */
fun filterTools(query: String, nameOf: (Tool) -> String): List<Pair<ToolGroup, List<Tool>>> =
    ToolGroup.entries.mapNotNull { group ->
        val found = group.tools.filter { query.isBlank() || matchesToolSearch(nameOf(it), it.keywords, query) }
        if (found.isEmpty()) null else group to found
    }

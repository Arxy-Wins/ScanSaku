package id.pribadi.scansaku.export

enum class ExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    WORD("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    JPG("jpg", "image/jpeg"),
    PNG("png", "image/png"),
    ;

    /** JPG and PNG give one file per page, the others one file for everything. */
    val isImage get() = this == JPG || this == PNG

    fun fileNames(name: String, pageCount: Int): List<String> =
        if (isImage) ImageExporter.fileNames(name, pageCount, extension)
        else listOf(safeFileName(name, extension))
}

package id.pribadi.scansaku.data

/** One row of the File tab: a scanned document or a file made or copied by a tool. */
sealed interface LibraryEntry {
    val id: String
    val name: String
    val updatedAt: Long
    val folderId: String?

    data class OfDocument(val document: Document) : LibraryEntry {
        override val id get() = document.id
        override val name get() = document.name
        override val updatedAt get() = document.updatedAt
        override val folderId get() = document.folderId
    }

    data class OfFile(val item: FileItem) : LibraryEntry {
        override val id get() = item.id
        override val name get() = item.fileName
        override val updatedAt get() = item.updatedAt
        override val folderId get() = item.folderId
    }
}

/** Documents and files together, the most recently changed first. */
fun libraryEntries(documents: List<Document>, items: List<FileItem>): List<LibraryEntry> =
    (documents.map { LibraryEntry.OfDocument(it) } + items.map { LibraryEntry.OfFile(it) }).sortedByDescending { it.updatedAt }

/** The MIME type other apps need to open [extension]. */
fun mimeOfExtension(extension: String): String = when (extension.lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "pdf" -> "application/pdf"
    "csv" -> "text/csv"
    "md" -> "text/markdown"
    "doc" -> "application/msword"
    "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    "xls" -> "application/vnd.ms-excel"
    "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    "ppt" -> "application/vnd.ms-powerpoint"
    "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
    else -> "application/octet-stream"
}

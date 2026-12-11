package id.pribadi.scansaku.export

private const val FORBIDDEN = "/\\:*?\"<>|"
private const val MAXIMUM_BYTES = 200

/** The document name as a file name, following contracts/export-files.md. */
fun safeFileName(name: String, extension: String): String {
    val cleaned = name.map { if (it in FORBIDDEN || it.isISOControl()) '_' else it }
        .joinToString("")
    val shortened = StringBuilder()
    var bytes = 0
    var i = 0
    while (i < cleaned.length) {
        // Whole characters only, so an emoji is never cut in half.
        val character = String(Character.toChars(cleaned.codePointAt(i)))
        bytes += character.toByteArray().size
        if (bytes > MAXIMUM_BYTES) break
        shortened.append(character)
        i += character.length
    }
    val base = shortened.toString().trim()
    return if (base.isEmpty() || base.all { it == '.' }) "dokumen.$extension" else "$base.$extension"
}

package id.pribadi.scansaku.convert

/** CSV as Excel and other apps read it: UTF-8 with a BOM, quotes doubled, fields with , ; " or a newline quoted. */
object Csv {
    private const val BOM = '﻿'

    fun encode(rows: List<List<String>>): ByteArray {
        val text = rows.joinToString("\r\n", postfix = if (rows.isEmpty()) "" else "\r\n") { row ->
            row.joinToString(",") { field -> quote(field) }
        }
        return (BOM + text).toByteArray(Charsets.UTF_8)
    }

    private fun quote(field: String): String {
        val needs = field.any { it == ',' || it == ';' || it == '"' || it == '\n' || it == '\r' } ||
            field.startsWith(" ") || field.endsWith(" ")
        return if (needs) "\"" + field.replace("\"", "\"\"") + "\"" else field
    }

    /** The rows of [bytes]; the separator (comma or semicolon) is guessed from the first line. */
    fun decode(bytes: ByteArray): List<List<String>> {
        if (bytes.size > OfficeLimits.MAX_TEXT_FILE_BYTES) throw OfficeFormatException("File too large")
        var text = String(bytes, Charsets.UTF_8)
        if (text.startsWith(BOM)) text = text.substring(1)
        val separator = separatorOf(text)
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        var any = false
        while (i < text.length) {
            val c = text[i]
            when {
                quoted -> if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') { field.append('"'); i++ } else quoted = false
                } else field.append(c)
                c == '"' && field.isEmpty() -> { quoted = true; any = true }
                c == separator -> { row.add(field.toString()); field.clear(); any = true }
                c == '\r' || c == '\n' -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    if (any || field.isNotEmpty() || row.isNotEmpty()) { row.add(field.toString()); rows.add(row) }
                    row = mutableListOf(); field.clear(); any = false
                }
                else -> { field.append(c); any = true }
            }
            i++
        }
        if (any || field.isNotEmpty() || row.isNotEmpty()) { row.add(field.toString()); rows.add(row) }
        return rows
    }

    private fun separatorOf(text: String): Char {
        val first = text.lineSequence().firstOrNull().orEmpty()
        var inQuotes = false
        var commas = 0
        var semicolons = 0
        for (c in first) {
            if (c == '"') inQuotes = !inQuotes
            if (!inQuotes) { if (c == ',') commas++ else if (c == ';') semicolons++ }
        }
        return if (semicolons > commas) ';' else ','
    }
}

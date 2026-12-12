package id.pribadi.scansaku.ocr

/** What was read from a KTP page. A field the reader could not find is null. */
data class KtpFields(val nik: String?, val name: String?, val address: String?) {
    val isEmpty: Boolean get() = nik == null && name == null && address == null
}

/**
 * Picks NIK, Nama, and Alamat out of the lines read from a KTP. The reading can be wrong, so the
 * screen always asks the user to compare with the card; this only has to be careful, not perfect.
 */
object KtpParser {
    private val labelsAfterAddress = listOf(
        "rt/rw", "rt rw", "rt", "kel/desa", "kel", "desa", "kecamatan", "agama", "status", "pekerjaan",
        "kewarganegaraan", "berlaku", "gol", "tempat", "jenis", "provinsi", "kabupaten", "kota",
    )

    fun parse(lines: List<String>): KtpFields {
        val clean = lines.map { it.trim() }.filter { it.isNotEmpty() }
        return KtpFields(nik(clean), name(clean), address(clean))
    }

    /** The first run of 16 digits; letters that look like digits count when most of the run is digits. */
    private fun nik(lines: List<String>): String? {
        val labelled = lines.filter { it.lowercase().contains("nik") }
        for (line in labelled + lines) {
            digitRun(line)?.let { return it }
        }
        return null
    }

    private fun digitRun(line: String): String? {
        val fixed = line.map { fixDigit(it) }.joinToString("")
        Regex("\\d{16}").find(fixed.replace(" ", ""))?.let { return it.value }
        return null
    }

    private fun fixDigit(c: Char) = when (c) {
        'O', 'o', 'D', 'Q' -> '0'
        'I', 'l', 'i', '|' -> '1'
        'Z' -> '2'
        'S' -> '5'
        'B' -> '8'
        else -> c
    }

    private fun name(lines: List<String>): String? {
        val value = lines.firstNotNullOfOrNull { value(it, "nama") } ?: return null
        return value.takeIf { it.isNotBlank() }
    }

    private fun address(lines: List<String>): String? {
        val index = lines.indexOfFirst { value(it, "alamat") != null }
        if (index < 0) return null
        val parts = mutableListOf<String>()
        value(lines[index], "alamat")?.takeIf { it.isNotBlank() }?.let(parts::add)
        for (next in lines.drop(index + 1).take(MAX_EXTRA_LINES)) {
            val lower = next.lowercase()
            if (labelsAfterAddress.any { lower.startsWith(it) } && lower.contains(':') ) break
            if (lower.startsWith("rt") || lower.startsWith("kel") || lower.startsWith("desa")) break
            parts += next
        }
        return parts.joinToString(", ").takeIf { it.isNotBlank() }
    }

    /** The text after "<label> :" when the line starts with the label, else null. */
    private fun value(line: String, label: String): String? {
        if (!line.lowercase().startsWith(label)) return null
        val rest = line.substring(label.length)
        // "Namaste" is not the label "Nama".
        if (rest.isNotEmpty() && rest.first().isLetterOrDigit()) return null
        return rest.trimStart(' ', ':', '.', '-').trim()
    }

    private const val MAX_EXTRA_LINES = 2
}

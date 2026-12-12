package id.pribadi.scansaku.convert

import java.io.File
import java.io.IOException
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** Makes one picture smaller; null means "leave it as it is" (it did not get smaller, or cannot be read). */
fun interface ImageShrinker {
    fun shrink(bytes: ByteArray, extension: String): ByteArray?
}

/**
 * Kecilkan for Word and PowerPoint (FR-053): only the pictures inside the zip change. Every other entry, so all text and
 * layout, is copied byte for byte. The limits of `security.md` rule 9 apply while reading.
 */
object OfficeShrink {
    private val SHRINKABLE = setOf("jpg", "jpeg", "png")

    /** Writes [output] and returns true when it came out smaller than [input]; otherwise [output] is removed and false is returned. */
    fun shrink(
        input: File,
        output: File,
        shrinker: ImageShrinker,
        maxEntries: Int = OfficeLimits.MAX_ENTRIES,
        maxUnpackedBytes: Long = OfficeLimits.MAX_UNPACKED_BYTES,
    ): Boolean {
        val zip = try {
            ZipFile(input)
        } catch (e: IOException) {
            throw OfficeFormatException("Not a readable Office file", e)
        }
        var unpacked = 0L
        try {
            zip.use {
                if (zip.size() > maxEntries) throw OfficeFormatException("Too many entries")
                ZipOutputStream(output.outputStream().buffered()).use { out ->
                    out.setLevel(Deflater.BEST_COMPRESSION)
                    for (entry in zip.entries()) {
                        val result = ZipEntry(entry.name)
                        if (entry.isDirectory) {
                            out.putNextEntry(result)
                            out.closeEntry()
                            continue
                        }
                        val bytes = readLimited(zip, entry, maxUnpackedBytes - unpacked)
                        unpacked += bytes.size
                        val ext = entry.name.substringAfterLast('.', "").lowercase()
                        val isMedia = entry.name.contains("/media/", ignoreCase = true) && ext in SHRINKABLE
                        val smaller = if (isMedia) shrinker.shrink(bytes, ext)?.takeIf { it.size < bytes.size } else null
                        out.putNextEntry(result)
                        out.write(smaller ?: bytes)
                        out.closeEntry()
                    }
                }
            }
        } catch (e: Throwable) {
            output.delete()
            throw e
        }
        if (output.length() >= input.length()) {
            output.delete()
            return false
        }
        return true
    }

    /** Counts what is actually unpacked, so a lying header does not help. */
    private fun readLimited(zip: ZipFile, entry: ZipEntry, room: Long): ByteArray {
        if (entry.size > room) throw OfficeFormatException("File too large when unpacked")
        zip.getInputStream(entry).use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                if (total > room) throw OfficeFormatException("File too large when unpacked")
                out.write(buffer, 0, n)
            }
            return out.toByteArray()
        }
    }
}

package id.pribadi.scansaku.export

import java.io.OutputStream

/** Pages as separate image files: `<name>_01.jpg`, `<name>_02.jpg`, and so on. */
object ImageExporter {
    fun fileNames(name: String, count: Int, extension: String): List<String> {
        // Cleaned and shortened first, so the number is never cut off.
        val base = safeFileName(name, extension).removeSuffix(".$extension")
        val digits = maxOf(2, count.toString().length)
        return List(count) { "${base}_${(it + 1).toString().padStart(digits, '0')}.$extension" }
    }

    /** [image] must be freshly encoded from the rendered page, without EXIF data. */
    fun write(image: ByteArray, output: OutputStream) {
        require(!hasExif(image)) { "Exported images must not carry EXIF data" }
        output.write(image)
    }
}

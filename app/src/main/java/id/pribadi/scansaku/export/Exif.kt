package id.pribadi.scansaku.export

/** Looks through the JPEG header segments for an APP1 "Exif" block. */
internal fun hasExif(jpeg: ByteArray): Boolean {
    fun byte(i: Int) = jpeg[i].toInt() and 0xFF
    var i = 2
    while (i + 3 < jpeg.size && byte(i) == 0xFF) {
        val marker = byte(i + 1)
        if (marker == 0xDA) break // Picture data starts here.
        if (marker == 0xE1 && i + 8 <= jpeg.size &&
            String(jpeg, i + 4, 4, Charsets.US_ASCII) == "Exif"
        ) {
            return true
        }
        i += 2 + (byte(i + 2) shl 8) + byte(i + 3)
    }
    return false
}

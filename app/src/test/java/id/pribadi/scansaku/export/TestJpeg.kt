package id.pribadi.scansaku.export

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** A real JPEG without EXIF data. */
fun testJpeg(width: Int, height: Int): ByteArray {
    val output = ByteArrayOutputStream()
    ImageIO.write(BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "jpg", output)
    return output.toByteArray()
}

/** The same JPEG with an EXIF block put right after its first marker. */
fun withExif(jpeg: ByteArray): ByteArray {
    val body = "Exif\u0000\u0000secret".toByteArray(Charsets.ISO_8859_1)
    val length = body.size + 2
    val block = byteArrayOf(0xFF.toByte(), 0xE1.toByte(), (length shr 8).toByte(), length.toByte()) + body
    return jpeg.copyOfRange(0, 2) + block + jpeg.copyOfRange(2, jpeg.size)
}

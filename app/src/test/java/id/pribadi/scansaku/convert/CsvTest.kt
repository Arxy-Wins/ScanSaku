package id.pribadi.scansaku.convert

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvTest {
    @Test
    fun `fields with commas, quotes and newlines survive a round trip`() {
        val rows = listOf(
            listOf("a", "b,c", "d\"e", "f\ng"),
            listOf("007", "", "ü é 日本", " x "),
        )
        assertEquals(rows, Csv.decode(Csv.encode(rows)))
    }

    @Test
    fun `starts with a byte order mark so Excel reads it as UTF-8`() {
        val bytes = Csv.encode(listOf(listOf("a")))
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), bytes.copyOf(3))
    }

    @Test
    fun `leading zeros are kept as text`() {
        assertEquals(listOf(listOf("08123", "3201010101010001")), Csv.decode("08123,3201010101010001\n".toByteArray()))
    }

    @Test
    fun `semicolon files from Indonesian Excel are read`() {
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), Csv.decode("a;b\r\n1;2".toByteArray()))
    }

    @Test
    fun `blank lines are skipped and a missing last newline is fine`() {
        assertEquals(listOf(listOf("a"), listOf("b")), Csv.decode("a\n\nb".toByteArray()))
    }

    @Test
    fun `a file over the limit is refused`() {
        assertThrows(OfficeFormatException::class.java) {
            Csv.decode(ByteArray((OfficeLimits.MAX_TEXT_FILE_BYTES + 1).toInt()))
        }
    }
}

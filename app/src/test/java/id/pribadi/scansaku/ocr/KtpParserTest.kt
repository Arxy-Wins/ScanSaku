package id.pribadi.scansaku.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** All data below is invented; none belongs to a real person or card. */
class KtpParserTest {
    @Test
    fun `reads the three fields from a typical card`() {
        val fields = KtpParser.parse(
            listOf(
                "PROVINSI JAWA CONTOH",
                "NIK : 3201010101010001",
                "Nama : BUDI CONTOH",
                "Tempat/Tgl Lahir : KOTA CONTOH, 01-01-1990",
                "Alamat : JL CONTOH NO 1",
                "RT/RW : 001/002",
                "Kel/Desa : CONTOHSARI",
            ),
        )
        assertEquals("3201010101010001", fields.nik)
        assertEquals("BUDI CONTOH", fields.name)
        assertEquals("JL CONTOH NO 1", fields.address)
    }

    @Test
    fun `the address may continue on the next line`() {
        val fields = KtpParser.parse(listOf("Alamat : JL CONTOH", "BLOK C NO 5", "RT/RW : 001/002"))
        assertEquals("JL CONTOH, BLOK C NO 5", fields.address)
    }

    @Test
    fun `letters that look like digits inside the number are fixed`() {
        val fields = KtpParser.parse(listOf("NIK : 32O1O1O1O1O1OOO1"))
        assertEquals("3201010101010001", fields.nik)
    }

    @Test
    fun `fewer or more than 16 digits is not a NIK`() {
        assertNull(KtpParser.parse(listOf("NIK : 320101010101000")).nik)
        assertEquals("3201010101010001", KtpParser.parse(listOf("NIK 3201 0101 0101 0001")).nik)
    }

    @Test
    fun `a missing field is null and nothing is invented`() {
        val fields = KtpParser.parse(listOf("Halo dunia", "Faktur 123"))
        assertTrue(fields.isEmpty)
        assertNull(fields.name)
    }

    @Test
    fun `a word that only starts with the label is not the label`() {
        assertNull(KtpParser.parse(listOf("Namaste untuk semua")).name)
    }
}

package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageRangeTest {
    @Test
    fun `numbers and ranges are combined without repeats`() {
        assertEquals(setOf(1, 2, 3, 5, 8, 9), PageRange.parse("1-3, 5; 8–9, 2", 10))
    }

    @Test
    fun `a single page is allowed`() {
        assertEquals(setOf(4), PageRange.parse(" 4 ", 4))
    }

    @Test
    fun `bad input is refused`() {
        for (text in listOf("", " , ", "0", "3-1", "1-", "-2", "a", "1-2-3", "11", "1,12", "1.5")) {
            assertNull(text, PageRange.parse(text, 10))
        }
    }
}

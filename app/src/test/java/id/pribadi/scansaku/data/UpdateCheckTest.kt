package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class UpdateCheckTest {
    private val day = TimeUnit.DAYS.toMillis(1)
    private val installed = 1_000_000_000_000L

    @Test
    fun `first reminder comes 30 days after install, not before`() {
        assertFalse(UpdateCheck.isDue(installed + 29 * day, null, installed))
        assertTrue(UpdateCheck.isDue(installed + 30 * day, null, installed))
    }

    @Test
    fun `after it showed, the next one is 30 days later`() {
        val shown = installed + 40 * day
        assertFalse(UpdateCheck.isDue(shown + 29 * day, shown, installed))
        assertTrue(UpdateCheck.isDue(shown + 30 * day, shown, installed))
    }

    @Test
    fun `a clock set back is not due`() {
        assertFalse(UpdateCheck.isDue(installed - day, null, installed))
        assertFalse(UpdateCheck.isDue(installed + 10 * day, installed + 50 * day, installed))
    }

    @Test
    fun `the address is one fixed https page`() {
        assertTrue(UpdateCheck.RELEASES_URL.startsWith("https://"))
        assertEquals(1, UpdateCheck.RELEASES_URL.count { it == '?' } + 1)
    }
}

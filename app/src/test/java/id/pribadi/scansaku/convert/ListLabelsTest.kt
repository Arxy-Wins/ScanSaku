package id.pribadi.scansaku.convert

import org.junit.Assert.assertEquals
import org.junit.Test

class ListLabelsTest {
    private fun item(ordered: Boolean, level: Int = 0) = Block.ListItem(ordered, level, listOf(Run("x")))

    @Test
    fun `ordered items count and bullets stay bullets`() {
        val blocks = listOf(item(true), item(true), item(false), Block.Para(listOf(Run("p"))), item(true))
        assertEquals(mapOf(0 to "1.", 1 to "2.", 2 to "•", 4 to "1."), ListLabels.of(blocks))
    }

    @Test
    fun `a deeper level starts again after a shallower item`() {
        val blocks = listOf(item(true), item(true, 1), item(true, 1), item(true), item(true, 1))
        assertEquals(listOf("1.", "1.", "2.", "2.", "1."), ListLabels.of(blocks).toSortedMap().values.toList())
    }
}

package id.pribadi.scansaku.convert

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchTest {
    private fun file(n: Int, name: String = "f$n.docx") = BatchInput("id$n", name, 100L * n)

    @Test
    fun `list refuses files over 50 and counts them`() {
        val list = BatchList()
        assertEquals(0, list.add((1..40).map { file(it) }))
        assertEquals(10, list.add((41..60).map { file(it) }))
        assertEquals(50, list.items.size)
    }

    @Test
    fun `adding the same file twice keeps one row`() {
        val list = BatchList()
        list.add(listOf(file(1)))
        list.add(listOf(file(1), file(2)))
        assertEquals(2, list.items.size)
    }

    @Test
    fun `empty list cannot start and one file is single`() {
        val list = BatchList()
        assertFalse(list.canStart)
        list.add(listOf(file(1)))
        assertTrue(list.canStart && list.isSingle)
        list.add(listOf(file(2)))
        assertFalse(list.isSingle)
        list.remove("id1")
        assertTrue(list.isSingle)
        assertEquals(200L, list.totalBytes)
    }

    @Test
    fun `a removed file goes back where it was`() {
        val list = BatchList()
        list.add(listOf(file(1), file(2), file(3)))
        val at = list.remove("id2")
        assertEquals(1, at)
        assertEquals(listOf("id1", "id3"), list.items.map { it.id })
        assertTrue(list.insert(at, file(2)))
        assertEquals(listOf("id1", "id2", "id3"), list.items.map { it.id })
        assertFalse(list.insert(0, file(2)))
        assertEquals(-1, list.remove("nope"))
    }

    @Test
    fun `a full list takes no file back`() {
        val list = BatchList(limit = 2)
        list.add(listOf(file(1), file(2)))
        assertFalse(list.insert(0, file(3)))
    }

    @Test
    fun `same names get numbers and existing names are respected`() {
        val namer = ResultNamer("pdf", taken = listOf("Laporan.PDF"))
        assertEquals("Laporan (2).pdf", namer.next("Laporan.docx"))
        assertEquals("Laporan (3).pdf", namer.next("Laporan.docx"))
        assertEquals("Surat.pdf", namer.next("Surat.docx"))
        assertEquals("a_b.pdf", namer.next("a:b.docx"))
    }

    @Test
    fun `one failure does not stop the others`() = runBlocking {
        val inputs = (1..4).map { file(it) }
        val summary = runBatch(inputs) { input ->
            when (input.id) {
                "id2" -> throw BatchFailure(FailReason.PASSWORD)
                "id3" -> throw OfficeFormatException("rusak")
                else -> listOf(input.name + ".pdf")
            }
        }
        assertEquals(2, summary.done.size)
        assertEquals(listOf(FailReason.PASSWORD, FailReason.DAMAGED), summary.failed.map { it.reason })
        assertFalse(summary.cancelled)
    }

    @Test
    fun `empty output means skipped`() = runBlocking {
        val summary = runBatch(listOf(file(1), file(2))) { if (it.id == "id1") emptyList() else listOf("x.jpg", "y.jpg") }
        assertEquals(1, summary.skipped.size)
        assertEquals(2, summary.outputCount)
    }

    @Test
    fun `other errors are classified`() = runBlocking {
        val summary = runBatch(listOf(file(1), file(2), file(3))) {
            when (it.id) {
                "id1" -> throw java.io.IOException("x")
                "id2" -> throw IllegalStateException("x")
                else -> throw OutOfMemoryError()
            }
        }
        assertEquals(listOf(FailReason.UNREADABLE, FailReason.OTHER, FailReason.TOO_BIG), summary.failed.map { it.reason })
    }

    @Test
    fun `cancelling keeps finished results`() = runBlocking<Unit> {
        val progress = mutableListOf<Int>()
        var summary: BatchSummary? = null
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            summary = runBatch((1..5).map { file(it) }, onProgress = { progress.add(it.finished) }) { input ->
                if (input.id == "id3") coroutineContext[Job]!!.cancel()
                listOf(input.name)
            }
        }
        job.join()
        assertTrue(summary!!.cancelled)
        assertEquals(3, summary!!.done.size)
        assertEquals(listOf(0, 1, 2), progress)
    }

    @Test
    fun `progress reports finished count and current file`() = runBlocking {
        val seen = mutableListOf<Triple<Int, Int, String>>()
        runBatch((1..3).map { file(it) }, onProgress = { seen.add(Triple(it.finished, it.total, it.current.id)) }) { listOf("x") }
        assertEquals(listOf(Triple(0, 3, "id1"), Triple(1, 3, "id2"), Triple(2, 3, "id3")), seen)
    }

    @Test
    fun `rows can be moved up and down but not out of the list`() {
        val list = BatchList()
        list.add((1..3).map { file(it) })
        list.move("id3", -1)
        assertEquals(listOf("id1", "id3", "id2"), list.items.map { it.id })
        list.move("id1", -1)
        list.move("id2", 1)
        list.move("nope", 1)
        assertEquals(listOf("id1", "id3", "id2"), list.items.map { it.id })
        list.move("id1", 1)
        assertEquals(listOf("id3", "id1", "id2"), list.items.map { it.id })
    }
}

package id.pribadi.scansaku.convert

import id.pribadi.scansaku.export.safeFileName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.IOException

/** One file chosen for a conversion (FR-095). [id] is stable so the list can remove a row. */
data class BatchInput(val id: String, val name: String, val size: Long)

/** The list of files the user is building before pressing start (FR-095): at most [MAX_FILES]. */
class BatchList(private val limit: Int = MAX_FILES) {
    private val rows = mutableListOf<BatchInput>()

    val items: List<BatchInput> get() = rows.toList()
    val canStart: Boolean get() = rows.isNotEmpty()
    val totalBytes: Long get() = rows.sumOf { it.size }
    val isSingle: Boolean get() = rows.size == 1

    /** Adds what fits and returns how many were left out because the limit was reached. */
    fun add(more: List<BatchInput>): Int {
        var refused = 0
        for (item in more) {
            if (rows.any { it.id == item.id }) continue
            if (rows.size >= limit) refused++ else rows.add(item)
        }
        return refused
    }

    /** Moves a row one place up ([delta] -1) or down (+1); the list is the page order of a merged result. */
    fun move(id: String, delta: Int) {
        val from = rows.indexOfFirst { it.id == id }
        val to = from + delta
        if (from < 0 || to !in rows.indices) return
        rows.add(to, rows.removeAt(from))
    }

    /** Removes the row and returns the place it had, or -1 when [id] is not in the list. */
    fun remove(id: String): Int {
        val at = rows.indexOfFirst { it.id == id }
        if (at >= 0) rows.removeAt(at)
        return at
    }

    /** Puts [item] back at [index] (or last when the list is shorter now); false when it is there already or the list is full. */
    fun insert(index: Int, item: BatchInput): Boolean {
        if (rows.any { it.id == item.id } || rows.size >= limit) return false
        rows.add(index.coerceIn(0, rows.size), item)
        return true
    }

    companion object {
        const val MAX_FILES = 50
    }
}

/** Why one file did not convert. */
enum class FailReason { DAMAGED, PASSWORD, UNREADABLE, TOO_BIG, OTHER }

/** A converter reports one of these for a file it handled without producing a result. */
class BatchFailure(val reason: FailReason, message: String? = null) : IOException(message ?: reason.name)

sealed interface ItemResult {
    val input: BatchInput

    /** [outputs] are the stored file names (a PDF to images gives several). */
    data class Done(override val input: BatchInput, val outputs: List<String>) : ItemResult
    data class Failed(override val input: BatchInput, val reason: FailReason) : ItemResult
    /** For example a JPG when converting to JPG: nothing to do. */
    data class Skipped(override val input: BatchInput) : ItemResult
}

data class BatchSummary(val results: List<ItemResult>, val cancelled: Boolean) {
    val done: List<ItemResult.Done> get() = results.filterIsInstance<ItemResult.Done>()
    val failed: List<ItemResult.Failed> get() = results.filterIsInstance<ItemResult.Failed>()
    val skipped: List<ItemResult.Skipped> get() = results.filterIsInstance<ItemResult.Skipped>()
    val outputCount: Int get() = done.sumOf { it.outputs.size }
}

data class BatchProgress(val finished: Int, val total: Int, val current: BatchInput)

/**
 * Result names for a batch: each input's own name with the new extension (FR-095), and a second file with the same
 * name gets " (2)", " (3)" so nothing overwrites another. [taken] are names already in the destination.
 */
class ResultNamer(private val extension: String, taken: Collection<String> = emptyList()) {
    private val used = taken.map { it.lowercase() }.toMutableSet()

    fun next(inputName: String): String {
        val stem = inputName.substringBeforeLast('.', inputName)
        var candidate = safeFileName(stem, extension)
        var n = 2
        while (candidate.lowercase() in used) {
            candidate = safeFileName("$stem ($n)", extension)
            n++
        }
        used.add(candidate.lowercase())
        return candidate
    }
}

/**
 * Converts the files one at a time (FR-095). One file failing never stops the rest; cancelling keeps what is finished
 * and reports [BatchSummary.cancelled]. [convert] returns the stored names, an empty list for "skipped", or throws.
 */
suspend fun runBatch(
    inputs: List<BatchInput>,
    onProgress: (BatchProgress) -> Unit = {},
    convert: suspend (BatchInput) -> List<String>,
): BatchSummary {
    val results = mutableListOf<ItemResult>()
    try {
        for ((index, input) in inputs.withIndex()) {
            currentCoroutineContext().ensureActive()
            onProgress(BatchProgress(index, inputs.size, input))
            results.add(
                try {
                    val outputs = convert(input)
                    if (outputs.isEmpty()) ItemResult.Skipped(input) else ItemResult.Done(input, outputs)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: BatchFailure) {
                    ItemResult.Failed(input, e.reason)
                } catch (e: OfficeFormatException) {
                    ItemResult.Failed(input, FailReason.DAMAGED)
                } catch (e: OutOfMemoryError) {
                    ItemResult.Failed(input, FailReason.TOO_BIG)
                } catch (e: IOException) {
                    ItemResult.Failed(input, FailReason.UNREADABLE)
                } catch (e: RuntimeException) {
                    ItemResult.Failed(input, FailReason.OTHER)
                },
            )
        }
    } catch (e: CancellationException) {
        return BatchSummary(results, cancelled = true)
    }
    return BatchSummary(results, cancelled = false)
}

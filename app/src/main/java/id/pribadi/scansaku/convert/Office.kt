package id.pribadi.scansaku.convert

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

/** A file that cannot be read: broken, protected, the wrong kind, or beyond the limits. */
class OfficeFormatException(message: String, cause: Throwable? = null) : IOException(message, cause)

/** Limits for files from outside (`security.md` rule 9). */
object OfficeLimits {
    const val MAX_ENTRIES = 2000
    const val MAX_UNPACKED_BYTES = 200L * 1024 * 1024
    const val MAX_TEXT_FILE_BYTES = 10L * 1024 * 1024
}

/**
 * A .docx, .xlsx, or .pptx opened for reading. The names inside the zip are only keys to look
 * things up, never paths on disk. Too many entries, or too much data after unpacking, is refused.
 */
class OfficeZip(
    file: File,
    private val maxEntries: Int = OfficeLimits.MAX_ENTRIES,
    private val maxUnpackedBytes: Long = OfficeLimits.MAX_UNPACKED_BYTES,
) : AutoCloseable {
    private val zip = try {
        ZipFile(file)
    } catch (error: IOException) {
        throw OfficeFormatException("Not a readable Office file", error)
    }

    /** Counts what was actually unpacked, not what the zip says, so a lying header does not help. */
    private var unpacked = 0L

    init {
        try {
            if (zip.size() > maxEntries) throw OfficeFormatException("Too many entries")
        } catch (error: Throwable) {
            zip.close()
            throw error
        }
    }

    val names: Set<String> get() = zip.entries().asSequence().map { it.name }.toSet()

    fun has(name: String): Boolean = zip.getEntry(name) != null

    /** The bytes of [name], or null when it is not in the file. */
    fun read(name: String): ByteArray? {
        val entry = zip.getEntry(name) ?: return null
        if (entry.size > maxUnpackedBytes - unpacked) throw OfficeFormatException("File too large when unpacked")
        zip.getInputStream(entry).use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                unpacked += n
                if (unpacked > maxUnpackedBytes) throw OfficeFormatException("File too large when unpacked")
                out.write(buffer, 0, n)
            }
            return out.toByteArray()
        }
    }

    /** [name] parsed as XML, or null when it is not in the file. */
    fun xml(name: String): Document? = read(name)?.let(::parseXml)

    override fun close() = zip.close()
}

/** XML from outside. Anything with a DOCTYPE or entity declaration is refused before it is parsed. */
fun parseXml(bytes: ByteArray): Document {
    val head = String(bytes, Charsets.ISO_8859_1)
    if (head.contains("<!DOCTYPE", ignoreCase = true) || head.contains("<!ENTITY", ignoreCase = true)) {
        throw OfficeFormatException("XML with a DOCTYPE is not accepted")
    }
    try {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    } catch (error: Exception) {
        throw OfficeFormatException("Broken XML", error)
    }
}

internal fun Element.children(tag: String): List<Element> =
    (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }.filter { it.tagName.endsWith(tag) }

internal fun Element.child(tag: String): Element? = children(tag).firstOrNull()

fun Document.elements(tag: String): List<Element> =
    getElementsByTagName(tag).let { list -> (0 until list.length).map { list.item(it) as Element } }

/** All text under the element, concatenated, from `<t>` children (used for rich text runs). */
internal fun Element.allText(textTag: String = "t"): String {
    val out = StringBuilder()
    fun walk(node: Node) {
        for (i in 0 until node.childNodes.length) {
            val child = node.childNodes.item(i)
            if (child is Element) {
                if (child.tagName == textTag) out.append(child.textContent) else if (child.tagName != "rPh") walk(child)
            }
        }
    }
    walk(this)
    return out.toString()
}

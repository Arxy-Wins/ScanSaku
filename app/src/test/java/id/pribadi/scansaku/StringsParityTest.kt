package id.pribadi.scansaku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Every text has an Indonesian and an English version with the same placeholders. */
class StringsParityTest {
    private class Entry(val translatable: Boolean, val texts: Map<String, String>)

    private fun read(folder: String): Map<String, Entry> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/$folder/strings.xml"))
        val nodes = document.documentElement.childNodes
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }.associate { element ->
            val texts = if (element.tagName == "plurals") {
                val items = element.getElementsByTagName("item")
                (0 until items.length).map { items.item(it) as Element }
                    .associate { it.getAttribute("quantity") to it.textContent }
            } else {
                mapOf("" to element.textContent)
            }
            element.getAttribute("name") to Entry(element.getAttribute("translatable") != "false", texts)
        }
    }

    private fun placeholders(text: String) =
        Regex("%\\d+\\$[sd]").findAll(text).map { it.value }.sorted().toList()

    private val indonesian = read("values")
    private val english = read("values-en")

    @Test
    fun `both languages have the same texts`() {
        assertEquals(indonesian.filterValues { it.translatable }.keys, english.keys)
    }

    @Test
    fun `the Indonesian copy matches the default texts`() {
        val copy = read("values-in")
        val source = indonesian.filterValues { it.translatable }
        assertEquals(source.keys, copy.keys)
        source.forEach { (name, entry) -> assertEquals(name, entry.texts, copy.getValue(name).texts) }
    }

    @Test
    fun `placeholders match`() {
        english.forEach { (name, entry) ->
            val expected = placeholders(indonesian.getValue(name).texts.values.last())
            entry.texts.values.forEach { assertEquals(name, expected, placeholders(it)) }
        }
    }

    @Test
    fun `english plurals have a singular`() {
        english.filterValues { "other" in it.texts }.forEach { (name, entry) ->
            assertTrue(name, "one" in entry.texts)
        }
    }
}

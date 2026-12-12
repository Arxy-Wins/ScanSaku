package id.pribadi.scansaku.ui.tools

/** One shape of a tool's drawing, read from the design's SVG: [tag] is path, rect, circle or text, [attrs] its attributes. */
class Shape(val tag: String, val attrs: Map<String, String>, val text: String?)

private val token = Regex("""<text([^>]*)>([^<]*)</text>|<(/?)(\w+)([^>]*?)(/?)>""")
private val attribute = Regex("""([\w-]+)="([^"]*)"""")

private fun attributesOf(text: String) = attribute.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }

/** Reads the asset file: one line per tool, `TOOL_NAME<TAB>svg shapes`. Groups (`<g>`) only held animations, so they are skipped. */
fun parseIllustrations(file: String): Map<String, List<Shape>> =
    file.lineSequence().filter { '\t' in it }.associate { line ->
        val shapes = token.findAll(line.substringAfter('\t')).mapNotNull { m ->
            when {
                m.groupValues[4].isEmpty() -> Shape("text", attributesOf(m.groupValues[1]), m.groupValues[2])
                m.groupValues[3] == "/" || m.groupValues[4] == "g" -> null
                else -> Shape(m.groupValues[4], attributesOf(m.groupValues[5]), null)
            }
        }.toList()
        line.substringBefore('\t') to shapes
    }

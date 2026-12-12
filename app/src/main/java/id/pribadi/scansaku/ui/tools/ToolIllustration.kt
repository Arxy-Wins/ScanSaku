package id.pribadi.scansaku.ui.tools

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp

/** The drawings of all tools, read once from the asset file (it is part of the app, so a failure to read is a bug). */
private object Drawings {
    private var cache: Map<String, List<Shape>>? = null
    fun of(context: Context, tool: Tool): List<Shape> {
        val all = cache ?: parseIllustrations(context.assets.open("tool_illustrations.tsv").bufferedReader().use { it.readText() }).also { cache = it }
        return all[tool.name].orEmpty()
    }
}

private const val VIEW_WIDTH = 96f
private const val VIEW_HEIGHT = 56f

/**
 * The picture of a tool: source file, arrow, result file, as designed in the "Konverter" board. A still picture (no animation,
 * owner decision 2026-12-12). With [letters] off the format badges lose their letters. It is decoration, so screen readers skip it.
 */
@Composable
fun ToolIllustration(tool: Tool, width: Dp, modifier: Modifier = Modifier, alpha: Float = 1f, letters: Boolean = true) {
    val context = LocalContext.current
    val shapes = remember(tool) { Drawings.of(context, tool) }
    val paths = remember(shapes) { shapes.map { shape -> if (shape.tag == "path") PathParser().parsePathString(shape.attrs.getValue("d")).toPath() else null } }
    val tint = MaterialTheme.colorScheme.tertiary
    Canvas(modifier.width(width).aspectRatio(VIEW_WIDTH / VIEW_HEIGHT).clearAndSetSemantics { }) {
        val scale = size.width / VIEW_WIDTH
        withTransform({ scale(scale, scale, Offset.Zero) }) {
            // At tile size the letters would be about 6 dp tall: colour alone tells the formats apart there.
            shapes.forEachIndexed { i, shape -> if (letters || shape.tag != "text") drawShape(shape, paths[i], tint, alpha) }
        }
    }
}

private fun color(value: String?, tint: Color, alpha: Float): Color? = when {
    value == null || value == "none" -> null
    value == "currentColor" -> tint.copy(alpha = tint.alpha * alpha)
    else -> Color(("FF" + value.removePrefix("#")).toLong(16)).let { it.copy(alpha = it.alpha * alpha) }
}

private fun DrawScope.drawShape(shape: Shape, path: Path?, tint: Color, alpha: Float) {
    fun n(key: String) = shape.attrs[key]?.toFloatOrNull() ?: 0f
    val extra = shape.attrs["opacity"]?.toFloatOrNull() ?: 1f
    val fill = color(shape.attrs["fill"], tint, alpha * extra)
    val stroke = color(shape.attrs["stroke"], tint, alpha * extra)
    val line = Stroke(
        width = n("stroke-width"),
        cap = if (shape.attrs["stroke-linecap"] == "round") StrokeCap.Round else StrokeCap.Butt,
        join = if (shape.attrs["stroke-linejoin"] == "round") StrokeJoin.Round else StrokeJoin.Miter,
    )
    when (shape.tag) {
        "path" -> {
            val p = path ?: return
            // SVG fills a path unless it says fill="none".
            if (fill != null || shape.attrs["fill"] == null && stroke == null) drawPath(p, fill ?: Color.Black.copy(alpha = alpha))
            if (stroke != null) drawPath(p, stroke, style = line)
        }
        "rect" -> {
            val r = n("rx")
            val topLeft = Offset(n("x"), n("y"))
            val size = Size(n("width"), n("height"))
            if (fill != null) drawRoundRect(fill, topLeft, size, androidx.compose.ui.geometry.CornerRadius(r, r))
            if (stroke != null) drawRoundRect(stroke, topLeft, size, androidx.compose.ui.geometry.CornerRadius(r, r), style = line)
        }
        "circle" -> {
            val c = Offset(n("cx"), n("cy"))
            if (fill != null) drawCircle(fill, n("r"), c)
            if (stroke != null) drawCircle(stroke, n("r"), c, style = line)
        }
        "text" -> {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = (fill ?: Color.White).toArgb()
                textSize = n("font-size")
                typeface = if (shape.attrs["font-weight"] == "700") Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                textAlign = if (shape.attrs["text-anchor"] == "middle") Paint.Align.CENTER else Paint.Align.LEFT
            }
            drawIntoCanvas { it.nativeCanvas.drawText(shape.text.orEmpty(), n("x"), n("y"), paint) }
        }
    }
}

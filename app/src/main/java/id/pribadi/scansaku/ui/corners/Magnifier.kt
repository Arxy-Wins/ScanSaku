package id.pribadi.scansaku.ui.corners

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.data.Point

private const val ZOOM = 2.5f

/**
 * Shows the photo around [point] enlarged, because the finger hides that spot.
 * [displayScale] is how many screen pixels one photo pixel takes on the page below.
 */
@Composable
fun Magnifier(photo: ImageBitmap, point: Point, displayScale: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(140.dp)) {
        val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size)) }
        clipPath(circle) {
            drawRect(Color.Black)
            val scale = displayScale * ZOOM
            // Moves the chosen photo pixel to the middle of the circle.
            withTransform({
                translate(center.x - point.x * photo.width * scale, center.y - point.y * photo.height * scale)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawImage(photo)
            }
        }
        val arm = 16.dp.toPx()
        val line = 2.dp.toPx()
        drawLine(Color(0xFF2563EB), center - Offset(arm, 0f), center + Offset(arm, 0f), line)
        drawLine(Color(0xFF2563EB), center - Offset(0f, arm), center + Offset(0f, arm), line)
        drawCircle(Color.White, radius = size.minDimension / 2 - line, style = Stroke(line * 2))
    }
}

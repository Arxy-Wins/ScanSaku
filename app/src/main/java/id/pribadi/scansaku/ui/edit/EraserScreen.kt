package id.pribadi.scansaku.ui.edit

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke as Outline
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.Stroke
import id.pribadi.scansaku.render.EditGeometry
import id.pribadi.scansaku.ui.theme.DarkScreen
import java.io.File
import kotlin.math.roundToInt

/** Rub over stains or writing to cover them with the color of the paper around. */
@Composable
fun EraserScreen(page: Page, fileOf: (String) -> File, onApply: (Page) -> Unit, onClose: () -> Unit) {
    val side = page.sides.first()
    var added by remember { mutableStateOf(listOf<Stroke>()) }
    val edited = page.copy(sides = listOf(side.copy(strokes = side.strokes + added)))
    var showingBefore by remember { mutableStateOf(false) }
    var brush by remember { mutableFloatStateOf(28f) }
    val before = rememberRendered(page, fileOf)
    val after = rememberRendered(edited, fileOf)
    val comparing = showingBefore && before != null

    // Height divided by width of the original photo, which stroke widths are measured against.
    val photoAspect = remember(side.fileName) {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(fileOf(side.fileName).path, options)
        if (options.outWidth > 0) options.outHeight.toFloat() / options.outWidth else 1f
    }

    // The finger path being drawn, and finished ones not yet visible in the picture.
    var drawing by remember { mutableStateOf(listOf<Offset>()) }
    var waiting by remember { mutableStateOf(listOf<List<Offset>>()) }
    LaunchedEffect(after) {
        if (after?.page == edited) waiting = emptyList()
    }

    ToolFrame(
        title = stringResource(R.string.tool_eraser),
        hint = stringResource(R.string.eraser_hint),
        changed = added.isNotEmpty(),
        onClose = onClose,
        onApply = { onApply(edited) },
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            val image = (if (comparing) before else after)?.image
            if (image == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                return@BoxWithConstraints
            }
            val boxWidth = constraints.maxWidth.toFloat()
            val boxHeight = constraints.maxHeight.toFloat()
            val scale = minOf(boxWidth / image.width, boxHeight / image.height)
            val width = image.width * scale
            val height = image.height * scale
            val left = (boxWidth - width) / 2
            val top = (boxHeight - height) / 2
            val brushPixels = with(LocalDensity.current) { brush.dp.toPx() }

            fun toStroke(path: List<Offset>): Stroke {
                val map = EditGeometry.PageMap(side.corners)
                val onPage = path.map {
                    val shown = Point(((it.x - left) / width), ((it.y - top) / height))
                    EditGeometry.fromShown(shown, page.rotation, page.mirrored)
                }
                // On a page lying sideways, its width runs along the screen's height.
                val pageWidthOnScreen = if (page.rotation % 180 == 0) width else height
                return Stroke(
                    onPage.map(map::toPhoto),
                    map.widthInPhoto(onPage.first(), brushPixels / pageWidthOnScreen, photoAspect),
                )
            }
            val finish by rememberUpdatedState { path: List<Offset> ->
                waiting = waiting + listOf(path)
                added = added + toStroke(path)
            }

            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(width, height, left, top) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            val inside = down.position.x in left..(left + width) &&
                                down.position.y in top..(top + height)
                            if (!inside || showingBefore) return@awaitEachGesture
                            down.consume()
                            drawing = listOf(down.position)
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                change.consume()
                                if ((change.position - drawing.last()).getDistance() > 3f) {
                                    drawing = drawing + change.position
                                }
                            }
                            finish(drawing)
                            drawing = emptyList()
                        }
                    },
            ) {
                drawImage(
                    image,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                )
                if (!comparing) {
                    val trails = waiting + listOfNotNull(drawing.takeIf { it.isNotEmpty() })
                    for (trail in trails) {
                        val line = Path().apply {
                            moveTo(trail.first().x, trail.first().y)
                            trail.forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            line,
                            DarkScreen.blue.copy(alpha = 0.45f),
                            style = Outline(brushPixels, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                    drawing.lastOrNull()?.let {
                        drawCircle(Color.White, brushPixels / 2, it, style = Outline(2.dp.toPx()))
                    }
                }
            }
            if (comparing) BeforeLabel(Modifier.align(Alignment.TopCenter))
        }

        CompareButton(showingBefore, { showingBefore = it })
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(brush.dp)
                        .background(Color.White, CircleShape),
                )
            }
            val label = stringResource(R.string.brush_size)
            Slider(
                value = brush,
                onValueChange = { brush = it },
                valueRange = 10f..64f,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = label },
            )
            TextButton(
                onClick = {
                    added = added.dropLast(1)
                    waiting = emptyList()
                },
                enabled = added.isNotEmpty(),
            ) {
                Text(stringResource(R.string.undo), color = if (added.isEmpty()) Color.Gray else Color.White)
            }
        }
    }
}

package id.pribadi.scansaku.ui.corners

import id.pribadi.scansaku.data.CameraMode
import id.pribadi.scansaku.ui.common.BackPill
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import id.pribadi.scansaku.ui.common.ButtonHeight
import id.pribadi.scansaku.ui.common.ButtonShape
import id.pribadi.scansaku.ui.theme.DarkScreen
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.Point
import id.pribadi.scansaku.data.card
import id.pribadi.scansaku.data.onlySide
import id.pribadi.scansaku.detect.Quad
import id.pribadi.scansaku.render.ImageFiles
import id.pribadi.scansaku.ui.ScanViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

private val Accent = Color(0xFF8AB4FF)

/** Check each photo and drag the corners if the detected box is wrong. */
@Composable
fun CornersScreen(
    scan: ScanViewModel,
    onRetake: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    onAddPhoto: () -> Unit,
) {
    // A card is checked side by side, like two photos.
    val card = scan.draft?.card
    val pages = card?.let { c -> c.sides.indices.map(c::onlySide) } ?: scan.draft?.pages.orEmpty()
    val needsBack = card != null && !card.isComplete
    // Open on the photo just retaken, or on the side just photographed.
    val first = (if (card != null) scan.lastSide else scan.pageToCheck).coerceIn(0, maxOf(0, pages.size - 1))
    val pager = rememberPagerState(first) { pages.size }
    var dragging by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(DarkScreen.background)
            .safeDrawingPadding(),
    ) {
        val title = when {
            card != null -> stringResource(if (pager.currentPage == 0) R.string.side_front else R.string.side_back)
            pages.size > 1 -> stringResource(R.string.corners_title_count, pager.currentPage + 1, pages.size)
            else -> stringResource(R.string.screen_corners)
        }
        BackPill(onBack, Modifier.padding(start = 16.dp, top = 8.dp))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                title,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                stringResource(if (pages.size > 1) R.string.swipe_hint else R.string.corners_hint),
                color = DarkScreen.hint,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        scan.error?.let {
            Text(stringResource(it), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp))
        }

        HorizontalPager(
            state = pager,
            // Dragging a corner wins over swiping to the next photo.
            userScrollEnabled = !dragging,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { index ->
            val page = pages.getOrNull(index) ?: return@HorizontalPager
            val side = page.sides.first()
            key(side.id) {
                CornerEditor(
                    page = page,
                    photoFile = scan.imageFile(side),
                    onDragging = { dragging = it },
                    onChange = { scan.setCorners(side.id, it) },
                )
            }
        }

        if (pages.size > 1) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                repeat(pages.size.coerceAtMost(12)) { index ->
                    val here = index == pager.currentPage.coerceAtMost(11)
                    Box(
                        Modifier
                            .size(width = if (here) 24.dp else 8.dp, height = 8.dp)
                            .background(if (here) DarkScreen.blue else Color(0xFF5B6578), CircleShape),
                    )
                }
            }
        }

        if (card == null && scan.mode == CameraMode.MULTI) {
            OutlinedButton(
                onClick = onAddPhoto,
                shape = ButtonShape,
                border = BorderStroke(2.dp, Accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp)
                    .height(ButtonHeight),
            ) {
                Text(stringResource(R.string.add_more_photos), color = Accent, fontWeight = FontWeight.Bold)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = {
                    scan.retake(pager.currentPage)
                    onRetake()
                },
                enabled = pages.isNotEmpty(),
                shape = ButtonShape,
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(ButtonHeight),
            ) {
                Text(
                    stringResource(if (pages.size > 1) R.string.retake_this else R.string.retake),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Button(
                // The camera again for the back of a card.
                onClick = if (needsBack) onRetake else onContinue,
                enabled = pages.isNotEmpty(),
                shape = ButtonShape,
                colors = ButtonDefaults.buttonColors(containerColor = DarkScreen.blue, contentColor = Color.White),
                modifier = Modifier
                    .weight(1f)
                    .height(ButtonHeight),
            ) {
                Text(
                    stringResource(if (needsBack) R.string.photo_back else R.string.continue_to_edit),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The photo with four draggable corners. */
@Composable
internal fun CornerEditor(
    page: Page,
    photoFile: File,
    onDragging: (Boolean) -> Unit,
    onChange: (List<Point>) -> Unit,
) {
    val photo by produceState<ImageBitmap?>(null, photoFile) {
        value = withContext(Dispatchers.IO) {
            try {
                ImageFiles.load(photoFile, 1600).asImageBitmap()
            } catch (_: IOException) {
                null
            }
        }
    }
    var corners by remember { mutableStateOf(page.sides.first().corners) }
    var active by remember { mutableStateOf<Int?>(null) }
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnDragging by rememberUpdatedState(onDragging)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
    ) {
        val image = photo
        if (image == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
            return@BoxWithConstraints
        }
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        // Room around the photo so corners at its edge stay easy to touch.
        val margin = with(LocalDensity.current) { 24.dp.toPx() }
        val scale = minOf((width - 2 * margin) / image.width, (height - 2 * margin) / image.height)
        val drawnWidth = image.width * scale
        val drawnHeight = image.height * scale
        val left = (width - drawnWidth) / 2
        val top = (height - drawnHeight) / 2

        fun onScreen(point: Point) = Offset(left + point.x * drawnWidth, top + point.y * drawnHeight)

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(drawnWidth, drawnHeight, left, top) {
                    val reach = 32.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val index = corners.indices.minBy { (onScreen(corners[it]) - down.position).getDistance() }
                        var position = onScreen(corners[index])
                        if ((position - down.position).getDistance() > reach) return@awaitEachGesture
                        down.consume()
                        active = index
                        currentOnDragging(true)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                position += change.positionChange()
                                change.consume()
                                corners = Quad.move(
                                    corners,
                                    index,
                                    Point((position.x - left) / drawnWidth, (position.y - top) / drawnHeight),
                                )
                            }
                        } finally {
                            active = null
                            currentOnDragging(false)
                            currentOnChange(corners)
                        }
                    }
                },
        ) {
            drawImage(
                image,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(drawnWidth.roundToInt(), drawnHeight.roundToInt()),
            )
            val outline = Path().apply {
                corners.map(::onScreen).forEachIndexed { i, p ->
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            drawPath(outline, Accent, style = Stroke(3.dp.toPx()))
            corners.forEach {
                drawCircle(Color.White, 12.dp.toPx(), onScreen(it))
                drawCircle(Accent, 12.dp.toPx(), onScreen(it), style = Stroke(3.dp.toPx()))
            }
        }

        active?.let { index ->
            val point = corners[index]
            // Top corner on the opposite side from the finger.
            Box(Modifier.fillMaxSize()) {
                Magnifier(
                    photo = image,
                    point = point,
                    displayScale = scale,
                    modifier = Modifier
                        .align(if (point.x < 0.5f) Alignment.TopEnd else Alignment.TopStart)
                        .padding(8.dp),
                )
            }
        }
    }
}

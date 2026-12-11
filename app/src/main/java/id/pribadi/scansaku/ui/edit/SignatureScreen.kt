package id.pribadi.scansaku.ui.edit

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Paint
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import id.pribadi.scansaku.ui.common.ButtonHeight
import id.pribadi.scansaku.ui.common.ButtonShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import id.pribadi.scansaku.ui.common.ConfirmDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import id.pribadi.scansaku.data.Signature
import id.pribadi.scansaku.render.EditGeometry
import id.pribadi.scansaku.ui.theme.DarkScreen
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

/**
 * A signature being arranged on the page. [position] (top-left) and [size] (width) are fractions
 * of the page as shown; the position of a stored one is worked out once the page is drawn.
 */
private data class Placed(
    val id: String,
    /** Turned the way the page is shown. */
    val image: Bitmap,
    /** Null for one drawn just now, which has no file yet. */
    val stored: Signature?,
    val position: Offset?,
    val size: Float = 0.35f,
)

/** New signatures start side by side, then higher up, so they do not hide each other. */
private fun startingPlace(already: Int) =
    Offset(if (already % 2 == 0) 0.55f else 0.08f, 0.75f - 0.15f * (already / 2 % 4))

/** Draw signatures with a finger and drag them into place on the page. */
@Composable
fun SignatureScreen(page: Page, fileOf: (String) -> File, onApply: (Page) -> Unit, onClose: () -> Unit) {
    var placed by remember {
        mutableStateOf(
            page.signatures.mapNotNull { signature ->
                BitmapFactory.decodeFile(fileOf(signature.fileName).path)?.let {
                    Placed(signature.fileName, orient(it, page.rotation, page.mirrored), signature, null)
                }
            },
        )
    }
    var selected by remember { mutableStateOf(placed.lastOrNull()?.id) }
    var drawing by remember { mutableStateOf(placed.isEmpty()) }
    var changed by remember { mutableStateOf(false) }

    if (drawing) {
        DrawStep(
            onDone = { image ->
                val id = UUID.randomUUID().toString()
                placed = placed + Placed(id, image, null, startingPlace(placed.size))
                selected = id
                changed = true
                drawing = false
            },
            // Giving up on another signature goes back to the ones already there.
            onClose = { if (placed.isEmpty() && !changed) onClose() else drawing = false },
        )
    } else {
        PlaceStep(
            page = page,
            fileOf = fileOf,
            placed = placed,
            selected = selected,
            changed = changed,
            onSelect = { selected = it },
            onChange = {
                placed = it
                changed = true
            },
            // Filling in where stored ones are is not a change by the user.
            onLocated = { placed = it },
            onAdd = { drawing = true },
            onApply = onApply,
            onClose = onClose,
        )
    }
}

@Composable
private fun DrawStep(onDone: (Bitmap) -> Unit, onClose: () -> Unit) {
    var lines by remember { mutableStateOf(listOf<List<Offset>>()) }
    var current by remember { mutableStateOf(listOf<Offset>()) }
    var ink by remember { mutableStateOf(Ink.BLACK) }
    var thicknessDp by remember { mutableFloatStateOf(2f) }
    val thickness = with(LocalDensity.current) { thicknessDp.dp.toPx() }

    ToolFrame(
        title = stringResource(R.string.tool_signature),
        hint = stringResource(R.string.sign_draw),
        changed = lines.isNotEmpty(),
        onClose = onClose,
        applyLabel = stringResource(R.string.next),
        onApply = { onDone(toBitmap(lines, thickness, ink.color)) },
        applyEnabled = lines.isNotEmpty(),
    ) {
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        current = listOf(down.position)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) break
                            change.consume()
                            // Kept inside the white area.
                            val position = Offset(
                                change.position.x.coerceIn(0f, size.width.toFloat()),
                                change.position.y.coerceIn(0f, size.height.toFloat()),
                            )
                            current = current + position
                        }
                        lines = lines + listOf(current)
                        current = emptyList()
                    }
                },
        ) {
            for (line in lines + listOfNotNull(current.takeIf { it.isNotEmpty() })) {
                val path = Path().apply {
                    moveTo(line.first().x, line.first().y)
                    line.forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, ink.color, style = Stroke(thickness, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingLabel(R.string.ink_color)
                Ink.entries.forEach { choice ->
                    InkButton(choice, selected = choice == ink) { ink = choice }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SettingLabel(R.string.line_thickness)
                // Shows how thick the line is.
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size((thicknessDp * 2).dp)
                            .background(Color.White, CircleShape),
                    )
                }
                val label = stringResource(R.string.line_thickness)
                Slider(
                    value = thicknessDp,
                    onValueChange = { thicknessDp = it },
                    valueRange = 1f..8f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                        .semantics { contentDescription = label },
                )
            }
            OutlinedButton(
                onClick = { lines = emptyList() },
                shape = ButtonShape,
                border = BorderStroke(2.dp, Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ButtonHeight),
            ) {
                Text(stringResource(R.string.redo), color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private enum class Ink(val color: Color, @StringRes val label: Int) {
    BLACK(Color(0xFF141414), R.string.color_black),
    BLUE(Color(0xFF1D3F9E), R.string.color_blue),
    RED(Color(0xFFB42318), R.string.color_red),
}

@Composable
private fun SettingLabel(@StringRes text: Int) {
    Text(
        stringResource(text),
        color = DarkScreen.hint,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.width(88.dp),
    )
}

@Composable
private fun InkButton(ink: Ink, selected: Boolean, onClick: () -> Unit) {
    val label = stringResource(ink.label)
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label }
            .border(3.dp, if (selected) Color.White else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .background(ink.color, CircleShape)
                .border(2.dp, Color.White, CircleShape),
        )
    }
}

@Composable
private fun PlaceStep(
    page: Page,
    fileOf: (String) -> File,
    placed: List<Placed>,
    selected: String?,
    changed: Boolean,
    onSelect: (String) -> Unit,
    onChange: (List<Placed>) -> Unit,
    onLocated: (List<Placed>) -> Unit,
    onAdd: () -> Unit,
    onApply: (Page) -> Unit,
    onClose: () -> Unit,
) {
    val bare = remember { page.withSignatures(emptyList()) }
    var showingBefore by remember { mutableStateOf(false) }
    val before = rememberRendered(page, fileOf)
    val after = rememberRendered(bare, fileOf)
    val comparing = showingBefore && before != null
    var asking by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // The gestures below live longer than one recomposition and need the latest values.
    val items by rememberUpdatedState(placed)
    val chosenId by rememberUpdatedState(selected)
    val change by rememberUpdatedState(onChange)

    val picture = after?.image
    // Height of a signature as a fraction of the page height.
    fun heightOf(item: Placed, width: Float = item.size): Float =
        if (picture == null) 0f
        else width * picture.width * item.image.height / item.image.width / picture.height

    if (picture != null && placed.any { it.position == null }) {
        onLocated(
            placed.map { item ->
                val stored = item.stored
                if (item.position != null || stored == null) return@map item
                // Page size before turning, to find the signature's height on it.
                val sideways = page.rotation % 180 != 0
                val pageWidth = if (sideways) picture.height else picture.width
                val pageHeight = if (sideways) picture.width else picture.height
                val image = item.image
                val aspect =
                    if (sideways) image.width.toFloat() / image.height else image.height.toFloat() / image.width
                val bottom = stored.y + stored.width * pageWidth * aspect / pageHeight
                val a = EditGeometry.toShown(Point(stored.x, stored.y), page.rotation, page.mirrored)
                val b = EditGeometry.toShown(Point(stored.x + stored.width, bottom), page.rotation, page.mirrored)
                item.copy(position = Offset(minOf(a.x, b.x), minOf(a.y, b.y)), size = kotlin.math.abs(b.x - a.x))
            },
        )
    }
    val current = placed.find { it.id == selected }

    fun apply() {
        // Nothing is written unless every signature has its place.
        if (placed.any { it.position == null }) return
        val written = mutableListOf<File>()
        val signatures = placed.map { item ->
            val at = item.position ?: return
            val (from, to) = EditGeometry.boxOnPage(
                Point(at.x, at.y),
                Point(at.x + item.size, at.y + heightOf(item)),
                page.rotation,
                page.mirrored,
            )
            val fileName = item.stored?.fileName ?: "${UUID.randomUUID()}.png".also { name ->
                val file = fileOf(name)
                try {
                    written += file
                    // Saved turned back, so that after the page is turned it appears as placed.
                    file.outputStream().use {
                        unorient(item.image, page.rotation, page.mirrored).compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                } catch (_: IOException) {
                    written.forEach { it.delete() }
                    failed = true
                    return
                }
            }
            Signature(fileName, from.x, from.y, to.x - from.x)
        }
        onApply(page.withSignatures(signatures))
    }

    ToolFrame(
        title = stringResource(R.string.place_title),
        hint = stringResource(R.string.place_hint),
        changed = changed,
        onClose = onClose,
        onApply = ::apply,
        applyEnabled = picture != null,
    ) {
        if (failed) Text(stringResource(R.string.error_save), color = Color.White)
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            if (picture == null) {
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                return@BoxWithConstraints
            }
            val boxWidth = constraints.maxWidth.toFloat()
            val boxHeight = constraints.maxHeight.toFloat()
            val scale = minOf(boxWidth / picture.width, boxHeight / picture.height)
            val width = picture.width * scale
            val height = picture.height * scale
            val left = (boxWidth - width) / 2
            val top = (boxHeight - height) / 2

            /** The topmost signature under the finger. */
            fun hit(finger: Offset): String? {
                val x = (finger.x - left) / width
                val y = (finger.y - top) / height
                return items.lastOrNull {
                    val at = it.position ?: return@lastOrNull false
                    x in at.x..at.x + it.size && y in at.y..at.y + heightOf(it)
                }?.id
            }

            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(width, height) {
                        detectTapGestures { finger -> hit(finger)?.let(onSelect) }
                    }
                    // Dragging anywhere moves the chosen one, so a small one is still easy to move.
                    .pointerInput(width, height) {
                        var target: String? = null
                        detectDragGestures(
                            onDragStart = { finger ->
                                target = hit(finger)?.also(onSelect) ?: chosenId
                            },
                        ) { pointer, amount ->
                            pointer.consume()
                            change(
                                items.map { item ->
                                    val at = item.position
                                    if (item.id != target || at == null) return@map item
                                    item.copy(
                                        position = Offset(
                                            (at.x + amount.x / width).coerceIn(0f, 1f - item.size),
                                            (at.y + amount.y / height).coerceIn(0f, maxOf(0f, 1f - heightOf(item))),
                                        ),
                                    )
                                },
                            )
                        }
                    },
            ) {
                drawImage(
                    before?.image?.takeIf { comparing } ?: picture,
                    dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                )
                if (comparing) return@Canvas
                placed.forEach { item ->
                    val at = item.position ?: return@forEach
                    val corner = IntOffset((left + at.x * width).roundToInt(), (top + at.y * height).roundToInt())
                    val box = IntSize((item.size * width).roundToInt(), (heightOf(item) * height).roundToInt())
                    drawImage(item.image.asImageBitmap(), dstOffset = corner, dstSize = box)
                    if (item.id == selected) {
                        drawRect(
                            DarkScreen.blue,
                            topLeft = Offset(corner.x.toFloat(), corner.y.toFloat()),
                            size = androidx.compose.ui.geometry.Size(box.width.toFloat(), box.height.toFloat()),
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                }
            }
            val at = current?.position
            if (!comparing && current != null && at != null) {
                val half = with(LocalDensity.current) { 24.dp.toPx() }
                DeleteHandle(
                    Modifier.offset {
                        IntOffset(
                            (left + (at.x + current.size) * width - half).roundToInt(),
                            (top + at.y * height - half).roundToInt(),
                        )
                    },
                ) { asking = true }
            }
            if (comparing) BeforeLabel(Modifier.align(Alignment.TopCenter))
        }

        // Right under the page, away from anything that removes.
        CompareButton(showingBefore, { showingBefore = it })
        val label = stringResource(R.string.signature_size)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingLabel(R.string.size_label)
            Slider(
                value = current?.size ?: 0.35f,
                enabled = current != null,
                onValueChange = { size ->
                    onChange(
                        placed.map { item ->
                            if (item.id != selected) return@map item
                            item.copy(
                                size = size,
                                position = item.position?.let { Offset(minOf(it.x, 1f - size), it.y) },
                            )
                        },
                    )
                },
                valueRange = 0.12f..0.9f,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = label },
            )
        }
        OutlinedButton(
            onClick = onAdd,
            enabled = picture != null,
            shape = ButtonShape,
            border = BorderStroke(2.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 12.dp)
                .height(ButtonHeight),
        ) {
            Text(stringResource(R.string.add_signature), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }

    if (asking && current != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_signature_title),
            text = stringResource(
                if (placed.size > 1) R.string.delete_signature_others else R.string.delete_signature_only,
            ),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                asking = false
                val rest = placed.filter { it.id != current.id }
                onChange(rest)
                rest.lastOrNull()?.let { onSelect(it.id) }
            },
            onDismiss = { asking = false },
        )
    }
}

/** The red cross on the corner of the chosen signature. The touch area is larger than the circle. */
@Composable
private fun DeleteHandle(modifier: Modifier, onClick: () -> Unit) {
    val label = stringResource(R.string.remove_signature)
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .background(Color(0xFFB42318), CircleShape)
                .border(2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_close), null, Modifier.size(16.dp), tint = Color.White)
        }
    }
}

/** The drawn lines on a transparent background, cropped to what was drawn. */
private fun toBitmap(lines: List<List<Offset>>, thickness: Float, ink: Color): Bitmap {
    val points = lines.flatten()
    val left = points.minOf { it.x } - thickness
    val top = points.minOf { it.y } - thickness
    val width = maxOf(1, (points.maxOf { it.x } + thickness - left).roundToInt())
    val height = maxOf(1, (points.maxOf { it.y } + thickness - top).roundToInt())
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = thickness
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val canvas = android.graphics.Canvas(bitmap)
    for (line in lines) {
        val path = android.graphics.Path()
        path.moveTo(line.first().x - left, line.first().y - top)
        line.forEach { path.lineTo(it.x - left, it.y - top) }
        canvas.drawPath(path, paint)
    }
    return bitmap
}

/** Mirrors left to right, then turns clockwise, the same as pages are shown. */
private fun orient(bitmap: Bitmap, rotation: Int, mirrored: Boolean): Bitmap {
    val matrix = Matrix()
    if (mirrored) matrix.postScale(-1f, 1f)
    matrix.postRotate(rotation.toFloat())
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun unorient(bitmap: Bitmap, rotation: Int, mirrored: Boolean): Bitmap {
    val matrix = Matrix()
    matrix.postRotate(-rotation.toFloat())
    if (mirrored) matrix.postScale(-1f, 1f)
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

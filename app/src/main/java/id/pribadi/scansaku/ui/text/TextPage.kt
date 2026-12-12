package id.pribadi.scansaku.ui.text

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.ocr.TextSelection
import id.pribadi.scansaku.ui.common.renderPage
import id.pribadi.scansaku.ui.theme.DarkScreen
import java.io.File
import kotlinx.coroutines.delay

/**
 * A page with its recognised text (FR-063): hold a word to choose it, drag the handles, then Salin, Pilih semua,
 * or Bagikan. [text] is null while it is still being read. Uses the dark edit screen colours.
 */
@Composable
fun TextPage(
    page: Page,
    fileOf: (String) -> File,
    text: PageText?,
    description: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, page) { value = renderPage(page, fileOf, 1600) }
    val selection = remember(text) { text?.let { TextSelection(it) } }
    var start by remember(text) { mutableStateOf<Int?>(null) }
    var end by remember(text) { mutableStateOf<Int?>(null) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }
    val range = if (selection != null && start != null && end != null) selection.between(start!!, end!!) else null
    // The handle gesture below lives as long as the page; it must read the range as it is now, not as it was when it started.
    val currentRange by rememberUpdatedState(range)
    val copyAll = stringResource(R.string.text_copy_all)

    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val ready = image
            if (ready == null) {
                CircularProgressIndicator()
            } else {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val ratio = ready.width.toFloat() / ready.height
                    val fitsByHeight = maxWidth / maxHeight > ratio
                    val w = if (fitsByHeight) maxHeight * ratio else maxWidth
                    val h = if (fitsByHeight) maxHeight else maxWidth / ratio
                    val density = LocalDensity.current
                    val handleReach = with(density) { 28.dp.toPx() }
                    val highlight = DarkScreen.blue.copy(alpha = 0.35f)
                    Box(
                        Modifier
                            .size(w, h)
                            .semantics {
                                contentDescription = description
                                if (selection != null && !selection.isEmpty) {
                                    customActions = listOf(
                                        CustomAccessibilityAction(copyAll) { copy(context, selection.textOf(selection.all())); copied = true; true },
                                    )
                                }
                            }
                            .pointerInput(selection) {
                                if (selection == null) return@pointerInput
                                detectTapGestures(onTap = { start = null; end = null })
                            }
                            .pointerInput(selection) {
                                if (selection == null) return@pointerInput
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { at ->
                                        selection.wordAt(at.x / size.width, at.y / size.height)?.let { start = it; end = it }
                                    },
                                    onDrag = { change, _ ->
                                        val s = start
                                        selection.wordAt(change.position.x / size.width, change.position.y / size.height)?.let { hit ->
                                            if (s != null) { end = hit }
                                        }
                                    },
                                )
                            }
                            .pointerInput(selection) {
                                if (selection == null) return@pointerInput
                                // Dragging a handle moves that end; a touch elsewhere is left alone so the page can be swiped.
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = true)
                                    val r = currentRange ?: return@awaitEachGesture
                                    val first = selection.words[r.first].word
                                    val last = selection.words[r.last].word
                                    val startHandle = Offset(first.x * size.width, (first.y + first.height) * size.height)
                                    val endHandle = Offset((last.x + last.width) * size.width, (last.y + last.height) * size.height)
                                    val moveStart = (down.position - startHandle).getDistance() <= handleReach
                                    val moveEnd = !moveStart && (down.position - endHandle).getDistance() <= handleReach
                                    if (!moveStart && !moveEnd) return@awaitEachGesture
                                    down.consume()
                                    drag(down.id) { change ->
                                        change.consume()
                                        selection.wordAt(change.position.x / size.width, change.position.y / size.height, slop = 0.06f)?.let { hit ->
                                            if (moveStart) start = minOf(hit, r.last).also { end = r.last } else end = maxOf(hit, r.first).also { start = r.first }
                                        }
                                    }
                                }
                            },
                    ) {
                        Image(ready, null, Modifier.size(w, h))
                        if (selection != null && range != null) {
                            Canvas(Modifier.size(w, h)) {
                                for (i in range) {
                                    val word = selection.words[i].word
                                    drawRect(
                                        highlight,
                                        Offset(word.x * size.width, word.y * size.height),
                                        Size(word.width * size.width, word.height * size.height),
                                    )
                                }
                                val first = selection.words[range.first].word
                                val last = selection.words[range.last].word
                                drawCircle(DarkScreen.blue, 9.dp.toPx(), Offset(first.x * size.width, (first.y + first.height) * size.height))
                                drawCircle(DarkScreen.blue, 9.dp.toPx(), Offset((last.x + last.width) * size.width, (last.y + last.height) * size.height))
                            }
                        }
                    }
                }
            }
        }
        if (selection != null && range != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton({ copy(context, selection.textOf(range)); start = null; end = null; copied = true }) {
                    Text(stringResource(R.string.text_copy), color = Color.White)
                }
                TextButton({ start = 0; end = selection.words.lastIndex }) {
                    Text(stringResource(R.string.text_select_all), color = Color.White)
                }
                TextButton({ share(context, selection.textOf(range)) }) {
                    Text(stringResource(R.string.share), color = Color.White)
                }
            }
        } else {
            Text(
                when {
                    copied -> stringResource(R.string.text_copied)
                    text == null -> stringResource(R.string.text_reading)
                    selection!!.isEmpty -> stringResource(R.string.text_none)
                    else -> stringResource(R.string.text_hint)
                },
                color = DarkScreen.hint,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private fun copy(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
}

private fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null))
}

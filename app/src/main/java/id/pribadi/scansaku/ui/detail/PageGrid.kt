package id.pribadi.scansaku.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.geometry.Rect
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.ui.common.PageImage
import kotlinx.coroutines.launch
import java.io.File

/** Numbered pages. Tap to select, hold and drag to move. */
@Composable
fun PageGrid(
    pages: List<Page>,
    fileOf: (String) -> File,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    /** Null hides the "add page" button. */
    onAdd: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var dragged by remember { mutableStateOf<String?>(null) }
    // While dragging, pages are shown in this order. It is saved when the finger lifts.
    var order by remember(pages) { mutableStateOf(pages) }
    val currentPages by rememberUpdatedState(pages)
    val currentOnReorder by rememberUpdatedState(onReorder)

    fun move(pageId: String, to: Int) {
        val from = order.indexOfFirst { it.id == pageId }
        if (from < 0 || to !in order.indices || from == to) return
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun itemAt(x: Float, y: Float): String? =
        grid.layoutInfo.visibleItemsInfo.firstOrNull {
            Rect(it.offset.toOffset(), it.size.toSize()).contains(androidx.compose.ui.geometry.Offset(x, y))
        }?.key as? String

    LazyVerticalGrid(
        state = grid,
        columns = GridCells.Adaptive(96.dp),
        contentPadding = PaddingValues(0.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .padding(horizontal = 16.dp)
            // Restarted when the pages change, so it works on the current "order".
            .pointerInput(pages) {
                awaitEachGesture {
                    // Watched before the pages see it, so a drag does not also count as a tap.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val pageId = itemAt(down.position.x, down.position.y)
                    if (pageId == null || currentPages.none { it.id == pageId }) return@awaitEachGesture
                    // Lifting or sliding before the time is up means a tap or a scroll.
                    val tapOrScroll = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial)
                                .changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed ||
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                break
                            }
                        }
                        true
                    }
                    if (tapOrScroll != null) return@awaitEachGesture

                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    dragged = pageId
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            event.changes.forEach { it.consume() }
                            if (change == null || !change.pressed) break
                            val position = change.position
                            itemAt(position.x, position.y)?.let { target ->
                                val index = order.indexOfFirst { it.id == target }
                                if (index >= 0) move(pageId, index)
                            }
                            // Scrolls when dragging near the top or bottom.
                            val edge = 72.dp.toPx()
                            if (position.y < edge) scope.launch { grid.scrollBy(-24f) }
                            if (position.y > size.height - edge) scope.launch { grid.scrollBy(24f) }
                        }
                    } finally {
                        dragged = null
                        val ids = order.map { it.id }
                        if (ids != currentPages.map { it.id }) currentOnReorder(ids)
                    }
                }
            },
    ) {
        itemsIndexed(order, key = { _, page -> page.id }) { index, page ->
            val isSelected = page.id in selected
            val earlier = stringResource(R.string.move_earlier)
            val later = stringResource(R.string.move_later)
            val colors = MaterialTheme.colorScheme
            val shape = RoundedCornerShape(10.dp)
            Box(
                Modifier
                    .animateItem()
                    .graphicsLayer {
                        val lifted = dragged == page.id
                        scaleX = if (lifted) 1.05f else 1f
                        scaleY = if (lifted) 1.05f else 1f
                        alpha = if (lifted) 0.8f else 1f
                    }
                    .clickable { onToggle(page.id) }
                    .semantics {
                        this.selected = isSelected
                        // For TalkBack, which cannot drag.
                        customActions = listOf(
                            CustomAccessibilityAction(earlier) {
                                move(page.id, index - 1)
                                onReorder(order.map { it.id })
                                true
                            },
                            CustomAccessibilityAction(later) {
                                move(page.id, index + 1)
                                onReorder(order.map { it.id })
                                true
                            },
                        )
                    },
            ) {
                PageImage(
                    page = page,
                    fileOf = fileOf,
                    maxLongSide = 400,
                    description = stringResource(R.string.page_number, index + 1),
                    modifier = Modifier
                        // Room for the number to stick out of the corner.
                        .padding(start = 5.dp, bottom = 5.dp)
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                        .clip(shape)
                        .background(Color.White)
                        .border(
                            if (isSelected) 3.dp else 1.dp,
                            if (isSelected) colors.primary else colors.outline,
                            shape,
                        )
                        .padding(4.dp),
                )
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .size(26.dp)
                        .background(if (isSelected) colors.primary else Color(0xFF556075), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
                if (isSelected) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(24.dp)
                            .background(colors.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_check), null, Modifier.size(16.dp), tint = colors.onPrimary)
                    }
                }
            }
        }
        if (onAdd != null) {
            item(key = "add") {
                val colors = MaterialTheme.colorScheme
                Box(
                    Modifier
                        .padding(start = 5.dp, bottom = 5.dp)
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryContainer)
                        .drawBehind {
                            drawRoundRect(
                                colors.primary,
                                cornerRadius = CornerRadius(10.dp.toPx()),
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx())),
                                ),
                            )
                        }
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.add_page),
                        color = colors.tertiary,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

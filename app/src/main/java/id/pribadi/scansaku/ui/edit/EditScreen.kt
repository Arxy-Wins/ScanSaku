package id.pribadi.scansaku.ui.edit

import androidx.compose.foundation.layout.Spacer
import id.pribadi.scansaku.ui.common.BackPill
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import id.pribadi.scansaku.ui.theme.DarkScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.ui.common.ConfirmDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import id.pribadi.scansaku.ocr.KtpFields
import id.pribadi.scansaku.ocr.KtpParser
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.ui.text.CardDataSheet
import id.pribadi.scansaku.ui.text.TextPage
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.PageType
import id.pribadi.scansaku.data.onlySide
import id.pribadi.scansaku.data.withSide
import id.pribadi.scansaku.ui.common.OptionsSheet
import id.pribadi.scansaku.ui.common.SheetDivider
import id.pribadi.scansaku.ui.common.SheetRow
import id.pribadi.scansaku.ui.common.PageImage
import java.io.File

private enum class Tool(@DrawableRes val icon: Int, @StringRes val label: Int) {
    FILTER(R.drawable.ic_filter, R.string.filter),
    ROTATE(R.drawable.ic_rotate, R.string.tool_rotate),
    CORNERS(R.drawable.ic_corners, R.string.tool_corners),
    SIGNATURE(R.drawable.ic_signature, R.string.tool_signature),
    ERASER(R.drawable.ic_eraser, R.string.tool_eraser),
}

/** Pages with the editing tools. Used both for a new scan and for a saved document. */
@Composable
fun EditScreen(
    pages: List<Page>,
    fileOf: (String) -> File,
    /** The document being edited, or null for a new scan. */
    document: Document?,
    saving: Boolean,
    error: Int?,
    onChange: (List<Page>) -> Unit,
    onDeletePage: (Page) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    /** Recognised text of a page, or null while it is not read yet; null here means no text for this screen (a new scan). */
    textOf: ((Page) -> PageText?)? = null,
) {
    val pager = rememberPagerState { pages.size }
    var tool by rememberSaveable { mutableStateOf<Tool?>(null) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var showCard by rememberSaveable { mutableStateOf(false) }
    // The side of a card being worked on.
    var side by rememberSaveable { mutableStateOf<Int?>(null) }
    val current = pages.getOrNull(pager.currentPage)

    val open = tool
    // Corners and the eraser work on one photo, so on a card they first ask which side.
    val perSide = current?.type == PageType.KTP && (open == Tool.CORNERS || open == Tool.ERASER)
    if (open != null && current != null && (!perSide || side != null)) {
        val chosen = side.takeIf { perSide }
        val target = chosen?.let(current::onlySide) ?: current
        fun close() {
            tool = null
            side = null
        }
        fun apply(page: Page) {
            onChange(listOf(chosen?.let { current.withSide(it, page.sides.first()) } ?: page))
            close()
        }
        when (open) {
            Tool.FILTER -> FilterScreen(
                page = current,
                pageCount = pages.size,
                fileOf = fileOf,
                isNewScan = document == null,
                onApply = { filter, toAll ->
                    onChange((if (toAll) pages else listOf(current)).map { it.copy(filter = filter) })
                    tool = null
                },
                onClose = ::close,
            )
            Tool.ROTATE -> RotateScreen(current, fileOf, ::apply, ::close)
            Tool.CORNERS -> CornersTool(target, fileOf, ::apply, ::close, isCard = perSide)
            Tool.SIGNATURE -> SignatureScreen(current, fileOf, ::apply, ::close)
            Tool.ERASER -> EraserScreen(target, fileOf, ::apply, ::close)
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DarkScreen.background)
            .safeDrawingPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackPill(onBack)
            Spacer(Modifier.weight(1f))
            if (document != null) {
                IconButton(onClick = { deleting = true }, enabled = current != null) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        stringResource(R.string.delete_page),
                        tint = Color.White,
                    )
                }
            }
            Button(
                onClick = onDone,
                enabled = !saving && pages.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = DarkScreen.blue, contentColor = Color.White),
            ) {
                Text(stringResource(R.string.done), fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(
                if (pages.size > 1) stringResource(R.string.page_of, pager.currentPage + 1, pages.size)
                else stringResource(R.string.screen_edit),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (pages.size > 1) {
                Text(
                    stringResource(R.string.swipe_hint),
                    color = DarkScreen.hint,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        error?.let {
            Text(stringResource(it), color = Color.White, modifier = Modifier.padding(horizontal = 16.dp))
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { index ->
            val page = pages.getOrNull(index) ?: return@HorizontalPager
            if (textOf != null) {
                val text by produceState<PageText?>(null, page) {
                    // The reader works in the background, so ask again for a while.
                    repeat(15) {
                        value = textOf(page)
                        if (value != null) return@produceState
                        delay(2000)
                    }
                }
                TextPage(
                    page = page,
                    fileOf = fileOf,
                    text = text,
                    description = stringResource(R.string.page_number, index + 1),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
                return@HorizontalPager
            }
            PageImage(
                page = page,
                fileOf = fileOf,
                maxLongSide = 1600,
                description = stringResource(R.string.page_number, index + 1),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            )
        }

        if (textOf != null && current?.type == PageType.KTP) {
            val fields by produceState<KtpFields?>(null, current) {
                repeat(15) {
                    textOf(current)?.let { found ->
                        value = KtpParser.parse(found.lines.map { line -> line.text })
                        return@produceState
                    }
                    delay(2000)
                }
            }
            TextButton(
                onClick = { showCard = true },
                enabled = fields?.isEmpty == false,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(R.string.card_data), color = Color.White, fontWeight = FontWeight.Bold) }
            fields?.let { if (showCard) CardDataSheet(it) { showCard = false } }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
        ) {
            Tool.entries.forEach { entry ->
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(enabled = !saving && current != null) { tool = entry }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(entry.icon), null, tint = DarkScreen.tool)
                    Text(
                        stringResource(entry.label),
                        color = DarkScreen.tool,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    if (perSide) {
        OptionsSheet(stringResource(R.string.choose_side), { tool = null }) {
            SheetRow(stringResource(R.string.side_front)) { side = 0 }
            SheetDivider()
            SheetRow(stringResource(R.string.side_back)) { side = 1 }
        }
    }

    if (deleting && document != null && current != null) {
        val last = document.pages.size == 1
        val number = document.pages.indexOfFirst { it.id == current.id } + 1
        ConfirmDialog(
            title = if (last) stringResource(R.string.delete_this_document_title)
            else stringResource(R.string.delete_page_title, number),
            text = stringResource(
                if (last) R.string.delete_last_page_text else R.string.delete_page_text,
                document.name,
            ),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                deleting = false
                onDeletePage(current)
            },
            onDismiss = { deleting = false },
        )
    }
}

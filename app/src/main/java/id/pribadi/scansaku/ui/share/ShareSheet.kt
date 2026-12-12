package id.pribadi.scansaku.ui.share

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.export.ExportFormat
import id.pribadi.scansaku.export.WordContent
import id.pribadi.scansaku.ocr.PageText
import id.pribadi.scansaku.export.ExportSize
import id.pribadi.scansaku.ui.common.PrimaryButton
import java.io.File

private val ExportFormat.label: Int
    get() = when (this) {
        ExportFormat.PDF -> R.string.format_pdf
        ExportFormat.WORD -> R.string.format_word
        ExportFormat.JPG -> R.string.format_jpg
        ExportFormat.PNG -> R.string.format_png
    }

private val ExportSize.label: Int
    get() = when (this) {
        ExportSize.SMALL -> R.string.size_small
        ExportSize.MEDIUM -> R.string.size_medium
        ExportSize.ORIGINAL -> R.string.size_original
    }

/** Choose the format and file size, then send to an app or save to Download. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(
    name: String,
    pages: List<Page>,
    fileOf: (String) -> File,
    textOf: (Page) -> PageText?,
    onDismiss: () -> Unit,
    onSaved: (label: String, bytes: Long) -> Unit,
    model: ShareViewModel = viewModel(),
) {
    val context = LocalContext.current
    val state = model.state
    var format by rememberSaveable { mutableStateOf(ExportFormat.PDF) }
    var size by rememberSaveable { mutableStateOf(ExportSize.ORIGINAL) }
    var wordContent by rememberSaveable { mutableStateOf(WordContent.IMAGES) }
    // Not remembered after closing: each recipient usually needs different words.
    var watermark by rememberSaveable { mutableStateOf("") }
    var editingWatermark by rememberSaveable { mutableStateOf(false) }
    val request = ExportRequest(name, format, size, pages, fileOf, watermark.ifBlank { null }, wordContent, textOf)

    // A message from last time is not shown again.
    LaunchedEffect(Unit) { model.reset() }
    LaunchedEffect(format, pages.size) { model.findTargets(format, pages.size) }
    LaunchedEffect(state) {
        // The confirmation floats over the document, so the sheet gets out of the way.
        if (state is ExportState.Saved) {
            onSaved(state.label, state.bytes)
            model.reset()
            onDismiss()
        }
        if (state is ExportState.Send) {
            try {
                context.startActivity(state.intent)
            } catch (_: ActivityNotFoundException) {
                // The chosen app was removed in the meantime.
            }
            model.reset()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state is ExportState.Working) {
                Text(
                    stringResource(R.string.making_file, stringResource(format.label)),
                    style = MaterialTheme.typography.titleMedium,
                )
                LinearProgressIndicator(
                    progress = { (state.page - 0.5f) / state.total },
                    trackColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                )
                Text(
                    stringResource(R.string.page_progress, state.page, state.total),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            if (editingWatermark) {
                // Back leaves the editor, not the whole sheet.
                BackHandler { editingWatermark = false }
                WatermarkEditor(
                    pages.first(),
                    fileOf,
                    watermark,
                    onDone = {
                        watermark = it
                        editingWatermark = false
                    },
                    onClose = { editingWatermark = false },
                )
                return@Column
            }

            Text(
                stringResource(R.string.share_as),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Choices(ExportFormat.entries, format, { stringResource(it.label) }, height = 60.dp) { format = it }
            if (format == ExportFormat.WORD) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.word_content),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Choices(
                        WordContent.entries,
                        wordContent,
                        { stringResource(if (it == WordContent.IMAGES) R.string.word_images else R.string.word_text) },
                        height = 44.dp,
                    ) { wordContent = it }
                    if (wordContent == WordContent.TEXT) {
                        Text(
                            stringResource(R.string.word_text_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.file_size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Choices(ExportSize.entries, size, { stringResource(it.label) }, height = 44.dp) { size = it }
            }
            Text(
                stringResource(
                    if (format.isImage) R.string.share_info_images else R.string.share_info_pages,
                    format.fileNames(name, pages.size).first(),
                    pages.size,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            WatermarkRow(watermark) { editingWatermark = true }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Text(
                stringResource(R.string.send_to),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                // A little of the fifth app shows, so it is clear the row can be swiped.
                val itemWidth = maxWidth / 4.6f
                LazyRow {
                    items(model.targets, key = { it.component.flattenToString() }) { target ->
                        val icon = remember(target.component) { target.icon.toBitmap(96, 96).asImageBitmap() }
                        AppChoice(target.label, itemWidth, { model.send(request, target.component) }) {
                            Image(icon, null, Modifier.size(48.dp))
                        }
                    }
                    item {
                        AppChoice(stringResource(R.string.more), itemWidth, { model.send(request, null) }) {
                            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                Text("•••", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            PrimaryButton(
                stringResource(R.string.save_to_download),
                { model.saveToDownloads(request) },
                Modifier.fillMaxWidth(),
            )
            if (state is ExportState.Failed) {
                Text(stringResource(R.string.error_export), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Equal buttons in a row, of which one is chosen. */
@Composable
private fun <T> Choices(
    choices: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    height: Dp,
    onSelect: (T) -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        choices.forEach { choice ->
            val chosen = choice == selected
            val colors = MaterialTheme.colorScheme
            Box(
                Modifier
                    .weight(1f)
                    .height(height)
                    .clip(shape)
                    .background(if (chosen) colors.primaryContainer else colors.surface)
                    .border(2.dp, if (chosen) colors.primary else colors.outline, shape)
                    .selectable(selected = chosen, role = Role.RadioButton) { onSelect(choice) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(choice),
                    color = if (chosen) colors.tertiary else colors.onSurface,
                    fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun AppChoice(label: String, width: Dp, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        Modifier
            .width(width)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

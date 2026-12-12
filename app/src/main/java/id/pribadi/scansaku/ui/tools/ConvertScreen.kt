package id.pribadi.scansaku.ui.tools

import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.activity.compose.BackHandler
import id.pribadi.scansaku.ui.common.ConfirmDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.convert.FailReason
import id.pribadi.scansaku.export.ShareTargets
import id.pribadi.scansaku.ui.common.BackPill
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.ScreenTitle
import id.pribadi.scansaku.ui.common.SecondaryButton
import kotlinx.coroutines.launch

/** One tool's flow: choose files → (name) → convert → result (FR-046, FR-095). */
@Composable
fun ConvertScreen(
    tool: Tool,
    model: ConvertViewModel,
    onBack: () -> Unit,
    onShowFiles: () -> Unit = onBack,
    signing: id.pribadi.scansaku.sign.SigningViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    LaunchedEffect(tool) { model.open(tool) }
    // From the tool itself, so the first frame is not empty while the model is still being pointed at this tool.
    val conversion = id.pribadi.scansaku.convert.Converters.byTool[tool] ?: return
    val toolName = stringResource(tool.label)
    val page = model.signPage
    if ((tool == Tool.SIGN_IMAGE || tool == Tool.SIGN_DIGITAL) && model.phase == ConvertPhase.PICK && model.signStep == ConvertViewModel.SignStep.SIGNING && page != null) {
        // The same drawing and placing screen as for photos.
        id.pribadi.scansaku.ui.edit.SignatureScreen(page, model::signFile, onApply = model::signed, onClose = model::backToPagePick)
        return
    }
    var leaving by rememberSaveable { mutableStateOf(false) }
    fun leave() {
        if (model.phase == ConvertPhase.RUNNING) model.cancel()
        if (model.phase != ConvertPhase.PICK) model.reset()
        onBack()
    }
    // Files already chosen would be lost, so ask first.
    val holdsFiles = model.phase == ConvertPhase.PICK && model.rows.isNotEmpty()
    BackHandler(enabled = holdsFiles) { leaving = true }
    // Back during a run does what the on-screen Back does: stop, keep what is finished, leave.
    BackHandler(enabled = model.phase == ConvertPhase.RUNNING) { leave() }
    if (leaving && holdsFiles) {
        ConfirmDialog(
            title = stringResource(R.string.leave_tool_title),
            text = stringResource(R.string.leave_tool_text),
            confirmLabel = stringResource(R.string.leave),
            dismissLabel = stringResource(R.string.stay_here),
            onConfirm = { leaving = false; leave() },
            onDismiss = { leaving = false },
        )
    }
    // A file taken off the list can be brought back for a few seconds.
    val snackbar = remember { SnackbarHostState() }
    val removedText = stringResource(R.string.file_removed)
    val undoText = stringResource(R.string.undo)
    LaunchedEffect(model.undoOffer) {
        if (model.undoOffer == null) return@LaunchedEffect
        val result = snackbar.showSnackbar(removedText, undoText)
        if (result == SnackbarResult.ActionPerformed) model.undoRemove() else model.forgetUndo()
    }
    PanelScreen(
        snackbarHost = { SnackbarHost(snackbar) },
        header = {
            Row(Modifier.padding(start = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BackPill({ if (holdsFiles) leaving = true else leave() })
                ScreenTitle(toolName)
            }
        },
    ) {
        // Until the model points at this tool it still holds the last tool's files and results; show nothing yet.
        if (!model.isFor(tool)) return@PanelScreen
        when (model.phase) {
            ConvertPhase.PICK -> when (tool) {
                Tool.SPLIT_PDF -> SplitStep(model)
                Tool.SIGN_IMAGE -> SignStep(model, conversion.nameSuffix)
                Tool.SIGN_DIGITAL -> DigitalSignStep(model, signing, conversion.nameSuffix)
                else -> PickStep(tool, model, conversion)
            }
            ConvertPhase.RUNNING -> RunningStep(tool, model)
            ConvertPhase.DONE -> DoneStep(tool, model, onBack, onShowFiles)
        }
    }
}

@Composable
private fun PickStep(tool: Tool, model: ConvertViewModel, conversion: id.pribadi.scansaku.convert.Conversion) {
    val target = model.chosenFormat.uppercase()
    val merged = conversion.merge != null
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { model.add(it) }
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var warn by rememberSaveable { mutableStateOf(false) }
    val rows = model.rows
    val single = rows.singleOrNull()
    LaunchedEffect(rows.firstOrNull()?.id) { if (merged && rows.isNotEmpty()) name = rows.first().name.substringBeforeLast('.', rows.first().name) + conversion.nameSuffix else if (single != null) name = single.name.substringBeforeLast('.', single.name) + conversion.nameSuffix }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (rows.isEmpty()) {
            Spacer(Modifier.weight(1f))
            ToolIllustration(tool, 220.dp, Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.convert_privacy), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PrimaryButton(stringResource(R.string.convert_pick), { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.id }) { row ->
                    val remove = stringResource(R.string.convert_remove, row.name)
                    val up = stringResource(R.string.convert_move_up, row.name)
                    val down = stringResource(R.string.convert_move_down, row.name)
                    var drag by remember { mutableStateOf(0f) }
                    var heightPx by remember { mutableStateOf(1) }
                    val dragModifier = if (merged && rows.size > 1) {
                        Modifier
                            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
                            .pointerInput(row.id) {
                                // Hold, then drag: every row height moved swaps the row with its neighbour.
                                detectDragGesturesAfterLongPress(onDragEnd = { drag = 0f }, onDragCancel = { drag = 0f }) { _, amount ->
                                    drag += amount.y
                                    if (drag > heightPx) { model.move(row.id, 1); drag -= heightPx }
                                    else if (drag < -heightPx) { model.move(row.id, -1); drag += heightPx }
                                }
                            }
                            .semantics {
                                customActions = listOf(
                                    CustomAccessibilityAction(up) { model.move(row.id, -1); true },
                                    CustomAccessibilityAction(down) { model.move(row.id, 1); true },
                                )
                            }
                    } else Modifier
                    Row(Modifier.fillMaxWidth().then(dragModifier), verticalAlignment = Alignment.CenterVertically) {
                        id.pribadi.scansaku.ui.common.FileTypeBadge(row.name.substringAfterLast('.', ""))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.name, fontWeight = FontWeight.Bold)
                            val pages = model.pagesOf[row.id]
                            Text(
                                if (pages != null) stringResource(R.string.pages_count, pages) else Formatter.formatShortFileSize(context, row.size),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        IconButton({ model.remove(row.id) }, Modifier.size(48.dp).semantics { contentDescription = remove }) {
                            RemoveCross()
                        }
                    }
                }
            }
            SecondaryButton(
                stringResource(if (conversion.minFiles > 1) R.string.merge_add else R.string.add_file),
                { picker.launch(arrayOf("*/*")) },
                Modifier.fillMaxWidth(),
            )
            if (conversion.minFiles > 1 && rows.size < conversion.minFiles) {
                Text(stringResource(R.string.merge_hint_min), style = MaterialTheme.typography.bodySmall)
            }
            if (merged && rows.size > 1) Text(stringResource(R.string.merge_hint_drag), style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.convert_summary, rows.size, Formatter.formatShortFileSize(context, model.totalBytes)),
                style = MaterialTheme.typography.bodySmall,
            )
            if (conversion.formats.size > 1) {
                Text(stringResource(R.string.convert_to), fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    model.formatsShown.forEach { f ->
                        val off = f in model.unavailableFormats
                        val modifier = Modifier.weight(1f).alpha(if (off) 0.55f else 1f)
                        if (off) {
                            val reason = stringResource(R.string.convert_format_unavailable, f.uppercase())
                            SecondaryButton(f.uppercase(), {}, modifier.semantics { disabled(); stateDescription = reason })
                        } else if (f == model.chosenFormat) PrimaryButton(f.uppercase(), { model.format = f }, modifier)
                        else SecondaryButton(f.uppercase(), { model.format = f }, modifier)
                    }
                }
                model.unavailableFormats.forEach {
                    Text(stringResource(R.string.convert_format_unavailable, it.uppercase()), style = MaterialTheme.typography.bodySmall)
                }
                if (model.formatsShown.any { it == "heic" } || rows.any { it.name.lowercase().let { n -> n.endsWith(".heic") || n.endsWith(".heif") } }) {
                    Text(stringResource(R.string.convert_heic_explain), style = MaterialTheme.typography.bodySmall)
                }
            }
            conversion.note?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
            if (single != null || merged) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.convert_result_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            } else {
                Text(stringResource(R.string.convert_names_original), style = MaterialTheme.typography.bodySmall)
            }
            val label = if (conversion.minFiles > 1) stringResource(R.string.merge_go, rows.size)
            else if (single != null || merged) stringResource(R.string.convert_start_one, target)
            else stringResource(R.string.convert_start_many, rows.size, target)
            PrimaryButton(label, { if (model.anySigned) warn = true else model.start(name) }, Modifier.fillMaxWidth(), enabled = rows.size >= conversion.minFiles && (!(single != null || merged) || name.isNotBlank()))
        }
        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray()), color = MaterialTheme.colorScheme.error) }
    }
    if (warn) {
        id.pribadi.scansaku.ui.common.ConfirmDialog(
            title = stringResource(R.string.signed_title),
            text = stringResource(R.string.signed_text),
            confirmLabel = stringResource(R.string.signed_confirm),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { warn = false; model.start(name) },
            onDismiss = { warn = false },
        )
    }
}

@Composable
private fun RunningStep(tool: Tool, model: ConvertViewModel) {
    val p = model.progress
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        ToolIllustration(tool, 220.dp, Modifier.padding(bottom = 16.dp))
        if (p != null) {
            Text(stringResource(R.string.convert_progress, p.finished + 1, p.total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(p.current.name, modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center)
            LinearProgressIndicator(progress = { p.finished.toFloat() / p.total }, modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
        }
        Text(stringResource(R.string.convert_keep_done), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.height(24.dp))
        SecondaryButton(stringResource(R.string.cancel), { model.cancel() }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun DoneStep(tool: Tool, model: ConvertViewModel, onBack: () -> Unit, onShowFiles: () -> Unit) {
    val summary = model.summary ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ToolIllustration(tool, 220.dp, Modifier.align(Alignment.CenterHorizontally))
        Text(
            stringResource(if (summary.cancelled) R.string.convert_cancelled else R.string.done),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        )
        if (summary.outputCount > 0 || summary.skipped.isEmpty() || summary.failed.isNotEmpty()) {
            Text(
                if (summary.failed.isEmpty()) stringResource(R.string.convert_saved, summary.outputCount)
                else stringResource(R.string.convert_partial, summary.done.size, summary.failed.size),
            )
        }
        if (tool == Tool.SIGN_DIGITAL && summary.outputCount > 0) Text(stringResource(R.string.sign_digital_done, model.digitalSigner))
        if (summary.skipped.isNotEmpty()) {
            Text(stringResource(if (model.conversion?.showSizes == true) R.string.shrink_smallest else R.string.convert_skipped, summary.skipped.size))
        }
        if (model.conversion?.showSizes == true) {
            summary.done.forEach { done ->
                val after = model.afterSizes[done.input.id]
                if (after != null) {
                    Text(done.input.name, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(
                            R.string.shrink_before_after,
                            Formatter.formatShortFileSize(context, done.input.size),
                            Formatter.formatShortFileSize(context, after),
                        ),
                    )
                }
            }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (summary.failed.isNotEmpty()) {
                item { Text(stringResource(R.string.convert_failed_title), fontWeight = FontWeight.Bold) }
                items(summary.failed, key = { it.input.id }) { failed ->
                    Column {
                        Text(failed.input.name, fontWeight = FontWeight.Bold)
                        Text(stringResource(reasonText(failed.reason)), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray())) }
        if (summary.outputCount > 0) {
            PrimaryButton(stringResource(R.string.share), {
                scope.launch {
                    val uris = model.shareUris() ?: return@launch
                    context.startActivity(ShareTargets.intent(uris, model.mimeType(), null))
                }
            }, Modifier.fillMaxWidth())
            SecondaryButton(stringResource(R.string.save_to_download), { model.saveToDownloads() }, Modifier.fillMaxWidth())
        }
        if (summary.outputCount > 0) SecondaryButton(stringResource(R.string.show_in_files), { model.reset(); onShowFiles() }, Modifier.fillMaxWidth())
        SecondaryButton(stringResource(R.string.back), { model.reset(); onBack() }, Modifier.fillMaxWidth())
    }
}

private fun reasonText(reason: FailReason): Int = when (reason) {
    FailReason.DAMAGED -> R.string.fail_damaged
    FailReason.PASSWORD -> R.string.fail_password
    FailReason.UNREADABLE -> R.string.fail_unreadable
    FailReason.TOO_BIG -> R.string.fail_too_big
    FailReason.OTHER -> R.string.fail_other
}

/** Pisah PDF (FR-052): pick one PDF, tick pages on small pictures, name the result. */
@Composable
private fun SplitStep(model: ConvertViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) model.pickSplit(uri) }
    val context = LocalContext.current
    val file = model.rows.singleOrNull()
    var name by rememberSaveable { mutableStateOf("") }
    var warn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(file?.id) { if (file != null) name = file.name.substringBeforeLast('.', file.name) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (file == null) {
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.convert_privacy), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PrimaryButton(stringResource(R.string.convert_pick), { picker.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        } else {
            Text(stringResource(R.string.split_info, file.name, model.pageCount), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.split_hint), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.TextButton({ model.selectAllPages() }) { Text(stringResource(R.string.split_all)) }
                androidx.compose.material3.TextButton({ model.clearPages() }) { Text(stringResource(R.string.split_none)) }
                androidx.compose.material3.TextButton({ picker.launch(arrayOf("application/pdf")) }) { Text(stringResource(R.string.convert_pick)) }
            }
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems((1..model.pageCount).toList(), key = { it }) { page -> PageTile(model, page) }
            }
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.convert_result_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            PrimaryButton(
                stringResource(R.string.split_take, model.selectedPages.size),
                { if (model.signed) warn = true else model.start(name) },
                Modifier.fillMaxWidth(),
                enabled = model.selectedPages.isNotEmpty() && name.isNotBlank(),
            )
        }
        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray()), color = MaterialTheme.colorScheme.error) }
    }
    if (warn) {
        id.pribadi.scansaku.ui.common.ConfirmDialog(
            title = stringResource(R.string.signed_title),
            text = stringResource(R.string.signed_text),
            confirmLabel = stringResource(R.string.signed_confirm),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { warn = false; model.start(name) },
            onDismiss = { warn = false },
        )
    }
}

@Composable
private fun PageTile(model: ConvertViewModel, page: Int, chosen: Boolean = page in model.selectedPages, onToggle: () -> Unit = { model.togglePage(page) }) {
    val label = stringResource(R.string.split_page, page)
    var picture by androidx.compose.runtime.remember(model.thumbs, page) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(model.thumbs, page) {
        picture = model.thumbs?.thumb(page - 1)?.asImageBitmap()
    }
    val colors = MaterialTheme.colorScheme
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .border(if (chosen) 3.dp else 1.dp, if (chosen) colors.primary else colors.outline, RoundedCornerShape(8.dp))
            .toggleable(chosen, onValueChange = { onToggle() })
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        picture?.let { Image(it, null, Modifier.fillMaxSize().padding(4.dp)) }
        Text(
            if (chosen) "✓ $page" else "$page",
            color = if (chosen) colors.onPrimary else colors.onSurface,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .background(if (chosen) colors.primary else colors.surface, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/** Tanda tangan gambar di PDF: choose one page, draw and place signatures, then name and save. */
@Composable
internal fun SignStep(model: ConvertViewModel, suffix: String, digital: Boolean = false) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) model.pickSplit(uri) }
    val file = model.rows.singleOrNull()
    var name by rememberSaveable { mutableStateOf("") }
    var warn by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val confirm = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        // The key is open for a short while after the screen lock was confirmed; signing starts at once (FR-087).
        if (result.resultCode == android.app.Activity.RESULT_OK) model.start(name)
    }
    val confirmTitle = stringResource(R.string.sign_confirm_title)
    val confirmText = stringResource(R.string.sign_confirm_text, "$name.pdf")
    fun save() {
        if (!digital) {
            model.start(name)
            return
        }
        val intent = id.pribadi.scansaku.sign.CertificateStore(context).confirmIntent(confirmTitle, confirmText)
        if (intent == null) model.signProblem = id.pribadi.scansaku.sign.SignProblem.NO_SCREEN_LOCK else confirm.launch(intent)
    }
    LaunchedEffect(file?.id) { if (file != null) name = file.name.substringBeforeLast('.', file.name) + suffix }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (file == null) {
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.convert_privacy), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PrimaryButton(stringResource(R.string.sign_pick_pdf), { picker.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        } else if (model.signStep == ConvertViewModel.SignStep.PICK_PAGE) {
            Text(stringResource(R.string.split_info, file.name, model.pageCount), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.sign_pick_hint), style = MaterialTheme.typography.bodySmall)
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                gridItems((1..model.pageCount).toList(), key = { it }) { page ->
                    PageTile(model, page, chosen = page == model.signPageNo, onToggle = { model.signPageNo = page })
                }
            }
            PrimaryButton(stringResource(R.string.next), { model.beginSigning() }, Modifier.fillMaxWidth(), enabled = model.signPageNo != null)
        } else {
            Text(stringResource(R.string.split_info, file.name, model.pageCount), fontWeight = FontWeight.Bold)
            if (digital) Text(stringResource(R.string.sign_digital_ready, file.name), fontWeight = FontWeight.Bold)
            if (!digital || model.withImage == true) Text(stringResource(R.string.sign_on_page, model.signPageNo ?: 1))
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.convert_result_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (digital) {
                Text(stringResource(R.string.sign_digital_hash), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.sign_digital_no_time), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.sign_digital_warning), style = MaterialTheme.typography.bodySmall)
                model.signProblem?.let { id.pribadi.scansaku.ui.tools.ProblemNotice(it, onPickFile = { model.reset() }) }
            } else {
                Text(stringResource(R.string.sign_note), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton(
                stringResource(if (digital) R.string.sign_digital_do else R.string.sign_save),
                { if (model.signed) warn = true else save() },
                Modifier.fillMaxWidth(),
                enabled = name.isNotBlank(),
            )
            SecondaryButton(stringResource(R.string.back), { model.backToPagePick() }, Modifier.fillMaxWidth())
        }
        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray()), color = MaterialTheme.colorScheme.error) }
    }
    if (warn) {
        id.pribadi.scansaku.ui.common.ConfirmDialog(
            title = stringResource(R.string.signed_title),
            text = stringResource(R.string.signed_text),
            confirmLabel = stringResource(R.string.signed_confirm),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { warn = false; save() },
            onDismiss = { warn = false },
        )
    }
}

/** The cross of the remove button, drawn as lines so it does not depend on a font. */
@Composable
private fun RemoveCross() {
    val color = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(14.dp)) {
        val stroke = 2.dp.toPx()
        drawLine(color, Offset(0f, 0f), Offset(size.width, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
    }
}

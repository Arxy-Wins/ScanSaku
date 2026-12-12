package id.pribadi.scansaku.ui.tools

import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
fun ConvertScreen(tool: Tool, model: ConvertViewModel, onBack: () -> Unit) {
    LaunchedEffect(tool) { model.open(tool) }
    val conversion = model.conversion ?: return
    val toolName = stringResource(tool.label)
    PanelScreen(
        header = {
            Row(Modifier.padding(start = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BackPill({
                    if (model.phase == ConvertPhase.RUNNING) model.cancel()
                    if (model.phase != ConvertPhase.PICK) model.reset()
                    onBack()
                })
                ScreenTitle(toolName)
            }
        },
    ) {
        when (model.phase) {
            ConvertPhase.PICK -> PickStep(model, conversion)
            ConvertPhase.RUNNING -> RunningStep(model)
            ConvertPhase.DONE -> DoneStep(model, onBack)
        }
    }
}

@Composable
private fun PickStep(model: ConvertViewModel, conversion: id.pribadi.scansaku.convert.Conversion) {
    val target = model.chosenFormat.uppercase()
    val merged = conversion.merge != null
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { model.add(it) }
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    val rows = model.rows
    val single = rows.singleOrNull()
    LaunchedEffect(rows.firstOrNull()?.id) { if (merged && rows.isNotEmpty()) name = rows.first().name.substringBeforeLast('.', rows.first().name) else if (single != null) name = single.name.substringBeforeLast('.', single.name) }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (rows.isEmpty()) {
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.convert_privacy), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            PrimaryButton(stringResource(R.string.convert_pick), { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.id }) { row ->
                    val remove = stringResource(R.string.convert_remove, row.name)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(row.name, fontWeight = FontWeight.Bold)
                            Text(Formatter.formatShortFileSize(context, row.size), style = MaterialTheme.typography.bodySmall)
                        }
                        if (merged && rows.size > 1) {
                            val up = stringResource(R.string.convert_move_up, row.name)
                            val down = stringResource(R.string.convert_move_down, row.name)
                            IconButton({ model.move(row.id, -1) }, Modifier.size(48.dp).semantics { contentDescription = up }) { Text("▲") }
                            IconButton({ model.move(row.id, 1) }, Modifier.size(48.dp).semantics { contentDescription = down }) { Text("▼") }
                        }
                        IconButton({ model.remove(row.id) }, Modifier.size(48.dp).semantics { contentDescription = remove }) {
                            Text("✕")
                        }
                    }
                }
            }
            SecondaryButton(stringResource(R.string.add_file), { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth())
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
            if (single != null || merged) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.convert_result_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            } else {
                Text(stringResource(R.string.convert_names_original), style = MaterialTheme.typography.bodySmall)
            }
            val label = if (conversion.minFiles > 1) stringResource(R.string.merge_button, rows.size)
            else if (single != null || merged) stringResource(R.string.convert_start_one, target)
            else stringResource(R.string.convert_start_many, rows.size, target)
            PrimaryButton(label, { model.start(name) }, Modifier.fillMaxWidth(), enabled = rows.size >= conversion.minFiles && (!(single != null || merged) || name.isNotBlank()))
        }
        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray()), color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun RunningStep(model: ConvertViewModel) {
    val p = model.progress
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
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
private fun DoneStep(model: ConvertViewModel, onBack: () -> Unit) {
    val summary = model.summary ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(if (summary.cancelled) R.string.convert_cancelled else R.string.done),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        )
        Text(
            if (summary.failed.isEmpty()) stringResource(R.string.convert_saved, summary.outputCount)
            else stringResource(R.string.convert_partial, summary.done.size, summary.failed.size),
        )
        if (summary.skipped.isNotEmpty()) Text(stringResource(R.string.convert_skipped, summary.skipped.size))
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

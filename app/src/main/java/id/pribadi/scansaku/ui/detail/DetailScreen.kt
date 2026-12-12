package id.pribadi.scansaku.ui.detail

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import id.pribadi.scansaku.ui.common.ButtonHeight
import id.pribadi.scansaku.ui.common.ButtonShape
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SecondaryButton
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.ui.common.ConfirmDialog
import id.pribadi.scansaku.ui.common.DocumentMenu
import id.pribadi.scansaku.ui.common.FolderMoves
import id.pribadi.scansaku.ui.share.ShareSheet
import java.io.File

/**
 * The pages of one saved document. With nothing selected the buttons act on all pages,
 * otherwise only on the selected ones.
 */
@Composable
fun DetailScreen(
    document: Document,
    fileOf: (String) -> File,
    textOf: (id.pribadi.scansaku.data.Page) -> id.pribadi.scansaku.ocr.PageText?,
    error: Int?,
    /** Shown under the name, or null outside any folder. */
    folderName: String?,
    moves: FolderMoves,
    onMerge: (() -> Unit)?,
    onBack: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onDeletePages: (Set<String>) -> Unit,
    onReorder: (List<String>) -> Unit,
    onAddPage: () -> Unit,
    /** Null means all pages. */
    onEdit: (Set<String>?) -> Unit,
) {
    var sharing by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var selection by rememberSaveable { mutableStateOf(listOf<String>()) }
    // Pages may have been deleted since they were selected.
    val selected = document.pages.map { it.id }.filter { it in selection }.toSet()
    val chosen = if (selected.isEmpty()) document.pages else document.pages.filter { it.id in selected }

    BackHandler(enabled = selected.isNotEmpty()) { selection = emptyList() }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    fun announceSaved(fileName: String, bytes: Long) {
        val message = context.getString(
            R.string.saved_to_download,
            fileName,
            Formatter.formatShortFileSize(context, bytes),
        )
        val action = context.getString(R.string.share)
        scope.launch {
            val result = snackbar.showSnackbar(message, action, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) sharing = true
        }
    }

    val none = selected.isEmpty()
    PanelScreen(
        header = {
            Row(
                Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (none) onBack() else selection = emptyList() }) {
                    Icon(
                        painterResource(if (none) R.drawable.ic_back else R.drawable.ic_close_dark),
                        stringResource(if (none) R.string.back else R.string.cancel),
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 4.dp),
                ) {
                    Text(
                        if (none) document.name else stringResource(R.string.selected_count, selected.size),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (none && folderName != null) {
                        Text(
                            folderName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (none) {
                    DocumentMenu(document, moves, onRename, onDelete, onMerge)
                } else {
                    TextButton(onClick = { selection = document.pages.map { it.id } }) {
                        Text(
                            stringResource(R.string.select_all),
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Surface {
                Column(Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val half = Modifier.weight(1f)
                        if (!none) {
                            Button(
                                onClick = { confirmDelete = true },
                                shape = ButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = half.height(ButtonHeight),
                            ) {
                                Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.delete), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        SecondaryButton(
                            stringResource(if (none) R.string.edit_all else R.string.screen_edit),
                            { onEdit(selected.ifEmpty { null }) },
                            half,
                            icon = R.drawable.ic_edit,
                        )
                        PrimaryButton(
                            stringResource(if (none) R.string.share_all else R.string.share),
                            { sharing = true },
                            half,
                            icon = R.drawable.ic_share,
                        )
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Text(
                stringResource(R.string.select_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 10.dp),
            )
            error?.let {
                Text(
                    stringResource(it),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            PageGrid(
                pages = document.pages,
                fileOf = fileOf,
                selected = selected,
                onToggle = { id ->
                    selection = if (id in selected) (selected - id).toList() else (selected + id).toList()
                },
                onReorder = onReorder,
                onAdd = if (none) onAddPage else null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }

    if (confirmDelete && selected.isNotEmpty()) {
        val everything = selected.size == document.pages.size
        ConfirmDialog(
            title =
                if (everything) stringResource(R.string.delete_this_document_title)
                else pluralStringResource(R.plurals.delete_pages_title, selected.size, selected.size),
            text =
                if (everything) {
                    pluralStringResource(R.plurals.delete_document_text, document.pages.size, document.pages.size)
                } else {
                    stringResource(R.string.delete_pages_text, document.name)
                },
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                confirmDelete = false
                selection = emptyList()
                if (everything) onDelete() else onDeletePages(selected)
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (sharing) {
        ShareSheet(
            name = document.name,
            pages = chosen,
            fileOf = fileOf,
            textOf = textOf,
            onDismiss = { sharing = false },
            onSaved = ::announceSaved,
        )
    }
}

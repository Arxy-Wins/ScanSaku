package id.pribadi.scansaku.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.Folder

/** The folders a document can be moved to. */
class FolderMoves(
    val folders: List<Folder>,
    val onMove: (folderId: String) -> Unit,
    val onNewFolder: (name: String) -> Unit,
    val onRemove: () -> Unit,
)

/** The three dots menu of a document: rename, move to a folder, merge, delete. */
@Composable
fun DocumentMenu(
    document: Document,
    moves: FolderMoves,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    /** Null when there is nothing to merge with. */
    onMerge: (() -> Unit)?,
) {
    var open by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    IconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.ic_more), stringResource(R.string.options, document.name))
    }
    if (open) {
        OptionsSheet(document.name, { open = false }) {
            SheetRow(stringResource(R.string.rename)) {
                open = false
                renaming = true
            }
            SheetDivider()
            SheetRow(stringResource(R.string.move_to_folder)) {
                open = false
                moving = true
            }
            SheetDivider()
            if (onMerge != null) {
                SheetRow(stringResource(R.string.merge_with)) {
                    open = false
                    onMerge()
                }
                SheetDivider()
            }
            SheetRow(stringResource(R.string.delete_document), MaterialTheme.colorScheme.error) {
                open = false
                deleting = true
            }
        }
    }
    if (moving) {
        OptionsSheet(stringResource(R.string.move_to_folder), { moving = false }) {
            moves.folders.forEach { folder ->
                val here = folder.id == document.folderId
                SheetRow(
                    if (here) "${folder.name}  ✓" else folder.name,
                    if (here) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                ) {
                    moving = false
                    if (!here) moves.onMove(folder.id)
                }
                SheetDivider()
            }
            SheetRow(stringResource(R.string.add_new_folder), MaterialTheme.colorScheme.tertiary) {
                moving = false
                creating = true
            }
            if (moves.folders.any { it.id == document.folderId }) {
                SecondaryButton(
                    stringResource(R.string.remove_from_folder),
                    {
                        moving = false
                        moves.onRemove()
                    },
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }

    if (renaming) {
        NameDialog(
            title = stringResource(R.string.rename),
            label = stringResource(R.string.document_name),
            confirm = stringResource(R.string.save_name),
            initial = document.name,
            onConfirm = {
                renaming = false
                onRename(it)
            },
            onDismiss = { renaming = false },
        )
    }
    if (creating) {
        NewFolderDialog(
            onCreate = {
                creating = false
                moves.onNewFolder(it)
            },
            onDismiss = { creating = false },
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_name_title, document.name),
            text = pluralStringResource(R.plurals.delete_document_text, document.pages.size, document.pages.size),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                deleting = false
                onDelete()
            },
            onDismiss = { deleting = false },
        )
    }
}

/** A sheet from the bottom with a title and a list of choices. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptionsSheet(title: String, onDismiss: () -> Unit, rows: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            rows()
        }
    }
}

@Composable
fun SheetRow(text: String, color: Color = MaterialTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Text(
        text,
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
    )
}

@Composable
fun SheetDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

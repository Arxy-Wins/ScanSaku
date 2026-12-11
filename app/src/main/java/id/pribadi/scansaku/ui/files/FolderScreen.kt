package id.pribadi.scansaku.ui.files

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.Folder
import id.pribadi.scansaku.data.matchesSearch
import id.pribadi.scansaku.ui.common.ConfirmDialog
import id.pribadi.scansaku.ui.common.DocumentRow
import id.pribadi.scansaku.ui.common.NameDialog
import id.pribadi.scansaku.ui.common.NotFound
import id.pribadi.scansaku.ui.common.OptionsSheet
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SearchField
import id.pribadi.scansaku.ui.common.SecondaryButton
import id.pribadi.scansaku.ui.common.SheetDivider
import id.pribadi.scansaku.ui.common.SheetRow
import id.pribadi.scansaku.ui.home.HomeViewModel

/** The documents of one folder. */
@Composable
fun FolderScreen(
    folder: Folder,
    library: HomeViewModel,
    onBack: () -> Unit,
    onOpen: (Document) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val inside = library.documentsIn(folder.id)

    if (adding) {
        AddDocuments(
            folder = folder,
            library = library,
            onAdd = {
                library.moveToFolder(it, folder.id)
                adding = false
            },
            onClose = { adding = false },
        )
        return
    }

    PanelScreen(
        header = {
            BackHeader(
                folder.name,
                onBack,
                subtitle = pluralStringResource(R.plurals.document_count, inside.size, inside.size),
            ) {
                IconButton(onClick = { menu = true }) {
                    Icon(painterResource(R.drawable.ic_more), stringResource(R.string.options, folder.name))
                }
            }
            if (inside.isNotEmpty()) {
                SearchField(query, { query = it }, stringResource(R.string.search_in, folder.name))
            }
        },
        bottomBar = {
            if (inside.isNotEmpty()) {
                BottomButton {
                    SecondaryButton(
                        stringResource(R.string.add_documents),
                        { adding = true },
                        Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) {
        val found = inside.filter { matchesSearch(it.name, query) }
        when {
            inside.isEmpty() -> Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.folder_empty),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.folder_empty_text),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                PrimaryButton(
                    stringResource(R.string.add_documents_button),
                    { adding = true },
                    Modifier.fillMaxWidth(),
                )
            }
            found.isEmpty() -> NotFound(query) { query = "" }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp)) {
                items(found, key = { it.id }) { document ->
                    DocumentRow(document, library, { onOpen(document) })
                    SheetDivider()
                }
            }
        }
    }

    if (menu) {
        OptionsSheet(folder.name, { menu = false }) {
            SheetRow(stringResource(R.string.rename)) {
                menu = false
                renaming = true
            }
            SheetDivider()
            SheetRow(stringResource(R.string.delete_folder), MaterialTheme.colorScheme.error) {
                menu = false
                deleting = true
            }
        }
    }
    if (renaming) {
        NameDialog(
            title = stringResource(R.string.rename),
            label = stringResource(R.string.folder_name),
            confirm = stringResource(R.string.save_name),
            initial = folder.name,
            onConfirm = {
                renaming = false
                library.renameFolder(folder.id, it)
            },
            onDismiss = { renaming = false },
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_folder_title, folder.name),
            text = pluralStringResource(R.plurals.delete_folder_text, inside.size, inside.size),
            confirmLabel = stringResource(R.string.delete_folder),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                deleting = false
                library.deleteFolder(folder.id)
            },
            onDismiss = { deleting = false },
        )
    }
}

/** "Masukkan dokumen": tick the documents to move into the folder. */
@Composable
private fun AddDocuments(
    folder: Folder,
    library: HomeViewModel,
    onAdd: (Set<String>) -> Unit,
    onClose: () -> Unit,
) {
    var ticked by rememberSaveable { mutableStateOf(listOf<String>()) }
    val others = library.documents.orEmpty().filter { it.folderId != folder.id }
    BackHandler(onBack = onClose)

    PanelScreen(
        header = { BackHeader(stringResource(R.string.add_to_folder_title, folder.name), onClose) },
        bottomBar = {
            BottomButton {
                PrimaryButton(
                    pluralStringResource(R.plurals.add_count, ticked.size, ticked.size),
                    { onAdd(ticked.toSet()) },
                    Modifier.fillMaxWidth(),
                    enabled = ticked.isNotEmpty(),
                )
            }
        },
    ) {
        if (others.isEmpty()) {
            Text(
                stringResource(R.string.nothing_to_add),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(36.dp),
            )
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp)) {
            items(others, key = { it.id }) { document ->
                fun toggle() {
                    ticked = if (document.id in ticked) ticked - document.id else ticked + document.id
                }
                DocumentRow(document, library, ::toggle) {
                    Checkbox(checked = document.id in ticked, onCheckedChange = { toggle() })
                }
                SheetDivider()
            }
        }
    }
}

@Composable
private fun BottomButton(button: @Composable () -> Unit) {
    Surface {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            button()
        }
    }
}

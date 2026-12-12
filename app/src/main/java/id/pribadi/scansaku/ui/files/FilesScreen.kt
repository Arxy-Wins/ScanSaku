package id.pribadi.scansaku.ui.files

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.Folder
import id.pribadi.scansaku.data.matchesSearch
import id.pribadi.scansaku.ui.common.ButtonHeight
import id.pribadi.scansaku.ui.common.ButtonShape
import id.pribadi.scansaku.ui.common.EntryRow
import id.pribadi.scansaku.ui.common.MainTab
import id.pribadi.scansaku.ui.common.MainTabs
import id.pribadi.scansaku.ui.common.NewFolderDialog
import id.pribadi.scansaku.ui.common.NotFound
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.ScreenTitle
import id.pribadi.scansaku.ui.common.SearchField
import id.pribadi.scansaku.ui.common.SheetDivider
import id.pribadi.scansaku.ui.home.HomeViewModel

private const val RECENT = 3

/** The File tab: the newest folders and documents, with search over all of them. */
@Composable
fun FilesScreen(
    library: HomeViewModel,
    onTab: (MainTab) -> Unit,
    onImport: () -> Unit,
    onOpenDocument: (Document) -> Unit,
    onOpenFolder: (Folder) -> Unit,
    onAllFolders: () -> Unit,
    onAllDocuments: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var creating by rememberSaveable { mutableStateOf(false) }
    val documents = library.documents
    val folders = library.folders
    val entries = library.entries
    // Files saved by a tool while another tab was open.
    androidx.compose.runtime.LaunchedEffect(Unit) { library.refreshItems() }
    val empty = documents != null && entries.isEmpty() && folders.isEmpty()
    val searching = query.isNotBlank()

    PanelScreen(
        header = {
            ScreenTitle(stringResource(R.string.screen_files))
            if (!empty) {
                SearchField(
                    query,
                    { query = it },
                    stringResource(R.string.search_files),
                    Modifier.padding(top = 10.dp),
                )
            }
            Row(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeaderButton(stringResource(R.string.add_file), Modifier.weight(1f), onImport)
                HeaderButton(stringResource(R.string.create_folder), Modifier.weight(1f)) { creating = true }
            }
        },
        bottomBar = { MainTabs(MainTab.FILES, onTab) },
    ) {
        if (documents == null) return@PanelScreen
        val foundFolders = folders.filter { matchesSearch(it.name, query) }
        val foundDocuments = entries.filter { library.matches(it, query) }
        when {
            empty -> Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.files_empty),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(R.string.files_empty_text),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            searching && foundFolders.isEmpty() && foundDocuments.isEmpty() -> NotFound(query) { query = "" }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            ) {
                if (foundFolders.isNotEmpty()) {
                    item {
                        SectionTitle(
                            stringResource(R.string.folders),
                            stringResource(R.string.all_folders_link),
                            onAllFolders.takeUnless { searching },
                        )
                    }
                    items(
                        if (searching) foundFolders else foundFolders.take(RECENT),
                        key = { "folder-${it.id}" },
                    ) { folder ->
                        FolderRow(folder, library.entriesIn(folder.id).size) { onOpenFolder(folder) }
                    }
                }
                if (foundDocuments.isNotEmpty()) {
                    item {
                        SectionTitle(
                            stringResource(R.string.documents),
                            stringResource(R.string.all_documents_link),
                            onAllDocuments.takeUnless { searching },
                        )
                    }
                    items(
                        if (searching) foundDocuments else foundDocuments.take(RECENT),
                        key = { "entry-${it.id}" },
                    ) { entry ->
                        EntryRow(entry, library, onOpenDocument)
                    }
                }
            }
        }
    }

    if (creating) {
        NewFolderDialog(
            onCreate = {
                creating = false
                library.createFolder(it)
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun HeaderButton(text: String, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.tertiary,
        ),
        modifier = modifier.height(ButtonHeight),
    ) {
        Text(text, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SectionTitle(title: String, link: String, onLink: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        if (onLink != null) {
            TextButton(onClick = onLink) {
                Text(link, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

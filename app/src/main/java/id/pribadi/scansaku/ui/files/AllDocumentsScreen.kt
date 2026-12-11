package id.pribadi.scansaku.ui.files

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.matchesSearch
import id.pribadi.scansaku.ui.common.DocumentRow
import id.pribadi.scansaku.ui.common.NotFound
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.SearchField
import id.pribadi.scansaku.ui.common.SheetDivider
import id.pribadi.scansaku.ui.home.HomeViewModel

@Composable
fun AllDocumentsScreen(library: HomeViewModel, onBack: () -> Unit, onOpen: (Document) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    PanelScreen(
        header = {
            BackHeader(stringResource(R.string.all_documents), onBack)
            SearchField(query, { query = it }, stringResource(R.string.search_documents))
        },
    ) {
        val found = library.documents.orEmpty().filter { matchesSearch(it.name, query) }
        if (found.isEmpty() && query.isNotBlank()) {
            NotFound(query) { query = "" }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp)) {
                items(found, key = { it.id }) { document ->
                    DocumentRow(document, library, { onOpen(document) })
                    SheetDivider()
                }
            }
        }
    }
}

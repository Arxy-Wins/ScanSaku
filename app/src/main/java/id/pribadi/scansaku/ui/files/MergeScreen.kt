package id.pribadi.scansaku.ui.files

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.ui.common.DocumentRow
import id.pribadi.scansaku.ui.common.ImportingDialog
import id.pribadi.scansaku.ui.common.MessageDialog
import id.pribadi.scansaku.ui.common.NameDialog
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SheetDivider
import id.pribadi.scansaku.ui.home.HomeViewModel

/** Pick documents in the order they should appear, then name the new one. */
@Composable
fun MergeScreen(library: HomeViewModel, firstId: String, onBack: () -> Unit, onMerged: (Document) -> Unit) {
    var picked by rememberSaveable { mutableStateOf(listOf(firstId).toCollection(ArrayList())) }
    var naming by rememberSaveable { mutableStateOf(false) }
    val documents = library.documents.orEmpty()
    // A document deleted in the meantime drops out.
    val chosen = picked.mapNotNull { id -> documents.find { it.id == id } }
    // An error left over from another screen is not about merging.
    LaunchedEffect(Unit) { library.clearError() }

    PanelScreen(
        header = {
            BackHeader(stringResource(R.string.merge_title), onBack)
            Text(
                stringResource(R.string.merge_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        },
        bottomBar = {
            Surface {
                Column(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PrimaryButton(
                        if (chosen.size < 2) stringResource(R.string.merge_pick_more)
                        else stringResource(R.string.merge_button, chosen.size),
                        { naming = true },
                        Modifier.fillMaxWidth(),
                        enabled = chosen.size >= 2 && !library.merging,
                    )
                }
            }
        },
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp, 8.dp)) {
            items(documents, key = { it.id }) { document ->
                val position = chosen.indexOfFirst { it.id == document.id }
                fun toggle() {
                    picked = ArrayList(if (document.id in picked) picked - document.id else picked + document.id)
                }
                DocumentRow(document, library, ::toggle) { Number(position + 1) }
                SheetDivider()
            }
        }
    }

    if (naming && chosen.size >= 2) {
        NameDialog(
            title = stringResource(R.string.merge_title),
            label = stringResource(R.string.document_name),
            confirm = stringResource(R.string.merge_confirm),
            initial = stringResource(R.string.merge_name_default, chosen.first().name),
            note = stringResource(R.string.merge_note, chosen.sumOf { it.pages.size }),
            onConfirm = {
                naming = false
                library.merge(chosen.map { document -> document.id }, it, onMerged)
            },
            onDismiss = { naming = false },
        )
    }
    if (library.merging) ImportingDialog(stringResource(R.string.merging))
    library.error?.let { MessageDialog(stringResource(it)) { library.clearError() } }
}

/** The place in the new document, or an empty circle for one that is not picked. */
@Composable
private fun Number(place: Int) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .padding(8.dp)
            .size(32.dp)
            .background(if (place > 0) colors.primary else colors.surface, CircleShape)
            .border(2.dp, if (place > 0) colors.primary else colors.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (place > 0) Text("$place", color = colors.onPrimary, fontWeight = FontWeight.Bold)
    }
}

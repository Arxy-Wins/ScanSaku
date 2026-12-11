package id.pribadi.scansaku.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SecondaryButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.matchesSearch
import id.pribadi.scansaku.ui.common.DocumentRow
import id.pribadi.scansaku.ui.common.NotFound
import id.pribadi.scansaku.ui.common.SearchField
import id.pribadi.scansaku.ui.ScanViewModel
import id.pribadi.scansaku.ui.common.ConfirmDialog
import id.pribadi.scansaku.ui.common.MainTab
import id.pribadi.scansaku.ui.common.MainTabs

@Composable
fun HomeScreen(
    scan: ScanViewModel,
    library: HomeViewModel,
    onScan: () -> Unit,
    onResume: () -> Unit,
    onOpen: (Document) -> Unit,
    onTab: (MainTab) -> Unit,
    onImport: () -> Unit,
) {
    var askResume by rememberSaveable { mutableStateOf(true) }
    if (askResume && scan.pageCount > 0) {
        ConfirmDialog(
            title = stringResource(R.string.resume_title),
            text = stringResource(R.string.resume_text, scan.photoCount),
            confirmLabel = stringResource(R.string.resume),
            dismissLabel = stringResource(R.string.discard),
            onConfirm = {
                askResume = false
                onResume()
            },
            onDismiss = { scan.discard() },
            // Tapping outside keeps the photos.
            onCancel = { askResume = false },
            destructive = false,
        )
    }

    // With unsaved photos left, "Scan" asks about them instead of mixing them in.
    val startScan = { if (scan.pageCount > 0) askResume = true else onScan() }

    val documents = library.documents
    var query by rememberSaveable { mutableStateOf("") }
    PanelScreen(
        header = {
            if (!documents.isNullOrEmpty()) {
                SearchField(
                    query,
                    { query = it },
                    stringResource(R.string.search_documents),
                    Modifier.padding(top = 12.dp),
                )
            }
        },
        bottomBar = { MainTabs(MainTab.HOME, onTab) },
    ) {
        when {
            documents == null -> Unit
            documents.isEmpty() -> Empty(
                onScan = startScan,
                onImport = { if (scan.pageCount > 0) askResume = true else onImport() },
            )
            else -> {
                val found = documents.filter { matchesSearch(it.name, query) }
                if (found.isEmpty()) NotFound(query) { query = "" } else LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 80.dp),
                ) {
                    if (query.isBlank()) {
                        item {
                            Text(
                                stringResource(R.string.recent),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    items(found, key = { it.id }) { document ->
                        DocumentRow(document, library, { onOpen(document) })
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                Button(
                    onClick = startScan,
                    shape = RoundedCornerShape(18.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .height(52.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.scan), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun Empty(onScan: () -> Unit, onImport: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 36.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Image(painterResource(R.drawable.illustration_empty), null, Modifier.height(140.dp))
        Text(
            stringResource(R.string.home_empty),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.home_empty_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        PrimaryButton(stringResource(R.string.scan_first), onScan, Modifier.fillMaxWidth())
        SecondaryButton(stringResource(R.string.import_file), onImport, Modifier.fillMaxWidth())
    }
}

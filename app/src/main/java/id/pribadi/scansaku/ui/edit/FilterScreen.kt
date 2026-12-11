package id.pribadi.scansaku.ui.edit

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.PageFilter
import java.io.File

private val PageFilter.label: Int
    get() = when (this) {
        PageFilter.ORIGINAL -> R.string.filter_original
        PageFilter.BRIGHT -> R.string.filter_bright
        PageFilter.GRAY -> R.string.filter_gray
        PageFilter.BLACK_WHITE -> R.string.filter_black_white
    }

@Composable
fun FilterScreen(
    page: Page,
    pageCount: Int,
    fileOf: (String) -> File,
    isNewScan: Boolean,
    onApply: (filter: PageFilter, toAll: Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(page.filter) }
    var showingBefore by remember { mutableStateOf(false) }

    ToolFrame(
        title = stringResource(R.string.filter),
        hint = null,
        changed = selected != page.filter,
        onClose = onClose,
    ) {
        ToolPreview(
            page.copy(filter = selected),
            fileOf,
            Modifier.weight(1f),
            before = page,
            showingBefore = showingBefore,
        )
        CompareButton(showingBefore, { showingBefore = it })

        Row(Modifier.horizontalScroll(rememberScrollState())) {
            PageFilter.entries.forEach { filter ->
                TextButton(onClick = { selected = filter }) {
                    Text(
                        stringResource(filter.label),
                        // This screen is dark in both themes, so the light theme's blue would be too dim.
                        color = if (filter == selected) Color(0xFF8AB4FF) else Color.White,
                        fontWeight = if (filter == selected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A new scan talks about photos, a saved document about pages.
            val onlyThis = if (pageCount == 1 || !isNewScan) R.string.use else R.string.apply_this_photo
            Button(onClick = { onApply(selected, false) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(onlyThis))
            }
            if (pageCount > 1) {
                OutlinedButton(onClick = { onApply(selected, true) }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (isNewScan) stringResource(R.string.apply_all_photos, pageCount)
                        else stringResource(R.string.apply_all_pages),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

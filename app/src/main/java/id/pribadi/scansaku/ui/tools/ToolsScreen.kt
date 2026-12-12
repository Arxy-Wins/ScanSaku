package id.pribadi.scansaku.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ui.common.MainTab
import id.pribadi.scansaku.ui.common.MainTabs
import id.pribadi.scansaku.ui.common.NotFound
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.ScreenTitle
import id.pribadi.scansaku.ui.common.SearchField

/**
 * The Alat tab: a search box and the tools in six groups. A tool opens only when [onOpen] knows it;
 * the others stay disabled until they are built.
 */
@Composable
fun ToolsScreen(onTab: (MainTab) -> Unit, available: Set<Tool> = emptySet(), onOpen: (Tool) -> Unit = {}) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val shown = filterTools(query) { context.getString(it.label) }
    PanelScreen(
        header = {
            ScreenTitle(stringResource(R.string.tab_tools))
            SearchField(query, { query = it }, stringResource(R.string.search_tools), Modifier.padding(top = 12.dp))
        },
        bottomBar = { MainTabs(MainTab.TOOLS, onTab) },
    ) {
        if (shown.isEmpty()) {
            NotFound(query, R.string.tools_not_found_text) { query = "" }
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)) {
                shown.forEach { (group, tools) ->
                    item(key = group.name) {
                        Text(
                            stringResource(group.title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                        )
                    }
                    items(tools.chunked(2), key = { row -> group.name + row.first().name }) { row ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { tool -> Tile(tool, tool in available, { onOpen(tool) }, Modifier.weight(1f)) }
                            if (row.size == 1) Box(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(tool: Tool, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier
            .heightIn(min = 72.dp)
            .background(colors.surface, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            stringResource(tool.label),
            fontWeight = FontWeight.Bold,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
        )
    }
}

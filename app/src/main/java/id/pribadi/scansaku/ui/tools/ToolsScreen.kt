package id.pribadi.scansaku.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Settings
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
    val settings = remember { Settings(context) }
    val recent = remember { recentFrom(settings.recentTools).filter { it in available } }
    // The tool opened now goes to the top of the list for next time.
    val open: (Tool) -> Unit = { tool ->
        // Saved now, shown next time this screen is built. Changing the list here would shift the tiles
        // while the tool's screen is still sliding in over them.
        settings.recentTools = pushRecent(recentFrom(settings.recentTools), tool).joinToString(",") { it.name }
        onOpen(tool)
    }
    // Four tiles in a row on a tablet, two on a phone.
    val columns = if (LocalConfiguration.current.screenWidthDp >= TABLET_DP) 4 else 2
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
                if (query.isBlank() && recent.isNotEmpty()) {
                    item(key = "recent") {
                        Text(
                            stringResource(R.string.recent_tools),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).semantics { heading() },
                        )
                        recent.chunked(columns).forEach { TileRow(it, columns, available, open) }
                    }
                }
                shown.forEach { (group, tools) ->
                    item(key = group.name) {
                        Text(
                            stringResource(group.title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).semantics { heading() },
                        )
                    }
                    items(tools.chunked(columns), key = { row -> group.name + row.first().name }) { row -> TileRow(row, columns, available, open) }
                }
            }
        }
    }
}

@Composable
private fun TileRow(row: List<Tool>, columns: Int, available: Set<Tool>, onOpen: (Tool) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        row.forEach { tool -> Tile(tool, tool in available, { onOpen(tool) }, Modifier.weight(1f)) }
        repeat(columns - row.size) { Box(Modifier.weight(1f)) }
    }
}

@Composable
private fun Tile(tool: Tool, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxHeight()
            .heightIn(min = 86.dp)
            .clip(shape)
            .background(colors.surface, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        ToolIllustration(tool, 76.dp, alpha = if (enabled) 1f else 0.4f, letters = false)
        Text(
            stringResource(tool.label),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
        )
        Text(
            stringResource(subtitleOf(tool)),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

/** From this screen width (dp) the Alat tab shows four tiles in a row. */
private const val TABLET_DP = 600

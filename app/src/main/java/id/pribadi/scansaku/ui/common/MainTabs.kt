package id.pribadi.scansaku.ui.common

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R

enum class MainTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    HOME(R.string.tab_home, R.drawable.ic_home),
    FILES(R.string.screen_files, R.drawable.ic_folder),
    TOOLS(R.string.tab_tools, R.drawable.ic_tools),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}

/** The bottom menu, in the short variant so more of the screen is left for content. */
@Composable
fun MainTabs(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(color = colors.outlineVariant)
        ShortNavigationBar(containerColor = colors.surface) {
            MainTab.entries.forEach { tab ->
                ShortNavigationBarItem(
                    selected = tab == selected,
                    onClick = { if (tab != selected) onSelect(tab) },
                    icon = { Icon(painterResource(tab.icon), null, Modifier.size(20.dp)) },
                    label = { Text(stringResource(tab.label)) },
                    colors = ShortNavigationBarItemDefaults.colors().copy(
                        selectedIconColor = colors.onSecondaryContainer,
                        selectedTextColorTopIconPosition = colors.onSecondaryContainer,
                        selectedIndicatorColor = colors.secondaryContainer,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

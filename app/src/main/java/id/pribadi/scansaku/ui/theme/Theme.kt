package id.pribadi.scansaku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colors come from the design canvas and the table in specs/001-doc-scanner/contracts/ui.md.
// background: the tinted header. surface: the white panel, dialogs, and sheets.
// tertiary: blue text on light fills. secondaryContainer: the pill behind the active tab.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8F0FE),
    onPrimaryContainer = Color(0xFF1D4ED8),
    secondaryContainer = Color(0xFFDBE7FD),
    onSecondaryContainer = Color(0xFF1D4ED8),
    tertiary = Color(0xFF1D4ED8),
    background = Color(0xFFE8F0FE),
    onBackground = Color(0xFF141414),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141414),
    onSurfaceVariant = Color(0xFF556075),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFE8F0FE),
    outline = Color(0xFFC9D1E0),
    outlineVariant = Color(0xFFE1E8F5),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFFB42318),
    inverseSurface = Color(0xFF1E2533),
    inverseOnSurface = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFF9EC1FF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = Color(0xFF06204D),
    primaryContainer = Color(0xFF26385C),
    onPrimaryContainer = Color(0xFF8AB4FF),
    secondaryContainer = Color(0xFF26385C),
    onSecondaryContainer = Color(0xFF8AB4FF),
    tertiary = Color(0xFF8AB4FF),
    background = Color(0xFF0F1625),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF1B2436),
    onSurface = Color(0xFFE6EAF2),
    onSurfaceVariant = Color(0xFFA9B6CF),
    surfaceContainerLowest = Color(0xFF1B2436),
    surfaceContainerLow = Color(0xFF1B2436),
    surfaceContainer = Color(0xFF1B2436),
    surfaceContainerHigh = Color(0xFF1B2436),
    surfaceContainerHighest = Color(0xFF2C3850),
    outline = Color(0xFF3A4763),
    outlineVariant = Color(0xFF2C3850),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF561E19),
    errorContainer = Color(0xFF4A2326),
    onErrorContainer = Color(0xFFFFB4AB),
    inverseSurface = Color(0xFF3A4763),
    inverseOnSurface = Color(0xFFE6EAF2),
    inversePrimary = Color(0xFF9EC1FF),
)

/** The camera and photo screens are dark in both themes. */
object DarkScreen {
    val background = Color(0xFF10141C)
    val panel = Color(0xFF2A303C)
    val blue = Color(0xFF2563EB)
    val hint = Color(0xFFB8C0CF)
    val tool = Color(0xFFC3CBDA)
}

@Composable
fun ScanSakuTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content,
    )
}

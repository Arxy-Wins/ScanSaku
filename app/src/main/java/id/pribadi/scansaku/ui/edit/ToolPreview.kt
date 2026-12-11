package id.pribadi.scansaku.ui.edit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.ui.common.renderPage
import java.io.File

/**
 * The page in a tool screen. [before] is the page as it was when the tool opened, for tools
 * with a compare button.
 */
@Composable
fun ToolPreview(
    page: Page,
    fileOf: (String) -> File,
    modifier: Modifier = Modifier,
    before: Page? = null,
    showingBefore: Boolean = false,
) {
    val after = rememberRendered(page, fileOf)
    // Rendered ahead of time, so holding the compare button shows it at once.
    val original = before?.let { rememberRendered(it, fileOf) }
    val comparing = showingBefore && original != null
    val shown = if (comparing) original else after
    Box(modifier.fillMaxWidth()) {
        if (shown == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        } else {
            Image(
                shown.image,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            )
        }
        if (comparing) BeforeLabel(Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun BeforeLabel(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.before),
        color = Color.White,
        modifier = modifier
            .padding(8.dp)
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** A rendered page together with the settings it was rendered from. */
class Rendered(val page: Page, val image: ImageBitmap)

/** Renders in the background. The previous picture stays until the new one is ready. */
@Composable
fun rememberRendered(page: Page, fileOf: (String) -> File): Rendered? {
    val rendered by produceState<Rendered?>(null, page) {
        renderPage(page, fileOf, 1400)?.let { value = Rendered(page, it) }
    }
    return rendered
}

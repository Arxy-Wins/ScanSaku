package id.pribadi.scansaku.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.render.PageRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

// Rendering several large pages at once can run out of memory.
private val renderSlots = Semaphore(2)

/** Renders in the background, at most two pages at a time. Null if it cannot be done. */
internal suspend fun renderPage(page: Page, fileOf: (String) -> File, maxLongSide: Int): ImageBitmap? =
    renderSlots.withPermit {
        withContext(Dispatchers.Default) {
            try {
                PageRenderer.render(page, fileOf, maxLongSide).asImageBitmap()
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }

/** A page as it will look when exported, rendered in the background. */
@Composable
fun PageImage(
    page: Page,
    fileOf: (String) -> File,
    maxLongSide: Int,
    description: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val image by produceState<ImageBitmap?>(null, page, maxLongSide) {
        value = renderPage(page, fileOf, maxLongSide)
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val ready = image
        if (ready == null) {
            CircularProgressIndicator()
        } else {
            Image(ready, description, contentScale = contentScale)
        }
    }
}

package id.pribadi.scansaku.ui.edit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.detect.EdgeDetector
import id.pribadi.scansaku.detect.Quad
import id.pribadi.scansaku.render.ImageFiles
import id.pribadi.scansaku.ui.common.ButtonHeight
import id.pribadi.scansaku.ui.common.ButtonShape
import id.pribadi.scansaku.ui.corners.CornerEditor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Moves the crop corners of a page again, on its original photo. */
@Composable
fun CornersTool(
    page: Page,
    fileOf: (String) -> File,
    onApply: (Page) -> Unit,
    onClose: () -> Unit,
    /** True for a side of a card. */
    isCard: Boolean = false,
) {
    val side = page.sides.first()
    val photo = fileOf(side.fileName)
    var corners by remember { mutableStateOf(side.corners) }
    // Changing this makes the editor start over from the new corners.
    var version by remember { mutableIntStateOf(0) }
    var detecting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun detectAgain() {
        detecting = true
        scope.launch {
            corners = withContext(Dispatchers.IO) {
                try {
                    // The same size as when scanning, so the result matches.
                    val bitmap = ImageFiles.load(photo, 1000)
                    try {
                        EdgeDetector.detect(bitmap, isCard)
                    } finally {
                        bitmap.recycle()
                    }
                } catch (_: IOException) {
                    Quad.DEFAULT
                } catch (_: RuntimeException) {
                    Quad.DEFAULT
                }
            }
            version++
            detecting = false
        }
    }

    ToolFrame(
        title = stringResource(R.string.corners_tool_title),
        hint = stringResource(R.string.drag_blue),
        changed = corners != side.corners,
        onClose = onClose,
        onApply = { onApply(page.copy(sides = listOf(side.copy(corners = corners)))) },
        applyEnabled = !detecting,
    ) {
        Box(Modifier.weight(1f)) {
            key(version) {
                CornerEditor(
                    page = page.copy(sides = listOf(side.copy(corners = corners))),
                    photoFile = photo,
                    onDragging = {},
                    onChange = { corners = it },
                )
            }
        }
        OutlinedButton(
            onClick = ::detectAgain,
            enabled = !detecting,
            shape = ButtonShape,
            border = BorderStroke(2.dp, Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .height(ButtonHeight),
        ) {
            Text(stringResource(R.string.detect_again), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

package id.pribadi.scansaku.ui.share

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.render.PageRenderer
import id.pribadi.scansaku.render.Watermark
import id.pribadi.scansaku.ui.common.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val LONGEST_TEXT = 60
private const val PREVIEW_SIZE = 640

/** The row in the share sheet that shows the watermark and opens its editor. */
@Composable
fun WatermarkRow(text: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val chosen = text.isNotBlank()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (chosen) colors.primaryContainer else colors.surface)
            .border(1.dp, if (chosen) colors.primary else colors.outline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.watermark), fontWeight = FontWeight.Bold)
            Text(
                text.ifBlank { stringResource(R.string.watermark_none) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (chosen) colors.tertiary else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
    }
}

/** Type the words and see them on the first page. [onDone] gets "" for no watermark. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatermarkEditor(
    page: Page,
    fileOf: (String) -> File,
    current: String,
    onDone: (String) -> Unit,
    /** Leaves without changing anything. */
    onClose: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(current) }
    val plain by produceState<Bitmap?>(null, page) {
        value = withContext(Dispatchers.Default) {
            try {
                PageRenderer.render(page, fileOf, PREVIEW_SIZE)
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
    }
    val preview = remember(plain, text) {
        plain?.let {
            val copy = it.copy(Bitmap.Config.ARGB_8888, true)
            (if (text.isBlank()) copy else Watermark.draw(copy, text.trim())).asImageBitmap()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_close_dark), stringResource(R.string.close), tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                stringResource(R.string.watermark),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp),
            contentAlignment = Alignment.Center,
        ) {
            preview?.let { Image(it, stringResource(R.string.watermark_preview), Modifier.fillMaxSize()) }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(LONGEST_TEXT) },
            label = { Text(stringResource(R.string.watermark_text)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.watermark_verify, R.string.watermark_job, R.string.watermark_copy).forEach {
                val suggestion = stringResource(it)
                SuggestionChip(onClick = { text = suggestion }, label = { Text(suggestion) })
            }
        }
        PrimaryButton(
            stringResource(R.string.watermark_apply),
            { onDone(text.trim()) },
            Modifier.fillMaxWidth(),
            enabled = text.isNotBlank(),
        )
        TextButton(onClick = { onDone("") }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.watermark_remove), color = MaterialTheme.colorScheme.error)
        }
    }
}

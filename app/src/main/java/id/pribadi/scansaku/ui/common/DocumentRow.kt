package id.pribadi.scansaku.ui.common

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.ui.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.DateFormat
import java.util.Date

/** One document in a list. [trailing] is the three dots menu unless something else is given. */
@Composable
fun DocumentRow(
    document: Document,
    library: HomeViewModel,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = { LibraryDocumentMenu(document, library) },
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(document, library)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Text(
                document.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val count = pluralStringResource(R.plurals.page_count, document.pages.size, document.pages.size)
            val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(document.updatedAt))
            Text(
                "$count · $date",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
private fun LibraryDocumentMenu(document: Document, library: HomeViewModel) {
    DocumentMenu(
        document = document,
        moves = library.movesFor(document.id),
        onRename = { library.rename(document.id, it) },
        onDelete = { library.delete(document.id) },
        onMerge = library.mergeAction(document.id),
    )
}

fun HomeViewModel.mergeAction(documentId: String): (() -> Unit)? =
    if (documents.orEmpty().size < 2) null else ({ mergeRequest = documentId })

fun HomeViewModel.movesFor(documentId: String) = FolderMoves(
    folders = folders,
    onMove = { moveToFolder(setOf(documentId), it) },
    onNewFolder = { createFolder(it, moveDocument = documentId) },
    onRemove = { removeFromFolder(setOf(documentId)) },
)

@Composable
private fun Thumbnail(document: Document, library: HomeViewModel) {
    val page = document.pages.first()
    val image by produceState<ImageBitmap?>(null, document.id, page) {
        value = withContext(Dispatchers.Default) {
            try {
                library.thumbnails.get(document.id, page, library.fileOf(document.id)).asImageBitmap()
            } catch (_: IOException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
    }
    // Two sheets peeking out behind the first page.
    Box(Modifier.size(width = 52.dp, height = 60.dp)) {
        val sheet = Modifier.size(width = 42.dp, height = 54.dp)
        val shape = RoundedCornerShape(6.dp)
        Box(sheet.offset(x = 10.dp).background(Color(0xFFC7D9FB), shape))
        Box(sheet.offset(x = 5.dp, y = 3.dp).background(Color(0xFF9DBBF5), shape))
        val front = sheet
            .offset(y = 6.dp)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, MaterialTheme.colorScheme.primary, shape)
        Box(front) {
            image?.let {
                Image(
                    it,
                    null,
                    Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

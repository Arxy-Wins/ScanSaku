package id.pribadi.scansaku.ui.common

import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.FileItem
import id.pribadi.scansaku.data.mimeOfExtension
import id.pribadi.scansaku.export.ExportDelivery
import id.pribadi.scansaku.export.ExportFile
import id.pribadi.scansaku.export.ShareTargets
import id.pribadi.scansaku.ui.home.HomeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The file type in a small outlined box (DOCX, PDF, ...), minimum 11 sp. */
@Composable
fun FileTypeBadge(extension: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.tertiary
    Box(
        modifier
            .size(width = 44.dp, height = 52.dp)
            .border(2.dp, color, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            extension.uppercase().take(4),
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(bottom = 7.dp),
        )
    }
}

/** One file of a tool in a list: badge, name, "CSV · 4 KB · Hari ini", and the three dots menu. */
@Composable
fun FileItemRow(item: FileItem, library: HomeViewModel, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    val size = remember(item.id, item.updatedAt) {
        runCatching { Formatter.formatShortFileSize(context, library.contentOf(item.id).length()) }.getOrDefault("")
    }
    val date = dayLabel(context, item.updatedAt)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileTypeBadge(item.extension)
        Column(
            Modifier
                .weight(1f)
                .padding(start = 14.dp),
        ) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(item.extension.uppercase(), size, date).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FileItemMenu(item, library)
    }
}

private fun exportFileOf(library: HomeViewModel, item: FileItem) = ExportFile(item.fileName) { out ->
    library.contentOf(item.id).inputStream().use { it.copyTo(out) }
}

/** Makes a temporary copy another app may read and starts [action] with it; says so when that fails. */
private fun deliverItem(
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    library: HomeViewModel,
    item: FileItem,
    action: (List<android.net.Uri>) -> Intent,
) {
    scope.launch {
        try {
            val uris = withContext(Dispatchers.IO) { ExportDelivery(context).createShareFiles(listOf(exportFileOf(library, item))) }
            context.startActivity(action(uris))
        } catch (_: IOException) {
            Toast.makeText(context, R.string.convert_no_save, Toast.LENGTH_SHORT).show()
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_app_for_file, Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openWithApp(context: Context, scope: kotlinx.coroutines.CoroutineScope, library: HomeViewModel, item: FileItem) =
    deliverItem(context, scope, library, item) { uris ->
        Intent(Intent.ACTION_VIEW).setDataAndType(uris.first(), mimeOfExtension(item.extension))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

/** One row of the File tab or of a folder: a document opens in the app, a file in another app. */
@Composable
fun EntryRow(entry: id.pribadi.scansaku.data.LibraryEntry, library: HomeViewModel, onOpenDocument: (id.pribadi.scansaku.data.Document) -> Unit) {
    when (entry) {
        is id.pribadi.scansaku.data.LibraryEntry.OfDocument -> DocumentRow(entry.document, library, { onOpenDocument(entry.document) })
        is id.pribadi.scansaku.data.LibraryEntry.OfFile -> {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            FileItemRow(entry.item, library) { openWithApp(context, scope, library, entry.item) }
        }
    }
    SheetDivider()
}

/** "Hari ini", "Kemarin", or the date. */
fun dayLabel(context: Context, time: Long): String = when {
    DateUtils.isToday(time) -> context.getString(R.string.today)
    DateUtils.isToday(time + DateUtils.DAY_IN_MILLIS) -> context.getString(R.string.yesterday)
    else -> DateUtils.formatDateTime(context, time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
}

/** Open with another app, share, save to Download, rename, move to a folder, delete (FR-059). */
@Composable
fun FileItemMenu(item: FileItem, library: HomeViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val mime = mimeOfExtension(item.extension)

    fun exportFile() = exportFileOf(library, item)
    fun deliver(action: (List<android.net.Uri>) -> Intent) = deliverItem(context, scope, library, item, action)

    IconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.ic_more), stringResource(R.string.options, item.fileName))
    }
    if (open) {
        OptionsSheet(item.fileName, { open = false }) {
            SheetRow(stringResource(R.string.open_with_app)) {
                open = false
                openWithApp(context, scope, library, item)
            }
            SheetDivider()
            SheetRow(stringResource(R.string.share)) {
                open = false
                deliver { uris -> ShareTargets.intent(uris, mime, null) }
            }
            SheetDivider()
            SheetRow(stringResource(R.string.save_to_download)) {
                open = false
                scope.launch {
                    val message = try {
                        withContext(Dispatchers.IO) { ExportDelivery(context).saveToDownloads(listOf(exportFile()), mime) }
                        R.string.file_saved_download
                    } catch (_: IOException) {
                        R.string.convert_no_save
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            }
            SheetDivider()
            SheetRow(stringResource(R.string.rename)) {
                open = false
                renaming = true
            }
            SheetDivider()
            SheetRow(stringResource(R.string.move_to_folder)) {
                open = false
                moving = true
            }
            SheetDivider()
            SheetRow(stringResource(R.string.delete_file), MaterialTheme.colorScheme.error) {
                open = false
                deleting = true
            }
        }
    }
    if (moving) {
        OptionsSheet(stringResource(R.string.move_to_folder), { moving = false }) {
            library.folders.forEach { folder ->
                val here = folder.id == item.folderId
                SheetRow(
                    if (here) "${folder.name}  ✓" else folder.name,
                    if (here) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                ) {
                    moving = false
                    if (!here) library.moveItem(item.id, folder.id)
                }
                SheetDivider()
            }
            SheetRow(stringResource(R.string.add_new_folder), MaterialTheme.colorScheme.tertiary) {
                moving = false
                creating = true
            }
            if (library.folders.any { it.id == item.folderId }) {
                SecondaryButton(
                    stringResource(R.string.remove_from_folder),
                    {
                        moving = false
                        library.moveItem(item.id, null)
                    },
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }
    if (renaming) {
        NameDialog(
            title = stringResource(R.string.rename),
            label = stringResource(R.string.file_name),
            confirm = stringResource(R.string.save_name),
            initial = item.name,
            onConfirm = {
                renaming = false
                library.renameItem(item.id, it)
            },
            onDismiss = { renaming = false },
        )
    }
    if (creating) {
        NewFolderDialog(
            onCreate = {
                creating = false
                library.createFolderFor(item.id, it)
            },
            onDismiss = { creating = false },
        )
    }
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.delete_file_title, item.fileName),
            text = stringResource(R.string.delete_file_text),
            confirmLabel = stringResource(R.string.delete_file),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                deleting = false
                library.deleteItem(item.id)
            },
            onDismiss = { deleting = false },
        )
    }
}

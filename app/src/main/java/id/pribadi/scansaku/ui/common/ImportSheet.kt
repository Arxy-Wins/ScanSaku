package id.pribadi.scansaku.ui.common

import androidx.annotation.StringRes
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R

/** "Tambah file": where to add files from. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheet(
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onStorage: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            fun choose(action: () -> Unit) {
                onDismiss()
                action()
            }
            Text(
                stringResource(R.string.add_file),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Choice(R.drawable.ic_camera, R.string.add_scan, R.string.import_camera_text) {
                choose(onCamera)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Choice(R.drawable.ic_gallery, R.string.add_gallery, R.string.import_gallery_text) {
                choose(onGallery)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Choice(R.drawable.ic_import, R.string.add_storage, R.string.import_storage_text) {
                choose(onStorage)
            }
        }
    }
}

@Composable
private fun Choice(@DrawableRes icon: Int, @StringRes title: Int, @StringRes text: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.tertiary)
        }
        Column {
            Text(stringResource(title), fontWeight = FontWeight.Bold)
            Text(
                stringResource(text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shown while importing. It cannot be closed. */
@Composable
fun ImportingDialog(text: String) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {},
        icon = { CircularProgressIndicator() },
        text = { Text(text) },
    )
}

@Composable
fun MessageDialog(text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        text = { Text(text) },
    )
}

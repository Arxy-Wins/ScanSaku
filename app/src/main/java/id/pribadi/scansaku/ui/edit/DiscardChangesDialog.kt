package id.pribadi.scansaku.ui.edit

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ui.common.ConfirmDialog

@Composable
fun DiscardChangesDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.discard_changes_title),
        text = stringResource(R.string.discard_changes_text),
        confirmLabel = stringResource(R.string.discard),
        dismissLabel = stringResource(R.string.keep_editing),
        onConfirm = onDiscard,
        onDismiss = onKeep,
    )
}

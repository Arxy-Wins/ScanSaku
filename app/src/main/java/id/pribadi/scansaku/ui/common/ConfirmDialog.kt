package id.pribadi.scansaku.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    /** Called when tapped outside. Defaults to the dismiss button's action. */
    onCancel: () -> Unit = onDismiss,
    /** True when confirming throws something away: the button turns red. */
    destructive: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors =
                    if (destructive) ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
                    else ButtonDefaults.buttonColors(),
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = colors.tertiary, fontWeight = FontWeight.Bold)
            }
        },
    )
}

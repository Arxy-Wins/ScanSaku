package id.pribadi.scansaku.ui.text

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ocr.KtpFields
import id.pribadi.scansaku.ui.common.OptionsSheet

/** "Data kartu": NIK, Nama and Alamat read from the card, each with a copy button; the copy is marked sensitive (`security.md` rule 12). */
@Composable
fun CardDataSheet(fields: KtpFields, onDismiss: () -> Unit) {
    val context = LocalContext.current
    OptionsSheet(stringResource(R.string.card_data), onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(stringResource(R.string.card_nik), fields.nik, context)
            Field(stringResource(R.string.card_name), fields.name, context)
            Field(stringResource(R.string.card_address), fields.address, context)
            Text(stringResource(R.string.card_check), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Field(label: String, value: String?, context: Context) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value ?: stringResource(R.string.card_unreadable), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 2.dp))
        }
        if (value != null) {
            TextButton({ copySensitive(context, label, value) }) { Text(stringResource(R.string.text_copy)) }
        }
    }
}

private fun copySensitive(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, value)
    // Keeps the value out of the clipboard preview on Android 13 and later.
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    clipboard.setPrimaryClip(clip)
}

package id.pribadi.scansaku.ui.tools

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.sign.SignProblem
import id.pribadi.scansaku.sign.SigningViewModel
import id.pribadi.scansaku.ui.common.ConfirmDialog
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SecondaryButton
import java.util.Date

private fun date(context: android.content.Context, value: Date): String = DateFormat.getMediumDateFormat(context).format(value)

/** The title and help for each reason a certificate or signing failed (FR-087), and the button that follows from it. */
@Composable
fun ProblemNotice(problem: SignProblem, onPickFile: () -> Unit) {
    val context = LocalContext.current
    val (title, text) = when (problem) {
        SignProblem.WRONG_PASSWORD -> R.string.err_cert_password to null
        SignProblem.NO_SCREEN_LOCK -> R.string.err_no_lock_title to R.string.err_no_lock_text
        SignProblem.KEY_INVALID -> R.string.err_key_invalid_title to R.string.err_key_invalid_text
        SignProblem.UNSUPPORTED_KEY -> R.string.err_unsupported_title to R.string.err_unsupported_text
        SignProblem.EXPIRED -> R.string.err_expired_title to R.string.cert_expired_text
        SignProblem.NO_PRIVATE_KEY -> R.string.err_no_key_title to null
        SignProblem.CONFIRM_EXPIRED -> R.string.err_confirm_expired to null
        SignProblem.UNREADABLE -> R.string.err_cert_unreadable to null
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(title), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
        text?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
        when (problem) {
            SignProblem.NO_SCREEN_LOCK -> SecondaryButton(stringResource(R.string.open_settings), {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }, Modifier.fillMaxWidth())
            SignProblem.KEY_INVALID -> SecondaryButton(stringResource(R.string.cert_import_again), onPickFile, Modifier.fillMaxWidth())
            SignProblem.UNSUPPORTED_KEY, SignProblem.NO_PRIVATE_KEY, SignProblem.UNREADABLE ->
                SecondaryButton(stringResource(R.string.cert_pick_other), onPickFile, Modifier.fillMaxWidth())
            else -> Unit
        }
    }
}

/** Asks for the certificate password. It is handed over as characters that are wiped after the import (FR-086). */
@Composable
fun PasswordDialog(signing: SigningViewModel) {
    val file = signing.picked ?: return
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!signing.importing) signing.cancelImport() },
        title = { Text(stringResource(R.string.cert_password_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(file.name + " · " + android.text.format.Formatter.formatShortFileSize(context, file.size), fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    password, { password = it },
                    label = { Text(stringResource(R.string.cert_password_label)) },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                    trailingIcon = {
                        TextButton({ visible = !visible }) {
                            Text(stringResource(if (visible) R.string.cert_hide_password else R.string.cert_show_password))
                        }
                    },
                    isError = signing.problem == SignProblem.WRONG_PASSWORD,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.cert_password_note), style = MaterialTheme.typography.bodySmall)
                signing.problem?.let { problem -> ProblemNotice(problem) { signing.cancelImport() } }
            }
        },
        confirmButton = {
            TextButton({ signing.import(password.toCharArray()); password = "" }, enabled = !signing.importing && password.isNotEmpty()) {
                Text(stringResource(R.string.cert_import))
            }
        },
        dismissButton = { TextButton({ signing.cancelImport() }, enabled = !signing.importing) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * The active certificate, its actions, and the trusted publishers (FR-088, FR-094). Used by the tool
 * and by the Settings row, so both show the same thing.
 */
@Composable
fun SigningManagement(signing: SigningViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) signing.pickCertificate(uri) }
    val publisherPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) signing.pickPublisher(uri) }
    val pickCertificate = { certPicker.launch(arrayOf("application/x-pkcs12", "application/octet-stream", "*/*")) }
    var deleting by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<String?>(null) }
    val certificate = signing.certificate
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (certificate == null) {
            Text(stringResource(R.string.sign_digital_intro))
            Text(stringResource(R.string.cert_import_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.cert_import_text))
            Text(stringResource(R.string.cert_source_note), style = MaterialTheme.typography.bodySmall)
            PrimaryButton(stringResource(R.string.cert_pick_file), pickCertificate, Modifier.fillMaxWidth())
        } else {
            Text(certificate.owner, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.cert_issuer, certificate.issuer))
            Text(stringResource(R.string.cert_valid_until, date(context, certificate.validUntil)))
            if (certificate.expired) {
                Text(stringResource(R.string.cert_expired_badge), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.cert_expired_text), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(stringResource(R.string.cert_replace), pickCertificate, Modifier.weight(1f))
                SecondaryButton(stringResource(R.string.cert_delete), { deleting = true }, Modifier.weight(1f))
            }
        }
        signing.problem?.let { if (signing.picked == null) ProblemNotice(it, pickCertificate) }
        Text(stringResource(R.string.publishers_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text(stringResource(R.string.publishers_note), style = MaterialTheme.typography.bodySmall)
        signing.publisherList.forEach { entry ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.name, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.cert_valid_until, date(context, entry.validUntil)), style = MaterialTheme.typography.bodySmall)
                }
                TextButton({ removing = entry.fingerprint }) { Text(stringResource(R.string.delete)) }
            }
        }
        if (signing.publisherProblem) Text(stringResource(R.string.publisher_unreadable), color = MaterialTheme.colorScheme.error)
        SecondaryButton(stringResource(R.string.publishers_add), { publisherPicker.launch(arrayOf("application/x-x509-ca-cert", "application/pkix-cert", "*/*")) }, Modifier.fillMaxWidth())
    }
    PasswordDialog(signing)
    if (deleting) {
        ConfirmDialog(
            title = stringResource(R.string.cert_delete_title),
            text = stringResource(R.string.cert_delete_text),
            confirmLabel = stringResource(R.string.cert_delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { deleting = false; signing.deleteCertificate() },
            onDismiss = { deleting = false },
        )
    }
    removing?.let { fingerprint ->
        ConfirmDialog(
            title = stringResource(R.string.publisher_remove_title),
            text = stringResource(R.string.publisher_remove_text),
            confirmLabel = stringResource(R.string.delete),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { removing = null; signing.removePublisher(fingerprint) },
            onDismiss = { removing = null },
        )
    }
    signing.candidate?.let { entry ->
        ConfirmDialog(
            title = stringResource(R.string.publisher_confirm_title),
            text = stringResource(R.string.publisher_confirm_text, entry.name, date(context, entry.validUntil), entry.fingerprint),
            confirmLabel = stringResource(R.string.publisher_trust),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = { signing.trustCandidate() },
            onDismiss = { signing.dismissCandidate() },
        )
    }
}

/** Tanda tangan digital: certificate first, then the PDF, how it looks on the page, and the name (FR-085, FR-089). */
@Composable
internal fun DigitalSignStep(model: ConvertViewModel, signing: SigningViewModel, suffix: String) {
    val file = model.rows.singleOrNull()
    val certificate = signing.certificate
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) model.pickSplit(uri) }
    if (file == null) {
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SigningManagement(signing) }
            if (certificate != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.sign_digital_pick_hint), style = MaterialTheme.typography.bodySmall)
                        PrimaryButton(stringResource(R.string.sign_pick_pdf), { picker.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth(), enabled = !certificate.expired)
                        model.notice?.let { (res, args) -> Text(stringResource(res, *args.toTypedArray()), color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        return
    }
    if (model.withImage == null) {
        var image by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.split_info, file.name, model.pageCount), fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.sign_mode_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ModeChoice(image, R.string.sign_mode_image, R.string.sign_mode_image_sub) { image = true }
            ModeChoice(!image, R.string.sign_mode_none, R.string.sign_mode_none_sub) { image = false }
            PrimaryButton(stringResource(R.string.next), { if (image) model.chooseImage() else model.skipImage() }, Modifier.fillMaxWidth())
            SecondaryButton(stringResource(R.string.back), { model.reset() }, Modifier.fillMaxWidth())
        }
        return
    }
    SignStep(model, suffix, digital = true)
}

@Composable
private fun ModeChoice(selected: Boolean, title: Int, subtitle: Int, onSelect: () -> Unit) {
    androidx.compose.material3.OutlinedCard(
        onClick = onSelect,
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().semantics { this.selected = selected },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(title), fontWeight = FontWeight.Bold)
            Text(stringResource(subtitle), style = MaterialTheme.typography.bodySmall)
        }
    }
}

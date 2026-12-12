package id.pribadi.scansaku.ui.tools

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.pribadi.scansaku.R
import id.pribadi.scansaku.sign.CheckResult
import id.pribadi.scansaku.sign.Integrity
import id.pribadi.scansaku.sign.SignatureReport
import id.pribadi.scansaku.sign.SigningViewModel
import id.pribadi.scansaku.ui.common.BackPill
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.ScreenTitle
import id.pribadi.scansaku.ui.common.SecondaryButton

/** Periksa tanda tangan (FR-091, FR-092): the real bytes of a PDF picked with the system picker, one result per signature. */
@Composable
fun VerifyScreen(model: VerifyViewModel, signing: SigningViewModel, onBack: () -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.check(uri, signing.trusted())
    }
    val result = model.result
    PanelScreen(
        header = {
            androidx.compose.foundation.layout.Row(Modifier.padding(start = 10.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BackPill({ model.again(); onBack() })
                ScreenTitle(stringResource(R.string.tool_verify_signature))
            }
        },
    ) {
        when {
            model.running -> Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.verify_running), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.padding(6.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            result == null -> Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.weight(1f))
                Text(stringResource(R.string.verify_pick_hint), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.convert_privacy), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth())
                PrimaryButton(stringResource(R.string.sign_pick_pdf), { picker.launch(arrayOf("application/pdf")) }, Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f))
            }
            else -> Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(model.fileName, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (result) {
                        CheckResult.NoSignature -> item { Text(stringResource(R.string.verify_none), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        CheckResult.Unreadable -> item { Text(stringResource(R.string.verify_broken), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) }
                        is CheckResult.Signatures -> {
                            val many = result.reports.size > 1
                            items(result.reports.size) { index -> ReportCard(result.reports[index], if (many) index + 1 else null) }
                            item { Text(stringResource(R.string.verify_caveat), style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
                PrimaryButton(stringResource(R.string.verify_again), { model.again() }, Modifier.fillMaxWidth())
                SecondaryButton(stringResource(R.string.back), { model.again(); onBack() }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ReportCard(report: SignatureReport, number: Int?) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        number?.let { Text(stringResource(R.string.verify_numbered, it), style = MaterialTheme.typography.labelMedium) }
        val (title, error) = when (report.integrity) {
            Integrity.INTACT -> R.string.verify_intact to false
            Integrity.CHANGED -> R.string.verify_changed to true
            Integrity.BROKEN -> R.string.verify_broken to true
        }
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        if (report.integrity != Integrity.BROKEN) {
            report.signer?.let { Text(stringResource(R.string.verify_signer, it)) }
            report.issuer?.let { Text(stringResource(R.string.verify_issuer, it)) }
            Text(stringResource(if (report.publisherKnown) R.string.verify_publisher_known else R.string.verify_publisher_unknown), fontWeight = FontWeight.Bold)
            report.signedAt?.let { Text(stringResource(R.string.verify_date, DateFormat.getMediumDateFormat(context).format(it) + " " + DateFormat.getTimeFormat(context).format(it))) }
            report.algorithm?.let { Text(stringResource(R.string.verify_algorithm, it)) }
        }
    }
}

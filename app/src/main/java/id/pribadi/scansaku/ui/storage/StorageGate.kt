package id.pribadi.scansaku.ui.storage

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.pribadi.scansaku.R
import id.pribadi.scansaku.storage.Migration
import id.pribadi.scansaku.storage.StorageAccess
import id.pribadi.scansaku.ui.common.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Lets the app run only when it may use `Documents/ScanSaku` (FR-079) and, the first time, moves the
 * documents of version 1.0 there with a progress screen (FR-080). [content] is built after both.
 */
@Composable
fun StorageGate(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val access = remember { StorageAccess(context) }
    var granted by remember { mutableStateOf(access.granted()) }
    var asked by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Back from the settings page: look again.
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) granted = access.granted() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok && access.granted()
        asked = true
    }

    if (!granted) {
        PermissionScreen(denied = asked) {
            // Android 10 asks with the system dialog first; settings is the way once it was refused.
            if (access.needsRuntimeRequest && !asked) request.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            else context.startActivity(access.settingsIntent())
        }
        return
    }
    var folder by remember { mutableStateOf(access.prepare()) }
    if (folder == null) {
        PermissionScreen(denied = true) { context.startActivity(access.settingsIntent()) }
        return
    }
    val migration = remember(folder) { Migration(access.legacyRoot, folder!!) }
    var needsMove by remember(folder) { mutableStateOf(migration.pending()) }
    if (needsMove) {
        MovingScreen(migration) { needsMove = false; folder = access.prepare() }
        return
    }
    content()
}

@Composable
private fun PermissionScreen(denied: Boolean, onOpenSettings: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(if (denied) R.string.storage_denied_title else R.string.storage_permission_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (denied) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.storage_denied_text), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.storage_step1))
                Text(stringResource(R.string.storage_step2))
                Text(stringResource(R.string.storage_step3))
            }
            Spacer(Modifier.height(24.dp))
            PrimaryButton(stringResource(R.string.open_settings), onOpenSettings, Modifier.fillMaxWidth())
            if (denied) {
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.storage_not_ready),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MovingScreen(migration: Migration, onDone: () -> Unit) {
    var done by remember { mutableIntStateOf(0) }
    var all by remember { mutableIntStateOf(migration.total()) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        try {
            withContext(Dispatchers.IO) { migration.run { d, a -> done = d; all = a } }
            onDone()
        } catch (_: IOException) {
            failed = true
        }
    }
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.moving_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            if (failed) {
                Text(stringResource(R.string.moving_failed), textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                PrimaryButton(stringResource(R.string.try_again), { attempt++ }, Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { if (all == 0) 0f else done.toFloat() / all }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.moving_progress, done, all))
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.moving_wait), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

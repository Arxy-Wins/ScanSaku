package id.pribadi.scansaku.ui.camera

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import id.pribadi.scansaku.ui.common.PrimaryButton
import id.pribadi.scansaku.ui.common.SecondaryButton
import id.pribadi.scansaku.ui.theme.DarkScreen
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.pribadi.scansaku.R
import id.pribadi.scansaku.camera.CameraController
import id.pribadi.scansaku.camera.FlashMode
import id.pribadi.scansaku.data.CameraMode
import id.pribadi.scansaku.ui.ScanViewModel
import id.pribadi.scansaku.ui.common.ConfirmDialog

@Composable
fun CameraScreen(
    scan: ScanViewModel,
    onReviewCorners: () -> Unit,
    onClose: () -> Unit,
    onGallery: () -> Unit,
    onImportFile: () -> Unit,
) {
    val context = LocalContext.current
    fun hasPermission() =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPermission()) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }
    LaunchedEffect(Unit) {
        if (!granted) askPermission.launch(Manifest.permission.CAMERA)
    }
    // The user may have changed the permission in the phone settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = hasPermission() }

    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    fun close() {
        // A photo still being processed would bring the draft back after closing.
        if (scan.busy) return
        if (scan.pageCount > 0) {
            confirmDiscard = true
        } else {
            // Also forgets an unfinished "retake" and which document was being extended.
            scan.discard()
            onClose()
        }
    }
    BackHandler(onBack = ::close)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (granted) {
            Viewfinder(scan, onReviewCorners, ::close, onGallery, onImportFile)
        } else {
            PermissionDenied(
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
                onGallery = onGallery,
                onImportFile = onImportFile,
                onClose = ::close,
            )
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.discard_photos_title, scan.photoCount),
            text = stringResource(R.string.discard_photos_text),
            confirmLabel = stringResource(R.string.discard),
            dismissLabel = stringResource(R.string.cancel),
            onConfirm = {
                confirmDiscard = false
                scan.discard()
                onClose()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

@Composable
private fun Viewfinder(
    scan: ScanViewModel,
    onReviewCorners: () -> Unit,
    onClose: () -> Unit,
    onGallery: () -> Unit,
    onImportFile: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val camera = remember { CameraController(context) }
    var hasFlash by remember { mutableStateOf(false) }
    var flash by rememberSaveable { mutableStateOf(FlashMode.OFF) }
    var capturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        camera.bind(lifecycleOwner) { hasFlash = it }
        onDispose { camera.unbind() }
    }
    LaunchedEffect(flash, hasFlash) {
        if (hasFlash) camera.setFlash(flash)
    }

    val working = capturing || scan.busy

    fun shoot() {
        capturing = true
        scan.clearError()
        camera.takePhoto { file ->
            capturing = false
            if (file == null) {
                scan.showError(R.string.error_capture)
            } else {
                // Only "many photos" stays on the camera; a card side is checked right away.
                val single = scan.mode != CameraMode.MULTI || scan.isRetaking
                scan.addPhoto(file) { if (single) onReviewCorners() }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { PreviewView(it).apply { controller = camera.cameraX } },
            modifier = Modifier.fillMaxSize(),
        )

        Row(
            Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundButton(R.drawable.ic_close, R.string.close, onClose)
                if (hasFlash) FlashButton(flash) { flash = it }
            }
            if (scan.pageCount > 0) {
                Button(
                    onClick = onReviewCorners,
                    enabled = !working,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF141414),
                    ),
                ) {
                    Text(stringResource(R.string.done_count, scan.photoCount), fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DarkScreen.background)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            scan.error?.let {
                Text(stringResource(it), color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            if (scan.mode == CameraMode.MULTI && scan.pageCount > 0 && !scan.isRetaking) {
                Text(
                    stringResource(R.string.camera_more_hint),
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (scan.mode == CameraMode.KTP) {
                Text(
                    stringResource(if (scan.nextIsBack) R.string.photo_back else R.string.photo_front),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
            }
            // The mode is fixed once the first photo is taken.
            Row(
                Modifier
                    .background(DarkScreen.panel, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ModeChoice(R.string.mode_single, scan.mode == CameraMode.SINGLE, scan.pageCount == 0) {
                    scan.mode = CameraMode.SINGLE
                }
                ModeChoice(R.string.mode_multi, scan.mode == CameraMode.MULTI, scan.pageCount == 0) {
                    scan.mode = CameraMode.MULTI
                }
                // The longest label takes what is left and shrinks its text rather than wrap.
                ModeChoice(
                    R.string.mode_card,
                    scan.mode == CameraMode.KTP,
                    scan.pageCount == 0,
                    Modifier.weight(1f, fill = false),
                ) {
                    scan.mode = CameraMode.KTP
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SideButton(R.drawable.ic_gallery, R.string.import_gallery, !working, onGallery, Modifier.weight(1f))
                Shutter(working, ::shoot, Modifier)
                SideButton(
                    R.drawable.ic_import,
                    R.string.import_file,
                    // A file becomes pages on its own, so it cannot join photos not saved yet.
                    !working && scan.pageCount == 0,
                    onImportFile,
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SideButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val color = if (enabled) Color.White else Color.Gray
    Column(
        modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(icon), null, tint = color)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(label), color = color, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun RoundButton(@DrawableRes icon: Int, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .background(Color.Black.copy(alpha = 0.6f), CircleShape),
    ) {
        Icon(painterResource(icon), stringResource(label), tint = Color.Unspecified)
    }
}

private val FlashMode.icon: Int
    get() = when (this) {
        FlashMode.OFF -> R.drawable.ic_flash_off
        FlashMode.AUTO -> R.drawable.ic_flash_auto
        FlashMode.TORCH -> R.drawable.ic_flash_on
    }

private val FlashMode.label: Int
    get() = when (this) {
        FlashMode.OFF -> R.string.flash_off
        FlashMode.AUTO -> R.string.flash_auto
        FlashMode.TORCH -> R.string.flash_torch
    }

@Composable
private fun FlashButton(selected: FlashMode, onSelect: (FlashMode) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        RoundButton(selected.icon, selected.label) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            FlashMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = { Text(stringResource(mode.label)) },
                    leadingIcon = {
                        // Dark circle so the white icon shows on a light menu too.
                        Box(
                            Modifier
                                .size(32.dp)
                                .background(Color.Black, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(mode.icon), null, tint = Color.Unspecified)
                        }
                    },
                    onClick = {
                        open = false
                        onSelect(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun ModeChoice(
    @StringRes label: Int,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Text(
        stringResource(label),
        color = when {
            selected -> Color.White
            enabled -> Color.White
            else -> Color.Gray
        },
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp),
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) DarkScreen.blue else Color.Transparent)
            .selectable(selected = selected, enabled = enabled || selected, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
private fun Shutter(working: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val label = stringResource(R.string.take_photo)
    Box(
        modifier
            .size(72.dp)
            .border(4.dp, Color.White, CircleShape)
            .clickable(enabled = !working, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (working) {
            CircularProgressIndicator(color = Color.White)
        } else {
            Box(
                Modifier
                    .size(58.dp)
                    .background(DarkScreen.blue, CircleShape),
            )
        }
    }
}

@Composable
private fun PermissionDenied(
    onOpenSettings: () -> Unit,
    onGallery: () -> Unit,
    onImportFile: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding()) {
            IconButton(onClick = onClose, modifier = Modifier.padding(8.dp)) {
                Icon(painterResource(R.drawable.ic_close_dark), stringResource(R.string.close))
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .background(colors.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_camera), null, Modifier.size(44.dp), tint = colors.primary)
                }
                Text(
                    stringResource(R.string.camera_denied),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.camera_denied_text),
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                PrimaryButton(stringResource(R.string.open_settings), onOpenSettings, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(stringResource(R.string.import_gallery), onGallery, Modifier.weight(1f))
                    SecondaryButton(stringResource(R.string.import_file_only), onImportFile, Modifier.weight(1f))
                }
            }
        }
    }
}

package id.pribadi.scansaku.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Appearance
import id.pribadi.scansaku.data.Language
import id.pribadi.scansaku.data.Settings
import id.pribadi.scansaku.data.UpdateCheck
import id.pribadi.scansaku.ui.common.MainTab
import id.pribadi.scansaku.ui.common.MainTabs
import id.pribadi.scansaku.ui.common.MessageDialog
import id.pribadi.scansaku.ui.common.OptionsSheet
import id.pribadi.scansaku.ui.common.PanelScreen
import id.pribadi.scansaku.ui.common.ScreenTitle
import id.pribadi.scansaku.ui.common.SheetDivider

private val Appearance.label
    get() = when (this) {
        Appearance.SYSTEM -> R.string.appearance_system
        Appearance.LIGHT -> R.string.appearance_light
        Appearance.DARK -> R.string.appearance_dark
    }

private enum class Sheet { APPEARANCE, LANGUAGE, STORAGE, SIGNING }

/** The settings tab: appearance, language, how to reach us, and about the app. */
@Composable
fun SettingsScreen(onTab: (MainTab) -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { Settings(context) }
    // Not saved: changing a setting rebuilds the screen, and the sheet should stay closed.
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var noEmailApp by remember { mutableStateOf(false) }
    var noBrowser by remember { mutableStateOf(false) }
    // Held here because picking "Light" on a light phone does not rebuild the screen.
    var appearance by remember { mutableStateOf(settings.appearance) }
    val storage = remember(context) { id.pribadi.scansaku.storage.StorageAccess(context) }
    val signing: id.pribadi.scansaku.sign.SigningViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val storageCount = remember(context) { storage.documentCount() }
    val email = stringResource(R.string.contact_email)
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }

    PanelScreen(
        header = { ScreenTitle(stringResource(R.string.tab_settings)) },
        bottomBar = { MainTabs(MainTab.SETTINGS, onTab) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            SettingRow(
                if (isSystemInDarkTheme()) R.drawable.ic_moon else R.drawable.ic_sun,
                stringResource(R.string.appearance),
                stringResource(appearance.label),
            ) { sheet = Sheet.APPEARANCE }
            SheetDivider()
            SettingRow(
                R.drawable.ic_language,
                stringResource(R.string.language),
                stringResource(
                    if (settings.language == Language.ENGLISH) R.string.language_english_short
                    else R.string.language_indonesian_short,
                ),
            ) { sheet = Sheet.LANGUAGE }
            SheetDivider()
            SettingRow(
                R.drawable.ic_folder,
                stringResource(R.string.storage_setting),
                stringResource(R.string.storage_setting_value, storageCount),
            ) { sheet = Sheet.STORAGE }
            SheetDivider()
            SettingRow(
                R.drawable.ic_folder,
                stringResource(R.string.sign_digital_setting),
                signing.certificate?.owner ?: stringResource(R.string.sign_digital_setting_none),
            ) { signing.refresh(); sheet = Sheet.SIGNING }
            SheetDivider()
            SettingRow(
                R.drawable.ic_mail,
                stringResource(R.string.contact),
                stringResource(R.string.contact_text),
                email,
            ) {
                try {
                    context.startActivity(Intent(Intent.ACTION_SENDTO, "mailto:$email".toUri()))
                } catch (_: ActivityNotFoundException) {
                    noEmailApp = true
                }
            }
            SheetDivider()
            SettingRow(
                R.drawable.ic_info,
                stringResource(R.string.update_check),
                stringResource(R.string.update_check_text, version),
            ) {
                if (!openReleasePage(context)) noBrowser = true
            }
            SheetDivider()
            Text(
                "${stringResource(R.string.copyright)}\n${stringResource(R.string.free_notice)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
            )
        }
    }

    when (sheet) {
        Sheet.APPEARANCE -> OptionsSheet(stringResource(R.string.appearance), { sheet = null }) {
            Appearance.entries.forEach { choice ->
                Choice(
                    stringResource(choice.label),
                    stringResource(R.string.appearance_system_text).takeIf { choice == Appearance.SYSTEM },
                    choice == appearance,
                ) {
                    sheet = null
                    appearance = choice
                    settings.appearance = choice
                }
            }
        }
        Sheet.LANGUAGE -> OptionsSheet(stringResource(R.string.language_title), { sheet = null }) {
            val current = settings.language
            Language.entries.forEach { choice ->
                Choice(
                    stringResource(
                        if (choice == Language.ENGLISH) R.string.language_english else R.string.language_indonesian,
                    ),
                    null,
                    choice == current,
                ) {
                    sheet = null
                    if (choice != current) settings.language = choice
                }
            }
        }
        Sheet.STORAGE -> OptionsSheet(stringResource(R.string.storage_setting), { sheet = null }) {
            Text(stringResource(R.string.storage_location), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Documents/${id.pribadi.scansaku.storage.StorageAccess.FOLDER}", fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.storage_setting_value, storageCount).substringAfter(" · "),
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(if (storage.granted()) R.string.storage_permission_given else R.string.storage_permission_missing),
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                stringResource(R.string.storage_remains),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
        }
        Sheet.SIGNING -> OptionsSheet(stringResource(R.string.sign_digital_setting), { sheet = null }) {
            id.pribadi.scansaku.ui.tools.SigningManagement(signing, Modifier.padding(bottom = 16.dp))
        }
        null -> Unit
    }

    if (noBrowser) {
        MessageDialog(stringResource(R.string.no_browser_app)) { noBrowser = false }
    }

    if (noEmailApp) {
        MessageDialog(stringResource(R.string.no_email_app, email)) { noEmailApp = false }
    }
}

@Composable
private fun SettingRow(
    icon: Int,
    title: String,
    value: String,
    address: String? = null,
    /** Null for a row that only shows something. */
    onClick: (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 76.dp)
            .padding(vertical = 10.dp),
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
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (address != null) {
                Text(
                    address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}

@Composable
private fun Choice(title: String, text: String?, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = color, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            if (text != null) {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) Icon(painterResource(R.drawable.ic_check), null, tint = color)
    }
}

/** Opens the release page in the browser. False when the phone has no browser. */
fun openReleasePage(context: android.content.Context): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, UpdateCheck.RELEASES_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

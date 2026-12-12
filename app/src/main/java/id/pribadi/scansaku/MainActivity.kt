package id.pribadi.scansaku

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import id.pribadi.scansaku.data.Settings
import id.pribadi.scansaku.data.clearTemporaryPhotos
import id.pribadi.scansaku.export.ExportDelivery
import id.pribadi.scansaku.ui.AppNavigation
import id.pribadi.scansaku.ui.settings.AppIcon
import id.pribadi.scansaku.ui.theme.ScanSakuTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val settings = Settings(this)
        // Before the screen is built, so it starts in the right colors.
        AppCompatDelegate.setDefaultNightMode(settings.appearance.nightMode)
        super.onCreate(savedInstanceState)
        settings.useDefaultLanguage()
        enableEdgeToEdge()
        // Only on a fresh start, not when the screen is merely rebuilt.
        if (savedInstanceState == null) {
            ExportDelivery.clearSharedFiles(this)
            clearTemporaryPhotos(cacheDir)
        }
        setContent {
            ScanSakuTheme {
                id.pribadi.scansaku.ui.storage.StorageGate { AppNavigation() }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // The icon is switched once the app is out of sight, not while a screen is being rebuilt.
        if (!isChangingConfigurations) {
            val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            AppIcon.use(this, dark = night == Configuration.UI_MODE_NIGHT_YES)
        }
    }
}

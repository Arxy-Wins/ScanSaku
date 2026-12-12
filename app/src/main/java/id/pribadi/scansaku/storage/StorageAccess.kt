package id.pribadi.scansaku.storage

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.io.File

/** The shared folder `Documents/ScanSaku` and the permission needed to use it (FR-078, FR-079). */
class StorageAccess(private val context: Context) {
    /** Where documents, folders, and tool files live. Does not exist until [prepare]. */
    val root: File
        @Suppress("DEPRECATION")
        get() = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), FOLDER)

    /** Where version 1.0 kept everything. */
    val legacyRoot: File get() = context.filesDir

    val needsRuntimeRequest: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.R

    fun granted(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }

    /** The folder, created, or null when the permission is missing or the folder cannot be used. */
    fun prepare(): File? {
        if (!granted()) return null
        val folder = root
        return if ((folder.isDirectory || folder.mkdirs()) && folder.canWrite()) folder else null
    }

    /** The settings page where the user turns the permission on. */
    fun settingsIntent(): Intent {
        val uri = Uri.fromParts("package", context.packageName, null)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
        }
    }

    /** How many documents the shared folder holds now. */
    fun documentCount(): Int = File(root, "documents").listFiles().orEmpty().count { it.isDirectory && it.resolve("doc.json").isFile }

    companion object {
        const val FOLDER = "ScanSaku"
    }
}

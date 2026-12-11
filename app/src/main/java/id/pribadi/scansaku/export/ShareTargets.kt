package id.pribadi.scansaku.export

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri

data class ShareTarget(val label: String, val icon: Drawable, val component: ComponentName)

/** Apps on the phone that can receive a file. */
object ShareTargets {
    /** [several] is true when more than one file will be sent. */
    fun find(context: Context, mimeType: String, several: Boolean): List<ShareTarget> {
        val manager = context.packageManager
        return manager.queryIntentActivities(Intent(action(several)).setType(mimeType), 0)
            .filter { it.activityInfo.packageName != context.packageName && it.activityInfo.exported }
            .map {
                ShareTarget(
                    label = it.loadLabel(manager).toString(),
                    icon = it.loadIcon(manager),
                    component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Opens [target] with the files, or Android's own share menu when [target] is null. */
    fun intent(uris: List<Uri>, mimeType: String, target: ComponentName?): Intent {
        val several = uris.size > 1
        val send = Intent(action(several))
            .setType(mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (several) {
            send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        } else {
            send.putExtra(Intent.EXTRA_STREAM, uris.single())
        }
        // Read permission only covers files named here, so every one is listed.
        send.clipData = ClipData.newRawUri(null, uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        return if (target == null) Intent.createChooser(send, null) else send.setComponent(target)
    }

    private fun action(several: Boolean) = if (several) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND
}

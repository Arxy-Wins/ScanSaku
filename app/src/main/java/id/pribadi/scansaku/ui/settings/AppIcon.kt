package id.pribadi.scansaku.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The home screen icon follows the app's appearance. The manifest has one launcher alias per icon,
 * and exactly one of them is switched on.
 */
object AppIcon {
    fun use(context: Context, dark: Boolean) {
        val light = ComponentName(context, "${context.packageName}.IconLight")
        val night = ComponentName(context, "${context.packageName}.IconDark")
        val manager = context.packageManager

        // "Default" means as written in the manifest: the light one on, the dark one off.
        fun isOn(alias: ComponentName) = when (manager.getComponentEnabledSetting(alias)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> alias == light
            else -> false
        }

        fun set(alias: ComponentName, on: Boolean) = manager.setComponentEnabledSetting(
            alias,
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )

        val wanted = if (dark) night else light
        val other = if (dark) light else night
        if (isOn(wanted) && !isOn(other)) return
        // The new one first, so there is never a moment without an icon.
        set(wanted, true)
        set(other, false)
    }
}

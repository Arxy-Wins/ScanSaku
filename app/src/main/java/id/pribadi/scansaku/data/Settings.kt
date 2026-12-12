package id.pribadi.scansaku.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

enum class Appearance(val nightMode: Int) {
    SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
    DARK(AppCompatDelegate.MODE_NIGHT_YES),
}

enum class Language(val tag: String) {
    INDONESIAN("id"),
    ENGLISH("en"),
}

/** The choices made on the settings tab. AppCompat itself remembers the language. */
class Settings(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var appearance: Appearance
        get() = Appearance.entries.find { it.name == preferences.getString(APPEARANCE, null) } ?: Appearance.SYSTEM
        set(value) {
            preferences.edit().putString(APPEARANCE, value.name).apply()
            AppCompatDelegate.setDefaultNightMode(value.nightMode)
        }

    var language: Language
        get() {
            val chosen = AppCompatDelegate.getApplicationLocales()[0]?.language
            return if (chosen == Language.ENGLISH.tag) Language.ENGLISH else Language.INDONESIAN
        }
        set(value) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(value.tag))
        }

    /** Indonesian until the user picks otherwise, whatever language the phone is in. */
    fun useDefaultLanguage() {
        if (AppCompatDelegate.getApplicationLocales().isEmpty) language = Language.INDONESIAN
    }

    /** When the monthly update reminder last appeared, or null if it never has. */
    var lastUpdateReminder: Long?
        get() = if (preferences.contains(LAST_REMINDER)) preferences.getLong(LAST_REMINDER, 0L) else null
        set(value) {
            preferences.edit().apply { if (value == null) remove(LAST_REMINDER) else putLong(LAST_REMINDER, value) }.apply()
        }

    /** The tools opened last, newest first, as tool names joined by commas (the Alat tab shows them on top). */
    var recentTools: String?
        get() = preferences.getString(RECENT_TOOLS, null)
        set(value) {
            preferences.edit().apply { if (value == null) remove(RECENT_TOOLS) else putString(RECENT_TOOLS, value) }.apply()
        }

    private companion object {
        const val LAST_REMINDER = "lastUpdateReminder"
        const val RECENT_TOOLS = "recent_tools"
        const val APPEARANCE = "appearance"
    }
}

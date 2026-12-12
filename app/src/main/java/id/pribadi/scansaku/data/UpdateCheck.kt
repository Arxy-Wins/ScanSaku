package id.pribadi.scansaku.data

import java.util.concurrent.TimeUnit

/**
 * "Cek pembaruan" (FR-082, FR-083). The app never checks a version itself: it only opens the release
 * page in the browser, and once a month asks whether the user wants to. One fixed https address
 * (`security.md` rule 16); no address comes from input or from a file.
 */
object UpdateCheck {
    const val RELEASES_URL = "https://github.com/Arxy-Wins/ScanSaku/releases/latest"
    private val INTERVAL_MS = TimeUnit.DAYS.toMillis(30)

    /**
     * True when 30 days have passed since the reminder last appeared, or since the install when it
     * never has. A clock set back is not "due".
     */
    fun isDue(now: Long, lastShown: Long?, installedAt: Long): Boolean {
        val since = lastShown ?: installedAt
        return now - since >= INTERVAL_MS
    }
}

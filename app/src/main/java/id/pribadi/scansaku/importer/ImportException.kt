package id.pribadi.scansaku.importer

import androidx.annotation.StringRes

/** A file that cannot be imported. [reason] is the message to show. */
class ImportException(@StringRes val reason: Int) : Exception()

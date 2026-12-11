package id.pribadi.scansaku.data

import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal val storageJson = Json { ignoreUnknownKeys = true }

/** Replaces the file in one step, so a crash leaves either the old or the new content. */
internal fun File.writeAtomically(text: String) {
    val temporary = File(parentFile, "$name.tmp")
    try {
        FileOutputStream(temporary).use {
            it.write(text.toByteArray())
            it.fd.sync()
        }
        Files.move(
            temporary.toPath(),
            toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    } finally {
        temporary.delete()
    }
}

internal fun copyFile(from: File, to: File) {
    from.copyTo(to, overwrite = true)
}

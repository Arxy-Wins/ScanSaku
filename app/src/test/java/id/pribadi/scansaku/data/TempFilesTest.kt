package id.pribadi.scansaku.data

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TempFilesTest {
    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun `removes leftover photos and nothing else`() {
        val cache = temporary.root
        File(cache, "capture123.jpg").writeText("photo")
        File(cache, "import-photo").writeText("photo")
        File(cache, "import/draft").mkdirs()
        File(cache, "import/source").writeText("pdf")
        File(cache, "thumbs").mkdirs()
        File(cache, "other.jpg").writeText("keep")

        clearTemporaryPhotos(cache)

        assertEquals(listOf("other.jpg", "thumbs"), cache.list()!!.sorted())
    }
}

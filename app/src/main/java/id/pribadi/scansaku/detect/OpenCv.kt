package id.pribadi.scansaku.detect

import org.opencv.android.OpenCVLoader

object OpenCv {
    private val loaded by lazy { OpenCVLoader.initLocal() }

    /** Loads the native library once. Call before using any OpenCV class. */
    fun ensureLoaded() {
        check(loaded) { "OpenCV could not be loaded" }
    }
}

package id.pribadi.scansaku.camera

import android.content.Context
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import androidx.camera.view.CameraController as CameraXController

enum class FlashMode { OFF, AUTO, TORCH }

/** The parts of CameraX the scan screen needs. */
class CameraController(private val context: Context) {
    val cameraX = LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraXController.IMAGE_CAPTURE)
    }

    private val mainExecutor = ContextCompat.getMainExecutor(context)

    /** Starts the camera. [onReady] reports whether the phone has a flash. */
    fun bind(owner: LifecycleOwner, onReady: (hasFlash: Boolean) -> Unit) {
        cameraX.bindToLifecycle(owner)
        cameraX.initializationFuture.addListener(
            { onReady(cameraX.cameraInfo?.hasFlashUnit() == true) },
            mainExecutor,
        )
    }

    fun unbind() {
        cameraX.unbind()
    }

    fun setFlash(mode: FlashMode) {
        cameraX.imageCaptureFlashMode =
            if (mode == FlashMode.AUTO) ImageCapture.FLASH_MODE_AUTO else ImageCapture.FLASH_MODE_OFF
        cameraX.enableTorch(mode == FlashMode.TORCH)
    }

    /** Takes a photo into a temporary file. [onDone] receives null if it failed. */
    fun takePhoto(onDone: (File?) -> Unit) {
        val file = File.createTempFile("capture", ".jpg", context.cacheDir)
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        val callback = object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(results: ImageCapture.OutputFileResults) = onDone(file)

            override fun onError(exception: ImageCaptureException) {
                file.delete()
                onDone(null)
            }
        }
        try {
            cameraX.takePicture(options, mainExecutor, callback)
        } catch (_: IllegalStateException) {
            // The camera is not ready yet.
            file.delete()
            onDone(null)
        }
    }
}

package com.nanomechanic.app.ui.scanner

import android.annotation.SuppressLint
import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nanomechanic.app.presentation.prepareForAnalysis
import java.util.concurrent.Executors

class CameraCaptureController internal constructor() {
    internal val imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()
    private val captureExecutor = Executors.newSingleThreadExecutor()

    fun capture(
        onImageCaptured: (Bitmap) -> Unit,
        onCaptureError: () -> Unit,
    ) {
        imageCapture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: androidx.camera.core.ImageProxy) {
                    image.use { proxy ->
                        try {
                            val bitmap = proxy.toBitmapCompat()
                                .prepareForAnalysis(proxy.imageInfo.rotationDegrees)
                            onImageCaptured(bitmap)
                        } catch (_: Exception) {
                            onCaptureError()
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    onCaptureError()
                }
            },
        )
    }

    internal fun shutdown() {
        captureExecutor.shutdown()
    }
}

@Composable
fun rememberCameraCaptureController(): CameraCaptureController {
    val controller = remember { CameraCaptureController() }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    return controller
}

@Composable
fun CameraPreview(
    imageCapture: ImageCapture,
    onCaptureError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnCaptureError by rememberUpdatedState(onCaptureError)
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val preview = remember { Preview.Builder().build() }

    DisposableEffect(lifecycleOwner, previewView, imageCapture) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var disposed = false
        var boundProvider: ProcessCameraProvider? = null
        preview.surfaceProvider = previewView.surfaceProvider
        providerFuture.addListener(
            {
                try {
                    val provider = providerFuture.get()
                    if (disposed) {
                        provider.unbindAll()
                    } else {
                        bindCamera(
                            provider = provider,
                            lifecycleOwner = lifecycleOwner,
                            preview = preview,
                            imageCapture = imageCapture,
                            onError = { currentOnCaptureError() },
                        )
                        boundProvider = provider
                    }
                } catch (_: Exception) {
                    if (!disposed) currentOnCaptureError()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            disposed = true
            boundProvider?.unbindAll()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@SuppressLint("MissingPermission")
private fun bindCamera(
    provider: ProcessCameraProvider,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    preview: Preview,
    imageCapture: ImageCapture,
    onError: () -> Unit,
) {
    try {
        provider.unbindAll()
        provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageCapture,
        )
    } catch (_: Exception) {
        onError()
    }
}

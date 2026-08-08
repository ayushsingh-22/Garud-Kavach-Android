package com.garudkavach.feature.guard.presentation

import android.graphics.BitmapFactory
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.garudkavach.feature.guard.util.compressForUpload

private const val TAG = "IncidentCameraCapture"

/**
 * Full-screen CameraX preview + shutter — captures in-memory (no FileProvider needed), then
 * hands a compressed JPEG up to the caller. Replaces the PWA's `capture="environment"` input.
 */
@Composable
fun IncidentCameraCapture(
    onCaptured: (IncidentPhoto) -> Unit,
    onCancel: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { ContextCompat.getMainExecutor(context) }
    val previewView = remember { PreviewView(context) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var capturing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var cameraBindFailed by remember { mutableStateOf(false) }
    var retryToken by remember { mutableStateOf(0) }

    LaunchedEffect(retryToken) {
        error = null
        cameraBindFailed = false
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                imageCapture = capture
            } catch (e: Exception) {
                Log.w(TAG, "Camera bind failed", e)
                cameraBindFailed = true
                error = "Camera unavailable. You can try again or continue without a photo."
            }
        }, executor)
    }

    Box(modifier.fillMaxSize()) {
        AndroidView(modifier = Modifier.fillMaxSize(), factory = { previewView })

        Column(
            Modifier.fillMaxSize().padding(bottom = 32.dp, top = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.padding(start = 8.dp)) {
                Text("Cancel", color = Color.White)
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                error?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error)
                    if (cameraBindFailed) {
                        OutlinedButton(onClick = { retryToken++ }) { Text("Retry") }
                    }
                }
                if (capturing) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    IconButton(
                        onClick = {
                            val capture = imageCapture ?: return@IconButton
                            capturing = true
                            capture.takePicture(
                                executor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val buffer = image.planes[0].buffer
                                        val bytes = ByteArray(buffer.remaining()).also { buffer.get(it) }
                                        val rotation = image.imageInfo.rotationDegrees
                                        image.close()
                                        capturing = false
                                        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                        if (bitmap == null) {
                                            error = "Couldn't process the photo. Try again."
                                            return
                                        }
                                        onCaptured(IncidentPhoto(compressForUpload(bitmap, rotation)))
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.w(TAG, "Capture failed", exception)
                                        capturing = false
                                        cameraBindFailed = false
                                        error = "Capture failed. Try again."
                                    }
                                },
                            )
                        },
                        modifier = Modifier.size(72.dp).background(Color.White, CircleShape),
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Capture photo", tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
                TextButton(onClick = onSkip) { Text("Continue without a photo", color = Color.White) }
            }
        }
    }
}

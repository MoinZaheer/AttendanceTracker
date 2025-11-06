package com.example.attendancetracker.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import com.example.attendancetracker.util.ImageUtils
import java.util.concurrent.TimeUnit

@Composable
fun CameraXComposable(
    onImageSaved: (String) -> Unit,
    onError: (Throwable) -> Unit,
    autoCapture: Boolean = false
) {
    val context = LocalContext.current
    val activity = (context as? Activity)
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            activity?.let {
                ActivityCompat.requestPermissions(it, arrayOf(Manifest.permission.CAMERA), 1001)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().height(420.dp)) {
        if (!hasPermission) {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text("Camera permission required")
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {
                    activity?.let {
                        ActivityCompat.requestPermissions(it, arrayOf(Manifest.permission.CAMERA), 1001)
                    }
                }) {
                    Text("Request")
                }
            }
            return@Column
        }

        var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
        var capturedAlready by remember { mutableStateOf(false) }
        var captureScheduled by remember { mutableStateOf(false) }
        var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
        var cameraRef by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

        AndroidView(factory = { ctx ->
            val pv = PreviewView(ctx).apply {
                // Use TextureView backend to reduce BufferQueue abandoned spam (esp. on emulator)
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProviderRef = cameraProvider
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val icapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    imageCapture = icapture
                    cameraProvider.unbindAll()

                    // Bind to a safe ComponentActivity lifecycle owner
                    val lifecycleOwner = (activity as? ComponentActivity) ?: (ctx as? ComponentActivity)
                    if (lifecycleOwner == null) {
                        val ex = IllegalStateException("No ComponentActivity to bind CameraX lifecycle")
                        Log.e("CameraXComposable", "bind failed", ex)
                        onError(ex)
                        return@addListener
                    }

                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        icapture
                    )
                    cameraRef = camera

                    Log.d("CameraXComposable", "Camera bound and ready")

                    // If autoCapture requested, attempt capture multiple times until success or max attempts
                    if (autoCapture && !captureScheduled) {
                        captureScheduled = true
                        val handler = Handler(Looper.getMainLooper())
                        var attempts = 0
                        val maxAttempts = 5

                        var tryCapture: Runnable? = null
                        tryCapture = object : Runnable {
                            override fun run() {
                                val runnable = tryCapture ?: return
                                if (capturedAlready) return
                                attempts++
                                Log.d("CameraXComposable", "Auto-capture attempt $attempts")
                                try {
                                    // Trigger focus/metering at center before capture
                                    try {
                                        val factory = pv.meteringPointFactory
                                        val point = factory.createPoint(pv.width / 2f, pv.height / 2f)
                                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                            .setAutoCancelDuration(2, TimeUnit.SECONDS)
                                            .build()
                                        cameraRef?.cameraControl?.startFocusAndMetering(action)
                                    } catch (_: Throwable) {}

                                    val file = ImageUtils.createTempImageFile(ctx)
                                    val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                                    icapture.takePicture(outputOptions, ContextCompat.getMainExecutor(ctx),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                capturedAlready = true
                                                captureScheduled = false
                                                Log.d("CameraXComposable", "Image saved to file: ${file.absolutePath}")
                                                val saved = ImageUtils.saveToMediaStore(ctx, file)
                                                Log.d("CameraXComposable", "Saved to MediaStore: $saved")
                                                // Unbind immediately to release preview surface
                                                cameraProviderRef?.unbindAll()
                                                onImageSaved(saved ?: file.absolutePath)
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                Log.e("CameraXComposable", "capture error", exception)
                                                if (attempts < maxAttempts) {
                                                    handler.postDelayed(runnable, 500)
                                                } else {
                                                    captureScheduled = false
                                                    cameraProviderRef?.unbindAll()
                                                    onError(exception)
                                                }
                                            }
                                        })
                                } catch (t: Throwable) {
                                    Log.e("CameraXComposable", "Auto-capture failed attempt", t)
                                    if (attempts < maxAttempts) {
                                        handler.postDelayed(runnable, 500)
                                    } else {
                                        captureScheduled = false
                                        cameraProviderRef?.unbindAll()
                                        onError(t)
                                    }
                                }
                            }
                        }

                        handler.postDelayed(tryCapture, 300)
                    }

                } catch (e: Exception) {
                    Log.e("CameraXComposable", "bind failed", e)
                    onError(e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            pv
        }, modifier = Modifier
            .fillMaxWidth()
            .height(320.dp))

        // Ensure we unbind camera when this composable leaves the composition
        DisposableEffect(Unit) {
            onDispose {
                cameraProviderRef?.unbindAll()
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // If not autoCapture, allow manual capture (also save to MediaStore)
        if (!autoCapture) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Button(onClick = {
                    val ic = imageCapture ?: return@Button
                    try {
                        val file = ImageUtils.createTempImageFile(context)
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                        ic.takePicture(outputOptions, ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    val saved = ImageUtils.saveToMediaStore(context, file)
                                    cameraProviderRef?.unbindAll()
                                    onImageSaved(saved ?: file.absolutePath)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    cameraProviderRef?.unbindAll()
                                    onError(exception)
                                }
                            })
                    } catch (t: Throwable) {
                        cameraProviderRef?.unbindAll()
                        onError(t)
                    }
                }) {
                    Text("Capture")
                }
            }
        }
    }
}

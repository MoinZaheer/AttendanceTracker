package com.example.attendancetracker.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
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
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import com.example.attendancetracker.util.ImageUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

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

        AndroidView(factory = { ctx ->
            val pv = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                    val icapture = ImageCapture.Builder().build()
                    imageCapture = icapture
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        ctx as ComponentActivity,
                        androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        icapture
                    )

                    Log.d("CameraXComposable", "Camera bound and ready")

                    // If autoCapture requested, schedule a one-shot capture on the preview view after a short delay
                    if (autoCapture && !capturedAlready) {
                        capturedAlready = true
                        pv.postDelayed({
                            Log.d("CameraXComposable", "Triggering auto-capture")
                            try {
                                val file = ImageUtils.createTempImageFile(ctx)
                                val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                                icapture.takePicture(outputOptions, ContextCompat.getMainExecutor(ctx),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                            Log.d("CameraXComposable", "Image saved to file: ${file.absolutePath}")
                                            val saved = ImageUtils.saveToMediaStore(ctx, file)
                                            Log.d("CameraXComposable", "Saved to MediaStore: $saved")
                                            onImageSaved(saved ?: file.absolutePath)
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            Log.e("CameraXComposable", "Image capture error", exception)
                                            onError(exception)
                                        }
                                    })
                            } catch (t: Throwable) {
                                Log.e("CameraXComposable", "Auto-capture failed", t)
                                onError(t)
                            }
                        }, 700)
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
                                    onImageSaved(saved ?: file.absolutePath)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    onError(exception)
                                }
                            })
                    } catch (t: Throwable) {
                        onError(t)
                    }
                }) {
                    Text("Capture")
                }
            }
        }
    }
}

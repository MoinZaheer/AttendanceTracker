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
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun CameraXComposable(
    onImageSaved: (String) -> Unit,
    onError: (Throwable) -> Unit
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

        AndroidView(factory = { ctx ->
            val pv = PreviewView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                imageCapture = ImageCapture.Builder().build()
                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        ctx as ComponentActivity,
                        androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Button(onClick = {
                val ic = imageCapture ?: return@Button
                // create output file
                val outputDir = File(context.filesDir, "pictures").apply { if (!exists()) mkdirs() }
                val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val file = File(outputDir, "IMG_${name}.jpg")

                val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                ic.takePicture(outputOptions, ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            onImageSaved(file.absolutePath)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            onError(exception)
                        }
                    })
            }) {
                Text("Capture")
            }
        }
    }
}

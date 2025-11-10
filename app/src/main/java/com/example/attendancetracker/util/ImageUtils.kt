package com.example.attendancetracker.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import java.util.Locale

object ImageUtils {

    fun correctOrientation(filePath: String): Bitmap? {
        try {
            val exif = ExifInterface(filePath)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val bitmap = BitmapFactory.decodeFile(filePath) ?: return null
            return when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap, 90)
                ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap, 180)
                ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap, 270)
                else -> bitmap
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return BitmapFactory.decodeFile(filePath)
        }
    }

    private fun rotateBitmap(source: Bitmap, angle: Int): Bitmap {
        val matrix = android.graphics.Matrix()
        matrix.postRotate(angle.toFloat())
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun saveToMediaStore(context: Context, sourceFile: File): String? {
        val filename = sourceFile.name
        val mimeType = "image/jpeg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AttendanceTracker")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val uri = resolver.insert(collection, values) ?: return null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return uri.toString()
        } catch (e: Exception) {
            e.printStackTrace()
            // fallback - return file path
            return sourceFile.absolutePath
        }
    }

    fun createTempImageFile(context: Context): File {
        val outputDir = File(context.filesDir, "pictures").apply { if (!exists()) mkdirs() }
        val name = SimpleDateFormat("ddMMyyyy_HHmmss", Locale.UK).format(Date())
        return File(outputDir, "IMG_${name}.jpg")
    }

    // New: load bitmap from either absolute file path or content URI string, applying EXIF correction when possible
    fun loadBitmapFromPathOrUri(context: Context, pathOrUri: String): Bitmap? {
        return try {
            if (pathOrUri.startsWith("content://")) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = try { ExifInterface(stream) } catch (_: Exception) { null }
                    // Need to reopen stream for decoding
                }
                // Re-open for decoding
                context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use { stream ->
                    val bitmap = BitmapFactory.decodeStream(stream)
                    // For content URIs we may not have easy access to EXIF orientation via file path; try again with ExifInterface
                    // Attempt to read EXIF via content resolver
                    context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use { exifStream ->
                        try {
                            val exif = ExifInterface(exifStream)
                            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                            return when (orientation) {
                                ExifInterface.ORIENTATION_ROTATE_90 -> rotateBitmap(bitmap!!, 90)
                                ExifInterface.ORIENTATION_ROTATE_180 -> rotateBitmap(bitmap!!, 180)
                                ExifInterface.ORIENTATION_ROTATE_270 -> rotateBitmap(bitmap!!, 270)
                                else -> bitmap
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            return bitmap
                        }
                    }
                    bitmap
                }
            } else {
                // assume file path
                val corrected = correctOrientation(pathOrUri)
                corrected
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

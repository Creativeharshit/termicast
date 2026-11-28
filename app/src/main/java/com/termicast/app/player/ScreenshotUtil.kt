package com.termicast.app.player

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelCopy
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScreenshotUtil {

    fun capture(
        context: Context,
        view: View,
        onResult: (Result<Uri>) -> Unit
    ) {
        if (view.width <= 0 || view.height <= 0) {
            onResult(Result.failure(IllegalStateException("Video surface is not ready")))
            return
        }
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        when (view) {
            is SurfaceView -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    PixelCopy.request(
                        view,
                        bitmap,
                        { result ->
                            if (result == PixelCopy.SUCCESS) {
                                onResult(save(context, bitmap))
                            } else {
                                bitmap.recycle()
                                onResult(Result.failure(IllegalStateException("PixelCopy failed: $result")))
                            }
                        },
                        Handler(Looper.getMainLooper())
                    )
                } else {
                    bitmap.recycle()
                    onResult(Result.failure(IllegalStateException("Screenshot needs Android 7+")))
                }
            }
            is TextureView -> {
                val frame = view.bitmap
                if (frame != null) {
                    val canvas = Canvas(bitmap)
                    canvas.drawBitmap(frame, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    frame.recycle()
                    onResult(save(context, bitmap))
                } else {
                    bitmap.recycle()
                    onResult(Result.failure(IllegalStateException("No video frame available")))
                }
            }
            else -> {
                view.draw(Canvas(bitmap))
                onResult(save(context, bitmap))
            }
        }
    }

    private fun save(context: Context, bitmap: Bitmap): Result<Uri> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "termicast_$stamp.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/TermiCast"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry")
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                        "PNG encoding failed"
                    }
                } ?: error("Could not open screenshot output")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (error: Exception) {
                resolver.delete(uri, null, null)
                throw error
            }
            uri
        } else {
            val directory = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: File(context.filesDir, "screenshots")
            directory.mkdirs()
            val file = File(directory, name)
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "PNG encoding failed"
                }
            }
            Uri.fromFile(file)
        }
    }
}

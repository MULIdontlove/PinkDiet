package com.pinkshi.localdiet.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

class MealImageStore(private val context: Context) {
    suspend fun createCameraFile(): File = withContext(Dispatchers.IO) {
        imageDir().resolve("camera_${System.currentTimeMillis()}.jpg").also { it.createNewFile() }
    }

    suspend fun saveFromCamera(file: File): String = withContext(Dispatchers.IO) {
        compress(file, file)
    }

    suspend fun saveFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val temp = imageDir().resolve("picked_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { input.copyTo(it) }
        } ?: error("无法读取图片")
        val finalFile = imageDir().resolve("meal_${System.currentTimeMillis()}.jpg")
        compress(temp, finalFile)
        temp.delete()
        finalFile.absolutePath
    }

    private fun compress(source: File, target: File): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeFile(source.absolutePath, options) ?: error("图片格式不支持")
        val rotated = rotateIfNeeded(bitmap, source.absolutePath)
        val scale = minOf(1.0, MAX_SIDE.toDouble() / max(rotated.width, rotated.height))
        val resized = Bitmap.createScaledBitmap(
            rotated,
            max(1, (rotated.width * scale).toInt()),
            max(1, (rotated.height * scale).toInt()),
            true
        )
        target.outputStream().use { output ->
            resized.compress(Bitmap.CompressFormat.JPEG, 85, output)
        }
        if (rotated != bitmap) rotated.recycle()
        if (resized != rotated) resized.recycle()
        bitmap.recycle()
        return target.absolutePath
    }

    private fun rotateIfNeeded(bitmap: Bitmap, path: String): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }
        return if (matrix.isIdentity) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun imageDir(): File = File(context.filesDir, "meal_images").apply {
        if (!exists()) mkdirs()
    }

    /** 供启动清理使用：返回 meal_images 目录。 */
    fun imageDirectory(): File = imageDir()

    private companion object { const val MAX_SIDE = 1280 }
}

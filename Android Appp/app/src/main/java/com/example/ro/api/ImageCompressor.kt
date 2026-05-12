package com.example.ro.api

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ImageCompressor {
    
    /**
     * Compresses the image from the given URI to a max dimension (default 1024px)
     * and a specific JPEG quality (default 80), returning a temporary File.
     */
    fun compressImage(context: Context, uri: Uri): File? {
        return try {
            val file = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            val maxDim = 1024f
            val scale = Math.min(maxDim / bitmap.width, maxDim / bitmap.height)
            
            val scaledBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap, 
                    (bitmap.width * scale).toInt(), 
                    (bitmap.height * scale).toInt(), 
                    true
                )
            } else {
                bitmap
            }

            val outputStream = FileOutputStream(file)
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            outputStream.flush()
            outputStream.close()
            
            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

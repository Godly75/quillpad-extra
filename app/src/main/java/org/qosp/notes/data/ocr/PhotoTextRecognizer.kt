package org.qosp.notes.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File

object PhotoTextRecognizer {
    @Synchronized
    fun recognize(context: Context, uri: Uri): String {
        val root = File(context.filesDir, "tesseract")
        val data = File(root, "tessdata").apply { mkdirs() }
        for (language in listOf("nld", "eng")) {
            val file = File(data, "$language.traineddata")
            if (!file.exists() || file.length() == 0L) {
                val temporary = File(data, "$language.tmp")
                context.assets.open("tessdata/$language.traineddata").use { input ->
                    temporary.outputStream().use { output -> input.copyTo(output) }
                }
                check(temporary.renameTo(file)) { "Could not install OCR language data" }
            }
        }
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                val largest = maxOf(info.size.width, info.size.height)
                if (largest > 2400) {
                    val ratio = 2400f / largest
                    decoder.setTargetSize((info.size.width * ratio).toInt().coerceAtLeast(1), (info.size.height * ratio).toInt().coerceAtLeast(1))
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2400) inSampleSize *= 2
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: error("Unable to decode image")
        }
        val engine = TessBaseAPI()
        return try {
            check(engine.init(root.absolutePath, "nld+eng")) { "Could not initialize OCR" }
            engine.setImage(bitmap)
            engine.getUTF8Text().orEmpty().trim()
        } finally {
            engine.recycle()
            bitmap.recycle()
        }
    }
}

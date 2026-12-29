package dev.novanest.verso.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dev.novanest.verso.sync.awaitResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MlKitOcrEngine : OcrEngine {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun recognizeLatin(imageBytes: ByteArray): String = withContext(Dispatchers.Default) {
        val bitmap = decodeSampled(imageBytes)
            ?: error("Could not read that image")
        try {
            recognizeBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun recognizeUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        recognizer.process(image).awaitResult().text.trim()
    }

    private suspend fun recognizeBitmap(bitmap: Bitmap): String {
        val image = InputImage.fromBitmap(bitmap, 0)
        return recognizer.process(image).awaitResult().text.trim()
    }

    companion object {
        private const val MAX_DIMENSION = 2048

        fun decodeSampled(bytes: ByteArray): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)
            }
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        }

        private fun sampleSize(width: Int, height: Int, maxDimension: Int): Int {
            var sample = 1
            var w = width
            var h = height
            while (w / 2 >= maxDimension || h / 2 >= maxDimension) {
                w /= 2
                h /= 2
                sample *= 2
            }
            return sample.coerceAtLeast(1)
        }
    }
}

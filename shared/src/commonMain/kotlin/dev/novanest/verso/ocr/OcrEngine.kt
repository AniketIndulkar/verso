package dev.novanest.verso.ocr

/**
 * On-device Latin OCR. Platform code supplies the implementation.
 */
interface OcrEngine {
    suspend fun recognizeLatin(imageBytes: ByteArray): String
}

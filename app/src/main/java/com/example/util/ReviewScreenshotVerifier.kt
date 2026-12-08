package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.i18n.localizedExtrasForCode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.math.max

data class VerifiedReviewResult(
    val sha256Hash: String,
    val ocrSnippet: String
)

object ReviewScreenshotVerifier {
    private const val MAX_SCREENSHOT_BYTES = 6L * 1024L * 1024L
    private const val MAX_OCR_DIMENSION_PX = 1600

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isReadableReviewText(recognizedText: String): Boolean {
        val cleaned = recognizedText.replace(Regex("\\s+"), " ").trim()
        val alphaNumCount = cleaned.count { it.isLetterOrDigit() }
        return cleaned.length >= 4 && alphaNumCount >= 4
    }

    suspend fun verifyAndHash(context: Context, uri: Uri): Result<VerifiedReviewResult> = withContext(Dispatchers.IO) {
        val x = localizedExtrasForCode(ActiveLanguageHolder.code)
        var tempFile: File? = null
        var decodedBitmap: Bitmap? = null
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        try {
            val resolver = context.contentResolver
            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && cursor.getLong(idx) > MAX_SCREENSHOT_BYTES) {
                        return@withContext Result.failure(IllegalArgumentException(x.errReviewScreenshotReadFailed))
                    }
                }
            }

            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException(x.errReviewScreenshotReadFailed))
            if (rawBytes.isEmpty() || rawBytes.size > MAX_SCREENSHOT_BYTES) {
                return@withContext Result.failure(IllegalArgumentException(x.errReviewScreenshotReadFailed))
            }

            // Compute SHA-256 strictly in-memory so zero image data is ever uploaded to cloud storage.
            val sha256 = sha256Hex(rawBytes)

            tempFile = File.createTempFile("review_ocr_", ".tmp", context.cacheDir)
            tempFile.writeBytes(rawBytes)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_OCR_DIMENSION_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts)
                ?: return@withContext Result.failure(IllegalArgumentException(x.errImageInvalid))

            val inputImage = InputImage.fromBitmap(decodedBitmap, 0)
            val visionText = recognizer.process(inputImage).await()
            val recognized = visionText.text.replace(Regex("\\s+"), " ").trim()

            if (!isReadableReviewText(recognized)) {
                return@withContext Result.failure(IllegalArgumentException(x.errReviewScreenshotOcrFailed))
            }

            Result.success(
                VerifiedReviewResult(
                    sha256Hash = sha256,
                    ocrSnippet = recognized.take(80)
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    if (ActiveLanguageHolder.code == "en") {
                        e.localizedMessage ?: x.errReviewScreenshotReadFailed
                    } else {
                        x.errReviewScreenshotReadFailed
                    }
                )
            )
        } finally {
            runCatching { tempFile?.delete() }
            runCatching { if (decodedBitmap != null && !decodedBitmap.isRecycled) decodedBitmap.recycle() }
            runCatching { recognizer.close() }
        }
    }
}

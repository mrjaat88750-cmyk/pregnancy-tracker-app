package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.DailyCheckIn
import com.example.data.model.PackStatus
import com.example.data.model.TestingPack
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object Validators {
    private val PACKAGE_REGEX = Regex("^[a-z][a-z0-9_]*(\\.[a-z0-9_]+)+$")
    private val PLAY_URL_REGEX = Regex("^https://play\\.google\\.com/store/apps/details\\?id=[a-zA-Z0-9._\\-]+(&.*)?$")
    private val BLOCKED_FILE_EXT_REGEX = Regex(".*\\.(apk|exe|dex|jar|so|zip|bat|sh)(\\b|$).*", RegexOption.IGNORE_CASE)
    private val ALLOWED_IMAGE_MIME_TYPES = setOf("image/png", "image/jpeg", "image/jpg", "image/webp")
    private const val MAX_RAW_IMAGE_BYTES = 2L * 1024L * 1024L // 2 MB upload limit

    fun isValidPackageName(packageName: String): Boolean {
        val trimmed = packageName.trim()
        return trimmed.length in 5..120 && PACKAGE_REGEX.matches(trimmed)
    }

    fun isValidPlayStoreUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.length in 25..300 && PLAY_URL_REGEX.matches(trimmed)
    }

    fun containsBlockedChatContent(message: String): Boolean {
        return BLOCKED_FILE_EXT_REGEX.containsMatchIn(message)
    }

    fun isSpamRepeatedText(message: String): Boolean {
        val trimmed = message.trim()
        if (trimmed.length > 20) {
            val uniqueChars = trimmed.toSet().size
            if (uniqueChars <= 2) return true
        }
        return false
    }

    fun validateAndEncodeAppIcon(context: Context, uri: Uri): Result<String> {
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase(Locale.ROOT) ?: ""
            if (mimeType !in ALLOWED_IMAGE_MIME_TYPES) {
                return Result.failure(IllegalArgumentException("Only PNG, JPEG, or WebP images are supported."))
            }

            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0) {
                        val size = cursor.getLong(sizeIdx)
                        if (size > MAX_RAW_IMAGE_BYTES) {
                            return Result.failure(IllegalArgumentException("Icon image must be 2 MB or smaller."))
                        }
                    }
                }
            }

            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException("Unable to read selected image."))
            if (rawBytes.size > MAX_RAW_IMAGE_BYTES) {
                return Result.failure(IllegalArgumentException("Icon image must be 2 MB or smaller."))
            }

            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return Result.failure(IllegalArgumentException("Invalid image file format."))

            val scaled = Bitmap.createScaledBitmap(bitmap, 128, 128, true)
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
            if (scaled != bitmap) scaled.recycle()
            bitmap.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length > 140_000) {
                return Result.failure(IllegalArgumentException("Compressed icon exceeds 140 KB limit."))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to process image."))
        }
    }
}

data class PackDaySlot(
    val dayNumber: Int,
    val dateLabel: String,
    val status: String, // "UPCOMING", "TODAY", "CHECKED_IN", "MISSED"
    val checkIn: DailyCheckIn?
)

object DateTimeUtils {
    private val dateFormatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val shortDateFormatter = SimpleDateFormat("MMM d", Locale.getDefault())
    private val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun formatDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Pending"
        return dateFormatter.format(date)
    }

    fun formatTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return ""
        return timeFormatter.format(date)
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Pending"
        return "${shortDateFormatter.format(date)}, ${timeFormatter.format(date)}"
    }

    fun computeCurrentPackDay(pack: TestingPack, nowMillis: Long = System.currentTimeMillis()): Int {
        val start = pack.startDate?.toDate()?.time ?: return 1
        val elapsedMillis = (nowMillis - start).coerceAtLeast(0L)
        val dayIndex = TimeUnit.MILLISECONDS.toDays(elapsedMillis).toInt() + 1
        return dayIndex.coerceIn(1, pack.durationDays)
    }

    fun computeRemainingDays(pack: TestingPack, nowMillis: Long = System.currentTimeMillis()): Int {
        val end = pack.endDate?.toDate()?.time ?: return pack.durationDays
        val diff = end - nowMillis
        if (diff <= 0L) return 0
        return TimeUnit.MILLISECONDS.toDays(diff).toInt() + 1
    }

    fun build14DayTimeline(
        pack: TestingPack,
        userCheckIns: List<DailyCheckIn>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PackDaySlot> {
        val byDay = userCheckIns.associateBy { it.dayNumber }
        val packStatus = PackStatus.fromString(pack.status)
        val startMillis = pack.startDate?.toDate()?.time
        val currentDay = if (startMillis != null) computeCurrentPackDay(pack, nowMillis) else 0

        val cal = Calendar.getInstance()
        return (1..14).map { day ->
            val dateLabel = if (startMillis != null) {
                cal.timeInMillis = startMillis
                cal.add(Calendar.DAY_OF_YEAR, day - 1)
                shortDateFormatter.format(cal.time)
            } else {
                "Day $day"
            }

            val existingCheckIn = byDay[day]
            val slotStatus = when {
                existingCheckIn != null -> "CHECKED_IN"
                packStatus == PackStatus.WAITING_FOR_MEMBERS || packStatus == PackStatus.READY_TO_START -> "UPCOMING"
                packStatus == PackStatus.COMPLETED -> "MISSED"
                day < currentDay -> "MISSED"
                day == currentDay -> "TODAY"
                else -> "UPCOMING"
            }
            PackDaySlot(
                dayNumber = day,
                dateLabel = dateLabel,
                status = slotStatus,
                checkIn = existingCheckIn
            )
        }
    }

    fun computeEndDateFromNow(days: Int = 14): Timestamp {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return Timestamp(Date(cal.timeInMillis))
    }
}

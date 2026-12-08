package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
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
    private val PLAY_URL_REGEX = Regex("^https://play\\.google\\.com/store/apps/[a-zA-Z0-9._/?=&%+\\-]+$")
    private val ICON_URL_REGEX = Regex("^https://[^\\s\"'<>]+$")
    private val BLOCKED_FILE_EXT_REGEX = Regex(".*\\.(apk|exe|dex|jar|so|zip|bat|sh)(\\b|$).*", RegexOption.IGNORE_CASE)
    private val ALLOWED_IMAGE_MIME_TYPES = setOf("image/png", "image/jpeg", "image/jpg", "image/webp")
    private const val MAX_RAW_IMAGE_BYTES = 2L * 1024L * 1024L // 2 MB picker cap
    const val MAX_ICON_COMPRESSED_BYTES = 4096 // 4 KB strict Spark-tier icon budget

    fun isValidPackageName(packageName: String): Boolean {
        val trimmed = packageName.trim()
        return trimmed.length in 5..120 && PACKAGE_REGEX.matches(trimmed)
    }

    fun isValidPlayStoreUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.length in 35..300 && PLAY_URL_REGEX.matches(trimmed) && !trimmed.contains(" ")
    }

    fun isValidIconUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.length in 10..500 && ICON_URL_REGEX.matches(trimmed)
    }

    fun extractPackageNameFromUrl(url: String, fallbackName: String = ""): String {
        val trimmed = url.trim()
        val idMatch = Regex("[?&]id=([a-zA-Z0-9._\\-]+)").find(trimmed)?.groupValues?.getOrNull(1)
        if (!idMatch.isNullOrBlank() && idMatch.length >= 3) {
            return idMatch.take(120)
        }
        val slug = fallbackName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").ifBlank { "app" }
        return "com.testcircle.$slug".take(120)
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
        val x = com.example.ui.i18n.localizedExtrasForCode(com.example.ui.i18n.ActiveLanguageHolder.code)
        return try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)?.lowercase(Locale.ROOT) ?: ""
            if (mimeType !in ALLOWED_IMAGE_MIME_TYPES) {
                return Result.failure(IllegalArgumentException(x.errImageFormat))
            }

            resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0) {
                        val size = cursor.getLong(sizeIdx)
                        if (size > MAX_RAW_IMAGE_BYTES) {
                            return Result.failure(IllegalArgumentException(x.errImageSize))
                        }
                    }
                }
            }

            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalArgumentException(x.errImageRead))
            if (rawBytes.size > MAX_RAW_IMAGE_BYTES) {
                return Result.failure(IllegalArgumentException(x.errImageSize))
            }

            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return Result.failure(IllegalArgumentException(x.errImageInvalid))

            val scaled = Bitmap.createScaledBitmap(bitmap, 64, 64, true)
            val webpBytes = compressBitmapToWebpUnderLimit(scaled, MAX_ICON_COMPRESSED_BYTES)
            if (scaled != bitmap) scaled.recycle()
            bitmap.recycle()

            if (webpBytes == null) {
                return Result.failure(IllegalArgumentException(x.errImageCompressedSize))
            }
            val encoded = Base64.encodeToString(webpBytes, Base64.NO_WRAP)
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    if (com.example.ui.i18n.ActiveLanguageHolder.code == "en") {
                        e.localizedMessage ?: x.errImageProcess
                    } else {
                        x.errImageProcess
                    }
                )
            )
        }
    }

    fun compressBitmapToWebpUnderLimit(bitmap: Bitmap, maxBytes: Int = MAX_ICON_COMPRESSED_BYTES): ByteArray? {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val qualities = listOf(85, 70, 55, 40, 25, 15)
        for (quality in qualities) {
            val out = ByteArrayOutputStream()
            val ok = bitmap.compress(format, quality, out)
            val bytes = out.toByteArray()
            if (ok && bytes.isNotEmpty() && bytes.size <= maxBytes) {
                return bytes
            }
        }
        return null
    }
}

data class PackDaySlot(
    val dayNumber: Int,
    val dateLabel: String,
    val status: String, // "UPCOMING", "TODAY", "CHECKED_IN", "MISSED"
    val checkIn: DailyCheckIn?
)

object DateTimeUtils {
    private fun activeLocale(): Locale {
        val code = com.example.ui.i18n.ActiveLanguageHolder.code
        return Locale.forLanguageTag(code)
    }

    fun formatDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate()
            ?: return com.example.ui.i18n.localizedExtrasForCode(com.example.ui.i18n.ActiveLanguageHolder.code).pendingLabel
        return SimpleDateFormat("MMM d, yyyy", activeLocale()).format(date)
    }

    fun formatTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return ""
        return SimpleDateFormat("h:mm a", activeLocale()).format(date)
    }

    fun formatDateTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate()
            ?: return com.example.ui.i18n.localizedExtrasForCode(com.example.ui.i18n.ActiveLanguageHolder.code).pendingLabel
        val loc = activeLocale()
        val shortDate = SimpleDateFormat("MMM d", loc).format(date)
        val time = SimpleDateFormat("h:mm a", loc).format(date)
        return "$shortDate, $time"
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
        val loc = activeLocale()
        val shortFmt = SimpleDateFormat("MMM d", loc)
        val dayFmt = com.example.ui.i18n.localizedExtrasForCode(com.example.ui.i18n.ActiveLanguageHolder.code).dayPrefixFormat

        val totalDays = pack.durationDays.coerceIn(1, 14)
        val cal = Calendar.getInstance()
        return (1..totalDays).map { day ->
            val dateLabel = if (startMillis != null) {
                cal.timeInMillis = startMillis
                cal.add(Calendar.DAY_OF_YEAR, day - 1)
                shortFmt.format(cal.time)
            } else {
                String.format(loc, dayFmt, day)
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

    fun computeTimestampHoursFromNow(hours: Int = 24): Timestamp {
        return Timestamp(Date(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(hours.toLong())))
    }

    fun formatCountdownHms(targetTimestamp: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
        val targetMillis = targetTimestamp?.toDate()?.time ?: return "00:00:00"
        val remaining = (targetMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = remaining / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    fun formatExpiryCountdown(expiresAt: Timestamp?, nowMillis: Long = System.currentTimeMillis()): String {
        val code = com.example.ui.i18n.ActiveLanguageHolder.code
        if (code != "en") {
            return com.example.ui.i18n.appStringsForCode(code).formatExpiryCountdown(expiresAt, nowMillis)
        }
        val targetMillis = expiresAt?.toDate()?.time ?: return "Active for 7 days"
        val remaining = targetMillis - nowMillis
        if (remaining <= 0L) return "Listing expired"
        val days = TimeUnit.MILLISECONDS.toDays(remaining)
        return when {
            days >= 1L -> "Expires in $days day${if (days == 1L) "" else "s"}"
            else -> {
                val hours = TimeUnit.MILLISECONDS.toHours(remaining).coerceAtLeast(1L)
                "Expires in $hours hour${if (hours == 1L) "" else "s"}"
            }
        }
    }
}

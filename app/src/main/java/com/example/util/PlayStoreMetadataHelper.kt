package com.example.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object PlayStoreMetadataHelper {
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val OG_IMAGE_PRIMARY = Regex(
        """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val OG_IMAGE_ALT = Regex(
        """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""",
        RegexOption.IGNORE_CASE
    )
    private val TWITTER_IMAGE_PRIMARY = Regex(
        """<meta[^>]+name=["']twitter:image["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val PLAY_LH_ICON_REGEX = Regex(
        """https://play-lh\.googleusercontent\.com/[a-zA-Z0-9_\-=./]+""",
        RegexOption.IGNORE_CASE
    )

    suspend fun fetchIconUrl(playStoreUrl: String): Result<String> = withContext(Dispatchers.IO) {
        if (!Validators.isValidPlayStoreUrl(playStoreUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Google Play URL"))
        }
        runCatching {
            val request = Request.Builder()
                .url(playStoreUrl.trim())
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val html = response.body?.string().orEmpty()
                val extracted = extractIconUrlFromHtml(html)
                if (extracted.isNullOrBlank() || !Validators.isValidIconUrl(extracted)) {
                    error("No icon metadata found")
                }
                extracted
            }
        }
    }

    internal fun extractIconUrlFromHtml(html: String): String? {
        if (html.isBlank()) return null
        val candidates = listOfNotNull(
            OG_IMAGE_PRIMARY.find(html)?.groupValues?.getOrNull(1),
            OG_IMAGE_ALT.find(html)?.groupValues?.getOrNull(1),
            TWITTER_IMAGE_PRIMARY.find(html)?.groupValues?.getOrNull(1),
            PLAY_LH_ICON_REGEX.find(html)?.value
        )
        for (raw in candidates) {
            val normalized = normalizeUrl(raw)
            if (normalized != null && Validators.isValidIconUrl(normalized)) {
                return normalized
            }
        }
        return null
    }

    private fun normalizeUrl(raw: String): String? {
        val cleaned = raw.trim().replace("&amp;", "&")
        val full = when {
            cleaned.startsWith("//") -> "https:$cleaned"
            cleaned.startsWith("http://") -> "https://${cleaned.removePrefix("http://")}"
            cleaned.startsWith("https://") -> cleaned
            else -> return null
        }
        return full.takeIf { it.length <= 500 }
    }
}

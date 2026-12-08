package com.example.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.ui.i18n.ActiveLanguageHolder
import java.util.Locale

data class WorldLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String
)

object WorldLanguages {

    val all: List<WorldLanguage> = listOf(
        WorldLanguage("en", "English", "English"),
        WorldLanguage("hi", "Hindi", "हिन्दी"),
        WorldLanguage("ar", "Arabic", "العربية"),
        WorldLanguage("es", "Spanish", "Español"),
        WorldLanguage("fr", "French", "Français"),
        WorldLanguage("de", "German", "Deutsch"),
        WorldLanguage("pt", "Portuguese", "Português"),
        WorldLanguage("ru", "Russian", "Русский"),
        WorldLanguage("id", "Indonesian", "Bahasa Indonesia"),
        WorldLanguage("tr", "Turkish", "Türkçe"),
        WorldLanguage("vi", "Vietnamese", "Tiếng Việt"),
        WorldLanguage("bn", "Bengali", "বাংলা"),
        WorldLanguage("ta", "Tamil", "தமிழ்"),
        WorldLanguage("te", "Telugu", "తెలుగు"),
        WorldLanguage("mr", "Marathi", "मराठी"),
        WorldLanguage("gu", "Gujarati", "ગુજરાતી"),
        WorldLanguage("ur", "Urdu", "اردو"),
        WorldLanguage("ja", "Japanese", "日本語"),
        WorldLanguage("ko", "Korean", "한국어"),
        WorldLanguage("zh", "Chinese", "中文"),
        WorldLanguage("it", "Italian", "Italiano"),
        WorldLanguage("nl", "Dutch", "Nederlands"),
        WorldLanguage("pl", "Polish", "Polski"),
        WorldLanguage("th", "Thai", "ไทย"),
        WorldLanguage("uk", "Ukrainian", "Українська"),
        WorldLanguage("fa", "Persian", "فارسی"),
        WorldLanguage("sw", "Swahili", "Kiswahili"),
        WorldLanguage("ms", "Malay", "Bahasa Melayu"),
        WorldLanguage("fil", "Filipino", "Filipino"),
        WorldLanguage("ro", "Romanian", "Română"),
        WorldLanguage("cs", "Czech", "Čeština"),
        WorldLanguage("el", "Greek", "Ελληνικά"),
        WorldLanguage("he", "Hebrew", "עברית"),
        WorldLanguage("sv", "Swedish", "Svenska"),
        WorldLanguage("da", "Danish", "Dansk"),
        WorldLanguage("nb", "Norwegian", "Norsk"),
        WorldLanguage("fi", "Finnish", "Suomi"),
        WorldLanguage("hu", "Hungarian", "Magyar"),
        WorldLanguage("ne", "Nepali", "नेपाली"),
        WorldLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ"),
        WorldLanguage("kn", "Kannada", "ಕನ್ನಡ"),
        WorldLanguage("ml", "Malayalam", "മലയാളം"),
        WorldLanguage("bg", "Bulgarian", "Български"),
        WorldLanguage("hr", "Croatian", "Hrvatski")
    )

    fun findByCode(code: String): WorldLanguage {
        val normalized = code.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        return all.firstOrNull { it.code.lowercase(Locale.ROOT) == normalized }
            ?: WorldLanguage(code, code.uppercase(Locale.ROOT), code)
    }

    fun applyAppLocale(context: Context, langCode: String) {
        val clean = langCode.trim().ifBlank { "en" }
        ActiveLanguageHolder.set(clean)
        runCatching { Locale.setDefault(Locale.forLanguageTag(clean)) }
        val targetTags = LocaleListCompat.forLanguageTags(clean).toLanguageTags()
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (!currentTags.equals(targetTags, ignoreCase = true)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(clean))
        }
    }
}

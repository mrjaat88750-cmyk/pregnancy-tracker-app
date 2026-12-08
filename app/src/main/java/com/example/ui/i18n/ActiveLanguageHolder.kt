package com.example.ui.i18n

object ActiveLanguageHolder {
    @Volatile
    var code: String = "en"
        private set

    fun set(languageCode: String) {
        val clean = languageCode.trim().ifBlank { "en" }
        code = clean
    }
}

package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.example.data.local.PreferencesManager
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.navigation.TestCircleAppRoot
import java.util.Locale

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = PreferencesManager(applicationContext)
        val savedCode = prefs.getSyncLanguageCode()
        ActiveLanguageHolder.set(savedCode)
        runCatching { Locale.setDefault(Locale.forLanguageTag(savedCode)) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TestCircleAppRoot()
        }
    }
}

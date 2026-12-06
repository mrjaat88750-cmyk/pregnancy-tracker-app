package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.testCircleDataStore: DataStore<Preferences> by preferencesDataStore(name = "testcircle_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "en",
    val notifyMaster: Boolean = true,
    val notifyNewPacks: Boolean = true,
    val notifyMembership: Boolean = true,
    val notifyPackStarting: Boolean = true,
    val notifyDailyReminder: Boolean = true,
    val notifyNewFeedback: Boolean = true,
    val notifyPackCompleted: Boolean = true,
    val notifySecurityUpdates: Boolean = true,
    val hideBioFromPublic: Boolean = false,
    val mutedRoomIds: Set<String> = emptySet()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val NOTIFY_MASTER = booleanPreferencesKey("notify_master")
        val NOTIFY_NEW_PACKS = booleanPreferencesKey("notify_new_packs")
        val NOTIFY_MEMBERSHIP = booleanPreferencesKey("notify_membership")
        val NOTIFY_PACK_STARTING = booleanPreferencesKey("notify_pack_starting")
        val NOTIFY_DAILY_REMINDER = booleanPreferencesKey("notify_daily_reminder")
        val NOTIFY_NEW_FEEDBACK = booleanPreferencesKey("notify_new_feedback")
        val NOTIFY_PACK_COMPLETED = booleanPreferencesKey("notify_pack_completed")
        val NOTIFY_SECURITY = booleanPreferencesKey("notify_security")
        val HIDE_BIO_PUBLIC = booleanPreferencesKey("hide_bio_public")
        val MUTED_ROOMS = stringSetPreferencesKey("muted_rooms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.testCircleDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = theme,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            notifyMaster = prefs[Keys.NOTIFY_MASTER] ?: true,
            notifyNewPacks = prefs[Keys.NOTIFY_NEW_PACKS] ?: true,
            notifyMembership = prefs[Keys.NOTIFY_MEMBERSHIP] ?: true,
            notifyPackStarting = prefs[Keys.NOTIFY_PACK_STARTING] ?: true,
            notifyDailyReminder = prefs[Keys.NOTIFY_DAILY_REMINDER] ?: true,
            notifyNewFeedback = prefs[Keys.NOTIFY_NEW_FEEDBACK] ?: true,
            notifyPackCompleted = prefs[Keys.NOTIFY_PACK_COMPLETED] ?: true,
            notifySecurityUpdates = prefs[Keys.NOTIFY_SECURITY] ?: true,
            hideBioFromPublic = prefs[Keys.HIDE_BIO_PUBLIC] ?: false,
            mutedRoomIds = prefs[Keys.MUTED_ROOMS] ?: emptySet()
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.testCircleDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.testCircleDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.testCircleDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun updateNotificationPreference(key: String, enabled: Boolean) {
        context.testCircleDataStore.edit { prefs ->
            when (key) {
                "master" -> prefs[Keys.NOTIFY_MASTER] = enabled
                "new_packs" -> prefs[Keys.NOTIFY_NEW_PACKS] = enabled
                "membership" -> prefs[Keys.NOTIFY_MEMBERSHIP] = enabled
                "starting" -> prefs[Keys.NOTIFY_PACK_STARTING] = enabled
                "daily" -> prefs[Keys.NOTIFY_DAILY_REMINDER] = enabled
                "feedback" -> prefs[Keys.NOTIFY_NEW_FEEDBACK] = enabled
                "completed" -> prefs[Keys.NOTIFY_PACK_COMPLETED] = enabled
                "security" -> prefs[Keys.NOTIFY_SECURITY] = enabled
            }
        }
    }

    suspend fun setHideBioFromPublic(hide: Boolean) {
        context.testCircleDataStore.edit { it[Keys.HIDE_BIO_PUBLIC] = hide }
    }

    suspend fun toggleRoomMuted(roomId: String) {
        context.testCircleDataStore.edit { prefs ->
            val current = prefs[Keys.MUTED_ROOMS] ?: emptySet()
            prefs[Keys.MUTED_ROOMS] = if (roomId in current) current - roomId else current + roomId
        }
    }
}

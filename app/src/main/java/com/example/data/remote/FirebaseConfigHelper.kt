package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

data class FirebaseConfigStatus(
    val hasFirebaseApp: Boolean,
    val hasGoogleAppId: Boolean,
    val hasWebClientId: Boolean,
    val firestoreDatabaseId: String,
    val missingItems: List<String>
) {
    val isConfigured: Boolean
        get() = hasFirebaseApp && hasGoogleAppId && hasWebClientId && missingItems.isEmpty()
}

object FirebaseConfigHelper {
    private const val CACHE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB offline cache
    private val configuredDbs = mutableSetOf<String>()

    fun isPlaceholderValue(value: String?): Boolean {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) return true
        val lower = trimmed.lowercase()
        return lower.contains("placeholder") ||
            lower.contains("remixed") ||
            lower.contains("your_") ||
            lower.contains("replace_") ||
            lower == "null"
    }

    fun getWebClientId(context: Context): String? =
        readStringResource(context, "default_web_client_id")

    fun getGoogleAppId(context: Context): String? =
        readStringResource(context, "google_app_id")

    fun getGoogleApiKey(context: Context): String? =
        readStringResource(context, "google_api_key")

    fun readStringResource(context: Context, name: String): String? {
        val appContext = context.applicationContext
        val resId = appContext.resources.getIdentifier(name, "string", appContext.packageName)
            .takeIf { it != 0 }
            ?: appContext.resources.getIdentifier(name, "string", "com.example").takeIf { it != 0 }
            ?: runCatching { R.string::class.java.getField(name).getInt(null) }.getOrDefault(0)
        if (resId == 0) return null
        return runCatching { appContext.getString(resId) }.getOrNull()
    }

    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isNotEmpty()) return true

        val defaultInit = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
        if (defaultInit != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
            return true
        }

        val appId = getGoogleAppId(appContext)?.trim().orEmpty()
        val apiKey = getGoogleApiKey(appContext)?.trim().orEmpty()
        if (isPlaceholderValue(appId) || isPlaceholderValue(apiKey)) {
            return false
        }

        val optionsBuilder = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)

        readStringResource(appContext, "project_id")?.takeUnless { isPlaceholderValue(it) }?.let {
            optionsBuilder.setProjectId(it.trim())
        }
        readStringResource(appContext, "gcm_defaultSenderId")?.takeUnless { isPlaceholderValue(it) }?.let {
            optionsBuilder.setGcmSenderId(it.trim())
        }
        readStringResource(appContext, "google_storage_bucket")?.takeUnless { isPlaceholderValue(it) }?.let {
            optionsBuilder.setStorageBucket(it.trim())
        }
        readStringResource(appContext, "firebase_database_url")?.takeUnless { isPlaceholderValue(it) }?.let {
            optionsBuilder.setDatabaseUrl(it.trim())
        }

        return runCatching {
            FirebaseApp.initializeApp(appContext, optionsBuilder.build())
            FirebaseApp.getApps(appContext).isNotEmpty()
        }.getOrDefault(false)
    }

    fun inspect(context: Context): FirebaseConfigStatus {
        val appContext = context.applicationContext
        val appsInitialized = ensureInitialized(appContext)

        val googleAppId = getGoogleAppId(appContext)
        val hasGoogleAppId = !isPlaceholderValue(googleAppId)

        val webClientId = getWebClientId(appContext)
        val hasWebClientId = !isPlaceholderValue(webClientId)

        val rawDbId = readStringResource(appContext, "firestore_database_id")?.trim().orEmpty()
        val dbId = if (rawDbId.isEmpty() || rawDbId == "(default)") "(default)" else rawDbId

        val missing = buildList {
            if (!hasGoogleAppId || !appsInitialized) {
                add("Valid Firebase app configuration (app/google-services.json with matching package name)")
            }
            if (!hasWebClientId) {
                add("Google Sign-In OAuth Web Client ID (default_web_client_id from google-services.json)")
            }
        }

        return FirebaseConfigStatus(
            hasFirebaseApp = appsInitialized,
            hasGoogleAppId = hasGoogleAppId,
            hasWebClientId = hasWebClientId,
            firestoreDatabaseId = dbId,
            missingItems = missing
        )
    }

    fun getFirestore(context: Context): FirebaseFirestore {
        val appContext = context.applicationContext
        ensureInitialized(appContext)
        val dbId = readStringResource(appContext, "firestore_database_id")?.trim().orEmpty()
        val key = if (dbId.isNotEmpty() && dbId != "(default)") dbId else "(default)"
        val instance = if (key != "(default)") {
            FirebaseFirestore.getInstance(key)
        } else {
            FirebaseFirestore.getInstance()
        }
        synchronized(configuredDbs) {
            if (key !in configuredDbs) {
                runCatching {
                    instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(CACHE_SIZE_BYTES)
                                .build()
                        )
                        .build()
                }
                configuredDbs.add(key)
            }
        }
        return instance
    }
}

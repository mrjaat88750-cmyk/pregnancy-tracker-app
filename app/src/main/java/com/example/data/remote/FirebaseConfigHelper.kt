package com.example.data.remote

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore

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
        runCatching { context.applicationContext.getString(R.string.default_web_client_id) }.getOrNull()

    fun getGoogleAppId(context: Context): String? =
        runCatching { context.applicationContext.getString(R.string.google_app_id) }.getOrNull()

    fun getGoogleApiKey(context: Context): String? =
        runCatching { context.applicationContext.getString(R.string.google_api_key) }.getOrNull()

    fun readStringResource(context: Context, name: String): String? {
        val appContext = context.applicationContext
        val directId = when (name) {
            "default_web_client_id" -> R.string.default_web_client_id
            "google_app_id" -> R.string.google_app_id
            "google_api_key" -> R.string.google_api_key
            "firestore_database_id" -> R.string.firestore_database_id
            "project_id" -> R.string.project_id
            "gcm_defaultSenderId" -> R.string.gcm_defaultSenderId
            "google_storage_bucket" -> R.string.google_storage_bucket
            "firebase_database_url" -> R.string.firebase_database_url
            else -> appContext.resources.getIdentifier(name, "string", appContext.packageName)
        }
        if (directId == 0) return null
        return runCatching { appContext.getString(directId) }.getOrNull()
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
        return if (dbId.isNotEmpty() && dbId != "(default)") {
            FirebaseFirestore.getInstance(dbId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }
}

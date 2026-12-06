package com.example.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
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

    fun readStringResource(context: Context, name: String): String? {
        val resId = context.resources.getIdentifier(name, "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()
    }

    fun inspect(context: Context): FirebaseConfigStatus {
        val appContext = context.applicationContext
        val appsInitialized = runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            FirebaseApp.getApps(appContext).isNotEmpty()
        }.getOrDefault(false)

        val googleAppId = readStringResource(appContext, "google_app_id")
        val hasGoogleAppId = !isPlaceholderValue(googleAppId)

        val webClientId = readStringResource(appContext, "default_web_client_id")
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
        val dbId = readStringResource(context.applicationContext, "firestore_database_id")?.trim().orEmpty()
        return if (dbId.isNotEmpty() && dbId != "(default)") {
            FirebaseFirestore.getInstance(dbId)
        } else {
            FirebaseFirestore.getInstance()
        }
    }
}

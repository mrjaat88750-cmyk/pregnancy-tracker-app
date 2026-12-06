package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppCategory
import com.example.data.model.AppStatus
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.Validators
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observePublishedApps(): Flow<List<SubmittedApp>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "apps"
        emitAll(
            db.collection(path)
                .whereEqualTo("status", AppStatus.PUBLISHED.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubmittedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyApps(uid: String): Flow<List<SubmittedApp>> = flow {
        require(uid.isNotBlank())
        val path = "apps"
        emitAll(
            db.collection(path)
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubmittedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeApp(appId: String): Flow<SubmittedApp?> = flow {
        require(appId.isNotBlank())
        val path = "apps/$appId"
        emitAll(
            db.collection("apps").document(appId)
                .snapshots()
                .map { it.toObject(SubmittedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppFeedback(appId: String): Flow<List<TestingFeedback>> = flow {
        require(appId.isNotBlank())
        val path = "testingFeedback"
        emitAll(
            db.collection(path)
                .whereEqualTo("appId", appId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TestingFeedback::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitApp(
        appName: String,
        developerName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        category: AppCategory,
        testingInstructions: String,
        testingContact: String,
        iconBase64: String,
        status: AppStatus
    ): Result<String> {
        var docPath = "apps"
        return try {
            val uid = requireUserId()
            val cleanName = appName.trim()
            val cleanDev = developerName.trim()
            val cleanPkg = packageName.trim()
            val cleanUrl = playStoreUrl.trim()
            val cleanDesc = description.trim()
            val cleanInstr = testingInstructions.trim()
            val cleanContact = testingContact.trim().take(120)

            require(cleanName.length in 2..60) { "App name must be 2 to 60 characters." }
            require(cleanDev.length in 2..60) { "Developer name must be 2 to 60 characters." }
            require(Validators.isValidPackageName(cleanPkg)) {
                "Package name must follow Android reverse-domain format (e.g., com.studio.myapp)."
            }
            require(Validators.isValidPlayStoreUrl(cleanUrl)) {
                "Enter a valid Google Play URL (https://play.google.com/store/apps/details?id=...)."
            }
            require(cleanDesc.length in 10..1000) { "Description must be 10 to 1000 characters." }
            require(cleanInstr.length in 10..1500) { "Testing instructions must be 10 to 1500 characters." }

            // Prevent duplicate package submissions across published apps or the user's own drafts
            val existingPublished = db.collection("apps")
                .whereEqualTo("status", AppStatus.PUBLISHED.name)
                .whereEqualTo("packageName", cleanPkg)
                .get()
                .await()
            if (!existingPublished.isEmpty) {
                return Result.failure(IllegalStateException("An app with package '$cleanPkg' is already published on TestCircle."))
            }

            val existingOwn = db.collection("apps")
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("packageName", cleanPkg)
                .get()
                .await()
            if (!existingOwn.isEmpty) {
                return Result.failure(IllegalStateException("You already have an app listing for '$cleanPkg'. Edit it from My Apps."))
            }

            val docRef = db.collection("apps").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "ownerId" to uid,
                "appName" to cleanName,
                "developerName" to cleanDev,
                "packageName" to cleanPkg,
                "playStoreUrl" to cleanUrl,
                "description" to cleanDesc,
                "category" to category.displayName,
                "testingInstructions" to cleanInstr,
                "status" to status.name,
                "volunteersCount" to 0,
                "testingActivityCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanContact.isNotEmpty()) payload["testingContact"] = cleanContact
            if (iconBase64.isNotEmpty()) payload["iconBase64"] = iconBase64

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateApp(
        appId: String,
        appName: String,
        developerName: String,
        packageName: String,
        playStoreUrl: String,
        description: String,
        category: AppCategory,
        testingInstructions: String,
        testingContact: String,
        iconBase64: String,
        status: AppStatus
    ): Result<Unit> {
        val docPath = "apps/$appId"
        return try {
            requireUserId()
            require(appId.isNotBlank()) { "App ID is required." }
            val cleanName = appName.trim()
            val cleanDev = developerName.trim()
            val cleanPkg = packageName.trim()
            val cleanUrl = playStoreUrl.trim()
            val cleanDesc = description.trim()
            val cleanInstr = testingInstructions.trim()
            val cleanContact = testingContact.trim().take(120)

            require(cleanName.length in 2..60) { "App name must be 2 to 60 characters." }
            require(cleanDev.length in 2..60) { "Developer name must be 2 to 60 characters." }
            require(Validators.isValidPackageName(cleanPkg)) { "Invalid Android package name." }
            require(Validators.isValidPlayStoreUrl(cleanUrl)) { "Invalid Google Play URL." }
            require(cleanDesc.length in 10..1000) { "Description must be 10 to 1000 characters." }
            require(cleanInstr.length in 10..1500) { "Testing instructions must be 10 to 1500 characters." }

            val updates = mapOf(
                "appName" to cleanName,
                "developerName" to cleanDev,
                "packageName" to cleanPkg,
                "playStoreUrl" to cleanUrl,
                "description" to cleanDesc,
                "category" to category.displayName,
                "testingInstructions" to cleanInstr,
                "testingContact" to cleanContact,
                "iconBase64" to iconBase64,
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("apps").document(appId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteApp(appId: String): Result<Unit> {
        val docPath = "apps/$appId"
        return try {
            requireUserId()
            require(appId.isNotBlank())
            db.collection("apps").document(appId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}

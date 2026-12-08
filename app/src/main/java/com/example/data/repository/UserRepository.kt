package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.AppStats
import com.example.data.model.NotificationType
import com.example.data.model.PublicProfile
import com.example.data.model.SparksTransaction
import com.example.data.model.TrustHistoryEntry
import com.example.data.model.TrustLevel
import com.example.data.model.UserAccount
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.i18n.localizedExtrasForCode
import com.example.util.AppVerificationHelper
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

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(FirebaseConfigHelper.getFirestore(context))

    private fun x() = localizedExtrasForCode(ActiveLanguageHolder.code)

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException(x().errSignInRequired)

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppStats(): Flow<AppStats?> = flow {
        val path = "config/appStats"
        emitAll(
            db.collection("config").document("appStats")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AppStats::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        AppStats(totalUsers = 0, totalListedApps = 0)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observePublicProfile(memberId: String): Flow<PublicProfile?> = flow {
        require(memberId.isNotBlank()) { "Member ID must not be blank" }
        val path = "users/$memberId/public/profile"
        emitAll(
            db.collection("users").document(memberId)
                .collection("public").document("profile")
                .snapshots()
                .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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

    suspend fun createUserProfile(
        displayName: String,
        email: String,
        avatarUrl: String,
        bio: String,
        ageConfirmed18Plus: Boolean,
        privacyConsentAccepted: Boolean
    ): Result<Unit> {
        val lx = x()
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(lx.errSignInRequired))
        val cleanName = displayName.trim().take(50)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException(lx.errProfileNameLength))
        }
        if (!ageConfirmed18Plus) {
            return Result.failure(IllegalArgumentException(lx.errAgeConfirmRequired))
        }
        if (!privacyConsentAccepted) {
            return Result.failure(IllegalArgumentException(lx.errPrivacyRequired))
        }

        val userPath = "users/$uid"
        return try {
            val statsRef = db.collection("config").document("appStats")
            var earlyBirdEligible = false
            db.runTransaction { tx ->
                val statsSnap = tx.get(statsRef)
                if (!statsSnap.exists()) {
                    earlyBirdEligible = true
                    tx.set(
                        statsRef,
                        mapOf(
                            "totalUsers" to 1,
                            "totalListedApps" to 0,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val curUsers = (statsSnap.getLong("totalUsers") ?: 0L).toInt()
                    val curApps = (statsSnap.getLong("totalListedApps") ?: 0L).toInt()
                    earlyBirdEligible = curUsers < AppVerificationHelper.EARLY_BIRD_USER_LIMIT &&
                        curApps < AppVerificationHelper.EARLY_BIRD_USER_LIMIT
                    tx.update(
                        statsRef,
                        mapOf(
                            "totalUsers" to curUsers + 1,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")
            val trustRef = db.collection("trustHistory").document("${uid}_welcome_INITIAL_VERIFIED")
            val earlyBirdRef = db.collection("sparksTransactions").document("${uid}_welcome_EARLY_BIRD_BONUS")
            val notifRef = db.collection("notifications").document()

            val isAdmin = AppVerificationHelper.isAdminEmail(email) || AppVerificationHelper.isAdminEmail(auth.currentUser?.email)
            val initialCoins = when {
                isAdmin -> AppVerificationHelper.ADMIN_UNLIMITED_COINS
                earlyBirdEligible -> AppVerificationHelper.EARLY_BIRD_BONUS_COINS
                else -> 0
            }

            val privatePayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "email" to email.trim().take(160),
                "avatarUrl" to avatarUrl.trim().take(500),
                "bio" to bio.trim().take(300),
                "ageConfirmed18Plus" to true,
                "privacyConsentAccepted" to true,
                "sparksBalance" to initialCoins,
                "trustScore" to 50,
                "trustLevel" to TrustLevel.NEWCOMER.name,
                "packsJoinedCount" to 0,
                "completedPacksCount" to 0,
                "totalCheckInsCount" to 0,
                "notificationsEnabled" to true,
                "onboardingComplete" to false,
                "verifiedCleanDeveloper" to false,
                "uninstallWarningsCount" to 0,
                "earlyUninstallWarningActive" to false,
                "warningMessage" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicPayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "avatarUrl" to avatarUrl.trim().take(500),
                "bio" to bio.trim().take(300),
                "trustScore" to 50,
                "trustLevel" to TrustLevel.NEWCOMER.name,
                "packsJoinedCount" to 0,
                "completedPacksCount" to 0,
                "verifiedCleanDeveloper" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val trustPayload = mapOf(
                "userId" to uid,
                "delta" to 0,
                "newScore" to 50,
                "reason" to "INITIAL_VERIFIED",
                "description" to "Verified Google account joined TestCircle community",
                "referenceId" to "welcome",
                "createdAt" to FieldValue.serverTimestamp()
            )

            batch.set(userRef, privatePayload)
            batch.set(publicRef, publicPayload)
            batch.set(trustRef, trustPayload)
            if (!isAdmin && earlyBirdEligible) {
                batch.set(
                    earlyBirdRef,
                    mapOf(
                        "userId" to uid,
                        "amount" to AppVerificationHelper.EARLY_BIRD_BONUS_COINS,
                        "type" to "EARN",
                        "reason" to "EARLY_BIRD_BONUS",
                        "description" to "First 500 Users Offer: +300 Free Coins bonus",
                        "referenceId" to "welcome",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "type" to NotificationType.SPARKS_EARNED.name,
                        "title" to "300 Free Coins Credited!",
                        "body" to "Welcome! You received 300 Free Coins (First 500 Users Offer)!",
                        "sparksAmount" to AppVerificationHelper.EARLY_BIRD_BONUS_COINS,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun completeGroupOnboarding(): Result<Unit> {
        val lx = x()
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(lx.errSignInRequired))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException(lx.errProfileNotFound)
                }
                val alreadyComplete = userSnap.getBoolean("onboardingComplete") ?: false
                val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                    AppVerificationHelper.isAdminEmail(userSnap.getString("email"))

                if (!alreadyComplete) {
                    val updates = mutableMapOf<String, Any>(
                        "onboardingComplete" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isAdmin) {
                        updates["sparksBalance"] = AppVerificationHelper.ADMIN_UNLIMITED_COINS
                    }
                    tx.update(userRef, updates)
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun ensureAdminUnlimitedCoins() {
        val user = auth.currentUser ?: return
        if (!AppVerificationHelper.isAdminEmail(user.email)) return
        runCatching {
            val userRef = db.collection("users").document(user.uid)
            val snap = userRef.get().await()
            if (snap.exists()) {
                val current = snap.getLong("sparksBalance") ?: 0L
                if (current < AppVerificationHelper.ADMIN_UNLIMITED_COINS) {
                    userRef.update(
                        mapOf(
                            "sparksBalance" to AppVerificationHelper.ADMIN_UNLIMITED_COINS,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        avatarUrl: String,
        hideBioPublicly: Boolean
    ): Result<Unit> {
        val lx = x()
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(lx.errSignInRequired))
        val cleanName = displayName.trim().take(50)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException(lx.errProfileNameLength))
        }
        val cleanBio = bio.trim().take(300)
        val cleanAvatar = avatarUrl.trim().take(500)
        val userPath = "users/$uid"
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")

            batch.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "avatarUrl" to cleanAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                publicRef,
                mapOf(
                    "displayName" to cleanName,
                    "bio" to if (hideBioPublicly) "" else cleanBio,
                    "avatarUrl" to cleanAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(x().errSignInRequired))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "notificationsEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSparksTransactions(uid: String): Flow<List<SparksTransaction>> = flow {
        require(uid.isNotBlank())
        val path = "sparksTransactions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SparksTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeTrustHistory(uid: String): Flow<List<TrustHistoryEntry>> = flow {
        require(uid.isNotBlank())
        val path = "trustHistory"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TrustHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeNotifications(uid: String, limit: Long = 25L): Flow<List<AppNotification>> = flow {
        require(uid.isNotBlank())
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .limit(limit.coerceIn(10L, 150L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException(x().errSignInRequired))
        val path = "notifications/$notificationId"
        return try {
            db.collection("notifications").document(notificationId)
                .update("readFlag", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(unreadIds: List<String>): Result<Unit> {
        if (unreadIds.isEmpty()) return Result.success(Unit)
        return try {
            requireUserId()
            val batch = db.batch()
            unreadIds.take(400).forEach { id ->
                batch.update(db.collection("notifications").document(id), "readFlag", true)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndData(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException(x().errSignInRequired))
        val uid = user.uid
        return try {
            val batch = db.batch()

            // Delete user's submitted apps
            val myApps = db.collection("apps").whereEqualTo("ownerId", uid).get().await()
            myApps.documents.forEach { batch.delete(it.reference) }

            // Delete user's notifications, check-ins, feedback, sparks, trust, blocks
            val myNotifs = db.collection("notifications").whereEqualTo("userId", uid).get().await()
            myNotifs.documents.forEach { batch.delete(it.reference) }

            val myCheckIns = db.collection("dailyCheckIns").whereEqualTo("userId", uid).get().await()
            myCheckIns.documents.forEach { batch.delete(it.reference) }

            val mySparks = db.collection("sparksTransactions").whereEqualTo("userId", uid).get().await()
            mySparks.documents.forEach { batch.delete(it.reference) }

            val myTrust = db.collection("trustHistory").whereEqualTo("userId", uid).get().await()
            myTrust.documents.forEach { batch.delete(it.reference) }

            val myBlocks = db.collection("blockedUsers").whereEqualTo("blockerId", uid).get().await()
            myBlocks.documents.forEach { batch.delete(it.reference) }

            val userRef = db.collection("users").document(uid)
            batch.delete(userRef.collection("public").document("profile"))
            batch.delete(userRef)

            batch.commit().await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun cleanupExpiredReadNotifications(uid: String, cutoffMillis: Long) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        runCatching {
            val snap = db.collection("notifications")
                .whereEqualTo("userId", uid)
                .limit(60L)
                .get()
                .await()
            val expiredRead = snap.documents.filter { doc ->
                val isRead = doc.getBoolean("readFlag") == true
                val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                isRead && createdAt != null && createdAt < cutoffMillis
            }
            if (expiredRead.isNotEmpty()) {
                val batch = db.batch()
                expiredRead.take(50).forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }
}

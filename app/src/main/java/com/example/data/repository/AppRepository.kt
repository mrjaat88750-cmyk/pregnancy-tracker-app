package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.db.LocalNotificationEntity
import com.example.data.local.db.LocalTestingHistoryEntity
import com.example.data.local.db.TestCircleDao
import com.example.data.local.db.TestCircleDatabase
import com.example.data.model.AppCategory
import com.example.data.model.AppStatus
import com.example.data.model.InstallVerification
import com.example.data.model.NotificationType
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.i18n.appStringsForCode
import com.example.ui.i18n.localizedExtrasForCode
import com.example.util.AppVerificationHelper
import com.example.util.DateTimeUtils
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
import java.util.Locale

class AppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localDao: TestCircleDao? = null
) {
    constructor(
        context: Context,
        localDao: TestCircleDao? = TestCircleDatabase.getInstance(context).testCircleDao()
    ) : this(FirebaseConfigHelper.getFirestore(context), Firebase.auth, localDao)

    private fun x() = localizedExtrasForCode(ActiveLanguageHolder.code)
    private fun s() = appStringsForCode(ActiveLanguageHolder.code)

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException(x().errSignInRequired)

    fun observePublishedApps(limit: Long = 25L): Flow<List<SubmittedApp>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "apps"
        emitAll(
            db.collection(path)
                .whereIn("status", listOf(AppStatus.LISTED.name, AppStatus.PUBLISHED.name))
                .limit(limit.coerceIn(10L, 150L))
                .snapshots()
                .map { snapshot ->
                    val now = System.currentTimeMillis()
                    snapshot.toObjects(SubmittedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { app ->
                            val exp = app.expiresAt?.toDate()?.time
                            exp == null || exp > now
                        }
                        .sortedByDescending { it.listedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    fun observeMyInstallVerifications(uid: String): Flow<List<InstallVerification>> = flow {
        require(uid.isNotBlank())
        val path = "installVerifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("testerUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(InstallVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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
        iconUrl: String = "",
        status: AppStatus,
        requiresTestLogin: Boolean = false,
        testLoginEmail: String = "",
        testLoginPassword: String = "",
        playConsoleSetupCompleted: Boolean = true
    ): Result<String> {
        var docPath = "apps"
        return try {
            val uid = requireUserId()
            val cleanName = appName.trim()
            val cleanDev = developerName.trim()
            val cleanUrl = playStoreUrl.trim()
            val derivedPkg = packageName.trim().ifBlank {
                Validators.extractPackageNameFromUrl(cleanUrl, cleanName)
            }
            val cleanDesc = description.trim().take(1000)
            val cleanInstr = testingInstructions.trim().take(1500)
            val cleanContact = testingContact.trim().take(120)
            val cleanLoginEmail = if (requiresTestLogin) testLoginEmail.trim().take(160) else ""
            val cleanLoginPass = if (requiresTestLogin) testLoginPassword.trim().take(120) else ""

            val lx = x()
            val ls = s()
            require(cleanName.length in 2..60) { ls.formErrAppName }
            require(cleanDev.length in 2..60) { ls.formErrDevName }
            require(derivedPkg.length in 3..120) { ls.formErrRequired }
            require(Validators.isValidPlayStoreUrl(cleanUrl)) { ls.formErrPlayUrl }
            if (requiresTestLogin) {
                require(cleanLoginEmail.isNotBlank() && cleanLoginPass.isNotBlank()) { ls.formErrLoginCreds }
            }

            // Prevent duplicate package submissions across active listed apps or the user's own library
            val existingPublished = db.collection("apps")
                .whereIn("status", listOf(AppStatus.LISTED.name, AppStatus.PUBLISHED.name))
                .whereEqualTo("packageName", derivedPkg)
                .get()
                .await()
            if (!existingPublished.isEmpty) {
                return Result.failure(
                    IllegalStateException(String.format(Locale.getDefault(), lx.errDuplicatePackageFormat, derivedPkg))
                )
            }

            val existingOwn = db.collection("apps")
                .whereEqualTo("ownerId", uid)
                .whereEqualTo("packageName", derivedPkg)
                .get()
                .await()
            if (!existingOwn.isEmpty) {
                return Result.failure(
                    IllegalStateException(String.format(Locale.getDefault(), lx.errAlreadyOwnPackageFormat, derivedPkg))
                )
            }

            val ownerSnap = db.collection("users").document(uid).get().await()
            val ownerVerifiedClean = ownerSnap.getBoolean("verifiedCleanDeveloper") ?: false

            val docRef = db.collection("apps").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "ownerId" to uid,
                "appName" to cleanName,
                "developerName" to cleanDev,
                "packageName" to derivedPkg,
                "playStoreUrl" to cleanUrl,
                "description" to cleanDesc,
                "category" to category.displayName,
                "testingInstructions" to cleanInstr,
                "requiresTestLogin" to requiresTestLogin,
                "testLoginEmail" to cleanLoginEmail,
                "testLoginPassword" to cleanLoginPass,
                "playConsoleSetupCompleted" to playConsoleSetupCompleted,
                "listingPlan" to "FREE",
                "targetTesters" to 12,
                "testedByUids" to emptyList<String>(),
                "status" to status.name,
                "volunteersCount" to 0,
                "testingActivityCount" to 0,
                "ownerVerifiedClean" to ownerVerifiedClean,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanIconUrl = iconUrl.trim().take(500).takeIf { Validators.isValidIconUrl(it) }.orEmpty()
            val cleanIconBase64 = iconBase64.take(10_000)
            if (cleanContact.isNotEmpty()) payload["testingContact"] = cleanContact
            if (cleanIconBase64.isNotEmpty()) payload["iconBase64"] = cleanIconBase64
            if (cleanIconUrl.isNotEmpty()) payload["iconUrl"] = cleanIconUrl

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
        iconUrl: String = "",
        status: AppStatus,
        requiresTestLogin: Boolean = false,
        testLoginEmail: String = "",
        testLoginPassword: String = "",
        playConsoleSetupCompleted: Boolean = true
    ): Result<Unit> {
        val docPath = "apps/$appId"
        return try {
            requireUserId()
            require(appId.isNotBlank()) { "App ID is required." }
            val cleanName = appName.trim()
            val cleanDev = developerName.trim()
            val cleanUrl = playStoreUrl.trim()
            val derivedPkg = packageName.trim().ifBlank {
                Validators.extractPackageNameFromUrl(cleanUrl, cleanName)
            }
            val cleanDesc = description.trim().take(1000)
            val cleanInstr = testingInstructions.trim().take(1500)
            val cleanContact = testingContact.trim().take(120)
            val cleanLoginEmail = if (requiresTestLogin) testLoginEmail.trim().take(160) else ""
            val cleanLoginPass = if (requiresTestLogin) testLoginPassword.trim().take(120) else ""

            val ls = s()
            require(cleanName.length in 2..60) { ls.formErrAppName }
            require(cleanDev.length in 2..60) { ls.formErrDevName }
            require(derivedPkg.length in 3..120) { ls.formErrRequired }
            require(Validators.isValidPlayStoreUrl(cleanUrl)) { ls.formErrPlayUrl }
            if (requiresTestLogin) {
                require(cleanLoginEmail.isNotBlank() && cleanLoginPass.isNotBlank()) { ls.formErrLoginCreds }
            }

            val cleanIconUrl = iconUrl.trim().take(500).takeIf { Validators.isValidIconUrl(it) }.orEmpty()
            val cleanIconBase64 = iconBase64.take(10_000)
            val updates = mapOf(
                "appName" to cleanName,
                "developerName" to cleanDev,
                "packageName" to derivedPkg,
                "playStoreUrl" to cleanUrl,
                "description" to cleanDesc,
                "category" to category.displayName,
                "testingInstructions" to cleanInstr,
                "testingContact" to cleanContact,
                "iconBase64" to cleanIconBase64,
                "iconUrl" to cleanIconUrl,
                "requiresTestLogin" to requiresTestLogin,
                "testLoginEmail" to cleanLoginEmail,
                "testLoginPassword" to cleanLoginPass,
                "playConsoleSetupCompleted" to playConsoleSetupCompleted,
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

    suspend fun listAppInQuickAppsFreePlan(app: SubmittedApp): Result<Unit> {
        val docPath = "apps/${app.id}"
        return try {
            val uid = requireUserId()
            require(app.id.isNotBlank()) { "App ID is required." }
            require(app.ownerId == uid) { "Only the app owner can list this app." }

            val userRef = db.collection("users").document(uid)
            val appRef = db.collection("apps").document(app.id)
            val txRefId = "${app.id}_${System.currentTimeMillis()}"
            val txRef = db.collection("sparksTransactions").document("${uid}_${txRefId}_QUICK_APP_LISTING")
            val expiresAt = DateTimeUtils.computeEndDateFromNow(14)
            val listingCost = AppVerificationHelper.HOME_LISTING_COINS_COST

            val lx = x()
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val appSnap = tx.get(appRef)
                if (!userSnap.exists() || !appSnap.exists()) {
                    throw IllegalStateException(lx.errAppNotFound)
                }
                val currentStatus = AppStatus.fromString(appSnap.getString("status").orEmpty())
                val currentExp = appSnap.getTimestamp("expiresAt")?.toDate()?.time
                val stillActive = currentStatus.isListed() && (currentExp == null || currentExp > System.currentTimeMillis())
                if (stillActive) {
                    throw IllegalStateException(
                        String.format(Locale.getDefault(), lx.errAlreadyListedFormat, app.appName)
                    )
                }
                val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                    AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                val ownerVerifiedClean = userSnap.getBoolean("verifiedCleanDeveloper") ?: false
                val currentSparks = userSnap.getLong("sparksBalance") ?: 0L
                if (!isAdmin && currentSparks < listingCost.toLong()) {
                    throw IllegalStateException(
                        String.format(Locale.getDefault(), lx.errNeedCoinsListFormat, listingCost)
                    )
                }

                if (!isAdmin) {
                    tx.update(
                        userRef,
                        mapOf(
                            "sparksBalance" to currentSparks - listingCost.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "amount" to -listingCost,
                            "type" to "SPEND",
                            "reason" to "QUICK_APP_LISTING",
                            "description" to "Listed ${app.appName} on Home Screen for 12 testers".take(200),
                            "referenceId" to txRefId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    appRef,
                    mapOf(
                        "status" to AppStatus.LISTED.name,
                        "listingPlan" to "FREE",
                        "targetTesters" to 12,
                        "listedAt" to FieldValue.serverTimestamp(),
                        "expiresAt" to expiresAt,
                        "ownerVerifiedClean" to ownerVerifiedClean,
                        "warningBannerMessage" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            runCatching {
                val statsRef = db.collection("config").document("appStats")
                db.runTransaction { tx ->
                    val statsSnap = tx.get(statsRef)
                    if (!statsSnap.exists()) {
                        tx.set(
                            statsRef,
                            mapOf(
                                "totalUsers" to 1,
                                "totalListedApps" to 1,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val curApps = (statsSnap.getLong("totalListedApps") ?: 0L).toInt()
                        tx.update(
                            statsRef,
                            mapOf(
                                "totalListedApps" to curApps + 1,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    null
                }.await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeThreeStepHomeTest(
        app: SubmittedApp,
        testerName: String,
        reviewScreenshotHash: String = ""
    ): Result<Boolean> {
        val docPath = "apps/${app.id}"
        return try {
            val uid = requireUserId()
            if (app.id.isBlank() || app.ownerId == uid) return Result.success(false)
            val cleanHash = reviewScreenshotHash.trim().lowercase(Locale.ROOT)
            val lx = x()
            if (cleanHash.isNotEmpty()) {
                require(cleanHash.matches(Regex("^[a-f0-9]{64}$"))) { lx.errReviewScreenshotReadFailed }
            }

            val userRef = db.collection("users").document(uid)
            val appRef = db.collection("apps").document(app.id)
            val verifRef = db.collection("installVerifications").document("${app.id}_$uid")
            val defaultTxRef = db.collection("sparksTransactions").document("${uid}_${app.id}_APP_INSTALL_TEST")
            val hashRef = cleanHash.takeIf { it.isNotEmpty() }?.let { db.collection("reviewHashes").document(it) }
            val reward = AppVerificationHelper.HOME_TEST_REWARD_COINS
            val windowEndsAt = DateTimeUtils.computeEndDateFromNow(14)

            var newlyAwardedSparks = false
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val appSnap = tx.get(appRef)
                val verifSnap = tx.get(verifRef)
                val defaultTxSnap = tx.get(defaultTxRef)
                val hashSnap = hashRef?.let { tx.get(it) }

                if (!userSnap.exists() || !appSnap.exists()) {
                    throw IllegalStateException(lx.errAppNotFound)
                }
                if (hashSnap != null && hashSnap.exists()) {
                    throw IllegalStateException(lx.errReviewScreenshotDuplicate)
                }

                val existingVerifStatus = verifSnap.getString("status").orEmpty()
                val currentTestedBy = (appSnap.get("testedByUids") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()
                val alreadyVerified = uid in currentTestedBy || existingVerifStatus == "VERIFIED"

                if (alreadyVerified) {
                    return@runTransaction null
                }

                val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                    AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                val cleanTesterName = testerName.ifBlank { lx.developerFallbackLabel }.take(60)

                if (hashRef != null) {
                    tx.set(
                        hashRef,
                        mapOf(
                            "userId" to uid,
                            "appId" to app.id,
                            "appName" to app.appName.take(60),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (verifSnap.exists()) {
                    tx.update(
                        verifRef,
                        mapOf(
                            "appName" to app.appName.take(60),
                            "packageName" to app.packageName.take(120),
                            "testerName" to cleanTesterName,
                            "source" to "HOME",
                            "packId" to "",
                            "step1Installed" to true,
                            "step2Active40s" to true,
                            "step2Active30s" to true,
                            "step3ReviewConfirmed" to true,
                            "coinsAwarded" to reward,
                            "status" to "VERIFIED",
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "windowEndsAt" to windowEndsAt,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        verifRef,
                        mapOf(
                            "appId" to app.id,
                            "appName" to app.appName.take(60),
                            "packageName" to app.packageName.take(120),
                            "appOwnerId" to app.ownerId,
                            "testerUid" to uid,
                            "testerName" to cleanTesterName,
                            "source" to "HOME",
                            "packId" to "",
                            "step1Installed" to true,
                            "step2Active40s" to true,
                            "step2Active30s" to true,
                            "step3ReviewConfirmed" to true,
                            "coinsAwarded" to reward,
                            "status" to "VERIFIED",
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "windowEndsAt" to windowEndsAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (!isAdmin) {
                    val txRefId = if (!defaultTxSnap.exists()) app.id else "${app.id}_${System.currentTimeMillis()}"
                    val txRef = if (!defaultTxSnap.exists()) defaultTxRef else {
                        db.collection("sparksTransactions").document("${uid}_${txRefId}_APP_INSTALL_TEST")
                    }
                    val currentSparks = userSnap.getLong("sparksBalance") ?: 0L
                    tx.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "amount" to reward,
                            "type" to "EARN",
                            "reason" to "APP_INSTALL_TEST",
                            "description" to "Verified 3-step test for ${app.appName}".take(200),
                            "referenceId" to txRefId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "sparksBalance" to currentSparks + reward.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    appRef,
                    mapOf(
                        "testedByUids" to currentTestedBy + uid,
                        "volunteersCount" to FieldValue.increment(1),
                        "testingActivityCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                newlyAwardedSparks = true
                null
            }.await()

            if (newlyAwardedSparks) {
                val nowMillis = System.currentTimeMillis()
                runCatching {
                    localDao?.upsertNotification(
                        LocalNotificationEntity(
                            id = "local_${uid}_${app.id}_sparks",
                            userId = uid,
                            type = NotificationType.SPARKS_EARNED.name,
                            title = "+$reward Coins Earned",
                            body = "You earned +$reward Coins for completing the 3-step test & review of ${app.appName}. Keep it installed for 14 days!",
                            relatedId = app.id,
                            sparksAmount = reward,
                            readFlag = false,
                            createdAtMillis = nowMillis
                        )
                    )
                    localDao?.upsertTestingHistory(
                        LocalTestingHistoryEntity(
                            id = "${uid}_${app.id}_home_test",
                            userId = uid,
                            appId = app.id,
                            appName = app.appName,
                            packageName = app.packageName,
                            eventType = "HOME_3STEP_VERIFIED",
                            coinsDelta = reward,
                            notes = if (cleanHash.isNotEmpty()) "OCR + SHA-256 verified" else "3-step verified",
                            createdAtMillis = nowMillis
                        )
                    )
                    localDao?.deleteTimer(uid, app.id)
                }
                if (app.ownerId.isNotBlank() && app.ownerId != uid) {
                    runCatching {
                        db.collection("notifications").document().set(
                            mapOf(
                                "userId" to app.ownerId,
                                "type" to NotificationType.NEW_TESTER.name,
                                "title" to "New Verified Tester!",
                                "body" to "${testerName.ifBlank { "A developer" }} installed, tested (30s+), and reviewed ${app.appName}.",
                                "relatedId" to app.id,
                                "readFlag" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            Result.success(newlyAwardedSparks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAppInstallAndAwardSparks(
        app: SubmittedApp,
        packId: String?,
        testerName: String
    ): Result<Boolean> {
        if (packId.isNullOrBlank()) {
            return completeThreeStepHomeTest(app, testerName)
        }
        val docPath = "apps/${app.id}"
        return try {
            val uid = requireUserId()
            if (app.id.isBlank()) return Result.success(false)

            val memberRef = db.collection("packMembers").document("${packId}_$uid")
            val verifRef = db.collection("installVerifications").document("${app.id}_$uid")
            val windowEndsAt = DateTimeUtils.computeEndDateFromNow(AppVerificationHelper.GROUP_DURATION_DAYS)
            val cleanTesterName = testerName.ifBlank { x().developerFallbackLabel }.take(60)

            // Group apps NEVER award +20 Coins; only record group install for Blue Ticks
            db.runTransaction { tx ->
                val memberSnap = tx.get(memberRef)
                val verifSnap = tx.get(verifRef)

                if (memberSnap.exists()) {
                    val currentInstalled = (memberSnap.get("installedAppIds") as? List<*>)
                        ?.filterIsInstance<String>()
                        ?: emptyList()
                    if (app.id !in currentInstalled && currentInstalled.size < 32) {
                        tx.update(
                            memberRef,
                            mapOf(
                                "installedAppIds" to currentInstalled + app.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                if (!verifSnap.exists()) {
                    tx.set(
                        verifRef,
                        mapOf(
                            "appId" to app.id,
                            "appName" to app.appName.take(60),
                            "packageName" to app.packageName.take(120),
                            "appOwnerId" to app.ownerId,
                            "testerUid" to uid,
                            "testerName" to cleanTesterName,
                            "source" to "GROUP",
                            "packId" to packId,
                            "step1Installed" to true,
                            "step2Active40s" to false,
                            "step3ReviewConfirmed" to false,
                            "coinsAwarded" to 0,
                            "status" to "VERIFIED",
                            "verifiedAt" to FieldValue.serverTimestamp(),
                            "windowEndsAt" to windowEndsAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            Result.success(false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun auditHomeInstallVerifications(context: Context): Result<String?> {
        val uid = auth.currentUser?.uid ?: return Result.success(null)
        return try {
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) return Result.success(null)

            val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                AppVerificationHelper.isAdminEmail(userSnap.getString("email"))

            val verifSnap = db.collection("installVerifications")
                .whereEqualTo("testerUid", uid)
                .get()
                .await()
            val allVerifs = verifSnap.documents.mapNotNull { doc ->
                doc.toObject(InstallVerification::class.java)?.copy(id = doc.id)
            }
            val now = System.currentTimeMillis()
            val activeHomeVerifs = allVerifs.filter {
                it.source == "HOME" &&
                    (it.windowEndsAt == null || it.windowEndsAt.toDate().time > now)
            }

            val newlyUninstalled = activeHomeVerifs.filter { verif ->
                verif.status == "VERIFIED" && !AppVerificationHelper.isPackageInstalled(context, verif.packageName)
            }

            // Also check previously penalized early uninstalls to see if user reinstalled them
            val stillMissingPrior = activeHomeVerifs.filter { verif ->
                verif.status == "UNINSTALLED_EARLY" && !AppVerificationHelper.isPackageInstalled(context, verif.packageName)
            }

            val myAppsSnap = db.collection("apps")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
            val myListedApps = myAppsSnap.documents.filter { doc ->
                val st = doc.getString("status").orEmpty()
                st == AppStatus.LISTED.name || st == AppStatus.PUBLISHED.name
            }

            if (newlyUninstalled.isNotEmpty()) {
                var totalCoinsDeducted = 0
                for (verif in newlyUninstalled) {
                    val verifRef = db.collection("installVerifications").document(verif.id)
                    verifRef.update(
                        mapOf(
                            "status" to "UNINSTALLED_EARLY",
                            "uninstalledDetectedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()

                    if (!isAdmin) {
                        totalCoinsDeducted += AppVerificationHelper.HOME_TEST_REWARD_COINS
                        val txRefId = "${verif.appId}_penalty_${System.currentTimeMillis()}"
                        db.collection("sparksTransactions")
                            .document("${uid}_${txRefId}_UNINSTALL_PENALTY")
                            .set(
                                mapOf(
                                    "userId" to uid,
                                    "amount" to -AppVerificationHelper.HOME_TEST_REWARD_COINS,
                                    "type" to "SPEND",
                                    "reason" to "UNINSTALL_PENALTY",
                                    "description" to "Early uninstall penalty for ${verif.appName}".take(200),
                                    "referenceId" to txRefId,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }

                    // Revoke tester credit on the tested app
                    val testedAppRef = db.collection("apps").document(verif.appId)
                    runCatching {
                        db.runTransaction { tx ->
                            val snap = tx.get(testedAppRef)
                            if (snap.exists()) {
                                val currentList = (snap.get("testedByUids") as? List<*>)
                                    ?.filterIsInstance<String>()
                                    ?: emptyList()
                                if (uid in currentList) {
                                    val newCount = ((snap.getLong("volunteersCount") ?: 1L) - 1L).coerceAtLeast(0L)
                                    tx.update(
                                        testedAppRef,
                                        mapOf(
                                            "testedByUids" to currentList.filterNot { it == uid },
                                            "volunteersCount" to newCount,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                            }
                            null
                        }.await()
                    }
                }

                val currentWarnings = (userSnap.getLong("uninstallWarningsCount") ?: 0L).toInt()
                val newWarnings = currentWarnings + 1
                val currentBalance = userSnap.getLong("sparksBalance") ?: 0L
                val safeDeduction = totalCoinsDeducted.toLong().coerceAtMost(220L)
                val updatedBalance = if (isAdmin) currentBalance else (currentBalance - safeDeduction).coerceAtLeast(0L)
                val missingNames = newlyUninstalled.joinToString(", ") { it.appName }
                val shouldDeleteImmediately = newWarnings >= 2 && myListedApps.isNotEmpty()
                val publicRef = userRef.collection("public").document("profile")

                val lx = x()
                val warningMsg = if (shouldDeleteImmediately) {
                    String.format(Locale.getDefault(), lx.errEarlyUninstallDeletedFormat, missingNames)
                } else {
                    String.format(Locale.getDefault(), lx.errEarlyUninstallWarningFormat, missingNames, totalCoinsDeducted)
                }

                userRef.update(
                    mapOf(
                        "sparksBalance" to updatedBalance,
                        "uninstallWarningsCount" to newWarnings,
                        "earlyUninstallWarningActive" to !shouldDeleteImmediately,
                        "verifiedCleanDeveloper" to false,
                        "warningMessage" to warningMsg.take(300),
                        "warningDeadlineAt" to DateTimeUtils.computeTimestampHoursFromNow(24),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                runCatching {
                    publicRef.update(
                        mapOf(
                            "verifiedCleanDeveloper" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                val appBannerText = "⚠️ Warning: App uninstalled early / 14-day check missed. Reinstall immediately or your app will be permanently deleted!"
                if (shouldDeleteImmediately) {
                    for (appDoc in myListedApps) {
                        appDoc.reference.delete().await()
                    }
                    for (appDoc in myAppsSnap.documents.filterNot { it in myListedApps }) {
                        if (appDoc.getBoolean("ownerVerifiedClean") == true) {
                            appDoc.reference.update(
                                mapOf(
                                    "ownerVerifiedClean" to false,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } else {
                    for (appDoc in myListedApps) {
                        appDoc.reference.update(
                            mapOf(
                                "warningBannerMessage" to appBannerText.take(300),
                                "warningIssuedAt" to FieldValue.serverTimestamp(),
                                "ownerVerifiedClean" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

                runCatching {
                    db.collection("notifications").document().set(
                        mapOf(
                            "userId" to uid,
                            "type" to NotificationType.UNINSTALL_WARNING.name,
                            "title" to if (shouldDeleteImmediately) "App Permanently Deleted" else "Early Uninstall Warning",
                            "body" to warningMsg.take(400),
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

                return Result.success(warningMsg)
            }

            // Handle active prior warning: either deadline expired -> delete app permanently, or all reinstalled -> clear!
            val warningActive = userSnap.getBoolean("earlyUninstallWarningActive") ?: false
            if (warningActive) {
                val deadlineAt = userSnap.getTimestamp("warningDeadlineAt")?.toDate()?.time ?: Long.MAX_VALUE
                if (stillMissingPrior.isEmpty()) {
                    // User reinstalled everything — clear warning!
                    userRef.update(
                        mapOf(
                            "earlyUninstallWarningActive" to false,
                            "warningMessage" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    for (appDoc in myAppsSnap.documents) {
                        if (!appDoc.getString("warningBannerMessage").isNullOrBlank()) {
                            appDoc.reference.update(
                                mapOf(
                                    "warningBannerMessage" to "",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } else if (now > deadlineAt && myListedApps.isNotEmpty()) {
                    val deleteMsg = x().errEarlyUninstallExpired24h
                    for (appDoc in myListedApps) {
                        appDoc.reference.delete().await()
                    }
                    userRef.update(
                        mapOf(
                            "earlyUninstallWarningActive" to false,
                            "verifiedCleanDeveloper" to false,
                            "warningMessage" to deleteMsg.take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    runCatching {
                        userRef.collection("public").document("profile").update(
                            mapOf(
                                "verifiedCleanDeveloper" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    runCatching {
                        db.collection("notifications").document().set(
                            mapOf(
                                "userId" to uid,
                                "type" to NotificationType.UNINSTALL_WARNING.name,
                                "title" to "App Permanently Deleted After 24h",
                                "body" to deleteMsg,
                                "readFlag" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    return Result.success(deleteMsg)
                }
            } else {
                // Promote developer to Verified Clean Developer when they finish a 14-day track record with 0 warnings
                val warningsCount = (userSnap.getLong("uninstallWarningsCount") ?: 0L).toInt()
                val alreadyClean = userSnap.getBoolean("verifiedCleanDeveloper") ?: false
                val completedPacksCount = (userSnap.getLong("completedPacksCount") ?: 0L).toInt()
                val completedWindow = allVerifs.any {
                    it.status == "VERIFIED" && it.windowEndsAt != null && it.windowEndsAt.toDate().time <= now
                }
                if (warningsCount == 0 && (completedWindow || completedPacksCount > 0)) {
                    if (!alreadyClean) {
                        userRef.update(
                            mapOf(
                                "verifiedCleanDeveloper" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        runCatching {
                            userRef.collection("public").document("profile").update(
                                mapOf(
                                    "verifiedCleanDeveloper" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    for (appDoc in myAppsSnap.documents) {
                        if (appDoc.getBoolean("ownerVerifiedClean") != true) {
                            appDoc.reference.update(
                                mapOf(
                                    "ownerVerifiedClean" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }

            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "installVerifications")
            Result.failure(e)
        }
    }

    suspend fun cleanupExpiredVerifications(uid: String, cutoffMillis: Long) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        runCatching {
            val snap = db.collection("installVerifications")
                .whereEqualTo("testerUid", uid)
                .limit(60L)
                .get()
                .await()
            val expiredDocs = snap.documents.filter { doc ->
                val windowEnd = doc.getTimestamp("windowEndsAt")?.toDate()?.time
                val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time ?: doc.getTimestamp("createdAt")?.toDate()?.time
                (windowEnd != null && windowEnd < cutoffMillis) ||
                    (doc.getString("status") == "UNINSTALLED_EARLY" && updatedAt != null && updatedAt < cutoffMillis)
            }
            if (expiredDocs.isNotEmpty()) {
                val batch = db.batch()
                expiredDocs.take(50).forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }
}

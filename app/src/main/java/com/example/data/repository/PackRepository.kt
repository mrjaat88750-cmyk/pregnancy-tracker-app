package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.db.LocalCheckInEntity
import com.example.data.local.db.LocalTestingHistoryEntity
import com.example.data.local.db.TestCircleDao
import com.example.data.local.db.TestCircleDatabase
import com.example.data.model.AppStatus
import com.example.data.model.DailyCheckIn
import com.example.data.model.NotificationType
import com.example.data.model.PackMember
import com.example.data.model.PackStatus
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.model.TrustLevel
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.ui.i18n.ActiveLanguageHolder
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

class PackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localDao: TestCircleDao? = null
) {
    constructor(
        context: Context,
        localDao: TestCircleDao? = TestCircleDatabase.getInstance(context).testCircleDao()
    ) : this(FirebaseConfigHelper.getFirestore(context), Firebase.auth, localDao)

    private fun x() = localizedExtrasForCode(ActiveLanguageHolder.code)

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException(x().errSignInRequired)

    fun observeAvailablePacks(): Flow<List<TestingPack>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "testingPacks"
        emitAll(
            db.collection(path)
                .whereIn(
                    "status",
                    listOf(
                        PackStatus.WAITING_FOR_MEMBERS.name,
                        PackStatus.READY_TO_START.name,
                        PackStatus.ACTIVE.name
                    )
                )
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TestingPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeMyPacks(uid: String): Flow<List<TestingPack>> = flow {
        require(uid.isNotBlank())
        val path = "testingPacks"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TestingPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observePack(packId: String): Flow<TestingPack?> = flow {
        require(packId.isNotBlank())
        val path = "testingPacks/$packId"
        emitAll(
            db.collection("testingPacks").document(packId)
                .snapshots()
                .map { it.toObject(TestingPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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

    fun observePackMembers(packId: String): Flow<List<PackMember>> = flow {
        require(packId.isNotBlank())
        val path = "packMembers"
        emitAll(
            db.collection(path)
                .whereEqualTo("packId", packId)
                .whereEqualTo("agreementAccepted", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PackMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.joinedAt ?: Timestamp(0, 0) }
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

    fun observeAllAcceptedPackMembers(): Flow<List<PackMember>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "packMembers"
        emitAll(
            db.collection(path)
                .whereEqualTo("agreementAccepted", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PackMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "LEFT" }
                        .sortedBy { it.joinedAt ?: Timestamp(0, 0) }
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

    fun observeUserPackCheckIns(packId: String, uid: String): Flow<List<DailyCheckIn>> = flow {
        require(packId.isNotBlank() && uid.isNotBlank())
        val path = "dailyCheckIns"
        emitAll(
            db.collection(path)
                .whereEqualTo("packId", packId)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyCheckIn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dayNumber }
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

    fun observeAllUserCheckIns(uid: String): Flow<List<DailyCheckIn>> = flow {
        require(uid.isNotBlank())
        val path = "dailyCheckIns"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyCheckIn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeUserFeedback(uid: String): Flow<List<TestingFeedback>> = flow {
        require(uid.isNotBlank())
        val path = "testingFeedback"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", uid)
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
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun joinTestingQueueWithApp(
        app: SubmittedApp,
        displayName: String,
        avatarUrl: String
    ): Result<String> {
        var targetPath = "testingPacks"
        return try {
            val uid = requireUserId()
            require(app.id.isNotBlank()) { "Select an app from your library first." }
            require(app.ownerId == uid) { "Select one of your own apps to join." }
            require(app.status != AppStatus.DRAFT.name) { "Complete your app setup before joining a group." }

            val openPacksSnap = db.collection("testingPacks")
                .whereIn("status", listOf(PackStatus.WAITING_FOR_MEMBERS.name))
                .get()
                .await()

            val openPack = openPacksSnap.toObjects(TestingPack::class.java)
                .filter { it.joinedCount < it.targetTesters && uid !in it.memberUids }
                .minByOrNull { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

            if (openPack != null) {
                targetPath = "testingPacks/${openPack.id}"
                val packRef = db.collection("testingPacks").document(openPack.id)
                val memberRef = db.collection("packMembers").document("${openPack.id}_$uid")
                val chatRef = db.collection("chatRooms").document(openPack.id)
                val userRef = db.collection("users").document(uid)
                val publicRef = userRef.collection("public").document("profile")
                val txRef = db.collection("sparksTransactions").document("${uid}_${openPack.id}_GROUP_JOIN_FEE")

                var becameActive = false
                var packTitle = ""
                var creatorId = ""
                var memberUidsAfterJoin: List<String> = emptyList()

                val lx = x()
                db.runTransaction { tx ->
                    val packSnap = tx.get(packRef)
                    val existingMemberSnap = tx.get(memberRef)
                    val userSnap = tx.get(userRef)

                    if (existingMemberSnap.exists()) {
                        throw IllegalStateException(lx.errAlreadyMemberGroup)
                    }
                    val pack = packSnap.toObject(TestingPack::class.java)
                        ?: throw IllegalStateException(lx.errGroupFullRetry)
                    if (pack.status != PackStatus.WAITING_FOR_MEMBERS.name || pack.joinedCount >= pack.targetTesters) {
                        throw IllegalStateException(lx.errGroupFullRetry)
                    }
                    val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                        AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                    val currentSparks = (userSnap.getLong("sparksBalance") ?: 0L).toInt()
                    val baseCost = pack.entryCostSparks.coerceAtLeast(AppVerificationHelper.GROUP_ENTRY_COINS_COST)
                    val entryCost = if (isAdmin) 0 else baseCost
                    if (!isAdmin && currentSparks < entryCost) {
                        throw IllegalStateException(
                            String.format(Locale.getDefault(), lx.errNeedCoinsJoinFormat, entryCost, currentSparks)
                        )
                    }

                    creatorId = pack.creatorId
                    packTitle = pack.title
                    val newMembers = pack.memberUids + uid
                    memberUidsAfterJoin = newMembers
                    val newCount = pack.joinedCount + 1
                    becameActive = newCount >= pack.targetTesters

                    val packUpdates = mutableMapOf<String, Any>(
                        "memberUids" to newMembers,
                        "joinedCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (becameActive) {
                        packUpdates["status"] = PackStatus.ACTIVE.name
                        packUpdates["startDate"] = FieldValue.serverTimestamp()
                        packUpdates["testingStartsAt"] = DateTimeUtils.computeTimestampHoursFromNow(24)
                        packUpdates["endDate"] = DateTimeUtils.computeEndDateFromNow(AppVerificationHelper.GROUP_DURATION_DAYS)
                    }

                    tx.update(packRef, packUpdates)
                    tx.set(
                        memberRef,
                        mapOf(
                            "packId" to openPack.id,
                            "userId" to uid,
                            "displayName" to displayName.ifBlank { lx.developerFallbackLabel }.take(50),
                            "avatarUrl" to avatarUrl.take(500),
                            "appId" to app.id,
                            "appName" to app.appName.take(60),
                            "developerName" to app.developerName.take(60),
                            "appIconBase64" to app.iconBase64.take(10_000),
                            "appIconUrl" to app.iconUrl.take(500),
                            "playStoreUrl" to app.playStoreUrl.take(300),
                            "installedAppIds" to emptyList<String>(),
                            "role" to "TESTER",
                            "status" to "ACTIVE",
                            "checkInsCompleted" to 0,
                            "agreementAccepted" to true,
                            "joinedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        chatRef,
                        mapOf(
                            "memberUids" to newMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        db.collection("apps").document(app.id),
                        mapOf(
                            "volunteersCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val userUpdates = mutableMapOf<String, Any>(
                        "packsJoinedCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!isAdmin && entryCost > 0) {
                        userUpdates["sparksBalance"] = (currentSparks - entryCost)
                    }
                    tx.update(userRef, userUpdates)
                    tx.update(
                        publicRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (!isAdmin && entryCost > 0) {
                        tx.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "amount" to -entryCost,
                                "type" to "SPEND",
                                "reason" to "GROUP_JOIN_FEE",
                                "description" to "Joined $packTitle with ${app.appName}".take(200),
                                "referenceId" to openPack.id,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    null
                }.await()

                if (becameActive) {
                    memberUidsAfterJoin.forEach { memberUid ->
                        runCatching {
                            db.collection("notifications").document().set(
                                mapOf(
                                    "userId" to memberUid,
                                    "type" to NotificationType.PACK_STARTED.name,
                                    "title" to "Pack Started!",
                                    "body" to "$packTitle is full (${openPack.targetTesters} devs). Setup Day is live — install each other's apps now!",
                                    "relatedId" to openPack.id,
                                    "readFlag" to false,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } else if (creatorId.isNotBlank() && creatorId != uid) {
                    runCatching {
                        db.collection("notifications").document().set(
                            mapOf(
                                "userId" to creatorId,
                                "type" to NotificationType.PACK_MEMBERSHIP.name,
                                "title" to "New Developer Joined Group",
                                "body" to "${app.appName} joined $packTitle.",
                                "relatedId" to openPack.id,
                                "readFlag" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                Result.success(openPack.id)
            } else {
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                    AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                val currentSparks = (userSnap.getLong("sparksBalance") ?: 0L).toInt()
                val standardGroupFee = AppVerificationHelper.GROUP_ENTRY_COINS_COST
                val userFee = if (isAdmin) 0 else standardGroupFee
                if (!isAdmin && currentSparks < userFee) {
                    return Result.failure(
                        IllegalStateException(
                            String.format(Locale.getDefault(), x().errNeedCoinsJoinFormat, standardGroupFee, currentSparks)
                        )
                    )
                }

                val packRef = db.collection("testingPacks").document()
                val packId = packRef.id
                targetPath = packRef.path
                val shortTitle = "Pack #${packId.take(8).uppercase()}"

                val memberRef = db.collection("packMembers").document("${packId}_$uid")
                val chatRef = db.collection("chatRooms").document(packId)
                val appRef = db.collection("apps").document(app.id)
                val publicRef = userRef.collection("public").document("profile")
                val txRef = db.collection("sparksTransactions").document("${uid}_${packId}_GROUP_JOIN_FEE")
                val notifRef = db.collection("notifications").document()

                val batch = db.batch()
                batch.set(
                    packRef,
                    mapOf(
                        "creatorId" to uid,
                        "appId" to app.id,
                        "appName" to app.appName,
                        "appCategory" to app.category,
                        "appPackageName" to app.packageName,
                        "playStoreUrl" to app.playStoreUrl,
                        "testingInstructions" to app.testingInstructions,
                        "title" to shortTitle,
                        "targetTesters" to 16,
                        "joinedCount" to 1,
                        "durationDays" to AppVerificationHelper.GROUP_DURATION_DAYS,
                        "entryCostSparks" to standardGroupFee,
                        "status" to PackStatus.WAITING_FOR_MEMBERS.name,
                        "memberUids" to listOf(uid),
                        "totalCheckIns" to 0,
                        "testingStartsAt" to DateTimeUtils.computeTimestampHoursFromNow(24),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    memberRef,
                    mapOf(
                        "packId" to packId,
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { x().developerFallbackLabel }.take(50),
                        "avatarUrl" to avatarUrl.take(500),
                        "appId" to app.id,
                        "appName" to app.appName.take(60),
                        "developerName" to app.developerName.take(60),
                        "appIconBase64" to app.iconBase64.take(10_000),
                        "appIconUrl" to app.iconUrl.take(500),
                        "playStoreUrl" to app.playStoreUrl.take(300),
                        "installedAppIds" to emptyList<String>(),
                        "role" to "CREATOR",
                        "status" to "ACTIVE",
                        "checkInsCompleted" to 0,
                        "agreementAccepted" to true,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    chatRef,
                    mapOf(
                        "packId" to packId,
                        "title" to shortTitle,
                        "memberUids" to listOf(uid),
                        "lastMessageText" to "Group forming — ${app.appName} took Spot #1 of 16.",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    appRef,
                    mapOf(
                        "volunteersCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val newUserUpdates = mutableMapOf<String, Any>(
                    "packsJoinedCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!isAdmin && userFee > 0) {
                    newUserUpdates["sparksBalance"] = (currentSparks - userFee)
                }
                batch.update(userRef, newUserUpdates)
                batch.update(
                    publicRef,
                    mapOf(
                        "packsJoinedCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!isAdmin && userFee > 0) {
                    batch.set(
                        txRef,
                        mapOf(
                            "userId" to uid,
                            "amount" to -userFee,
                            "type" to "SPEND",
                            "reason" to "GROUP_JOIN_FEE",
                            "description" to "Joined $shortTitle with ${app.appName}".take(200),
                            "referenceId" to packId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "type" to NotificationType.NEW_PACK.name,
                        "title" to "Joined Testing Queue",
                        "body" to "${app.appName} is Spot #1 in $shortTitle. Testing starts once 16 devs join.",
                        "relatedId" to packId,
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(packId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, targetPath)
            Result.failure(e)
        }
    }

    suspend fun createTestingPack(
        displayName: String,
        avatarUrl: String,
        app: SubmittedApp,
        packTitle: String
    ): Result<String> {
        var packPath = "testingPacks"
        return try {
            val uid = requireUserId()
            require(app.id.isNotBlank()) { "App ID is required." }
            require(app.status != AppStatus.DRAFT.name) { "Only added apps can open a Testing Pack." }
            val cleanTitle = packTitle.trim().take(80)
            require(cleanTitle.length >= 3) { "Pack title must be at least 3 characters." }

            val packRef = db.collection("testingPacks").document()
            val packId = packRef.id
            packPath = packRef.path

            val memberRef = db.collection("packMembers").document("${packId}_$uid")
            val chatRef = db.collection("chatRooms").document(packId)
            val appRef = db.collection("apps").document(app.id)
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")
            val notifRef = db.collection("notifications").document()

            val batch = db.batch()
            batch.set(
                packRef,
                mapOf(
                    "creatorId" to uid,
                    "appId" to app.id,
                    "appName" to app.appName,
                    "appCategory" to app.category,
                    "appPackageName" to app.packageName,
                    "playStoreUrl" to app.playStoreUrl,
                    "testingInstructions" to app.testingInstructions,
                    "title" to cleanTitle,
                    "targetTesters" to 16,
                    "joinedCount" to 1,
                    "durationDays" to AppVerificationHelper.GROUP_DURATION_DAYS,
                    "entryCostSparks" to AppVerificationHelper.GROUP_ENTRY_COINS_COST,
                    "status" to PackStatus.WAITING_FOR_MEMBERS.name,
                    "memberUids" to listOf(uid),
                    "totalCheckIns" to 0,
                    "testingStartsAt" to DateTimeUtils.computeTimestampHoursFromNow(24),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "packId" to packId,
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { x().developerFallbackLabel }.take(50),
                    "avatarUrl" to avatarUrl.take(500),
                    "appId" to app.id,
                    "appName" to app.appName.take(60),
                    "developerName" to app.developerName.take(60),
                    "appIconBase64" to app.iconBase64.take(10_000),
                    "appIconUrl" to app.iconUrl.take(500),
                    "playStoreUrl" to app.playStoreUrl.take(300),
                    "installedAppIds" to emptyList<String>(),
                    "role" to "CREATOR",
                    "status" to "ACTIVE",
                    "checkInsCompleted" to 0,
                    "agreementAccepted" to true,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                chatRef,
                mapOf(
                    "packId" to packId,
                    "title" to cleanTitle,
                    "memberUids" to listOf(uid),
                    "lastMessageText" to "Testing Group opened for ${app.appName}. Waiting for 16 developers.",
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                appRef,
                mapOf(
                    "volunteersCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "packsJoinedCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                publicRef,
                mapOf(
                    "packsJoinedCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "userId" to uid,
                    "type" to NotificationType.NEW_PACK.name,
                    "title" to "Testing Group Created",
                    "body" to "\"$cleanTitle\" is waiting for 15 more developers before the 14-day cycle begins.",
                    "relatedId" to packId,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(packId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, packPath)
            Result.failure(e)
        }
    }

    suspend fun joinTestingPack(
        packId: String,
        displayName: String,
        avatarUrl: String,
        memberApp: SubmittedApp? = null
    ): Result<Boolean> {
        val packPath = "testingPacks/$packId"
        return try {
            val uid = requireUserId()
            require(packId.isNotBlank())

            val packRef = db.collection("testingPacks").document(packId)
            val memberRef = db.collection("packMembers").document("${packId}_$uid")
            val chatRef = db.collection("chatRooms").document(packId)
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")

            var becameActive = false
            var creatorId = ""
            var packTitle = ""
            var targetCount = 16

            val lx = x()
            db.runTransaction { tx ->
                val packSnap = tx.get(packRef)
                val existingMemberSnap = tx.get(memberRef)
                if (existingMemberSnap.exists()) {
                    throw IllegalStateException(lx.errAlreadyMemberGroup)
                }

                val pack = packSnap.toObject(TestingPack::class.java)
                    ?: throw IllegalStateException(lx.errGroupFullRetry)
                if (pack.status != PackStatus.WAITING_FOR_MEMBERS.name) {
                    throw IllegalStateException(lx.errGroupFullRetry)
                }
                if (uid in pack.memberUids) {
                    throw IllegalStateException(lx.errAlreadyMemberGroup)
                }
                targetCount = pack.targetTesters
                if (pack.joinedCount >= targetCount) {
                    throw IllegalStateException(lx.errGroupFullRetry)
                }

                creatorId = pack.creatorId
                packTitle = pack.title
                val newMembers = pack.memberUids + uid
                val newCount = pack.joinedCount + 1
                becameActive = newCount >= targetCount

                val packUpdates = mutableMapOf<String, Any>(
                    "memberUids" to newMembers,
                    "joinedCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (becameActive) {
                    packUpdates["status"] = PackStatus.ACTIVE.name
                    packUpdates["startDate"] = FieldValue.serverTimestamp()
                    packUpdates["testingStartsAt"] = DateTimeUtils.computeTimestampHoursFromNow(24)
                    packUpdates["endDate"] = DateTimeUtils.computeEndDateFromNow(AppVerificationHelper.GROUP_DURATION_DAYS)
                }

                tx.update(packRef, packUpdates)
                tx.set(
                    memberRef,
                    mapOf(
                        "packId" to packId,
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { lx.testerFallbackLabel }.take(50),
                        "avatarUrl" to avatarUrl.take(500),
                        "appId" to (memberApp?.id ?: ""),
                        "appName" to (memberApp?.appName?.take(60) ?: ""),
                        "developerName" to (memberApp?.developerName?.take(60) ?: ""),
                        "appIconBase64" to (memberApp?.iconBase64?.take(10_000) ?: ""),
                        "appIconUrl" to (memberApp?.iconUrl?.take(500) ?: ""),
                        "playStoreUrl" to (memberApp?.playStoreUrl?.take(300) ?: ""),
                        "installedAppIds" to emptyList<String>(),
                        "role" to "TESTER",
                        "status" to "ACTIVE",
                        "checkInsCompleted" to 0,
                        "agreementAccepted" to true,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    chatRef,
                    mapOf(
                        "memberUids" to newMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    db.collection("apps").document(pack.appId),
                    mapOf(
                        "volunteersCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "packsJoinedCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    publicRef,
                    mapOf(
                        "packsJoinedCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            // Best-effort notification to pack creator
            if (creatorId.isNotBlank() && creatorId != uid) {
                val notifTitle = if (becameActive) "Pack Started!" else "New Developer Joined Group"
                val notifBody = if (becameActive) {
                    "\"$packTitle\" reached $targetCount developers and is now Active for ${AppVerificationHelper.GROUP_DURATION_DAYS} days."
                } else {
                    "$displayName joined \"$packTitle\"."
                }
                runCatching {
                    db.collection("notifications").document().set(
                        mapOf(
                            "userId" to creatorId,
                            "type" to if (becameActive) NotificationType.PACK_STARTED.name else NotificationType.PACK_MEMBERSHIP.name,
                            "title" to notifTitle,
                            "body" to notifBody,
                            "relatedId" to packId,
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(becameActive)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, packPath)
            Result.failure(e)
        }
    }

    suspend fun leaveTestingPack(pack: TestingPack): Result<Unit> {
        val packPath = "testingPacks/${pack.id}"
        return try {
            val uid = requireUserId()
            if (pack.creatorId == uid) {
                return Result.failure(IllegalStateException(x().errCreatorCannotLeave))
            }
            if (uid !in pack.memberUids) {
                return Result.failure(IllegalStateException("You are not a member of this pack."))
            }

            val packRef = db.collection("testingPacks").document(pack.id)
            val memberRef = db.collection("packMembers").document("${pack.id}_$uid")
            val chatRef = db.collection("chatRooms").document(pack.id)
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")

            db.runTransaction { tx ->
                val latestPack = tx.get(packRef).toObject(TestingPack::class.java)
                    ?: throw IllegalStateException("Pack not found.")
                val userSnap = tx.get(userRef)
                val currentTrust = (userSnap.getLong("trustScore") ?: 50L).toInt()
                val updatedMembers = latestPack.memberUids.filterNot { it == uid }
                val newCount = updatedMembers.size

                tx.update(
                    packRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "joinedCount" to newCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    memberRef,
                    mapOf(
                        "status" to "LEFT",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    chatRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    db.collection("apps").document(latestPack.appId),
                    mapOf(
                        "volunteersCount" to FieldValue.increment(-1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (latestPack.status == PackStatus.ACTIVE.name) {
                    val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                        AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                    val currentSparks = (userSnap.getLong("sparksBalance") ?: 0L).toInt()
                    val leaveCoinPenalty = if (isAdmin) 0 else AppVerificationHelper.GROUP_LEAVE_PENALTY_COINS
                    val updatedSparks = (currentSparks - leaveCoinPenalty).coerceAtLeast(0)
                    val penalized = (currentTrust - 5).coerceIn(0, 100)
                    val level = TrustLevel.fromScore(penalized).name

                    val userUpdates = mutableMapOf<String, Any>(
                        "packsJoinedCount" to FieldValue.increment(-1),
                        "trustScore" to penalized,
                        "trustLevel" to level,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (!isAdmin) {
                        userUpdates["sparksBalance"] = updatedSparks
                    }
                    tx.update(userRef, userUpdates)
                    tx.update(
                        publicRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(-1),
                            "trustScore" to penalized,
                            "trustLevel" to level,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (!isAdmin && leaveCoinPenalty > 0) {
                        tx.set(
                            db.collection("sparksTransactions").document("${uid}_${pack.id}_LEFT_EARLY_PENALTY"),
                            mapOf(
                                "userId" to uid,
                                "amount" to -leaveCoinPenalty,
                                "type" to "SPEND",
                                "reason" to "LEFT_EARLY_PENALTY",
                                "description" to "Left active group \"${latestPack.title}\" early (-$leaveCoinPenalty Coins)".take(200),
                                "referenceId" to pack.id,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    tx.set(
                        db.collection("trustHistory").document("${uid}_${pack.id}_LEFT_ACTIVE_PACK"),
                        mapOf(
                            "userId" to uid,
                            "delta" to -5,
                            "newScore" to penalized,
                            "reason" to "LEFT_ACTIVE_PACK",
                            "description" to "Left active pack \"${latestPack.title}\" before Day ${latestPack.durationDays} completion",
                            "referenceId" to pack.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        userRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        publicRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(-1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, packPath)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingPack(packId: String): Result<Unit> {
        val packPath = "testingPacks/$packId"
        return try {
            requireUserId()
            db.collection("testingPacks").document(packId)
                .update(
                    mapOf(
                        "status" to PackStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, packPath)
            Result.failure(e)
        }
    }

    suspend fun submitDailyCheckIn(
        pack: TestingPack,
        appOwnerId: String,
        authorName: String,
        dayNumber: Int,
        voluntaryConfirmed: Boolean,
        functionalityNotes: String,
        usabilityFeedback: String,
        bugsEncountered: String,
        suggestions: String
    ): Result<Int> {
        val checkInId = "${pack.id}_${auth.currentUser?.uid ?: "unauth"}_day$dayNumber"
        val checkInPath = "dailyCheckIns/$checkInId"
        return try {
            val lx = x()
            val uid = requireUserId()
            val maxDays = pack.durationDays.coerceIn(14, 15)
            require(voluntaryConfirmed) { lx.errVoluntaryConfirmRequired }
            require(dayNumber in 1..maxDays) { "Day number must be between 1 and $maxDays." }
            val cleanFunc = functionalityNotes.trim().take(600)
            val cleanUsability = usabilityFeedback.trim().take(600)
            val cleanBugs = bugsEncountered.trim().take(600)
            val cleanSuggestions = suggestions.trim().take(600)
            require(cleanFunc.length >= 3) { lx.errMinCheckinFunc }
            require(cleanUsability.length >= 3) { lx.errMinCheckinUsability }

            val checkInRef = db.collection("dailyCheckIns").document(checkInId)
            val feedbackRef = db.collection("testingFeedback").document()
            val packRef = db.collection("testingPacks").document(pack.id)
            val memberRef = db.collection("packMembers").document("${pack.id}_$uid")
            val appRef = db.collection("apps").document(pack.appId)
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")

            val isFinalDay = dayNumber == maxDays
            val totalSparksEarned = if (isFinalDay) AppVerificationHelper.GROUP_COMPLETE_REWARD_COINS else 0

            db.runTransaction { tx ->
                if (tx.get(checkInRef).exists()) {
                    throw IllegalStateException(
                        String.format(Locale.getDefault(), lx.errAlreadyCheckedInDayFormat, dayNumber)
                    )
                }
                val userSnap = tx.get(userRef)
                val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                    AppVerificationHelper.isAdminEmail(userSnap.getString("email"))
                val currentTrust = (userSnap.getLong("trustScore") ?: 50L).toInt()
                val trustDelta = if (isFinalDay) 7 else 2
                val newTrust = (currentTrust + trustDelta).coerceIn(0, 100)
                val newTrustLevel = TrustLevel.fromScore(newTrust).name
                val noPriorWarnings = (userSnap.getLong("uninstallWarningsCount") ?: 0L) == 0L

                val checkInPayload = mutableMapOf<String, Any>(
                    "packId" to pack.id,
                    "appId" to pack.appId,
                    "userId" to uid,
                    "dayNumber" to dayNumber,
                    "voluntaryParticipationConfirmed" to true,
                    "functionalityNotes" to cleanFunc,
                    "usabilityFeedback" to cleanUsability,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (cleanBugs.isNotEmpty()) checkInPayload["bugsEncountered"] = cleanBugs
                if (cleanSuggestions.isNotEmpty()) checkInPayload["suggestions"] = cleanSuggestions
                tx.set(checkInRef, checkInPayload)

                val feedbackPayload = mutableMapOf<String, Any>(
                    "packId" to pack.id,
                    "appId" to pack.appId,
                    "appOwnerId" to appOwnerId.ifBlank { pack.creatorId },
                    "authorId" to uid,
                    "authorName" to authorName.ifBlank { lx.testerFallbackLabel }.take(50),
                    "dayNumber" to dayNumber,
                    "functionalityNotes" to cleanFunc,
                    "usabilityFeedback" to cleanUsability,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (cleanBugs.isNotEmpty()) feedbackPayload["bugsEncountered"] = cleanBugs
                if (cleanSuggestions.isNotEmpty()) feedbackPayload["suggestions"] = cleanSuggestions
                tx.set(feedbackRef, feedbackPayload)

                tx.update(
                    memberRef,
                    mapOf(
                        "checkInsCompleted" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val packUpdate = mutableMapOf<String, Any>(
                    "totalCheckIns" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFinalDay) {
                    packUpdate["status"] = PackStatus.COMPLETED.name
                }
                tx.update(packRef, packUpdate)

                tx.update(
                    appRef,
                    mapOf(
                        "testingActivityCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val refKey = "${pack.id}_day$dayNumber"
                if (isFinalDay && !isAdmin) {
                    tx.set(
                        db.collection("sparksTransactions").document("${uid}_${refKey}_GROUP_COMPLETE_BONUS"),
                        mapOf(
                            "userId" to uid,
                            "amount" to AppVerificationHelper.GROUP_COMPLETE_REWARD_COINS,
                            "type" to "EARN",
                            "reason" to "GROUP_COMPLETE_BONUS",
                            "description" to "Completed $maxDays-day group testing for ${pack.appName}".take(200),
                            "referenceId" to refKey,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val trustReason = if (isFinalDay) "PACK_COMPLETED" else "DAILY_CHECKIN"
                tx.set(
                    db.collection("trustHistory").document("${uid}_${refKey}_$trustReason"),
                    mapOf(
                        "userId" to uid,
                        "delta" to trustDelta,
                        "newScore" to newTrust,
                        "reason" to trustReason,
                        "description" to if (isFinalDay) "Completed Day $maxDays in ${pack.appName}" else "Verified Day $dayNumber participation",
                        "referenceId" to refKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val userUpdate = mutableMapOf<String, Any>(
                    "trustScore" to newTrust,
                    "trustLevel" to newTrustLevel,
                    "totalCheckInsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!isAdmin && totalSparksEarned > 0) {
                    userUpdate["sparksBalance"] = FieldValue.increment(totalSparksEarned.toLong())
                }
                val publicUpdate = mutableMapOf<String, Any>(
                    "trustScore" to newTrust,
                    "trustLevel" to newTrustLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFinalDay) {
                    userUpdate["completedPacksCount"] = FieldValue.increment(1)
                    publicUpdate["completedPacksCount"] = FieldValue.increment(1)
                    if (noPriorWarnings) {
                        userUpdate["verifiedCleanDeveloper"] = true
                        publicUpdate["verifiedCleanDeveloper"] = true
                    }
                }
                tx.update(userRef, userUpdate)
                tx.update(publicRef, publicUpdate)
                null
            }.await()

            val targetOwner = appOwnerId.ifBlank { pack.creatorId }
            if (targetOwner.isNotBlank() && targetOwner != uid) {
                runCatching {
                    db.collection("notifications").document().set(
                        mapOf(
                            "userId" to targetOwner,
                            "type" to NotificationType.NEW_FEEDBACK.name,
                            "title" to "New Testing Feedback on ${pack.appName}",
                            "body" to "$authorName submitted Day $dayNumber testing notes.",
                            "relatedId" to pack.appId,
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (isFinalDay && totalSparksEarned > 0) {
                runCatching {
                    db.collection("notifications").document().set(
                        mapOf(
                            "userId" to uid,
                            "type" to NotificationType.PACK_COMPLETED.name,
                            "title" to "Group Completed! +$totalSparksEarned Coins",
                            "body" to "You completed all $maxDays days in ${pack.title} and earned +$totalSparksEarned Coins!",
                            "relatedId" to pack.id,
                            "sparksAmount" to totalSparksEarned,
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val nowMillis = System.currentTimeMillis()
            runCatching {
                localDao?.upsertCheckIn(
                    LocalCheckInEntity(
                        id = checkInId,
                        userId = uid,
                        packId = pack.id,
                        appId = pack.appId,
                        dayNumber = dayNumber,
                        functionalityNotes = cleanFunc,
                        usabilityFeedback = cleanUsability,
                        bugsEncountered = cleanBugs,
                        suggestions = cleanSuggestions,
                        createdAtMillis = nowMillis
                    )
                )
                localDao?.upsertTestingHistory(
                    LocalTestingHistoryEntity(
                        id = checkInId,
                        userId = uid,
                        appId = pack.appId,
                        appName = pack.appName,
                        packageName = pack.appPackageName,
                        eventType = "GROUP_DAY_CHECKIN",
                        coinsDelta = totalSparksEarned,
                        notes = "Day $dayNumber / $maxDays",
                        createdAtMillis = nowMillis
                    )
                )
            }

            Result.success(totalSparksEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, checkInPath)
            Result.failure(e)
        }
    }

    suspend fun syncGroupBlueTicksAndEnforceRules(
        context: Context,
        userDisplayName: String
    ): Result<String?> {
        val uid = auth.currentUser?.uid ?: return Result.success(null)
        return try {
            val myPacksSnap = db.collection("testingPacks")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val myPacks = myPacksSnap.toObjects(TestingPack::class.java)
                .filter {
                    it.status in listOf(
                        PackStatus.WAITING_FOR_MEMBERS.name,
                        PackStatus.READY_TO_START.name,
                        PackStatus.ACTIVE.name
                    )
                }
            if (myPacks.isEmpty()) return Result.success(null)

            val cleanName = userDisplayName.ifBlank { x().testerFallbackLabel }.take(50)
            var kickAlertMessage: String? = null
            val now = System.currentTimeMillis()

            for (pack in myPacks) {
                val membersSnap = db.collection("packMembers")
                    .whereEqualTo("packId", pack.id)
                    .whereEqualTo("agreementAccepted", true)
                    .get()
                    .await()
                val members = membersSnap.toObjects(PackMember::class.java)
                val myMember = members.firstOrNull { it.userId == uid && it.status == "ACTIVE" } ?: continue
                val peerMembers = members.filter { it.userId != uid && it.status == "ACTIVE" && it.appId.isNotBlank() }

                val installedPeerAppIds = peerMembers
                    .filter { peer ->
                        val pkg = Validators.extractPackageNameFromUrl(peer.playStoreUrl, peer.appName)
                        AppVerificationHelper.isPackageInstalled(context, pkg)
                    }
                    .map { it.appId }
                    .distinct()
                    .take(32)

                // Check 14-day rule violation only in ACTIVE groups
                if (pack.status == PackStatus.ACTIVE.name) {
                    val userRef = db.collection("users").document(uid)
                    val userSnap = userRef.get().await()
                    val isAdmin = AppVerificationHelper.isAdminEmail(auth.currentUser?.email) ||
                        AppVerificationHelper.isAdminEmail(userSnap.getString("email"))

                    val uninstalledPeer = peerMembers.firstOrNull { peer ->
                        peer.appId in myMember.installedAppIds && peer.appId !in installedPeerAppIds
                    }
                    val startMillis = pack.startDate?.toDate()?.time
                    val daysElapsed = if (startMillis != null && now > startMillis) {
                        ((now - startMillis) / 86_400_000L).toInt()
                    } else 0

                    // Deduct -20 Coins for each newly missed daily check-in (idempotent per day)
                    if (!isAdmin && daysElapsed in 1..pack.durationDays && daysElapsed > myMember.checkInsCompleted) {
                        for (missedDay in (myMember.checkInsCompleted + 1)..daysElapsed) {
                            val refId = "${pack.id}_day$missedDay"
                            val missTxRef = db.collection("sparksTransactions")
                                .document("${uid}_${refId}_DAILY_MISSED_PENALTY")
                            runCatching {
                                db.runTransaction { tx ->
                                    if (tx.get(missTxRef).exists()) return@runTransaction null
                                    val uSnap = tx.get(userRef)
                                    val curBal = (uSnap.getLong("sparksBalance") ?: 0L).toInt()
                                    val penalty = AppVerificationHelper.GROUP_MISS_DAY_PENALTY_COINS
                                    val newBal = (curBal - penalty).coerceAtLeast(0)
                                    tx.set(
                                        missTxRef,
                                        mapOf(
                                            "userId" to uid,
                                            "amount" to -penalty,
                                            "type" to "SPEND",
                                            "reason" to "DAILY_MISSED_PENALTY",
                                            "description" to "Missed Day $missedDay check-in in ${pack.title} (-$penalty Coins)".take(200),
                                            "referenceId" to refId,
                                            "createdAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    tx.update(
                                        userRef,
                                        mapOf(
                                            "sparksBalance" to newBal,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                    null
                                }.await()
                            }
                        }
                    }

                    val missedTooManyDays = daysElapsed in 4..pack.durationDays &&
                        (daysElapsed - myMember.checkInsCompleted) >= 4
                    val missedSameDayDownload = startMillis != null &&
                        (now - startMillis) >= 86_400_000L &&
                        peerMembers.isNotEmpty() &&
                        myMember.installedAppIds.isEmpty() &&
                        installedPeerAppIds.isEmpty()

                    if (uninstalledPeer != null || missedTooManyDays || missedSameDayDownload) {
                        val packRef = db.collection("testingPacks").document(pack.id)
                        val memberRef = db.collection("packMembers").document("${pack.id}_$uid")
                        val chatRef = db.collection("chatRooms").document(pack.id)
                        val chatMemberSnapshot = (members.map { it.userId } + uid).distinct().take(16)

                        val chatSystemAlert = when {
                            uninstalledPeer != null ->
                                "🚨 System Alert: $cleanName uninstalled ${uninstalledPeer.appName} and has been removed from the group."
                            missedSameDayDownload ->
                                "🚨 System Alert: $cleanName failed the same-day app install rule and has been removed from the group."
                            else ->
                                "🚨 System Alert: $cleanName missed daily testing check-ins and has been removed from the group."
                        }

                        // Post System Alert in Group Chat BEFORE stripping uid from chatRooms.memberUids
                        runCatching {
                            db.collection("chatMessages").document().set(
                                mapOf(
                                    "roomId" to pack.id,
                                    "packId" to pack.id,
                                    "senderId" to uid,
                                    "senderName" to "System Alert",
                                    "text" to chatSystemAlert.take(500),
                                    "memberUids" to chatMemberSnapshot,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            chatRef.update(
                                mapOf(
                                    "lastMessageText" to chatSystemAlert.take(300),
                                    "lastMessageAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }

                        var remainingUids: List<String> = emptyList()
                        val penaltyCoins = if (isAdmin) 0 else AppVerificationHelper.GROUP_LEAVE_PENALTY_COINS

                        db.runTransaction { tx ->
                            val latestPack = tx.get(packRef).toObject(TestingPack::class.java) ?: return@runTransaction null
                            if (uid !in latestPack.memberUids) return@runTransaction null
                            val latestUser = tx.get(userRef)
                            remainingUids = latestPack.memberUids.filterNot { it == uid }
                            tx.update(
                                packRef,
                                mapOf(
                                    "memberUids" to remainingUids,
                                    "joinedCount" to remainingUids.size,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            tx.update(
                                memberRef,
                                mapOf(
                                    "status" to "REMOVED",
                                    "installedAppIds" to installedPeerAppIds,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            if (remainingUids.isNotEmpty()) {
                                tx.update(
                                    chatRef,
                                    mapOf(
                                        "memberUids" to remainingUids,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                            if (!isAdmin && penaltyCoins > 0) {
                                val curBal = (latestUser.getLong("sparksBalance") ?: 0L).toInt()
                                val newBal = (curBal - penaltyCoins).coerceAtLeast(0)
                                tx.update(
                                    userRef,
                                    mapOf(
                                        "sparksBalance" to newBal,
                                        "verifiedCleanDeveloper" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                tx.set(
                                    db.collection("sparksTransactions").document("${uid}_${pack.id}_GROUP_UNINSTALL_PENALTY"),
                                    mapOf(
                                        "userId" to uid,
                                        "amount" to -penaltyCoins,
                                        "type" to "SPEND",
                                        "reason" to "GROUP_UNINSTALL_PENALTY",
                                        "description" to "Removed from ${pack.title} (14-day rule violation)".take(200),
                                        "referenceId" to pack.id,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            } else {
                                tx.update(
                                    userRef,
                                    mapOf(
                                        "verifiedCleanDeveloper" to false,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                            null
                        }.await()

                        val violationBody = when {
                            uninstalledPeer != null ->
                                "⚠️ $cleanName uninstalled your app '${uninstalledPeer.appName}' before ${pack.durationDays} days and was removed from the group."
                            missedSameDayDownload ->
                                "⚠️ $cleanName did not install peer apps within 24 hours and was removed from '${pack.title}'."
                            else ->
                                "⚠️ $cleanName missed daily check-ins for '${pack.title}' before ${pack.durationDays} days and was removed from the group."
                        }

                        // Notify affected app owner and group members
                        val recipients = if (uninstalledPeer != null) {
                            (listOf(uninstalledPeer.userId) + remainingUids).distinct().filterNot { it == uid }
                        } else {
                            remainingUids.filterNot { it == uid }
                        }
                        recipients.forEach { targetUid ->
                            runCatching {
                                db.collection("notifications").document().set(
                                    mapOf(
                                        "userId" to targetUid,
                                        "type" to NotificationType.GROUP_KICK_VIOLATION.name,
                                        "title" to "Member Removed (14-Day Rule)",
                                        "body" to violationBody.take(400),
                                        "relatedId" to pack.id,
                                        "readFlag" to false,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }

                        val lx = x()
                        val selfBody = when {
                            uninstalledPeer != null ->
                                String.format(
                                    Locale.getDefault(),
                                    lx.errGroupRemovedUninstallFormat,
                                    pack.title,
                                    uninstalledPeer.appName,
                                    pack.durationDays
                                )
                            missedSameDayDownload ->
                                String.format(Locale.getDefault(), lx.errGroupRemovedInstallFormat, pack.title)
                            else ->
                                String.format(Locale.getDefault(), lx.errGroupRemovedCheckinFormat, pack.title)
                        }
                        runCatching {
                            db.collection("notifications").document().set(
                                mapOf(
                                    "userId" to uid,
                                    "type" to NotificationType.GROUP_KICK_VIOLATION.name,
                                    "title" to "Removed From Group",
                                    "body" to selfBody.take(400),
                                    "relatedId" to pack.id,
                                    "readFlag" to false,
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                        kickAlertMessage = selfBody
                        continue
                    }
                }

                // Otherwise sync real-time Blue Ticks (installed peer app IDs)
                if (installedPeerAppIds.toSet() != myMember.installedAppIds.toSet()) {
                    db.collection("packMembers").document("${pack.id}_$uid")
                        .update(
                            mapOf(
                                "installedAppIds" to installedPeerAppIds,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            }

            Result.success(kickAlertMessage)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "packMembers")
            Result.failure(e)
        }
    }

    suspend fun cleanupExpiredPackRecords(uid: String, cutoffMillis: Long) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        runCatching {
            val myPacksSnap = db.collection("testingPacks")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val finishedPackIds = myPacksSnap.documents
                .filter { doc ->
                    doc.getString("status") in listOf(PackStatus.COMPLETED.name, PackStatus.CANCELLED.name)
                }
                .map { it.id }
                .toSet()
            if (finishedPackIds.isEmpty()) return

            val checkInsSnap = db.collection("dailyCheckIns")
                .whereEqualTo("userId", uid)
                .limit(60L)
                .get()
                .await()
            val oldCheckIns = checkInsSnap.documents.filter { doc ->
                val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                doc.getString("packId") in finishedPackIds && createdAt != null && createdAt < cutoffMillis
            }

            val feedbackSnap = db.collection("testingFeedback")
                .whereEqualTo("authorId", uid)
                .limit(60L)
                .get()
                .await()
            val oldFeedback = feedbackSnap.documents.filter { doc ->
                val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                doc.getString("packId") in finishedPackIds && createdAt != null && createdAt < cutoffMillis
            }

            val toDelete = (oldCheckIns + oldFeedback).take(60)
            if (toDelete.isNotEmpty()) {
                val batch = db.batch()
                toDelete.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }
}

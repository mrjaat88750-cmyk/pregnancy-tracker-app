package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppStatus
import com.example.data.model.DailyCheckIn
import com.example.data.model.NotificationType
import com.example.data.model.PackMember
import com.example.data.model.PackStatus
import com.example.data.model.SubmittedApp
import com.example.data.model.TestingFeedback
import com.example.data.model.TestingPack
import com.example.data.model.TrustLevel
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.util.DateTimeUtils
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

class PackRepository(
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
            require(app.status == AppStatus.PUBLISHED.name) { "Only published apps can open a Testing Pack." }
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
                    "targetTesters" to 12,
                    "joinedCount" to 1,
                    "durationDays" to 14,
                    "status" to PackStatus.WAITING_FOR_MEMBERS.name,
                    "memberUids" to listOf(uid),
                    "totalCheckIns" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "packId" to packId,
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Developer" }.take(50),
                    "avatarUrl" to avatarUrl.take(500),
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
                    "lastMessageText" to "Testing Pack opened for ${app.appName}. Waiting for 12 volunteer testers.",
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
                    "title" to "Testing Pack Created",
                    "body" to "\"$cleanTitle\" is waiting for 11 more volunteer testers before the 14-day cycle begins.",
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
        avatarUrl: String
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

            db.runTransaction { tx ->
                val packSnap = tx.get(packRef)
                val existingMemberSnap = tx.get(memberRef)
                if (existingMemberSnap.exists()) {
                    throw IllegalStateException("You are already a member of this Testing Pack.")
                }

                val pack = packSnap.toObject(TestingPack::class.java)
                    ?: throw IllegalStateException("Testing Pack not found.")
                if (pack.status != PackStatus.WAITING_FOR_MEMBERS.name) {
                    throw IllegalStateException("This pack is no longer accepting new members.")
                }
                if (uid in pack.memberUids) {
                    throw IllegalStateException("Duplicate membership is not permitted.")
                }
                if (pack.joinedCount >= 12) {
                    throw IllegalStateException("This Testing Pack already has 12 volunteer testers.")
                }

                creatorId = pack.creatorId
                packTitle = pack.title
                val newMembers = pack.memberUids + uid
                val newCount = pack.joinedCount + 1
                becameActive = newCount == 12

                val packUpdates = mutableMapOf<String, Any>(
                    "memberUids" to newMembers,
                    "joinedCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (becameActive) {
                    packUpdates["status"] = PackStatus.ACTIVE.name
                    packUpdates["startDate"] = FieldValue.serverTimestamp()
                    packUpdates["endDate"] = DateTimeUtils.computeEndDateFromNow(14)
                }

                tx.update(packRef, packUpdates)
                tx.set(
                    memberRef,
                    mapOf(
                        "packId" to packId,
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { "Tester" }.take(50),
                        "avatarUrl" to avatarUrl.take(500),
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
                val notifTitle = if (becameActive) "Pack Full — 14-Day Cycle Started!" else "New Volunteer Joined Pack"
                val notifBody = if (becameActive) {
                    "\"$packTitle\" reached 12 testers and is now Active for 14 days."
                } else {
                    "$displayName joined \"$packTitle\"."
                }
                runCatching {
                    db.collection("notifications").document().set(
                        mapOf(
                            "userId" to creatorId,
                            "type" to if (becameActive) NotificationType.PACK_STARTING.name else NotificationType.PACK_MEMBERSHIP.name,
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
                return Result.failure(IllegalStateException("Pack creators cannot leave their own pack. Cancel before activation instead."))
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
                    val penalized = (currentTrust - 5).coerceIn(0, 100)
                    val level = TrustLevel.fromScore(penalized).name
                    tx.update(
                        userRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(-1),
                            "trustScore" to penalized,
                            "trustLevel" to level,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        publicRef,
                        mapOf(
                            "packsJoinedCount" to FieldValue.increment(-1),
                            "trustScore" to penalized,
                            "trustLevel" to level,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("trustHistory").document("${uid}_${pack.id}_LEFT_ACTIVE_PACK"),
                        mapOf(
                            "userId" to uid,
                            "delta" to -5,
                            "newScore" to penalized,
                            "reason" to "LEFT_ACTIVE_PACK",
                            "description" to "Left active pack \"${latestPack.title}\" before Day 14 completion",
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
            val uid = requireUserId()
            require(voluntaryConfirmed) { "Please confirm voluntary participation before checking in." }
            require(dayNumber in 1..14) { "Day number must be between 1 and 14." }
            val cleanFunc = functionalityNotes.trim().take(600)
            val cleanUsability = usabilityFeedback.trim().take(600)
            val cleanBugs = bugsEncountered.trim().take(600)
            val cleanSuggestions = suggestions.trim().take(600)
            require(cleanFunc.length >= 3) { "Please enter at least 3 characters for functionality notes." }
            require(cleanUsability.length >= 3) { "Please enter at least 3 characters for usability feedback." }

            val checkInRef = db.collection("dailyCheckIns").document(checkInId)
            val feedbackRef = db.collection("testingFeedback").document()
            val packRef = db.collection("testingPacks").document(pack.id)
            val memberRef = db.collection("packMembers").document("${pack.id}_$uid")
            val appRef = db.collection("apps").document(pack.appId)
            val userRef = db.collection("users").document(uid)
            val publicRef = userRef.collection("public").document("profile")

            var totalSparksEarned = 15
            val hasConstructiveExtras = cleanBugs.length >= 5 || cleanSuggestions.length >= 5
            if (hasConstructiveExtras) totalSparksEarned += 10
            val isFinalDay = dayNumber == 14
            if (isFinalDay) totalSparksEarned += 25 // Max 50 total per single check-in event

            db.runTransaction { tx ->
                if (tx.get(checkInRef).exists()) {
                    throw IllegalStateException("You have already completed your Day $dayNumber check-in for this pack.")
                }
                val userSnap = tx.get(userRef)
                val currentTrust = (userSnap.getLong("trustScore") ?: 50L).toInt()
                val trustDelta = if (isFinalDay) 7 else 2
                val newTrust = (currentTrust + trustDelta).coerceIn(0, 100)
                val newTrustLevel = TrustLevel.fromScore(newTrust).name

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
                    "authorName" to authorName.ifBlank { "Tester" }.take(50),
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
                tx.set(
                    db.collection("sparksTransactions").document("${uid}_${refKey}_DAILY_CHECKIN"),
                    mapOf(
                        "userId" to uid,
                        "amount" to 15,
                        "type" to "EARN",
                        "reason" to "DAILY_CHECKIN",
                        "description" to "Day $dayNumber check-in for ${pack.appName}",
                        "referenceId" to refKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (hasConstructiveExtras) {
                    tx.set(
                        db.collection("sparksTransactions").document("${uid}_${refKey}_CONSTRUCTIVE_FEEDBACK"),
                        mapOf(
                            "userId" to uid,
                            "amount" to 10,
                            "type" to "EARN",
                            "reason" to "CONSTRUCTIVE_FEEDBACK",
                            "description" to "Detailed bug/suggestion notes on Day $dayNumber",
                            "referenceId" to refKey,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (isFinalDay) {
                    tx.set(
                        db.collection("sparksTransactions").document("${uid}_${refKey}_PACK_COMPLETED"),
                        mapOf(
                            "userId" to uid,
                            "amount" to 25,
                            "type" to "EARN",
                            "reason" to "PACK_COMPLETED",
                            "description" to "Completed 14-day testing pack for ${pack.appName}",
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
                        "description" to if (isFinalDay) "Completed Day 14 in ${pack.appName}" else "Verified Day $dayNumber participation",
                        "referenceId" to refKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val userUpdate = mutableMapOf<String, Any>(
                    "sparksBalance" to FieldValue.increment(totalSparksEarned.toLong()),
                    "trustScore" to newTrust,
                    "trustLevel" to newTrustLevel,
                    "totalCheckInsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val publicUpdate = mutableMapOf<String, Any>(
                    "trustScore" to newTrust,
                    "trustLevel" to newTrustLevel,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (isFinalDay) {
                    userUpdate["completedPacksCount"] = FieldValue.increment(1)
                    publicUpdate["completedPacksCount"] = FieldValue.increment(1)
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

            Result.success(totalSparksEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, checkInPath)
            Result.failure(e)
        }
    }
}

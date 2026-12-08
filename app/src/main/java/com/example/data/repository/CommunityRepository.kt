package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BlockedUser
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.UserReport
import com.example.data.remote.FirebaseConfigHelper
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.ui.i18n.ActiveLanguageHolder
import com.example.ui.i18n.localizedExtrasForCode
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

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(FirebaseConfigHelper.getFirestore(context))

    private var lastMessageSentMillis = 0L

    private fun x() = localizedExtrasForCode(ActiveLanguageHolder.code)

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException(x().errSignInRequired)

    fun observeChatRoom(packId: String): Flow<ChatRoom?> = flow {
        require(packId.isNotBlank())
        val path = "chatRooms/$packId"
        emitAll(
            db.collection("chatRooms").document(packId)
                .snapshots()
                .map { it.toObject(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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

    fun observeChatMessages(roomId: String, uid: String, limit: Long = 25L): Flow<List<ChatMessage>> = flow {
        require(roomId.isNotBlank() && uid.isNotBlank())
        val path = "chatMessages"
        emitAll(
            db.collection(path)
                .whereEqualTo("roomId", roomId)
                .whereArrayContains("memberUids", uid)
                .limit(limit.coerceIn(10L, 150L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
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

    suspend fun sendChatMessage(
        roomId: String,
        packId: String,
        senderName: String,
        text: String,
        memberUids: List<String>
    ): Result<Unit> {
        val path = "chatMessages"
        return try {
            val lx = x()
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 500) {
                lx.errChatMessageLength
            }
            if (Validators.containsBlockedChatContent(cleanText)) {
                return Result.failure(IllegalArgumentException(lx.errChatBlockedContent))
            }
            if (Validators.isSpamRepeatedText(cleanText)) {
                return Result.failure(IllegalArgumentException(lx.errChatSpam))
            }
            val now = System.currentTimeMillis()
            if (now - lastMessageSentMillis < 2000L) {
                return Result.failure(IllegalStateException(lx.errChatCooldown))
            }
            if (uid !in memberUids) {
                return Result.failure(IllegalStateException(lx.errChatMembersOnly))
            }

            val msgRef = db.collection("chatMessages").document()
            val roomRef = db.collection("chatRooms").document(roomId)

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "roomId" to roomId,
                    "packId" to packId,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { lx.testerFallbackLabel }.take(50),
                    "text" to cleanText,
                    "memberUids" to memberUids.take(16),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                roomRef,
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            lastMessageSentMillis = now
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postSystemAlertMessage(
        roomId: String,
        packId: String,
        text: String,
        memberUids: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User must be signed in."))
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty() || uid !in memberUids) return Result.success(Unit)
        return try {
            val msgRef = db.collection("chatMessages").document()
            val roomRef = db.collection("chatRooms").document(roomId)
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "roomId" to roomId,
                    "packId" to packId,
                    "senderId" to uid,
                    "senderName" to "System Alert",
                    "text" to cleanText,
                    "memberUids" to memberUids.distinct().take(16),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                roomRef,
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> = flow {
        require(uid.isNotBlank())
        val path = "blockedUsers"
        emitAll(
            db.collection(path)
                .whereEqualTo("blockerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun blockUser(
        blockedUserId: String,
        blockedUserName: String,
        reason: String = ""
    ): Result<Unit> {
        val lx = x()
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(lx.errSignInRequired))
        if (blockedUserId == uid) {
            return Result.failure(IllegalArgumentException(lx.errCannotBlockSelf))
        }
        val blockId = "${uid}_$blockedUserId"
        val path = "blockedUsers/$blockId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "blockerId" to uid,
                "blockedUserId" to blockedUserId,
                "blockedUserName" to blockedUserName.ifBlank { lx.testerFallbackLabel }.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val cleanReason = reason.trim().take(200)
            if (cleanReason.isNotEmpty()) payload["reason"] = cleanReason
            db.collection("blockedUsers").document(blockId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException(x().errSignInRequired))
        val blockId = "${uid}_$blockedUserId"
        val path = "blockedUsers/$blockId"
        return try {
            db.collection("blockedUsers").document(blockId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyReports(uid: String): Flow<List<UserReport>> = flow {
        require(uid.isNotBlank())
        val path = "userReports"
        emitAll(
            db.collection(path)
                .whereEqualTo("reporterId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun submitReport(
        targetType: ReportTargetType,
        targetId: String,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        val path = "userReports"
        return try {
            val lx = x()
            val uid = requireUserId()
            val cleanTarget = targetId.trim().take(160)
            val cleanDetails = details.trim().take(1000)
            require(cleanTarget.isNotEmpty()) { lx.errAppNotFound }
            require(cleanDetails.length >= 10) { lx.errReportMinChars }

            db.collection(path).document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType.name,
                    "targetId" to cleanTarget,
                    "reason" to reason.name,
                    "details" to cleanDetails,
                    "status" to "SUBMITTED_FOR_HUMAN_REVIEW",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cleanupExpiredChatMessages(uid: String, cutoffMillis: Long) {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return
        runCatching {
            val snap = db.collection("chatMessages")
                .whereArrayContains("memberUids", uid)
                .limit(60L)
                .get()
                .await()
            val expiredMine = snap.documents.filter { doc ->
                val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time
                doc.getString("senderId") == uid && createdAt != null && createdAt < cutoffMillis
            }
            if (expiredMine.isNotEmpty()) {
                val batch = db.batch()
                expiredMine.take(50).forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
    }
}

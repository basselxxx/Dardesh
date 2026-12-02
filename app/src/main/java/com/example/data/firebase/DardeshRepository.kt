package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ChatRoom
import com.example.data.model.DmMessage
import com.example.data.model.DmThread
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.RoomMessage
import com.example.data.model.UserProfile
import com.example.data.model.VideoCallSession
import com.example.data.model.WallPost
import com.google.firebase.Firebase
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

class DardeshRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item_${System.currentTimeMillis()}" }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID required" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        photoUrl: String?,
    ): Result<Unit> = runMutation(OperationType.WRITE, "users/$uid") {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Auth mismatch" }
        val safeName = displayName.trim().ifBlank { "DardeshUser" }.take(30).let {
            if (it.length < 2) "${it}_1" else it
        }
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (!snap.exists()) {
            val userPayload = mapOf(
                "userId" to uid,
                "username" to safeName,
                "gender" to "other",
                "country" to "Egypt",
                "bio" to "",
                "avatarUrl" to photoUrl?.take(1000),
                "presence" to "available",
                "customStatus" to "",
                "themeId" to "midnight_neon",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            userRef.set(userPayload).await()
        }

        val pubRef = db.collection("public_profiles").document(uid)
        val pubSnap = pubRef.get().await()
        if (!pubSnap.exists()) {
            val pubPayload = mapOf(
                "userId" to uid,
                "username" to safeName,
                "gender" to "other",
                "country" to "Egypt",
                "bio" to "",
                "avatarUrl" to photoUrl?.take(1000),
                "presence" to "available",
                "customStatus" to "",
                "isDiscoverable" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            pubRef.set(pubPayload).await()
        }
    }

    suspend fun updateUserProfile(
        uid: String,
        username: String,
        gender: String,
        country: String,
        bio: String,
        presence: String,
        customStatus: String,
        themeId: String,
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$uid") {
        val currentUid = requireUserId()
        check(currentUid == uid) { "Auth mismatch" }
        val cleanName = username.trim().take(30)
        require(cleanName.length >= 2) { "Username must be at least 2 characters" }
        val safeGender = if (gender in listOf("male", "female", "other")) gender else "other"
        val safePresence = if (presence in listOf("available", "away", "busy", "invisible")) presence else "available"

        db.collection("users").document(uid).update(
            mapOf(
                "username" to cleanName,
                "gender" to safeGender,
                "country" to country.trim().take(60),
                "bio" to bio.trim().take(200),
                "presence" to safePresence,
                "customStatus" to customStatus.trim().take(80),
                "themeId" to themeId.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        db.collection("public_profiles").document(uid).update(
            mapOf(
                "username" to cleanName,
                "gender" to safeGender,
                "country" to country.trim().take(60),
                "bio" to bio.trim().take(200),
                "presence" to safePresence,
                "customStatus" to customStatus.trim().take(80),
                "isDiscoverable" to (safePresence != "invisible"),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    fun observeDiscoverableProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("isDiscoverable", true)
                .snapshots()
                .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    // --- Chat Rooms & Messages ---

    fun observePublicRooms(): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.activeCount }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun ensureAndJoinRoom(
        roomId: String,
        name: String,
        emoji: String,
        region: String,
        country: String,
        city: String,
        creatorName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "rooms/$roomId") {
        val uid = requireUserId()
        val safeRoomId = sanitizeId(roomId)
        val docRef = db.collection("rooms").document(safeRoomId)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "name" to name.trim().take(60).ifBlank { "Chat Room" },
                    "emoji" to emoji.take(16).ifBlank { "💬" },
                    "region" to region.take(60),
                    "country" to country.take(60),
                    "city" to city.take(60),
                    "creatorId" to uid,
                    "creatorName" to creatorName.take(40),
                    "isPublic" to true,
                    "activeCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            docRef.update(
                mapOf(
                    "activeCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun updateRoomPin(roomId: String, pinnedText: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "rooms/$roomId") {
            requireUserId()
            val safeRoomId = sanitizeId(roomId)
            db.collection("rooms").document(safeRoomId).update(
                mapOf(
                    "pinnedText" to pinnedText.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> = flow {
        val uid = requireUserId()
        val safeRoomId = sanitizeId(roomId)
        val path = "rooms/$safeRoomId/messages"
        emitAll(
            db.collection("rooms").document(safeRoomId).collection("messages")
                .whereEqualTo("roomId", safeRoomId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        senderGender: String,
        senderCountry: String,
        text: String,
        msgType: String = "text",
        replyToAuthor: String? = null,
        replyToText: String? = null,
        audibleEmoji: String? = null,
        audibleLabel: String? = null,
    ): Result<Unit> = runMutation(OperationType.CREATE, "rooms/$roomId/messages") {
        val uid = requireUserId()
        val safeRoomId = sanitizeId(roomId)
        val safeType = if (msgType in listOf("text", "buzz", "audible")) msgType else "text"
        val docRef = db.collection("rooms").document(safeRoomId).collection("messages").document()
        val payload = mapOf(
            "roomId" to safeRoomId,
            "senderId" to uid,
            "senderName" to senderName.trim().take(40).ifBlank { "User" },
            "senderGender" to senderGender.take(16),
            "senderCountry" to senderCountry.take(60),
            "text" to text.trim().take(1000),
            "msgType" to safeType,
            "replyToAuthor" to replyToAuthor?.take(40),
            "replyToText" to replyToText?.take(200),
            "audibleEmoji" to audibleEmoji?.take(16),
            "audibleLabel" to audibleLabel?.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
    }

    // --- Private DM Threads & Messages ---

    fun threadIdFor(uidA: String, uidB: String): String {
        val sorted = listOf(sanitizeId(uidA), sanitizeId(uidB)).sorted()
        return "${sorted[0]}_${sorted[1]}"
    }

    fun observeDmThreads(uid: String): Flow<List<DmThread>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "dm_threads"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DmThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeDmMessages(threadId: String, uid: String): Flow<List<DmMessage>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val safeThreadId = sanitizeId(threadId)
        val path = "dm_threads/$safeThreadId/messages"
        emitAll(
            db.collection("dm_threads").document(safeThreadId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DmMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun sendDmMessage(
        otherUid: String,
        otherName: String,
        senderName: String,
        text: String,
        msgType: String = "text",
        replyToAuthor: String? = null,
        replyToText: String? = null,
    ): Result<Unit> = runMutation(OperationType.WRITE, "dm_threads") {
        val uid = requireUserId()
        val tid = threadIdFor(uid, otherUid)
        val participants = listOf(uid, otherUid).sorted()
        val safeType = if (msgType in listOf("text", "buzz", "audible", "call")) msgType else "text"
        val cleanText = text.trim().take(1000)

        val threadRef = db.collection("dm_threads").document(tid)
        val snap = threadRef.get().await()
        if (!snap.exists()) {
            threadRef.set(
                mapOf(
                    "participantUids" to participants,
                    "lastMessage" to cleanText.take(300),
                    "lastSenderId" to uid,
                    "otherUserName" to otherName.take(40),
                    "callerName" to senderName.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            threadRef.update(
                mapOf(
                    "lastMessage" to cleanText.take(300),
                    "lastSenderId" to uid,
                    "otherUserName" to otherName.take(40),
                    "callerName" to senderName.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

        val msgRef = threadRef.collection("messages").document()
        val msgPayload = mapOf(
            "threadId" to tid,
            "participantUids" to participants,
            "senderId" to uid,
            "senderName" to senderName.take(40).ifBlank { "User" },
            "text" to cleanText,
            "msgType" to safeType,
            "replyToAuthor" to replyToAuthor?.take(40),
            "replyToText" to replyToText?.take(200),
            "createdAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        msgRef.set(msgPayload).await()
    }

    // --- Personal Wall ---

    fun observePublicWallPosts(): Flow<List<WallPost>> = flow {
        val uid = requireUserId()
        val path = "wall_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WallPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllowedWallPosts(uid: String): Flow<List<WallPost>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "wall_posts"
        emitAll(
            db.collection(path)
                .whereArrayContains("allowedUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WallPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createWallPost(
        authorName: String,
        authorGender: String,
        authorCountry: String,
        mood: String,
        text: String,
        isPublicPost: Boolean,
        friendUids: List<String>,
    ): Result<Unit> = runMutation(OperationType.CREATE, "wall_posts") {
        val uid = requireUserId()
        val cleanText = text.trim().take(800)
        require(cleanText.isNotBlank()) { "Post text cannot be empty" }
        val allowed = (listOf(uid) + friendUids).distinct().take(100)
        val docRef = db.collection("wall_posts").document()
        docRef.set(
            mapOf(
                "authorId" to uid,
                "authorName" to authorName.take(40).ifBlank { "User" },
                "authorGender" to authorGender.take(16),
                "authorCountry" to authorCountry.take(60),
                "mood" to mood.take(16),
                "text" to cleanText,
                "visibility" to if (isPublicPost) "public" else "friends",
                "isPublic" to isPublicPost,
                "allowedUids" to allowed,
                "likeCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun toggleWallLike(post: WallPost): Result<Unit> =
        runMutation(OperationType.UPDATE, "wall_posts/${post.id}") {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID required" }
            val currentlyLiked = uid in post.likedByUids
            val newLiked = if (currentlyLiked) {
                post.likedByUids.filterNot { it == uid }
            } else {
                (post.likedByUids + uid).distinct().take(100)
            }
            db.collection("wall_posts").document(post.id).update(
                mapOf(
                    "likedByUids" to newLiked,
                    "likeCount" to newLiked.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun toggleWallVisibility(post: WallPost, friendUids: List<String>): Result<Unit> =
        runMutation(OperationType.UPDATE, "wall_posts/${post.id}") {
            val uid = requireUserId()
            check(post.authorId == uid) { "Only author can toggle visibility" }
            val nextPublic = !post.isPublic
            val allowed = (listOf(uid) + friendUids).distinct().take(100)
            db.collection("wall_posts").document(post.id).update(
                mapOf(
                    "isPublic" to nextPublic,
                    "visibility" to if (nextPublic) "public" else "friends",
                    "allowedUids" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteWallPost(postId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "wall_posts/$postId") {
            requireUserId()
            require(postId.isNotBlank()) { "Post ID required" }
            db.collection("wall_posts").document(postId).delete().await()
        }

    // --- Friends ---

    fun observeFriendRequests(uid: String): Flow<List<FriendRequest>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "friend_requests"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun sendFriendRequest(
        fromName: String,
        fromGender: String,
        fromCountry: String,
        toUid: String,
        toName: String,
    ): Result<Unit> = runMutation(OperationType.CREATE, "friend_requests") {
        val uid = requireUserId()
        require(uid != toUid) { "Cannot add yourself" }
        val reqId = threadIdFor(uid, toUid)
        val docRef = db.collection("friend_requests").document(reqId)
        val snap = docRef.get().await()
        if (snap.exists() && snap.getString("status") == "declined") {
            docRef.delete().await()
        }
        if (!snap.exists() || snap.getString("status") == "declined") {
            docRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to fromName.take(40).ifBlank { "User" },
                    "fromGender" to fromGender.take(16),
                    "fromCountry" to fromCountry.take(60),
                    "toUid" to toUid,
                    "toName" to toName.take(40).ifBlank { "User" },
                    "participantUids" to listOf(uid, toUid).sorted(),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> =
        runMutation(OperationType.UPDATE, "friend_requests/$requestId") {
            requireUserId()
            db.collection("friend_requests").document(requestId).update(
                mapOf(
                    "status" to if (accept) "accepted" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun removeFriend(requestId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "friend_requests/$requestId") {
            requireUserId()
            db.collection("friend_requests").document(requestId).delete().await()
        }

    // --- Video & Audio Call Signaling ---

    fun observeCalls(uid: String): Flow<List<VideoCallSession>> = flow {
        require(uid.isNotBlank()) { "User ID required" }
        val path = "video_calls"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error -> logFlowErrorAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun startVideoCall(
        callerName: String,
        calleeId: String,
        calleeName: String,
        callType: String = "video",
    ): Result<String> {
        var docPath = "video_calls"
        return try {
            val uid = requireUserId()
            require(calleeId.isNotBlank() && calleeId != uid) { "Invalid callee" }
            val safeType = if (callType == "audio") "audio" else "video"
            val docRef = db.collection("video_calls").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "callerId" to uid,
                    "callerName" to callerName.take(40).ifBlank { "Caller" },
                    "calleeId" to calleeId,
                    "calleeName" to calleeName.take(40).ifBlank { "Friend" },
                    "participantUids" to listOf(uid, calleeId).sorted(),
                    "callType" to safeType,
                    "status" to "ringing",
                    "offerSdp" to "dardesh_camx_v1:${uid}",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String, callType: String? = null): Result<Unit> =
        runMutation(OperationType.UPDATE, "video_calls/$callId") {
            val uid = requireUserId()
            val safeStatus = if (status in listOf("active", "ended", "declined")) status else "ended"
            val updates = mutableMapOf<String, Any>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (safeStatus == "active") {
                updates["answerSdp"] = "dardesh_camx_ans:$uid"
            }
            if (callType != null && callType in listOf("video", "audio")) {
                updates["callType"] = callType
            }
            db.collection("video_calls").document(callId).update(updates).await()
        }

    // --- Shared Helpers ---

    private suspend fun runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit,
    ): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    private fun logFlowErrorAndRethrow(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exToLog = firestoreError ?: (error as? Exception)
        if (exToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exToLog, op, path)
        }
        throw error
    }
}

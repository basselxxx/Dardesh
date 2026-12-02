package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.DardeshRepository
import com.example.data.model.AppLanguage
import com.example.data.model.ChatRoom
import com.example.data.model.DmMessage
import com.example.data.model.DmThread
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile
import com.example.data.model.RoomMessage
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoCallSession
import com.example.data.model.WallPost
import com.example.data.preferences.ClientPreferences
import com.example.data.preferences.UserPrefsStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DmPeerInfo(
    val uid: String,
    val name: String,
    val threadId: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DardeshViewModel(
    private val repository: DardeshRepository,
    private val prefsStore: UserPrefsStore,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialPhotoUrl: String?,
) : ViewModel() {

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _activeRoom = MutableStateFlow<ChatRoom?>(null)
    val activeRoom: StateFlow<ChatRoom?> = _activeRoom.asStateFlow()

    private val _activeDmPeer = MutableStateFlow<DmPeerInfo?>(null)
    val activeDmPeer: StateFlow<DmPeerInfo?> = _activeDmPeer.asStateFlow()

    private val _activeCallId = MutableStateFlow<String?>(null)
    val activeCallId: StateFlow<String?> = _activeCallId.asStateFlow()

    val clientPrefs: StateFlow<ClientPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ClientPreferences())

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val discoverableProfiles: StateFlow<UiState<List<PublicProfile>>> = repository.observeDiscoverableProfiles()
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRooms: StateFlow<UiState<List<ChatRoom>>> = repository.observePublicRooms()
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val dmThreads: StateFlow<UiState<List<DmThread>>> = repository.observeDmThreads(currentUserId)
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val wallPosts: StateFlow<UiState<List<WallPost>>> = combine(
        repository.observePublicWallPosts(),
        repository.observeAllowedWallPosts(currentUserId),
    ) { publicList, allowedList ->
        (publicList + allowedList)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val friendRequests: StateFlow<UiState<List<FriendRequest>>> = repository.observeFriendRequests(currentUserId)
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val calls: StateFlow<UiState<List<VideoCallSession>>> = repository.observeCalls(currentUserId)
        .asUiState()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val incomingCall: StateFlow<VideoCallSession?> = calls.map { state ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.status == "ringing" && it.calleeId == currentUserId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeCallSession: StateFlow<VideoCallSession?> = combine(calls, _activeCallId) { state, callId ->
        val list = (state as? UiState.Success)?.data.orEmpty()
        if (callId != null) {
            list.firstOrNull { it.id == callId }
        } else {
            list.firstOrNull { it.status == "active" }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeRoomMessages: StateFlow<UiState<List<RoomMessage>>> = _activeRoom
        .flatMapLatest { room ->
            if (room == null || room.id.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeRoomMessages(room.id).asUiState()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeDmMessages: StateFlow<UiState<List<DmMessage>>> = _activeDmPeer
        .flatMapLatest { peer ->
            if (peer == null || peer.threadId.isBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeDmMessages(peer.threadId, currentUserId).asUiState()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = initialDisplayName,
                photoUrl = initialPhotoUrl,
            ).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to sync profile"
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun currentProfileOrFallback(): UserProfile {
        val loaded = (userProfile.value as? UiState.Success)?.data
        return loaded ?: UserProfile(
            id = currentUserId,
            userId = currentUserId,
            username = initialDisplayName.ifBlank { "DardeshUser" },
            gender = "other",
            country = "Egypt",
        )
    }

    private fun acceptedFriendUids(): List<String> {
        val list = (friendRequests.value as? UiState.Success)?.data.orEmpty()
        return list.filter { it.status == "accepted" }
            .mapNotNull { req ->
                when (currentUserId) {
                    req.fromUid -> req.toUid
                    req.toUid -> req.fromUid
                    else -> null
                }
            }
            .distinct()
    }

    // --- Rooms ---

    fun openRoom(
        roomId: String,
        name: String,
        emoji: String,
        region: String,
        country: String,
        city: String,
        onOpened: () -> Unit = {},
    ) {
        val profile = currentProfileOrFallback()
        val room = ChatRoom(
            id = roomId,
            name = name,
            emoji = emoji,
            region = region,
            country = country,
            city = city,
            creatorId = currentUserId,
            creatorName = profile.username,
        )
        _activeRoom.value = room
        viewModelScope.launch {
            prefsStore.addRecentRoom(roomId)
            repository.ensureAndJoinRoom(
                roomId = roomId,
                name = name,
                emoji = emoji,
                region = region,
                country = country,
                city = city,
                creatorName = profile.username,
            ).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to join room"
            }
        }
        onOpened()
    }

    fun closeRoom() {
        _activeRoom.value = null
    }

    fun sendRoomMessage(
        text: String,
        msgType: String = "text",
        replyToAuthor: String? = null,
        replyToText: String? = null,
        audibleEmoji: String? = null,
        audibleLabel: String? = null,
    ) {
        val room = _activeRoom.value ?: return
        val profile = currentProfileOrFallback()
        viewModelScope.launch {
            repository.sendRoomMessage(
                roomId = room.id,
                senderName = profile.username,
                senderGender = profile.gender,
                senderCountry = profile.country,
                text = text,
                msgType = msgType,
                replyToAuthor = replyToAuthor,
                replyToText = replyToText,
                audibleEmoji = audibleEmoji,
                audibleLabel = audibleLabel,
            ).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun pinRoomMessage(pinnedText: String) {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.updateRoomPin(room.id, pinnedText)
                .onSuccess {
                    _activeRoom.value = room.copy(pinnedText = pinnedText)
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update pin"
                }
        }
    }

    // --- DMs ---

    fun openDmWith(otherUid: String, otherName: String, onOpened: () -> Unit = {}) {
        val threadId = repository.threadIdFor(currentUserId, otherUid)
        _activeDmPeer.value = DmPeerInfo(
            uid = otherUid,
            name = otherName.ifBlank { "Friend" },
            threadId = threadId,
        )
        onOpened()
    }

    fun closeDm() {
        _activeDmPeer.value = null
    }

    fun sendDmMessage(
        text: String,
        msgType: String = "text",
        replyToAuthor: String? = null,
        replyToText: String? = null,
    ) {
        val peer = _activeDmPeer.value ?: return
        val profile = currentProfileOrFallback()
        viewModelScope.launch {
            repository.sendDmMessage(
                otherUid = peer.uid,
                otherName = peer.name,
                senderName = profile.username,
                text = text,
                msgType = msgType,
                replyToAuthor = replyToAuthor,
                replyToText = replyToText,
            ).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to send private message"
            }
        }
    }

    // --- Wall ---

    fun createWallPost(mood: String, text: String, isPublicPost: Boolean) {
        val profile = currentProfileOrFallback()
        val friends = acceptedFriendUids()
        viewModelScope.launch {
            repository.createWallPost(
                authorName = profile.username,
                authorGender = profile.gender,
                authorCountry = profile.country,
                mood = mood,
                text = text,
                isPublicPost = isPublicPost,
                friendUids = friends,
            ).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not publish post"
            }
        }
    }

    fun toggleWallLike(post: WallPost) {
        viewModelScope.launch {
            repository.toggleWallLike(post).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update like"
            }
        }
    }

    fun toggleWallVisibility(post: WallPost) {
        val friends = acceptedFriendUids()
        viewModelScope.launch {
            repository.toggleWallVisibility(post, friends).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not update visibility"
            }
        }
    }

    fun deleteWallPost(postId: String) {
        viewModelScope.launch {
            repository.deleteWallPost(postId).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not delete post"
            }
        }
    }

    // --- Friends ---

    fun sendFriendRequest(toUid: String, toName: String) {
        val profile = currentProfileOrFallback()
        viewModelScope.launch {
            repository.sendFriendRequest(
                fromName = profile.username,
                fromGender = profile.gender,
                fromCountry = profile.country,
                toUid = toUid,
                toName = toName,
            ).onSuccess {
                _snackbarMessage.value = "Friend request sent to $toName"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to send friend request"
            }
        }
    }

    fun respondFriendRequest(requestId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondFriendRequest(requestId, accept).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to respond to request"
            }
        }
    }

    fun removeFriend(requestId: String) {
        viewModelScope.launch {
            repository.removeFriend(requestId).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to remove friend"
            }
        }
    }

    // --- Video & Audio Calls ---

    fun startCall(
        calleeId: String,
        calleeName: String,
        callType: String = "video",
        onCallCreated: (String) -> Unit = {},
    ) {
        val profile = currentProfileOrFallback()
        viewModelScope.launch {
            repository.startVideoCall(
                callerName = profile.username,
                calleeId = calleeId,
                calleeName = calleeName,
                callType = callType,
            ).onSuccess { callId ->
                _activeCallId.value = callId
                // Also log call initiation in DM thread if opened
                repository.sendDmMessage(
                    otherUid = calleeId,
                    otherName = calleeName,
                    senderName = profile.username,
                    text = if (callType == "video") "📹 Started a video call" else "📞 Started a voice call",
                    msgType = "call",
                )
                onCallCreated(callId)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Unable to start call"
            }
        }
    }

    fun acceptCall(call: VideoCallSession) {
        _activeCallId.value = call.id
        viewModelScope.launch {
            repository.updateCallStatus(call.id, status = "active")
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Unable to accept call"
                }
        }
    }

    fun declineCall(call: VideoCallSession) {
        viewModelScope.launch {
            repository.updateCallStatus(call.id, status = "declined")
            if (_activeCallId.value == call.id) {
                _activeCallId.value = null
            }
        }
    }

    fun endActiveCall(call: VideoCallSession?) {
        val id = call?.id ?: _activeCallId.value
        _activeCallId.value = null
        if (id != null && call?.status in listOf("ringing", "active", null)) {
            viewModelScope.launch {
                repository.updateCallStatus(id, status = "ended")
            }
        }
    }

    fun switchCallType(call: VideoCallSession, newType: String) {
        viewModelScope.launch {
            repository.updateCallStatus(call.id, status = call.status, callType = newType)
        }
    }

    fun focusCall(callId: String?) {
        _activeCallId.value = callId
    }

    // --- Profile & Preferences ---

    fun updateProfile(
        username: String,
        gender: String,
        country: String,
        bio: String,
        presence: String,
        customStatus: String,
        themeId: String,
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                uid = currentUserId,
                username = username,
                gender = gender,
                country = country,
                bio = bio,
                presence = presence,
                customStatus = customStatus,
                themeId = themeId,
            ).onSuccess {
                _snackbarMessage.value = "Profile updated"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    fun updatePresence(presence: String, customStatus: String) {
        val profile = currentProfileOrFallback()
        updateProfile(
            username = profile.username,
            gender = profile.gender,
            country = profile.country,
            bio = profile.bio,
            presence = presence,
            customStatus = customStatus,
            themeId = profile.themeId,
        )
    }

    fun updateThemePreset(themeId: String) {
        val profile = currentProfileOrFallback()
        updateProfile(
            username = profile.username,
            gender = profile.gender,
            country = profile.country,
            bio = profile.bio,
            presence = profile.presence,
            customStatus = profile.customStatus,
            themeId = themeId,
        )
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsStore.setLanguage(language) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setDarkMode(enabled) }
    }

    fun toggleIgnoreUser(targetUid: String) {
        viewModelScope.launch { prefsStore.toggleIgnoreUser(targetUid) }
    }

    private fun <T> Flow<T>.asUiState(): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(
                    UiState.Error(
                        firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Unable to load data"
                    )
                )
            }
}

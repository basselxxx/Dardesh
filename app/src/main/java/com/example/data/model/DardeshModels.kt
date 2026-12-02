package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val gender: String = "other",
    val country: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val presence: String = "available",
    val customStatus: String = "",
    val themeId: String = "midnight_neon",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val gender: String = "other",
    val country: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val presence: String = "available",
    val customStatus: String = "",
    @get:PropertyName("isDiscoverable")
    @PropertyName("isDiscoverable")
    val isDiscoverable: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "💬",
    val region: String = "",
    val country: String = "",
    val city: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    @get:PropertyName("isPublic")
    @PropertyName("isPublic")
    val isPublic: Boolean = true,
    val pinnedText: String = "",
    val activeCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderGender: String = "other",
    val senderCountry: String = "",
    val text: String = "",
    val msgType: String = "text", // text, buzz, audible
    val replyToAuthor: String? = null,
    val replyToText: String? = null,
    val audibleEmoji: String? = null,
    val audibleLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DmThread(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    val otherUserName: String = "",
    val callerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DmMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val msgType: String = "text", // text, buzz, audible, call
    val replyToAuthor: String? = null,
    val replyToText: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WallPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorGender: String = "other",
    val authorCountry: String = "",
    val mood: String = "",
    val text: String = "",
    val visibility: String = "public", // public, friends
    @get:PropertyName("isPublic")
    @PropertyName("isPublic")
    val isPublic: Boolean = true,
    val allowedUids: List<String> = emptyList(),
    val likeCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromGender: String = "other",
    val fromCountry: String = "",
    val toUid: String = "",
    val toName: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "pending", // pending, accepted, declined
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoCallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val calleeId: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "video", // video, audio
    val status: String = "ringing", // ringing, active, ended, declined
    val offerSdp: String? = null,
    val answerSdp: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class AppLanguage(val code: String, val nativeName: String, val isRtl: Boolean) {
    AR("ar", "العربية", true),
    EN("en", "English", false),
    FR("fr", "Français", false),
    TR("tr", "Türkçe", false),
    DE("de", "Deutsch", false),
    ES("es", "Español", false),
}

data class AudibleItem(val emoji: String, val label: String)

val DARDESH_AUDIBLES = listOf(
    AudibleItem("😂", "Haha!"),
    AudibleItem("👏", "Bravo!"),
    AudibleItem("🎉", "Woohoo!"),
    AudibleItem("💋", "Mwah!"),
    AudibleItem("😡", "Grrr!"),
    AudibleItem("💔", "Ouch!"),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.NavRoutes
import com.example.auth.GoogleAuthHelper
import com.example.data.model.ChatRoom
import com.example.data.model.RoomMessage
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoCallSession
import com.example.data.model.WallPost
import com.example.data.preferences.ClientPreferences
import com.example.data.preferences.UserPrefsStore
import com.example.ui.components.localizedCopy
import com.example.ui.theme.DardeshTheme
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

data class GuestConfig(
    val nickname: String,
    val gender: String,
    val country: String,
)

private data class GuestTabItem(
    val route: String,
    val icon: ImageVector,
    val label: String,
)

@Composable
fun GuestDardeshApp(
    initialConfig: GuestConfig,
    prefsStore: UserPrefsStore,
    clientPrefs: ClientPreferences,
    onExitGuest: () -> Unit,
    onGoogleSignedIn: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val guestUid = remember { "guest_local" }
    var guestProfile by remember(initialConfig) {
        mutableStateOf(
            UserProfile(
                id = guestUid,
                userId = guestUid,
                username = initialConfig.nickname.ifBlank { "Guest" },
                gender = initialConfig.gender,
                country = initialConfig.country,
                bio = "",
                presence = "available",
                customStatus = "",
                themeId = "midnight_neon",
            )
        )
    }

    var localRooms by remember { mutableStateOf<List<ChatRoom>>(emptyList()) }
    var activeRoom by remember { mutableStateOf<ChatRoom?>(null) }
    val roomMessagesMap = remember { mutableStateMapOf<String, List<RoomMessage>>() }
    var wallPosts by remember { mutableStateOf<List<WallPost>>(emptyList()) }
    var activeCallPreview by remember { mutableStateOf<VideoCallSession?>(null) }
    var snackbarText by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarText) {
        val text = snackbarText
        if (!text.isNullOrBlank()) {
            snackbarHostState.showSnackbar(text)
            snackbarText = null
        }
    }

    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: NavRoutes.ROOMS

    val copy = localizedCopy(clientPrefs.language)
    val isArabic = clientPrefs.language.isRtl

    val tabs = listOf(
        GuestTabItem(NavRoutes.ROOMS, Icons.Default.Public, copy.rooms),
        GuestTabItem(NavRoutes.WALL, Icons.Default.DynamicFeed, copy.wall),
        GuestTabItem(NavRoutes.MESSAGES, Icons.AutoMirrored.Filled.Chat, copy.messages),
        GuestTabItem(NavRoutes.FRIENDS, Icons.Default.Group, copy.friends),
        GuestTabItem(NavRoutes.PROFILE, Icons.Default.Person, copy.profile),
    )
    val showPrimaryNav = currentRoute in tabs.map { it.route }

    fun triggerGoogleUpgrade() {
        GoogleAuthHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onGoogleSignedIn,
            onAuthError = { snackbarText = it },
            onAuthCancelled = {},
        )
    }

    DardeshTheme(
        darkTheme = clientPrefs.darkMode,
        presetId = guestProfile.themeId,
    ) {
        val previewCall = activeCallPreview
        if (previewCall != null) {
            VideoCallScreen(
                call = previewCall,
                currentUserId = guestUid,
                language = clientPrefs.language,
                onAccept = {
                    activeCallPreview = previewCall.copy(status = "active")
                },
                onDecline = { activeCallPreview = null },
                onEnd = { activeCallPreview = null },
                onSwitchCallType = { newType ->
                    activeCallPreview = previewCall.copy(callType = newType)
                },
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (showPrimaryNav) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isArabic)
                                            "وضع الضيف (محلي) — سجّل الدخول للدردشة المباشرة"
                                        else
                                            "Guest Mode (Local) — Sign in for live cloud chat",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(
                                        onClick = ::triggerGoogleUpgrade,
                                        modifier = Modifier.testTag("guest_banner_sign_in"),
                                    ) {
                                        Text(
                                            text = if (isArabic) "دخول Google" else "Sign In",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    },
                    bottomBar = {
                        if (showPrimaryNav && !useRail) {
                            NavigationBar {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("guest_nav_${tab.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (showPrimaryNav && useRail) {
                            NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                Spacer(Modifier.weight(1f))
                                tabs.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            NavHost(
                                navController = navController,
                                startDestination = NavRoutes.ROOMS,
                            ) {
                                composable(NavRoutes.ROOMS) {
                                    RoomsScreen(
                                        language = clientPrefs.language,
                                        publicRoomsState = UiState.Success(localRooms),
                                        activeRoom = activeRoom,
                                        onJoinRoom = { roomId, name, emoji, region, country, city ->
                                            val room = localRooms.firstOrNull { it.id == roomId } ?: ChatRoom(
                                                id = roomId,
                                                name = name,
                                                emoji = emoji,
                                                region = region,
                                                country = country,
                                                city = city,
                                                creatorId = guestUid,
                                                creatorName = guestProfile.username,
                                                activeCount = 1L,
                                            ).also { created ->
                                                localRooms = (localRooms + created).distinctBy { it.id }
                                            }
                                            activeRoom = room
                                            navController.navigate(NavRoutes.ROOM_CHAT)
                                        },
                                        onResumeActiveRoom = {
                                            navController.navigate(NavRoutes.ROOM_CHAT)
                                        },
                                    )
                                }

                                composable(NavRoutes.ROOM_CHAT) {
                                    val room = activeRoom
                                    if (room == null) {
                                        LaunchedEffect(Unit) { navController.popBackStack() }
                                    } else {
                                        val roomMsgs = roomMessagesMap[room.id].orEmpty()
                                        RoomChatScreen(
                                            room = room,
                                            currentUserId = guestUid,
                                            language = clientPrefs.language,
                                            messagesState = UiState.Success(roomMsgs),
                                            discoverableUsers = emptyList(),
                                            ignoredUids = clientPrefs.ignoredUids,
                                            onBack = { navController.popBackStack() },
                                            onSendMessage = { text, type, replyAuthor, replyText, audibleEmoji, audibleLabel ->
                                                val msg = RoomMessage(
                                                    id = "local_${System.currentTimeMillis()}_${roomMsgs.size}",
                                                    roomId = room.id,
                                                    senderId = guestUid,
                                                    senderName = guestProfile.username,
                                                    senderGender = guestProfile.gender,
                                                    senderCountry = guestProfile.country,
                                                    text = text,
                                                    msgType = type,
                                                    replyToAuthor = replyAuthor,
                                                    replyToText = replyText,
                                                    audibleEmoji = audibleEmoji,
                                                    audibleLabel = audibleLabel,
                                                    createdAt = Timestamp.now(),
                                                )
                                                roomMessagesMap[room.id] = roomMsgs + msg
                                            },
                                            onPinMessage = { pinText ->
                                                val updated = room.copy(pinnedText = pinText)
                                                activeRoom = updated
                                                localRooms = localRooms.map { if (it.id == room.id) updated else it }
                                            },
                                            onSelectUser = {},
                                        )
                                    }
                                }

                                composable(NavRoutes.WALL) {
                                    WallScreen(
                                        currentUserId = guestUid,
                                        language = clientPrefs.language,
                                        wallPostsState = UiState.Success(wallPosts),
                                        discoverableUsers = emptyList(),
                                        friendUids = emptySet(),
                                        ignoredUids = clientPrefs.ignoredUids,
                                        onPublishPost = { mood, text, isPublic ->
                                            val newPost = WallPost(
                                                id = "post_${System.currentTimeMillis()}",
                                                authorId = guestUid,
                                                authorName = guestProfile.username,
                                                authorGender = guestProfile.gender,
                                                authorCountry = guestProfile.country,
                                                mood = mood,
                                                text = text,
                                                visibility = if (isPublic) "public" else "friends",
                                                isPublic = isPublic,
                                                allowedUids = listOf(guestUid),
                                                likeCount = 0L,
                                                likedByUids = emptyList(),
                                                createdAt = Timestamp.now(),
                                            )
                                            wallPosts = listOf(newPost) + wallPosts
                                        },
                                        onToggleLike = { post ->
                                            wallPosts = wallPosts.map { p ->
                                                if (p.id != post.id) p
                                                else {
                                                    val liked = guestUid in p.likedByUids
                                                    val next = if (liked) p.likedByUids - guestUid else p.likedByUids + guestUid
                                                    p.copy(likedByUids = next, likeCount = next.size.toLong())
                                                }
                                            }
                                        },
                                        onToggleVisibility = { post ->
                                            wallPosts = wallPosts.map { p ->
                                                if (p.id != post.id) p
                                                else p.copy(
                                                    isPublic = !p.isPublic,
                                                    visibility = if (!p.isPublic) "public" else "friends",
                                                )
                                            }
                                        },
                                        onDeletePost = { postId ->
                                            wallPosts = wallPosts.filterNot { it.id == postId }
                                        },
                                        onSelectAuthor = {},
                                    )
                                }

                                composable(NavRoutes.MESSAGES) {
                                    GuestCloudGatePlaceholder(
                                        emoji = "💬",
                                        title = if (isArabic) "الرسائل الخاصة ومكالمات الفيديو" else "Private Messages & Video Calls",
                                        description = if (isArabic)
                                            "في وضع الضيف يمكنك تجربة معاينة الكاميرا للمكالمات المرئية، أو تسجيل الدخول بحساب Google للتواصل مع الآخرين."
                                        else
                                            "In Guest Mode you can preview the Video Call camera experience locally, or sign in with Google to message and call friends.",
                                        isArabic = isArabic,
                                        onTestVideoPreview = {
                                            activeCallPreview = VideoCallSession(
                                                id = "guest_preview",
                                                callerId = guestUid,
                                                callerName = guestProfile.username,
                                                calleeId = "preview",
                                                calleeName = if (isArabic) "معاينة الكاميرا" else "Camera Preview",
                                                participantUids = listOf(guestUid, "preview"),
                                                callType = "video",
                                                status = "active",
                                            )
                                        },
                                        onSignInWithGoogle = ::triggerGoogleUpgrade,
                                    )
                                }

                                composable(NavRoutes.FRIENDS) {
                                    GuestCloudGatePlaceholder(
                                        emoji = "👥",
                                        title = if (isArabic) "قائمة الأصدقاء" else "Friends & Requests",
                                        description = if (isArabic)
                                            "سجّل الدخول بحساب Google لإضافة الأصدقاء ومزامنة قائمة أصدقائك عبر الأجهزة."
                                        else
                                            "Sign in with Google to add friends, accept friend requests, and sync your friend list across devices.",
                                        isArabic = isArabic,
                                        onTestVideoPreview = null,
                                        onSignInWithGoogle = ::triggerGoogleUpgrade,
                                    )
                                }

                                composable(NavRoutes.PROFILE) {
                                    ProfileScreen(
                                        userProfileState = UiState.Success(guestProfile),
                                        language = clientPrefs.language,
                                        darkMode = clientPrefs.darkMode,
                                        ignoredUids = clientPrefs.ignoredUids,
                                        discoverableUsers = emptyList(),
                                        friendsCount = 0,
                                        onUpdateProfile = { name, gender, country, bio, presence, customStatus, themeId ->
                                            guestProfile = guestProfile.copy(
                                                username = name.trim().ifBlank { "Guest" },
                                                gender = gender,
                                                country = country,
                                                bio = bio,
                                                presence = presence,
                                                customStatus = customStatus,
                                                themeId = themeId,
                                            )
                                            snackbarText = if (isArabic) "تم تحديث ملف الضيف محلياً" else "Guest profile updated locally"
                                        },
                                        onUpdatePresence = { presence, status ->
                                            guestProfile = guestProfile.copy(presence = presence, customStatus = status)
                                        },
                                        onSelectThemePreset = { themeId ->
                                            guestProfile = guestProfile.copy(themeId = themeId)
                                        },
                                        onToggleDarkMode = { enabled ->
                                            scope.launch { prefsStore.setDarkMode(enabled) }
                                        },
                                        onSelectLanguage = { lang ->
                                            scope.launch { prefsStore.setLanguage(lang) }
                                        },
                                        onUnignoreUser = { uid ->
                                            scope.launch { prefsStore.toggleIgnoreUser(uid) }
                                        },
                                        onSignOut = onExitGuest,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestCloudGatePlaceholder(
    emoji: String,
    title: String,
    description: String,
    isArabic: Boolean,
    onTestVideoPreview: (() -> Unit)?,
    onSignInWithGoogle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.size(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(20.dp))
        Button(
            onClick = onSignInWithGoogle,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.testTag("guest_placeholder_google_signin"),
        ) {
            Text(if (isArabic) "المتابعة بحساب Google" else "Continue with Google")
        }
        if (onTestVideoPreview != null) {
            Spacer(Modifier.size(10.dp))
            OutlinedButton(
                onClick = onTestVideoPreview,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.testTag("guest_test_video_preview_button"),
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isArabic) "معاينة كاميرا الفيديو" else "Test Video Camera Preview")
            }
        }
    }
}
